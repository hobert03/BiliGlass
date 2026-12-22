@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package blbl.cat3399.aerial.player

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import blbl.cat3399.aerial.audio.AerialDolbyRenderersFactory
import blbl.cat3399.aerial.audio.ChipsetProfile
import blbl.cat3399.aerial.audio.DolbyVisionPolicy
import blbl.cat3399.core.api.BiliApi
import blbl.cat3399.core.log.AppLog
import blbl.cat3399.core.model.VideoCard
import blbl.cat3399.core.net.BiliClient
import blbl.cat3399.player.hdr.HdrCompatEngine
import blbl.cat3399.player.hdr.HdrDeviceProfile
import blbl.cat3399.player.hdr.HdrModePolicy
import blbl.cat3399.player.hdr.VideoStreamDescriptor
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

data class DashVideoOption(
    val qn: Int,
    val codecid: Int,
    val codecLabel: String,
    val width: Int,
    val height: Int,
    val fps: String,
    val bandwidth: Long,
    val isDolbyVision: Boolean,
    val urls: List<String>,
    val mimeType: String = "video/mp4",
    val codecs: String = "",
) {
    val labelHk: String
        get() = qnLabelHk(qn)
}

data class DashAudioOption(
    val id: Int,
    val isDolby: Boolean,
    val isFlac: Boolean,
    val codecs: String,
    val mimeType: String,
    val bandwidth: Long,
    val urls: List<String>,
) {
    val labelHk: String
        get() = audioLabelHk(id, isDolby, isFlac)
}

data class VideoPartItem(
    val page: Int,
    val cid: Long,
    val title: String,
    val durationSec: Int,
)

data class UgcSeasonEpisodeItem(
    val aid: Long,
    val cid: Long,
    val bvid: String,
    val title: String,
    val coverUrl: String,
    val durationSec: Int,
)

data class ResolvedPlaybackBundle(
    val bvid: String,
    val aid: Long,
    val cid: Long,
    val epId: Long,
    val seasonId: Long,
    val title: String,
    val ownerName: String,
    val ownerMid: Long,
    val ownerFace: String?,
    val coverUrl: String,
    val parts: List<VideoPartItem>,
    val videoOptions: List<DashVideoOption>,
    val audioOptions: List<DashAudioOption>,
    val progressiveUrl: String?,
    val related: List<VideoCard>,
    val ugcSeasonTitle: String? = null,
    val ugcSeasonEpisodes: List<UgcSeasonEpisodeItem> = emptyList(),
    val pubDate: Long = 0L,
)

fun qnLabelHk(qn: Int): String = when (qn) {
    127 -> "8K 超高清"
    126 -> "杜比視界"
    125 -> "HDR 真彩"
    120 -> "4K 超清"
    116 -> "1080P 60幀"
    112 -> "1080P 高碼率"
    80 -> "1080P 高清"
    64 -> "720P 高清"
    32 -> "480P 清晰"
    16 -> "360P 流暢"
    else -> "${qn}P"
}

fun audioLabelHk(id: Int, isDolby: Boolean = id == 30250, isFlac: Boolean = id == 30251): String = when {
    id == 30250 || isDolby -> "杜比全景聲"
    id == 30251 || isFlac -> "Hi-Res 無損"
    id == 30280 -> "192K 高品質"
    id == 30232 -> "132K 標準"
    id == 30216 -> "64K 省流"
    else -> "音軌 $id"
}

object AerialDashResolver {
    private const val TAG = "AerialDash"

    // Full DASH capability bitmask: DASH(16) + HDR(64) + 4K(128) + DolbyAudio(256) + DolbyVision(512) + 8K(1024) + AV1(2048)
    private const val FULL_FNVAL = 4048

    suspend fun resolve(
        bvid: String,
        aid: Long,
        cid: Long,
        epId: Long,
        seasonId: Long,
        fallbackTitle: String,
        fallbackOwner: String,
        fallbackCover: String,
        preferredQn: Int,
    ): ResolvedPlaybackBundle {
        var resolvedBvid = bvid
        var resolvedAid = aid
        var resolvedCid = cid
        var title = fallbackTitle
        var ownerName = fallbackOwner
        var ownerMid = 0L
        var ownerFace: String? = null
        var cover = fallbackCover
        var pubDate = 0L
        val parts = mutableListOf<VideoPartItem>()
        var ugcSeasonTitle: String? = null
        val ugcSeasonEpisodes = mutableListOf<UgcSeasonEpisodeItem>()

        // 1. Fetch view metadata (pages, owner, cid if missing)
        if (resolvedBvid.isNotBlank() || resolvedAid > 0L) {
            runCatching {
                if (resolvedBvid.isNotBlank()) BiliApi.view(resolvedBvid) else BiliApi.view(resolvedAid)
            }.onSuccess { viewJson ->
                val data = viewJson.optJSONObject("data")
                if (data != null) {
                    if (resolvedBvid.isBlank()) resolvedBvid = data.optString("bvid", "")
                    if (resolvedAid <= 0L) resolvedAid = data.optLong("aid", 0L)
                    if (title.isBlank()) title = data.optString("title", "")
                    if (cover.isBlank()) cover = data.optString("pic", "")
                    pubDate = data.optLong("pubdate", 0L)
                    data.optJSONObject("owner")?.let { o ->
                        if (ownerName.isBlank()) ownerName = o.optString("name", "")
                        ownerMid = o.optLong("mid", 0L)
                        ownerFace = o.optString("face", null)
                    }
                    val pages = data.optJSONArray("pages")
                    if (pages != null) {
                        for (i in 0 until pages.length()) {
                            val p = pages.optJSONObject(i) ?: continue
                            parts += VideoPartItem(
                                page = p.optInt("page", i + 1),
                                cid = p.optLong("cid", 0L),
                                title = p.optString("part", "P${i + 1}"),
                                durationSec = p.optInt("duration", 0),
                            )
                        }
                    }
                    if (resolvedCid <= 0L) {
                        resolvedCid = data.optLong("cid", 0L).takeIf { it > 0L }
                            ?: parts.firstOrNull()?.cid ?: 0L
                    }
                    val seasonObj = data.optJSONObject("ugc_season")
                        ?: data.optJSONObject("View")?.optJSONObject("ugc_season")
                    seasonObj?.let { season ->
                        ugcSeasonTitle = season.optString("title", "").trim().takeIf { it.isNotBlank() }
                        val sections = season.optJSONArray("sections")
                        if (sections != null) {
                            for (si in 0 until sections.length()) {
                                val sec = sections.optJSONObject(si) ?: continue
                                val eps = sec.optJSONArray("episodes") ?: continue
                                for (ei in 0 until eps.length()) {
                                    val ep = eps.optJSONObject(ei) ?: continue
                                    val arc = ep.optJSONObject("arc")
                                    val epBvid = ep.optString("bvid", "").trim()
                                    val epAid = ep.optLong("aid", 0L).takeIf { it > 0L } ?: arc?.optLong("aid", 0L) ?: 0L
                                    val epCid = ep.optLong("cid", 0L)
                                    val epTitle = ep.optString("title", "").trim()
                                        .ifBlank { arc?.optString("title", "").orEmpty().trim() }
                                    val epCover = arc?.optString("pic", "").orEmpty().trim()
                                    val epDur = arc?.optInt("duration", 0) ?: ep.optJSONObject("page")?.optInt("duration", 0) ?: 0
                                    if (epBvid.isNotBlank() || epAid > 0L) {
                                        ugcSeasonEpisodes += UgcSeasonEpisodeItem(
                                            aid = epAid,
                                            cid = epCid,
                                            bvid = epBvid,
                                            title = epTitle.ifBlank { epBvid },
                                            coverUrl = epCover,
                                            durationSec = epDur,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Fetch DASH playurl (UGC or PGC)
        val playJson = if (epId > 0L) {
            BiliApi.pgcPlayUrl(
                bvid = resolvedBvid.takeIf { it.isNotBlank() },
                cid = resolvedCid.takeIf { it > 0L },
                epId = epId,
                qn = preferredQn,
                fnval = FULL_FNVAL,
            )
        } else {
            BiliApi.playUrlDash(
                bvid = resolvedBvid,
                cid = resolvedCid,
                qn = preferredQn,
                fnval = FULL_FNVAL,
            )
        }

        val data = playJson.optJSONObject("data") ?: playJson.optJSONObject("result") ?: JSONObject()
        val dash = data.optJSONObject("dash")

        val videoOptions = mutableListOf<DashVideoOption>()
        val audioOptions = mutableListOf<DashAudioOption>()
        var progressiveUrl: String? = null

        if (dash != null) {
            val videos = dash.optJSONArray("video") ?: JSONArray()
            for (i in 0 until videos.length()) {
                val v = videos.optJSONObject(i) ?: continue
                val urls = extractNativeCdnUrls(v)
                if (urls.isEmpty()) continue
                val qn = v.optInt("id", v.optInt("quality", 0))
                val codecid = v.optInt("codecid", 0)
                val codecs = v.optString("codecs", "").lowercase(Locale.US)
                val mime = v.optString("mimeType", v.optString("mime_type", "")).lowercase(Locale.US)
                val isDv = qn == 126 || mime.contains("dolby-vision") || codecs.startsWith("dvhe") || codecs.startsWith("dvh1")
                val codecLabel = when (codecid) {
                    12 -> "HEVC"
                    13 -> "AV1"
                    7 -> "AVC"
                    else -> codecs.substringBefore('.').uppercase(Locale.US)
                }
                videoOptions += DashVideoOption(
                    qn = qn,
                    codecid = codecid,
                    codecLabel = codecLabel,
                    width = v.optInt("width", 0),
                    height = v.optInt("height", 0),
                    fps = v.optString("frameRate", v.optString("frame_rate", "")),
                    bandwidth = v.optLong("bandwidth", 0L),
                    isDolbyVision = isDv,
                    urls = urls,
                    mimeType = mime.ifBlank { if (isDv) "video/dolby-vision" else "video/mp4" },
                    codecs = codecs,
                )
            }

            // Dolby Atmos / E-AC-3 JOC tracks (id=30250)
            val dolbyObj = dash.optJSONObject("dolby")
            val dolbyAudios = dolbyObj?.optJSONArray("audio")
            if (dolbyAudios != null) {
                for (i in 0 until dolbyAudios.length()) {
                    val a = dolbyAudios.optJSONObject(i) ?: continue
                    val urls = extractNativeCdnUrls(a)
                    if (urls.isEmpty()) continue
                    audioOptions += DashAudioOption(
                        id = a.optInt("id", 30250),
                        isDolby = true,
                        isFlac = false,
                        codecs = a.optString("codecs", "ec-3"),
                        mimeType = a.optString("mimeType", a.optString("mime_type", "audio/mp4")),
                        bandwidth = a.optLong("bandwidth", 0L),
                        urls = urls,
                    )
                }
            }

            // Hi-Res FLAC track (id=30251)
            val flacAudio = dash.optJSONObject("flac")?.optJSONObject("audio")
            if (flacAudio != null) {
                val urls = extractNativeCdnUrls(flacAudio)
                if (urls.isNotEmpty()) {
                    audioOptions += DashAudioOption(
                        id = flacAudio.optInt("id", 30251),
                        isDolby = false,
                        isFlac = true,
                        codecs = flacAudio.optString("codecs", "fLaC"),
                        mimeType = flacAudio.optString("mimeType", flacAudio.optString("mime_type", "audio/mp4")),
                        bandwidth = flacAudio.optLong("bandwidth", 0L),
                        urls = urls,
                    )
                }
            }

            // Standard AAC tracks (30280 / 30232 / 30216)
            val normalAudios = dash.optJSONArray("audio") ?: JSONArray()
            for (i in 0 until normalAudios.length()) {
                val a = normalAudios.optJSONObject(i) ?: continue
                val urls = extractNativeCdnUrls(a)
                if (urls.isEmpty()) continue
                audioOptions += DashAudioOption(
                    id = a.optInt("id", 0),
                    isDolby = false,
                    isFlac = false,
                    codecs = a.optString("codecs", "mp4a.40.2"),
                    mimeType = a.optString("mimeType", a.optString("mime_type", "audio/mp4")),
                    bandwidth = a.optLong("bandwidth", 0L),
                    urls = urls,
                )
            }
        } else {
            // Fallback durl progressive MP4/FLV
            val durl = data.optJSONArray("durl")
            progressiveUrl = durl?.optJSONObject(0)?.optString("url", "")?.takeIf { it.isNotBlank() }
        }

        // Deduplicate & sort audio tracks: Dolby Atmos -> Hi-Res -> highest bitrate AAC
        val sortedAudios = audioOptions
            .groupBy { it.id }
            .values
            .map { group -> group.maxBy { it.bandwidth } }
            .sortedWith(
                compareByDescending<DashAudioOption> { it.isDolby }
                    .thenByDescending { it.isFlac }
                    .thenByDescending { it.bandwidth },
            )

        // Related videos (best-effort)
        val related = if (resolvedBvid.isNotBlank()) {
            runCatching { BiliApi.archiveRelated(resolvedBvid, resolvedAid.takeIf { it > 0L }) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }

        AppLog.i(
            TAG,
            "Resolved bvid=$resolvedBvid cid=$resolvedCid videos=${videoOptions.map { "${it.qn}/${it.codecLabel}" }.distinct()} " +
                "audios=${sortedAudios.map { "${it.id}(${it.codecs})" }}",
        )

        return ResolvedPlaybackBundle(
            bvid = resolvedBvid,
            aid = resolvedAid,
            cid = resolvedCid,
            epId = epId,
            seasonId = seasonId,
            title = title,
            ownerName = ownerName,
            ownerMid = ownerMid,
            ownerFace = ownerFace,
            coverUrl = cover,
            parts = parts,
            videoOptions = videoOptions,
            audioOptions = sortedAudios,
            progressiveUrl = progressiveUrl,
            related = related,
            ugcSeasonTitle = ugcSeasonTitle,
            ugcSeasonEpisodes = ugcSeasonEpisodes,
            pubDate = pubDate,
        )
    }

    fun pickBestVideo(
        options: List<DashVideoOption>,
        preferredQn: Int,
        preferredCodec: String,
        allowDolbyVision: Boolean = false,
        profile: ChipsetProfile? = null,
        hdrProfile: HdrDeviceProfile? = HdrCompatEngine.peekCachedProfile(),
        hdrPolicy: HdrModePolicy = HdrModePolicy.AUTO,
        blockDvProfile5: Boolean = false,
    ): DashVideoOption? {
        if (options.isEmpty()) return null
        val dvFiltered = if (hdrProfile != null) {
            HdrCompatEngine.preFilterStreams(
                candidates = options,
                profile = hdrProfile,
                policy = hdrPolicy,
                blockDvProfile5Override = blockDvProfile5,
                descriptorOf = { opt ->
                    VideoStreamDescriptor(
                        id = "${opt.qn}_${opt.codecid}_${opt.bandwidth}",
                        qn = opt.qn,
                        mimeType = opt.mimeType,
                        codecs = opt.codecs.ifBlank { null },
                        isHdr10OrHlg = opt.qn == 125,
                        isDolbyVision = opt.isDolbyVision,
                    )
                },
            ).map { it.item }
        } else {
            options.filter { allowDolbyVision || !it.isDolbyVision }.ifEmpty { options }
        }
        if (dvFiltered.isEmpty()) return null

        val prefUpper = preferredCodec.uppercase(Locale.US)
        // Filter out software-only codecs (e.g. AV1 on chips lacking HW AV1, or >maxHevcWidth 4K on 1080p-only SoCs)
        val hwSafePool = if (profile != null && prefUpper == "AUTO") {
            dvFiltered.filter { opt ->
                val codecOk = when (opt.codecid) {
                    13 -> profile.hasHwAv1
                    12 -> profile.hasHwHevc
                    else -> true
                }
                val resOk = opt.width <= 0 || opt.width <= profile.maxHevcWidth.coerceAtLeast(1920)
                codecOk && resOk
            }.ifEmpty { dvFiltered }
        } else if (profile != null) {
            // Even with manual preference, avoid picking AV1 when device has no HW AV1 unless user explicitly chose AV1
            dvFiltered.filter { opt ->
                prefUpper == "AV1" || opt.codecid != 13 || profile.hasHwAv1
            }.ifEmpty { dvFiltered }
        } else {
            dvFiltered
        }

        val availableQns = hwSafePool.map { it.qn }.distinct().sortedDescending()
        val chosenQn = availableQns.firstOrNull { it == preferredQn }
            ?: availableQns.firstOrNull { it <= preferredQn }
            ?: availableQns.first()
        val matching = hwSafePool.filter { it.qn == chosenQn }

        if (prefUpper == "AUTO") {
            // Universal multi-chip priority: HEVC (hw) -> AV1 (hw) -> AVC (hw) -> highest bandwidth
            val order = buildList {
                if (profile == null || profile.hasHwHevc) add(12)
                if (profile?.hasHwAv1 == true) add(13)
                add(7)
            }
            for (cid in order) {
                matching.firstOrNull { it.codecid == cid }?.let { return it }
            }
            return matching.maxByOrNull { it.bandwidth } ?: hwSafePool.first()
        }

        val prefCodecid = when (prefUpper) {
            "HEVC" -> 12
            "AV1" -> 13
            else -> 7
        }
        return matching.firstOrNull { it.codecid == prefCodecid }
            ?: matching.firstOrNull { it.codecid == 12 && (profile == null || profile.hasHwHevc) }
            ?: matching.firstOrNull { it.codecid == 7 }
            ?: matching.maxByOrNull { it.bandwidth }
            ?: hwSafePool.first()
    }

    /** Multi-step hardware codec error fallback: DV -> HEVC -> AVC -> lower resolution. */
    fun nextFallbackVideo(
        options: List<DashVideoOption>,
        failed: DashVideoOption,
    ): DashVideoOption? {
        val candidates = options.filter { it != failed && !it.isDolbyVision }
        if (candidates.isEmpty()) return null
        // 1. Same qn, more universal codec (AV1/DV -> HEVC -> AVC)
        if (failed.isDolbyVision) {
            candidates.filter { it.qn <= 125 }.maxByOrNull { it.qn * 10L + (if (it.codecid == 12) 2 else 1) }?.let { return it }
        }
        if (failed.codecid == 13) {
            candidates.firstOrNull { it.qn == failed.qn && it.codecid == 12 }?.let { return it }
            candidates.firstOrNull { it.qn == failed.qn && it.codecid == 7 }?.let { return it }
        }
        if (failed.codecid == 12) {
            candidates.firstOrNull { it.qn == failed.qn && it.codecid == 7 }?.let { return it }
        }
        // 2. Step down resolution (e.g. 4K -> 1080P60/1080P AVC)
        val lower = candidates.filter { it.qn < failed.qn }.sortedByDescending { it.qn }
        return lower.firstOrNull { it.codecid == 7 } ?: lower.firstOrNull()
    }

    fun pickBestAudio(
        options: List<DashAudioOption>,
        preferredAudioId: Int,
        allowDolbyAtmos: Boolean = AerialDolbyRenderersFactory.canPlayDolbyAtmos(),
    ): DashAudioOption? {
        if (options.isEmpty()) return null
        val playablePool = if (allowDolbyAtmos) {
            options
        } else {
            options.filterNot { it.isDolby }.ifEmpty { options }
        }
        return playablePool.firstOrNull { it.id == preferredAudioId }
            ?: playablePool.firstOrNull { it.isDolby && allowDolbyAtmos }
            ?: playablePool.firstOrNull { it.isFlac }
            ?: playablePool.filterNot { it.isDolby }.maxByOrNull { it.bandwidth }
            ?: playablePool.maxByOrNull { it.bandwidth }
    }

    /** Fallback audio selector when a Dolby Atmos or FLAC track fails to initialize/play. */
    fun nextFallbackAudio(
        options: List<DashAudioOption>,
        failed: DashAudioOption,
    ): DashAudioOption? {
        val candidates = options.filter { it != failed && (!failed.isDolby || !it.isDolby) }
        if (candidates.isEmpty()) return null
        return candidates.firstOrNull { !it.isDolby && it.isFlac }
            ?: candidates.filterNot { it.isDolby || it.isFlac }.maxByOrNull { it.bandwidth }
            ?: candidates.maxByOrNull { it.bandwidth }
    }

    /**
     * Clean native Bilibili CDN URL extraction (ZERO hardcoded Taiwan host override!).
     * Prefers primary non-mcdn bilivideo mirrors first, then falls back cleanly to backupUrl.
     */
    private fun extractNativeCdnUrls(obj: JSONObject): List<String> {
        val raw = buildList {
            val base = obj.optString("baseUrl", obj.optString("base_url", obj.optString("url", ""))).trim()
            if (base.isNotBlank()) add(base)
            val backup = obj.optJSONArray("backupUrl") ?: obj.optJSONArray("backup_url") ?: JSONArray()
            for (i in 0 until backup.length()) {
                val u = backup.optString(i, "").trim()
                if (u.isNotBlank()) add(u)
            }
        }.distinct()
        if (raw.size <= 1) return raw
        val nonMcdn = raw.filterNot { url ->
            val host = runCatching { Uri.parse(url).host.orEmpty().lowercase(Locale.US) }.getOrDefault("")
            host.contains("mcdn")
        }
        val baseOrdered = if (nonMcdn.isNotEmpty()) nonMcdn + raw.filterNot { nonMcdn.contains(it) } else raw
        // Add portable UPOS mirrors as last-resort failover (inspired by bdFun CdnService)
        val portable = baseOrdered.firstOrNull { url ->
            val u = runCatching { Uri.parse(url) }.getOrNull()
            u?.path?.contains("/upgcxcode/") == true && u.host?.contains("mcdn") != true
        }
        if (portable == null) return baseOrdered
        val fallbackMirrors = listOf(
            "upos-sz-mirrorcos.bilivideo.com",
            "upos-sz-mirror08c.bilivideo.com",
            "upos-sz-mirrorali.bilivideo.com",
        ).mapNotNull { host ->
            runCatching {
                val uri = Uri.parse(portable)
                if (uri.host.equals(host, ignoreCase = true)) null
                else uri.buildUpon().encodedAuthority(host).build().toString()
            }.getOrNull()
        }
        val preferred = MultiUrlFailoverDataSourceFactory.lastGoodHost
        val all = (baseOrdered + fallbackMirrors).distinct()
        if (preferred.isNullOrBlank()) return all
        val boosted = all.filter { runCatching { Uri.parse(it).host.equals(preferred, ignoreCase = true) }.getOrDefault(false) }
        return if (boosted.isNotEmpty()) boosted + all.filterNot { boosted.contains(it) } else all
    }
}

/**
 * Clean Media3 DataSource.Factory that sets browser User-Agent & Referer (preventing 567/403
 * on Bilibili overseas CDNs), uses fast failover timeouts, and caches the winning CDN host.
 */
class MultiUrlFailoverDataSourceFactory(
    private val urls: List<String>,
) : DataSource.Factory {
    companion object {
        @Volatile
        var lastGoodHost: String? = null

        private val fastCdnClient by lazy {
            BiliClient.cdnOkHttp.newBuilder()
                .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                .build()
        }
    }

    private val upstreamFactory = OkHttpDataSource.Factory(fastCdnClient)
        .setUserAgent(BiliClient.prefs.userAgent)
        .setDefaultRequestProperties(
            mapOf(
                "Referer" to "https://www.bilibili.com/",
                "Accept" to "*/*",
            ),
        )

    override fun createDataSource(): DataSource = FailoverDataSource(upstreamFactory, urls)

    private class FailoverDataSource(
        private val factory: OkHttpDataSource.Factory,
        private val candidates: List<String>,
    ) : DataSource {
        private val listeners = mutableListOf<TransferListener>()
        private var delegate: DataSource? = null
        private var activeUri: Uri? = null

        override fun addTransferListener(transferListener: TransferListener) {
            listeners += transferListener
        }

        override fun open(dataSpec: DataSpec): Long {
            val ordered = buildList {
                val primary = dataSpec.uri.toString()
                val cachedHost = lastGoodHost
                if (!cachedHost.isNullOrBlank()) {
                    candidates.firstOrNull {
                        runCatching { Uri.parse(it).host.equals(cachedHost, ignoreCase = true) }.getOrDefault(false)
                    }?.let { add(it) }
                }
                add(primary)
                candidates.forEach { add(it) }
            }.distinct()
            var lastError: IOException? = null
            for ((index, candidate) in ordered.withIndex()) {
                val ds = factory.createDataSource()
                listeners.forEach { ds.addTransferListener(it) }
                try {
                    val spec = dataSpec.buildUpon().setUri(Uri.parse(candidate)).build()
                    val len = ds.open(spec)
                    delegate = ds
                    activeUri = spec.uri
                    spec.uri.host?.takeIf { it.isNotBlank() }?.let { lastGoodHost = it }
                    if (index > 0) {
                        AppLog.w("AerialCdn", "CDN failover succeeded on mirror #$index host=${spec.uri.host}")
                    }
                    return len
                } catch (e: IOException) {
                    runCatching { ds.close() }
                    lastError = e
                    AppLog.w("AerialCdn", "CDN mirror #$index failed (${Uri.parse(candidate).host}): ${e.message}")
                }
            }
            throw lastError ?: IOException("No CDN URL candidates available")
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            return delegate?.read(buffer, offset, length) ?: -1
        }

        override fun getUri(): Uri? = delegate?.uri ?: activeUri

        override fun close() {
            val d = delegate
            delegate = null
            d?.close()
        }
    }
}
