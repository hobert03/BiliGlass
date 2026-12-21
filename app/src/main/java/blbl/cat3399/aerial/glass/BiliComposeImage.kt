package blbl.cat3399.aerial.glass

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.collection.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import blbl.cat3399.BlblApp
import blbl.cat3399.core.device.DeviceProfileEngine
import blbl.cat3399.core.net.BiliClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object BiliImageCache {
    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheBytes()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val ambientCache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun maxCacheBytes(): Int {
        val recommendedMb = runCatching {
            DeviceProfileEngine.getSnapshot(BlblApp.instance).recommended.imageCache.maxMemoryMb
        }.getOrNull()
        if (recommendedMb != null && recommendedMb > 0) {
            return (recommendedMb.coerceIn(12, 64)) * 1024 * 1024
        }
        val maxMem = Runtime.getRuntime().maxMemory().coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val upper = if (maxMem >= 384 * 1024 * 1024) 44 * 1024 * 1024 else 22 * 1024 * 1024
        return (maxMem / 12).coerceIn(12 * 1024 * 1024, upper)
    }

    fun clearCache() {
        bitmapCache.evictAll()
        ambientCache.evictAll()
    }

    fun cacheUsageMb(): Float = (bitmapCache.size() + ambientCache.size()) / (1024f * 1024f)

    fun normalizeUrl(raw: String?, resizeSuffix: String? = null): String? {
        val trimmed = raw?.trim().takeIf { !it.isNullOrBlank() } ?: return null
        val https = when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://") -> {
                val host = trimmed.toHttpUrlOrNull()?.host?.lowercase().orEmpty()
                if (host.endsWith("hdslb.com") || host.endsWith("bilibili.com") || host.endsWith("bilivideo.com")) {
                    trimmed.replaceFirst("http://", "https://")
                } else {
                    trimmed
                }
            }
            else -> trimmed
        }
        if (resizeSuffix.isNullOrBlank()) return https
        val host = https.toHttpUrlOrNull()?.host?.lowercase().orEmpty()
        val canResize = host.endsWith("hdslb.com") && !https.contains("@") && !https.contains("?")
        return if (canResize) "$https$resizeSuffix" else https
    }

    fun peek(key: String): Bitmap? = bitmapCache.get(key)

    suspend fun loadBitmap(rawUrl: String?, resizeSuffix: String? = "@480w_270h_1c.webp"): Bitmap? {
        val url = normalizeUrl(rawUrl, resizeSuffix) ?: return null
        bitmapCache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = BiliClient.getBytes(url)
                val preferRgb565 = runCatching {
                    DeviceProfileEngine.getSnapshot(BlblApp.instance).recommended.imageCache.preferRgb565
                }.getOrDefault(true)
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (bmp != null) bitmapCache.put(url, bmp)
                bmp
            }.getOrNull()
        }
    }

    suspend fun loadAmbientBitmap(rawUrl: String?): Bitmap? {
        val url = normalizeUrl(rawUrl, "@160w_90h_1c.webp") ?: return null
        ambientCache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = BiliClient.getBytes(url)
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                val small = Bitmap.createScaledBitmap(decoded, 40, 22, true)
                if (small !== decoded) decoded.recycle()
                val blurred = fastBoxBlur(small, radius = 4)
                if (blurred !== small) small.recycle()
                ambientCache.put(url, blurred)
                blurred
            }.getOrNull()
        }
    }

    private fun fastBoxBlur(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var count = 0
                    for (dx in -radius..radius) {
                        val nx = (x + dx).coerceIn(0, w - 1)
                        val c = pixels[row + nx]
                        r += (c shr 16) and 0xFF
                        g += (c shr 8) and 0xFF
                        b += c and 0xFF
                        count++
                    }
                    tmp[row + x] = (0xFF shl 24) or ((r / count) shl 16) or ((g / count) shl 8) or (b / count)
                }
            }
            // Vertical pass
            for (y in 0 until h) {
                for (x in 0 until w) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var count = 0
                    for (dy in -radius..radius) {
                        val ny = (y + dy).coerceIn(0, h - 1)
                        val c = tmp[ny * w + x]
                        r += (c shr 16) and 0xFF
                        g += (c shr 8) and 0xFF
                        b += c and 0xFF
                        count++
                    }
                    pixels[y * w + x] = (0xFF shl 24) or ((r / count) shl 16) or ((g / count) shl 8) or (b / count)
                }
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }
}

@Composable
fun BiliAsyncImage(
    url: String?,
    modifier: Modifier = Modifier,
    resizeSuffix: String? = "@480w_270h_1c.webp",
    contentScale: ContentScale = ContentScale.Crop,
    placeholderColor: Color = Color(0xFFD2DCEB),
) {
    val normalized = remember(url, resizeSuffix) { BiliImageCache.normalizeUrl(url, resizeSuffix) }
    var imageBitmap by remember(normalized) {
        mutableStateOf<ImageBitmap?>(normalized?.let { BiliImageCache.peek(it)?.asImageBitmap() })
    }
    LaunchedEffect(normalized) {
        if (normalized != null && imageBitmap == null) {
            val loaded = BiliImageCache.loadBitmap(url, resizeSuffix)
            if (loaded != null) imageBitmap = loaded.asImageBitmap()
        }
    }
    Box(modifier = modifier.background(placeholderColor)) {
        val bmp = imageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/**
 * Ambient frosted backdrop inspired by Aerial TV's frosted wallpaper + bdFun cover breathing glow.
 */
@Composable
fun AmbientCoverBackdrop(
    coverUrl: String?,
    modifier: Modifier = Modifier,
) {
    // M3 Tonal low-power mode: skip all blur decoding and render clean solid M3 surface
    if (GlassPalette.isM3Tonal) {
        Box(modifier = modifier.fillMaxSize().background(GlassPalette.Background))
        return
    }
    var ambient by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(coverUrl) {
        if (!coverUrl.isNullOrBlank()) {
            val bmp = BiliImageCache.loadAmbientBitmap(coverUrl)
            if (bmp != null) ambient = bmp.asImageBitmap()
        }
    }

    val isDark = GlassPalette.isDark
    Box(modifier = modifier.fillMaxSize().background(GlassPalette.Background)) {
        Crossfade(
            targetState = ambient,
            animationSpec = tween(durationMillis = 520, easing = GlassMotion.EaseOut),
            label = "ambientBackdrop",
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = if (isDark) 0.42f else 0.55f,
                    filterQuality = FilterQuality.Medium,
                )
            }
        }
        // Adaptive frosted veil (Daylight pearl vs Night deep glass)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        Brush.verticalGradient(
                            0.0f to Color(0xB80C1018),
                            0.45f to Color(0xAD111724),
                            1.0f to Color(0xD8090D14),
                        )
                    } else {
                        Brush.verticalGradient(
                            0.0f to Color(0xBDF2F6FC),
                            0.45f to Color(0xB3E7EEF8),
                            1.0f to Color(0xCCD8E3F2),
                        )
                    },
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        Brush.horizontalGradient(
                            0.0f to Color(0x660A0F18),
                            0.38f to Color(0x18000000),
                            1.0f to Color(0x40090D14),
                        )
                    } else {
                        Brush.horizontalGradient(
                            0.0f to Color(0x88FFFFFF),
                            0.32f to Color(0x24FFFFFF),
                            1.0f to Color(0x38D5E1F2),
                        )
                    },
                ),
        )
    }
}
