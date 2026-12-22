package blbl.cat3399.core.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import blbl.cat3399.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

object AppUpdater {
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/hobert03/BiliGlass/releases/latest"
    private const val DEFAULT_MIRROR_PREFIX = "https://ghfast.top/"
    private const val UPDATES_DIR = "updates"

    data class UpdateInfo(
        val tagName: String,
        val versionName: String,
        val body: String,
        val assetName: String,
        val downloadUrl: String,
        val mirrorDownloadUrl: String?,
        val sizeBytes: Long,
        val releaseHtmlUrl: String = "https://github.com/hobert03/BiliGlass/releases/latest",
    )

    sealed class CheckResult {
        data class NewVersion(val info: UpdateInfo) : CheckResult()
        data object UpToDate : CheckResult()
        data class Failure(val message: String) : CheckResult()
    }

    private val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun checkLatestRelease(
        currentVersion: String = BuildConfig.VERSION_NAME,
        mirrorPrefix: String? = DEFAULT_MIRROR_PREFIX,
    ): CheckResult = withContext(Dispatchers.IO) {
        val urls = buildList {
            add(LATEST_RELEASE_API)
            if (!mirrorPrefix.isNullOrBlank()) {
                val normalized = mirrorPrefix.trimEnd('/') + "/"
                add(normalized + LATEST_RELEASE_API)
            }
        }

        var lastError: String? = null
        var bodyText: String? = null
        for (url in urls) {
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "BiliGlass/${BuildConfig.VERSION_NAME}")
                    .build()
                apiClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        lastError = "HTTP ${resp.code}"
                        return@use
                    }
                    bodyText = resp.body?.string()
                }
                if (!bodyText.isNullOrBlank()) break
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.message ?: e.javaClass.simpleName
            }
        }

        val raw = bodyText ?: return@withContext CheckResult.Failure(lastError ?: "無法連線更新伺服器")
        return@withContext try {
            val json = JSONObject(raw)
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isBlank()) {
                return@withContext CheckResult.Failure("遠端版本資訊無效")
            }
            val remoteVersion = normalizeVersion(tagName)
            if (compareVersions(remoteVersion, currentVersion) <= 0) {
                return@withContext CheckResult.UpToDate
            }

            val assets = json.optJSONArray("assets") ?: JSONArray()
            val chosen = selectBestApkAsset(assets)
            val directUrl = chosen?.optString("browser_download_url", "")?.trim().orEmpty()
            val mirrorUrl = if (directUrl.isNotBlank()) {
                mirrorPrefix?.takeIf { it.isNotBlank() }?.let { prefix ->
                    prefix.trimEnd('/') + "/" + directUrl
                }
            } else {
                null
            }

            CheckResult.NewVersion(
                UpdateInfo(
                    tagName = tagName,
                    versionName = remoteVersion,
                    body = json.optString("body", "").trim().ifBlank { "包含效能與穩定性改善。" },
                    assetName = chosen?.optString("name", "").orEmpty().ifBlank { "BiliGlass-$tagName.apk" },
                    downloadUrl = directUrl,
                    mirrorDownloadUrl = mirrorUrl,
                    sizeBytes = chosen?.optLong("size", 0L) ?: 0L,
                    releaseHtmlUrl = json.optString("html_url", "").trim()
                        .ifBlank { "https://github.com/hobert03/BiliGlass/releases/latest" },
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CheckResult.Failure(e.message ?: "解析更新資訊失敗")
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val safeName = info.assetName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(dir, safeName)
        val partFile = File(dir, "$safeName.part")

        val urls = buildList {
            add(info.downloadUrl)
            if (!info.mirrorDownloadUrl.isNullOrBlank()) {
                add(info.mirrorDownloadUrl)
            }
        }

        var lastError: Throwable? = null
        for (url in urls) {
            try {
                if (partFile.exists()) partFile.delete()
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "BiliGlass/${BuildConfig.VERSION_NAME}")
                    .build()
                downloadClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("下載失敗 HTTP ${resp.code}")
                    }
                    val body = resp.body ?: throw IOException("下載內容為空")
                    val total = body.contentLength().takeIf { it > 0L } ?: info.sizeBytes
                    var downloaded = 0L
                    var lastReported = -1f
                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (total > 0L) {
                                    val progress = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                    if (progress - lastReported >= 0.01f || progress >= 1f) {
                                        lastReported = progress
                                        withContext(Dispatchers.Main) {
                                            onProgress(progress)
                                        }
                                    }
                                }
                            }
                            output.flush()
                        }
                    }
                }
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                withContext(Dispatchers.Main) {
                    onProgress(1f)
                }
                return@withContext targetFile
            } catch (e: CancellationException) {
                partFile.delete()
                throw e
            } catch (e: Exception) {
                partFile.delete()
                lastError = e
            }
        }
        throw lastError ?: IOException("下載更新失敗")
    }

    /**
     * Launches the system APK installer. On Android 8+, checks `canRequestPackageInstalls()` first
     * and opens unknown-source settings if not granted. Throws a descriptive exception on failure.
     */
    fun installApk(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            try {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
            } catch (_: ActivityNotFoundException) {
                throw IllegalStateException("此裝置無安裝未知來源授權設定頁，請手動安裝或使用發布頁")
            }
            throw IllegalStateException("請先允許安裝未知來源應用後，再點擊「立即安裝」")
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            throw IllegalStateException("此裝置無系統套件安裝器，請改用發布頁網址安裝")
        }
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun selectBestApkAsset(assets: JSONArray): JSONObject? {
        val apkAssets = buildList {
            for (i in 0 until assets.length()) {
                val obj = assets.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").lowercase(Locale.US)
                if (name.endsWith(".apk")) add(obj)
            }
        }
        if (apkAssets.isEmpty()) return null

        val abis = Build.SUPPORTED_ABIS.orEmpty().map { it.lowercase(Locale.US) }
        for (abi in abis) {
            val match = apkAssets.firstOrNull {
                it.optString("name", "").lowercase(Locale.US).contains(abi)
            }
            if (match != null) return match
        }
        return apkAssets.firstOrNull {
            it.optString("name", "").lowercase(Locale.US).contains("universal")
        } ?: apkAssets.first()
    }

    internal fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    internal fun compareVersions(remote: String, current: String): Int {
        val rParts = normalizeVersion(remote).split('.').mapNotNull { it.toIntOrNull() }
        val cParts = normalizeVersion(current).split('.').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }
}
