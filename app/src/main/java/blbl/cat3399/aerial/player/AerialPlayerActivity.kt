@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package blbl.cat3399.aerial.player

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import blbl.cat3399.aerial.audio.AerialDolbyRenderersFactory
import blbl.cat3399.aerial.audio.ChipsetProfile
import blbl.cat3399.aerial.audio.DolbyDecoderMode
import blbl.cat3399.aerial.audio.DolbyVisionPolicy
import blbl.cat3399.core.device.DeviceProfileEngine
import blbl.cat3399.player.hdr.DisplayHdrCapabilityTier
import blbl.cat3399.player.hdr.HdrCompatEngine
import blbl.cat3399.player.hdr.HdrDeviceProfile
import blbl.cat3399.player.hdr.HdrModePolicy
import blbl.cat3399.player.hdr.VideoStreamDescriptor
import blbl.cat3399.ui.foundation.TvFocusBoundary
import blbl.cat3399.ui.foundation.TvOverlayHost
import blbl.cat3399.ui.foundation.tvFocusGroup
import blbl.cat3399.ui.theme.BiliGlassBackdropBox
import blbl.cat3399.ui.theme.BiliGlassTokens
import blbl.cat3399.ui.theme.LocalBiliGlassVisualConfig
import blbl.cat3399.aerial.glass.BiliAsyncImage
import blbl.cat3399.aerial.glass.GlassBadge
import blbl.cat3399.aerial.glass.GlassGlyph
import blbl.cat3399.aerial.glass.GlassIcon
import blbl.cat3399.aerial.glass.GlassIconButton
import blbl.cat3399.aerial.glass.GlassMotion
import blbl.cat3399.aerial.glass.GlassPalette
import blbl.cat3399.aerial.glass.GlassPillButton
import blbl.cat3399.aerial.glass.GlassSurface
import blbl.cat3399.aerial.glass.GlassType
import blbl.cat3399.aerial.glass.liquidGlassSurface
import blbl.cat3399.aerial.ui.AerialMainActivity
import blbl.cat3399.aerial.ui.AerialPrefs
import blbl.cat3399.aerial.ui.formatBiliTimestamp
import blbl.cat3399.aerial.ui.formatDurationSec
import blbl.cat3399.core.api.BiliApi
import blbl.cat3399.core.log.AppLog
import blbl.cat3399.core.model.VideoCard
import blbl.cat3399.core.ui.Immersive
import blbl.cat3399.feature.player.danmaku.DanmakuConfig
import blbl.cat3399.feature.player.danmaku.DanmakuFontWeight
import blbl.cat3399.feature.player.danmaku.DanmakuLaneDensity
import blbl.cat3399.feature.player.danmaku.DanmakuView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PlayerDrawerTab(val label: String) {
    Audio("音質選擇"),
    Quality("畫質選擇"),
    Speed("倍速 / 畫面"),
    Season("合集"),
    Parts("選集 / 推薦"),
    Comments("評論"),
    Diag("晶片與診斷"),
}

private data class PlayerCommentItem(
    val rpid: Long,
    val uname: String,
    val message: String,
    val ctime: Long,
    val like: Int,
    val rcount: Int,
    val location: String,
)

class AerialPlayerActivity : ComponentActivity() {
    companion object {
        const val EXTRA_BVID = "bvid"
        const val EXTRA_AID = "aid"
        const val EXTRA_CID = "cid"
        const val EXTRA_EP_ID = "ep_id"
        const val EXTRA_SEASON_ID = "season_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_OWNER_NAME = "owner_name"
        const val EXTRA_COVER = "cover"
        const val EXTRA_START_POS_SEC = "start_pos_sec"
    }

    private var onKeyHandler: ((KeyEvent) -> Boolean)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Immersive.apply(this, true)

        setContent {
            AerialPlayerScreen(
                activity = this,
                initBvid = intent.getStringExtra(EXTRA_BVID).orEmpty(),
                initAid = intent.getLongExtra(EXTRA_AID, 0L),
                initCid = intent.getLongExtra(EXTRA_CID, 0L),
                initEpId = intent.getLongExtra(EXTRA_EP_ID, 0L),
                initSeasonId = intent.getLongExtra(EXTRA_SEASON_ID, 0L),
                initTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                initOwner = intent.getStringExtra(EXTRA_OWNER_NAME).orEmpty(),
                initCover = intent.getStringExtra(EXTRA_COVER).orEmpty(),
                initStartPosSec = intent.getIntExtra(EXTRA_START_POS_SEC, 0),
                registerKeyHandler = { onKeyHandler = it },
                onExit = { finish() },
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) Immersive.apply(this, true)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (onKeyHandler?.invoke(event) == true) return true
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun AerialPlayerScreen(
    activity: ComponentActivity,
    initBvid: String,
    initAid: Long,
    initCid: Long,
    initEpId: Long,
    initSeasonId: Long,
    initTitle: String,
    initOwner: String,
    initCover: String,
    initStartPosSec: Int,
    registerKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    onExit: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    LaunchedEffect(systemDark) {
        GlassPalette.applyTheme(AerialPrefs.getVisualStyle(activity), AerialPrefs.getThemeMode(activity), systemDark)
    }
    val deviceSnap = remember { DeviceProfileEngine.getSnapshot(activity) }
    val chipProfile = remember { ChipsetProfile.probe(activity) }
    val dvPolicy = remember { AerialPrefs.getDolbyVisionPolicy(activity) }
    val hdrPolicy = remember(dvPolicy) {
        when (dvPolicy) {
            DolbyVisionPolicy.AUTO -> HdrModePolicy.AUTO
            DolbyVisionPolicy.OFF -> HdrModePolicy.FORCE_OFF
            DolbyVisionPolicy.FORCE_ON -> HdrModePolicy.FORCE_ON
        }
    }
    var hdrProfile by remember {
        mutableStateOf(HdrCompatEngine.peekCachedProfile() ?: HdrDeviceProfile.SafeSdrFallback)
    }
    LaunchedEffect(Unit) {
        hdrProfile = HdrCompatEngine.probeOnce(activity)
    }
    val allowDv = remember(hdrProfile, hdrPolicy) {
        when (hdrPolicy) {
            HdrModePolicy.FORCE_OFF -> false
            HdrModePolicy.FORCE_ON -> true
            HdrModePolicy.AUTO -> hdrProfile.canPassthroughDolbyVision
        }
    }

    var bvid by remember { mutableStateOf(initBvid) }
    var aid by remember { mutableLongStateOf(initAid) }
    var cid by remember { mutableLongStateOf(initCid) }
    var epId by remember { mutableLongStateOf(initEpId) }
    var seasonId by remember { mutableLongStateOf(initSeasonId) }
    var title by remember { mutableStateOf(initTitle) }
    var owner by remember { mutableStateOf(initOwner) }
    var cover by remember { mutableStateOf(initCover) }

    var bundle by remember { mutableStateOf<ResolvedPlaybackBundle?>(null) }
    var activeVideo by remember { mutableStateOf<DashVideoOption?>(null) }
    var activeAudio by remember { mutableStateOf<DashAudioOption?>(null) }
    var decoderMode by remember { mutableStateOf(AerialPrefs.getDolbyDecoderMode(activity)) }
    var speed by remember { mutableFloatStateOf(1.0f) }
    var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var danmakuEnabled by remember { mutableStateOf(AerialPrefs.danmakuEnabled()) }
    var dmOpacity by remember { mutableFloatStateOf(AerialPrefs.getDanmakuOpacity(activity)) }
    var dmFontSp by remember { mutableFloatStateOf(AerialPrefs.getDanmakuFontSizeSp(activity)) }
    var dmArea by remember { mutableFloatStateOf(AerialPrefs.getDanmakuArea(activity)) }
    val loadedDmSegments = remember { mutableSetOf<Int>() }

    var loadingMsg by remember { mutableStateOf<String?>("正在解析串流與音軌...") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }

    var activeAudioDecoder by remember { mutableStateOf("初始化中") }
    var activeAudioFormat by remember { mutableStateOf<Format?>(null) }
    var activeVideoDecoder by remember { mutableStateOf("初始化中") }
    var activeVideoFormat by remember { mutableStateOf<Format?>(null) }
    var triedFfmpegAutoFallback by remember { mutableStateOf(false) }
    var videoFallbackCount by remember { mutableStateOf(0) }

    var liked by remember { mutableStateOf(false) }
    var coined by remember { mutableStateOf(false) }
    var favoured by remember { mutableStateOf(false) }
    var isTripled by remember { mutableStateOf(false) }
    var isTripling by remember { mutableStateOf(false) }
    var addedToView by remember { mutableStateOf(false) }

    // Ergonomic OSD & Drawer state + deterministic focus management
    var osdVisible by remember { mutableStateOf(false) }
    var osdInteractionTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var drawerTab by remember { mutableStateOf<PlayerDrawerTab?>(null) }
    var clockText by remember { mutableStateOf("") }

    val playPauseFocus = remember { FocusRequester() }
    val drawerFocus = remember { FocusRequester() }
    val drawerCloseFocus = remember { FocusRequester() }
    val drawerTabFocus = remember { FocusRequester() }
    var danmakuViewRef by remember { mutableStateOf<DanmakuView?>(null) }

    fun showToast(msg: String) {
        toastMsg = msg
    }

    fun buildExoPlayer(mode: DolbyDecoderMode): ExoPlayer {
        val renderers = AerialDolbyRenderersFactory(
            context = activity.applicationContext,
            decoderMode = mode,
            enableWsola = AerialPrefs.isWsolaEnabled(activity),
        )
        // Adaptive multi-chip LoadControl: prevent OOM on 2-3GB sticks while giving flagship phones/boxes smooth buffers
        val loadControl = if (chipProfile.isLowRam) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(15_000, 35_000, 1_500, 3_000)
                .setBackBuffer(15_000, true)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(25_000, 50_000, 1_500, 3_000)
                .setBackBuffer(30_000, true)
                .build()
        }
        val fpsStrategy = if (AerialPrefs.isMatchFrameRateEnabled(activity)) {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
        } else {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        }
        val trackSelector = DefaultTrackSelector(activity.applicationContext).apply {
            parameters = HdrCompatEngine.applyToTrackSelectorParameters(
                buildUponParameters(),
                hdrProfile,
                hdrPolicy,
            ).build()
        }
        return ExoPlayer.Builder(activity.applicationContext, renderers)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setVideoChangeFrameRateStrategy(fpsStrategy)
            .build()
    }

    var exoPlayer by remember { mutableStateOf(buildExoPlayer(decoderMode)) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    fun reportProgress() {
        val curAid = bundle?.aid ?: aid
        val curCid = bundle?.cid ?: cid
        val sec = (exoPlayer.currentPosition / 1000L).coerceAtLeast(0L)
        if (curAid > 0L && curCid > 0L && sec > 0L) {
            val curBvid = bundle?.bvid?.takeIf { it.isNotBlank() } ?: bvid.takeIf { it.isNotBlank() }
            scope.launch {
                runCatching { BiliApi.historyReport(curAid, curCid, sec) }
                runCatching {
                    BiliApi.webHeartbeat(
                        aid = curAid,
                        bvid = curBvid,
                        cid = curCid,
                        playedTimeSec = sec,
                        type = 3,
                    )
                }
            }
        }
    }

    fun seekRelative(deltaMs: Long) {
        val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, maxDur)
        exoPlayer.seekTo(target)
        positionMs = target
        danmakuViewRef?.notifySeek(target)
        val sign = if (deltaMs >= 0) "快進" else "後退"
        val sec = kotlin.math.abs(deltaMs / 1000L)
        showToast("$sign ${sec}s · ${formatDurationSec((target / 1000L).toInt())}")
    }

    fun seekAbsolute(targetMs: Long) {
        val maxDur = exoPlayer.duration.takeIf { it > 0L } ?: return
        val clamped = targetMs.coerceIn(0L, maxDur)
        exoPlayer.seekTo(clamped)
        positionMs = clamped
        danmakuViewRef?.notifySeek(clamped)
        osdInteractionTick = System.currentTimeMillis()
    }

    fun prepareMediaSource(
        player: ExoPlayer,
        video: DashVideoOption?,
        audio: DashAudioOption?,
        progressiveUrl: String?,
        seekPositionMs: Long = 0L,
    ) {
        errorMsg = null
        loadingMsg = null
        val source = when {
            video != null && audio != null -> {
                val videoFactory = MultiUrlFailoverDataSourceFactory(video.urls)
                val audioFactory = MultiUrlFailoverDataSourceFactory(audio.urls)
                val vSrc = ProgressiveMediaSource.Factory(videoFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(video.urls.first())))
                val aSrc = ProgressiveMediaSource.Factory(audioFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(audio.urls.first())))
                MergingMediaSource(true, vSrc, aSrc)
            }
            video != null -> {
                val videoFactory = MultiUrlFailoverDataSourceFactory(video.urls)
                ProgressiveMediaSource.Factory(videoFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(video.urls.first())))
            }
            !progressiveUrl.isNullOrBlank() -> {
                val pFactory = MultiUrlFailoverDataSourceFactory(listOf(progressiveUrl))
                ProgressiveMediaSource.Factory(pFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse(progressiveUrl)))
            }
            else -> null
        }
        if (source == null) {
            errorMsg = "未取得可播放串流位址"
            return
        }
        AppLog.i(
            "AerialPlayer",
            "prepare video=${video?.qn}/${video?.codecLabel} audio=${audio?.id}(${audio?.codecs}, dolby=${audio?.isDolby}) " +
                "mode=$decoderMode seek=${seekPositionMs}ms",
        )
        player.setMediaSource(source)
        player.prepare()
        if (seekPositionMs > 0L) player.seekTo(seekPositionMs)
        player.setPlaybackSpeed(speed)
        player.playWhenReady = true
    }

    var loadTargetRef: ((String, Long, Long, Long, Long, String, String, String, Int) -> Unit)? = null

    fun attachListeners(player: ExoPlayer) {
        player.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        loadingMsg = null
                        durationMs = player.duration.coerceAtLeast(0L)
                        player.repeatMode = if (AerialPrefs.isSingleLoopEnabled(activity)) {
                            Player.REPEAT_MODE_ONE
                        } else {
                            Player.REPEAT_MODE_OFF
                        }
                    } else if (state == Player.STATE_BUFFERING) {
                        loadingMsg = "緩衝中..."
                    } else if (state == Player.STATE_ENDED &&
                        !AerialPrefs.isSingleLoopEnabled(activity) &&
                        AerialPrefs.isAutoPlayNextEnabled(activity)
                    ) {
                        val curParts = bundle?.parts.orEmpty()
                        val idx = curParts.indexOfFirst { it.cid == (bundle?.cid ?: cid) }
                        if (idx in 0 until curParts.lastIndex) {
                            val np = curParts[idx + 1]
                            showToast("自動連播：P${np.page} ${np.title}")
                            loadTargetRef?.invoke(bvid, aid, np.cid, 0L, 0L, title, owner, cover, 0)
                        } else {
                            val seasonEps = bundle?.ugcSeasonEpisodes.orEmpty()
                            val curSeasonIdx = seasonEps.indexOfFirst {
                                (bvid.isNotBlank() && it.bvid == bvid) || (aid > 0L && it.aid == aid)
                            }
                            if (curSeasonIdx in 0 until seasonEps.lastIndex) {
                                val nextEp = seasonEps[curSeasonIdx + 1]
                                showToast("自動連播合集：${nextEp.title}")
                                loadTargetRef?.invoke(
                                    nextEp.bvid,
                                    nextEp.aid,
                                    nextEp.cid,
                                    0L,
                                    0L,
                                    nextEp.title,
                                    owner,
                                    nextEp.coverUrl,
                                    0,
                                )
                            } else {
                                val nextRel = bundle?.related?.firstOrNull()
                                if (nextRel != null) {
                                    showToast("即將播放推薦：${nextRel.title}")
                                    loadTargetRef?.invoke(
                                        nextRel.bvid,
                                        nextRel.aid ?: 0L,
                                        nextRel.cid ?: 0L,
                                        nextRel.epId ?: 0L,
                                        nextRel.seasonId ?: 0L,
                                        nextRel.title,
                                        nextRel.ownerName,
                                        nextRel.coverUrl,
                                        0,
                                    )
                                }
                            }
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    AppLog.e("AerialPlayer", "onPlayerError code=${error.errorCodeName} mode=$decoderMode", error)
                    val isCodecErr = error.errorCode in listOf(
                        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                        PlaybackException.ERROR_CODE_DECODING_FAILED,
                        PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
                        PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED,
                    )
                    // Universal multi-chip video fallback: DV -> HEVC -> AVC -> lower resolution
                    val curVid = activeVideo
                    if (isCodecErr && curVid != null && videoFallbackCount < 3) {
                        val fallbackVideo = AerialDashResolver.nextFallbackVideo(
                            options = bundle?.videoOptions.orEmpty(),
                            failed = curVid,
                        )
                        if (fallbackVideo != null && fallbackVideo != curVid) {
                            videoFallbackCount++
                            activeVideo = fallbackVideo
                            showToast("硬件不支援 ${curVid.labelHk}(${curVid.codecLabel})，已切換 ${fallbackVideo.labelHk}(${fallbackVideo.codecLabel})")
                            prepareMediaSource(player, fallbackVideo, activeAudio, bundle?.progressiveUrl, player.currentPosition.coerceAtLeast(0L))
                            return
                        }
                    }
                    if (isCodecErr && activeAudio?.isDolby == true &&
                        decoderMode != DolbyDecoderMode.PREFER_FFMPEG && !triedFfmpegAutoFallback
                    ) {
                        triedFfmpegAutoFallback = true
                        val pos = player.currentPosition.coerceAtLeast(0L)
                        decoderMode = DolbyDecoderMode.PREFER_FFMPEG
                        showToast("已自動切換內置 FFmpeg 杜比解碼")
                        val old = exoPlayer
                        val next = buildExoPlayer(DolbyDecoderMode.PREFER_FFMPEG)
                        attachListeners(next)
                        exoPlayer = next
                        playerViewRef?.player = next
                        old.release()
                        prepareMediaSource(next, activeVideo, activeAudio, bundle?.progressiveUrl, pos)
                    } else {
                        errorMsg = "播放失敗：${error.errorCodeName}"
                        loadingMsg = null
                    }
                }
            },
        )
        player.addAnalyticsListener(
            object : AnalyticsListener {
                override fun onAudioDecoderInitialized(
                    eventTime: AnalyticsListener.EventTime,
                    decoderName: String,
                    initializedTimestampMs: Long,
                    initializationDurationMs: Long,
                ) {
                    activeAudioDecoder = decoderName
                    AppLog.i("AerialPlayer", "AudioDecoderInitialized: $decoderName")
                    if (activeAudio?.isDolby == true) {
                        val tag = if (decoderName.contains("ffmpeg", ignoreCase = true)) "FFmpeg" else "MS12"
                        showToast("已啟用杜比全景聲 ($tag)")
                    }
                }

                override fun onAudioInputFormatChanged(
                    eventTime: AnalyticsListener.EventTime,
                    format: Format,
                    decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
                ) {
                    activeAudioFormat = format
                    AppLog.i(
                        "AerialPlayer",
                        "AudioInputFormat mime=${format.sampleMimeType} codecs=${format.codecs} ch=${format.channelCount} hz=${format.sampleRate}",
                    )
                }

                override fun onVideoDecoderInitialized(
                    eventTime: AnalyticsListener.EventTime,
                    decoderName: String,
                    initializedTimestampMs: Long,
                    initializationDurationMs: Long,
                ) {
                    activeVideoDecoder = decoderName
                }

                override fun onVideoInputFormatChanged(
                    eventTime: AnalyticsListener.EventTime,
                    format: Format,
                    decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
                ) {
                    activeVideoFormat = format
                }
            },
        )
    }

    fun switchDecoderModeLive(newMode: DolbyDecoderMode) {
        if (newMode == decoderMode) return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        decoderMode = newMode
        AerialPrefs.setDolbyDecoderMode(activity, newMode)
        val old = exoPlayer
        val next = buildExoPlayer(newMode)
        attachListeners(next)
        exoPlayer = next
        playerViewRef?.player = next
        old.release()
        prepareMediaSource(next, activeVideo, activeAudio, bundle?.progressiveUrl, pos)
        showToast("解碼引擎：${newMode.labelHk}")
    }

    fun loadTarget(
        nextBvid: String,
        nextAid: Long,
        nextCid: Long,
        nextEpId: Long,
        nextSeasonId: Long,
        nextTitle: String,
        nextOwner: String,
        nextCover: String,
        startPosSec: Int = 0,
    ) {
        reportProgress()
        bvid = nextBvid
        aid = nextAid
        cid = nextCid
        epId = nextEpId
        seasonId = nextSeasonId
        title = nextTitle
        owner = nextOwner
        cover = nextCover
        drawerTab = null
        triedFfmpegAutoFallback = false
        videoFallbackCount = 0
        loadedDmSegments.clear()
        liked = false
        coined = false
        favoured = false
        isTripled = false
        isTripling = false
        addedToView = false
        loadingMsg = "正在載入影片..."
        errorMsg = null
        activeAudioDecoder = "初始化中"
        activeAudioFormat = null

        scope.launch {
            runCatching {
                AerialDashResolver.resolve(
                    bvid = nextBvid,
                    aid = nextAid,
                    cid = nextCid,
                    epId = nextEpId,
                    seasonId = nextSeasonId,
                    fallbackTitle = nextTitle,
                    fallbackOwner = nextOwner,
                    fallbackCover = nextCover,
                    preferredQn = AerialPrefs.preferredQn(),
                )
            }.onSuccess { resolved ->
                bundle = resolved
                title = resolved.title.ifBlank { nextTitle }
                owner = resolved.ownerName.ifBlank { nextOwner }
                val pickedV = AerialDashResolver.pickBestVideo(
                    options = resolved.videoOptions,
                    preferredQn = AerialPrefs.preferredQn(),
                    preferredCodec = AerialPrefs.getPreferredCodecMode(activity),
                    allowDolbyVision = allowDv,
                    profile = chipProfile,
                    hdrProfile = hdrProfile,
                    hdrPolicy = hdrPolicy,
                    blockDvProfile5 = deviceSnap.recommended.blockDolbyVisionProfile5,
                )
                val pickedA = AerialDashResolver.pickBestAudio(
                    options = resolved.audioOptions,
                    preferredAudioId = AerialPrefs.preferredAudioId(),
                )
                activeVideo = pickedV
                activeAudio = pickedA

                // Resume from explicit history timestamp or Bilibili cloud last_play_time
                var resumeMs = startPosSec.coerceAtLeast(0) * 1000L
                if (resumeMs <= 0L && resolved.bvid.isNotBlank() && resolved.cid > 0L) {
                    runCatching { BiliApi.playerWbiV2(resolved.bvid, resolved.cid) }
                        .onSuccess { wbi ->
                            val lastMs = wbi.optJSONObject("data")?.optLong("last_play_time", 0L) ?: 0L
                            val lastCid = wbi.optJSONObject("data")?.optLong("last_play_cid", 0L) ?: 0L
                            if (lastMs > 5_000L && (lastCid == 0L || lastCid == resolved.cid)) {
                                resumeMs = lastMs
                            }
                        }
                }
                if (resumeMs > 5_000L) {
                    showToast("已從 ${formatDurationSec((resumeMs / 1000L).toInt())} 繼續播放")
                }

                prepareMediaSource(exoPlayer, pickedV, pickedA, resolved.progressiveUrl, resumeMs)

                // Sync true Like / Coin / Favorite account state
                if (resolved.aid > 0L || resolved.bvid.isNotBlank()) {
                    val bvArg = resolved.bvid.takeIf { it.isNotBlank() }
                    val aidArg = resolved.aid.takeIf { it > 0L }
                    launch { runCatching { BiliApi.archiveHasLike(bvid = bvArg, aid = aidArg) }.onSuccess { liked = it } }
                    launch { runCatching { BiliApi.archiveCoins(bvid = bvArg, aid = aidArg) }.onSuccess { coined = it > 0 } }
                    launch { runCatching { BiliApi.archiveFavoured(bvid = bvArg, aid = aidArg) }.onSuccess { favoured = it } }
                }

                // Load initial danmaku segment matching start position
                if (resolved.cid > 0L) {
                    val initSeg = ((resumeMs / 360_000L).toInt() + 1).coerceAtLeast(1)
                    loadedDmSegments.add(initSeg)
                    launch {
                        runCatching { BiliApi.dmSeg(resolved.cid, initSeg) }
                            .onSuccess { dms -> danmakuViewRef?.setDanmakus(dms) }
                    }
                }
            }.onFailure { err ->
                loadingMsg = null
                errorMsg = "載入播放位址失敗：${err.message}"
            }
        }
    }
    loadTargetRef = ::loadTarget

    DisposableEffect(Unit) {
        attachListeners(exoPlayer)
        loadTarget(bvid, aid, cid, epId, seasonId, title, owner, cover, initStartPosSec)
        onDispose {
            registerKeyHandler(null)
            reportProgress()
            exoPlayer.release()
        }
    }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            // Dynamically load additional 6-minute danmaku segments for long videos!
            val curCid = bundle?.cid ?: cid
            if (curCid > 0L && danmakuEnabled && durationMs > 0L) {
                val segIdx = ((positionMs / 360_000L).toInt() + 1).coerceAtLeast(1)
                if (loadedDmSegments.add(segIdx)) {
                    scope.launch {
                        runCatching { BiliApi.dmSeg(curCid, segIdx) }
                            .onSuccess { dms ->
                                if (dms.isNotEmpty()) danmakuViewRef?.appendDanmakus(dms, maxItems = 4000)
                            }
                    }
                }
            }
            delay(400L)
        }
    }

    // Ergonomic auto-focus: grab focus into drawer on open/tab switch, restore to Play/Pause on close
    LaunchedEffect(osdVisible, drawerTab) {
        if (drawerTab != null) {
            delay(90L)
            if (runCatching { drawerFocus.requestFocus() }.isFailure) {
                runCatching { drawerTabFocus.requestFocus() }
            }
        } else if (osdVisible) {
            delay(60L)
            runCatching { playPauseFocus.requestFocus() }
        }
    }

    // Auto-hide OSD after 4.5s of inactivity during active playback
    LaunchedEffect(osdVisible, osdInteractionTick, isPlaying, drawerTab) {
        if (osdVisible && isPlaying && drawerTab == null) {
            delay(4500L)
            osdVisible = false
        }
    }

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2400L)
            toastMsg = null
        }
    }

    // Ergonomic TV Remote D-pad key routing
    LaunchedEffect(osdVisible, drawerTab, isPlaying) {
        registerKeyHandler { event ->
            if (event.action != KeyEvent.ACTION_DOWN) return@registerKeyHandler false
            osdInteractionTick = System.currentTimeMillis()
            when (event.keyCode) {
                KeyEvent.KEYCODE_BACK -> {
                    when {
                        drawerTab != null -> {
                            drawerTab = null
                            true
                        }
                        osdVisible -> {
                            osdVisible = false
                            true
                        }
                        else -> {
                            reportProgress()
                            onExit()
                            true
                        }
                    }
                }
                KeyEvent.KEYCODE_MENU -> {
                    if (drawerTab != null) {
                        drawerTab = null
                    } else {
                        osdVisible = true
                        drawerTab = PlayerDrawerTab.Audio
                    }
                    true
                }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    if (exoPlayer.isPlaying) {
                        exoPlayer.pause()
                        osdVisible = true
                        showToast("已暫停")
                    } else {
                        exoPlayer.play()
                        showToast("繼續播放")
                    }
                    true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    if (!osdVisible && drawerTab == null) {
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                            osdVisible = true
                        } else {
                            exoPlayer.play()
                            showToast("繼續播放")
                        }
                        true
                    } else {
                        false
                    }
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (!osdVisible && drawerTab == null) {
                        seekRelative(-10_000L)
                        true
                    } else {
                        false
                    }
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (!osdVisible && drawerTab == null) {
                        seekRelative(10_000L)
                        true
                    } else {
                        false
                    }
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (!osdVisible && drawerTab == null) {
                        osdVisible = true
                        true
                    } else {
                        false
                    }
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (!osdVisible && drawerTab == null) {
                        osdVisible = true
                        drawerTab = PlayerDrawerTab.Audio
                        true
                    } else {
                        false
                    }
                }
                else -> false
            }
        }
    }

    val isDolbyActive = activeAudio?.isDolby == true
    val isHiResActive = activeAudio?.isFlac == true
    val parts = bundle?.parts.orEmpty()
    val currentPartIdx = parts.indexOfFirst { it.cid == (bundle?.cid ?: cid) }
    val nextPart = if (currentPartIdx in 0 until parts.lastIndex) parts[currentPartIdx + 1] else null

    val themeStyle = remember { AerialPrefs.getBiliGlassThemeStyle(activity) }
    val playerVisualConfig = remember(themeStyle, systemDark) {
        // Always treat the player screen as actively playing video so BiliGlassBackdropHost
        // and all AGSL RenderEffects stay completely disabled even during buffering/pause.
        BiliGlassTokens.buildConfig(themeStyle, systemDark = systemDark, isPlayingVideo = true)
    }

    // Adaptive OSD surface (honors Light/Dark & Liquid Glass / GM3 Expressive)
    val osdGlass = GlassPalette.OsdSurface

    CompositionLocalProvider(LocalBiliGlassVisualConfig provides playerVisualConfig) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(osdVisible, drawerTab) {
                detectTapGestures(
                    onTap = {
                        osdInteractionTick = System.currentTimeMillis()
                        if (drawerTab != null) drawerTab = null
                        else osdVisible = !osdVisible
                    },
                )
            },
    ) {
        // 1. Hardware Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.resizeMode = resizeMode
                    player = exoPlayer
                    playerViewRef = this
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
                if (view.resizeMode != resizeMode) view.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Bilibili Protobuf Danmaku Overlay (multi-segment, live configurable)
        AndroidView(
            factory = { ctx ->
                DanmakuView(ctx).apply {
                    setPositionProvider { exoPlayer.currentPosition }
                    setIsPlayingProvider { exoPlayer.isPlaying }
                    setPlaybackSpeedProvider { exoPlayer.playbackParameters.speed }
                    setConfigProvider {
                        DanmakuConfig(
                            enabled = danmakuEnabled,
                            opacity = dmOpacity,
                            textSizeSp = dmFontSp,
                            fontWeight = DanmakuFontWeight.Bold,
                            strokeWidthPx = 4,
                            speedLevel = 4,
                            area = dmArea,
                            laneDensity = DanmakuLaneDensity.Standard,
                            showHighLikeIcon = true,
                        )
                    }
                    danmakuViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // 3. Loading / Error Card
        val err = errorMsg
        val load = loadingMsg
        if (err != null) {
            GlassSurface(
                corner = 22.dp,
                fillColor = GlassPalette.GlassDeep,
                accentBorder = GlassPalette.Red,
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BasicText(err, style = GlassType.Body)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassPillButton(
                            text = "切換 FFmpeg 重試",
                            accentColor = GlassPalette.DolbyGold,
                            onClick = { switchDecoderModeLive(DolbyDecoderMode.PREFER_FFMPEG) },
                        )
                        GlassPillButton(
                            text = "重新載入",
                            accentColor = GlassPalette.Accent,
                            onClick = { loadTarget(bvid, aid, cid, epId, seasonId, title, owner, cover) },
                        )
                        GlassPillButton(text = "返回", onClick = onExit)
                    }
                }
            }
        } else if (load != null && !isPlaying) {
            GlassSurface(
                corner = 18.dp,
                fillColor = osdGlass,
                modifier = Modifier.align(Alignment.Center),
            ) {
                BasicText(load, style = GlassType.Body, modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp))
            }
        }

        // 4. Floating Liquid Glass Toast (Seek / Dolby / Play-Pause)
        AnimatedVisibility(
            visible = toastMsg != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = if (osdVisible) 88.dp else 32.dp),
        ) {
            val isDolbyToast = toastMsg?.contains("杜比") == true
            GlassSurface(
                corner = 999.dp,
                fillColor = osdGlass,
                accentBorder = if (isDolbyToast) GlassPalette.DolbyGold else null,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isDolbyToast) {
                        GlassGlyph(GlassIcon.Dolby, GlassPalette.DolbyGold, size = 15.dp)
                    }
                    BasicText(toastMsg.orEmpty(), style = GlassType.Body)
                }
            }
        }

        // 5 & 6. OSD + Right-side Drawer hosted inside TvOverlayHost for deterministic focus trap & restore
        TvOverlayHost(
            overlayVisible = drawerTab != null,
            onDismissOverlay = { drawerTab = null },
            overlayInitialFocus = drawerFocus,
            fallbackRestoreFocus = playPauseFocus,
            content = {
        AnimatedVisibility(
            visible = osdVisible,
            enter = fadeIn(tween(180, easing = GlassMotion.EaseOut)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        canFocus = (drawerTab == null)
                        onEnter = { if (drawerTab != null) cancelFocusChange() }
                    }
                    .focusGroup(),
            ) {
                // Soft edge gradients for contrast without blacking out the cinema frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(0f to Color(0x88000000), 1f to Color.Transparent)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(0f to Color.Transparent, 1f to Color(0x9E000000))),
                )

                // Top Header Bar (with phone/tablet friendly back button + metadata)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 28.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassIconButton(
                        onClick = {
                            reportProgress()
                            onExit()
                        },
                        size = 44.dp,
                    ) { tint -> GlassGlyph(GlassIcon.Back, tint, size = 18.dp) }
                    GlassSurface(
                        corner = 20.dp,
                        fillColor = osdGlass,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = title.ifBlank { bvid },
                                    style = GlassType.Headline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (owner.isNotBlank()) {
                                    val ownerMid = bundle?.ownerMid ?: 0L
                                    val ownerFace = bundle?.ownerFace
                                    val ownerInteraction = remember { MutableInteractionSource() }
                                    val ownerFocused by ownerInteraction.collectIsFocusedAsState()
                                    val canOpenUp = ownerMid > 0L
                                    Row(
                                        modifier = Modifier
                                            .then(
                                                if (canOpenUp) {
                                                    Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(
                                                            if (ownerFocused) Color.White.copy(alpha = 0.22f)
                                                            else Color.White.copy(alpha = 0.08f),
                                                        )
                                                        .focusable(interactionSource = ownerInteraction)
                                                        .onPreviewKeyEvent { ev ->
                                                            if (ev.type == KeyEventType.KeyDown &&
                                                                (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                                            ) {
                                                                reportProgress()
                                                                exoPlayer.pause()
                                                                val intent = Intent(activity, AerialMainActivity::class.java).apply {
                                                                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                                    putExtra(AerialMainActivity.EXTRA_OPEN_UP_MID, ownerMid)
                                                                    putExtra(AerialMainActivity.EXTRA_OPEN_UP_NAME, owner)
                                                                    if (!ownerFace.isNullOrBlank()) {
                                                                        putExtra(AerialMainActivity.EXTRA_OPEN_UP_FACE, ownerFace)
                                                                    }
                                                                }
                                                                activity.startActivity(intent)
                                                                onExit()
                                                                true
                                                            } else {
                                                                false
                                                            }
                                                        }
                                                        .clickable(interactionSource = ownerInteraction, indication = null) {
                                                            reportProgress()
                                                            exoPlayer.pause()
                                                            val intent = Intent(activity, AerialMainActivity::class.java).apply {
                                                                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                                putExtra(AerialMainActivity.EXTRA_OPEN_UP_MID, ownerMid)
                                                                putExtra(AerialMainActivity.EXTRA_OPEN_UP_NAME, owner)
                                                                if (!ownerFace.isNullOrBlank()) {
                                                                    putExtra(AerialMainActivity.EXTRA_OPEN_UP_FACE, ownerFace)
                                                                }
                                                            }
                                                            activity.startActivity(intent)
                                                            onExit()
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (!ownerFace.isNullOrBlank()) {
                                            BiliAsyncImage(
                                                url = ownerFace,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape),
                                            )
                                        }
                                        BasicText(
                                            text = buildString {
                                                append(if (canOpenUp) "$owner ›" else owner)
                                                val pubTs = formatBiliTimestamp(bundle?.pubDate ?: 0L)
                                                if (pubTs.isNotEmpty()) append(" · $pubTs")
                                            },
                                            style = GlassType.Caption.copy(
                                                color = if (ownerFocused) GlassPalette.Accent else GlassType.Caption.color,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            activeVideo?.let { v ->
                                GlassBadge(
                                    text = "${v.labelHk} · ${v.codecLabel}",
                                    bgColor = Color(0x22182438),
                                    textColor = GlassPalette.Label,
                                )
                            }
                            if (isDolbyActive) {
                                Row(
                                    modifier = Modifier
                                        .liquidGlassSurface(
                                            corner = 10.dp,
                                            fillColor = GlassPalette.DolbyBg,
                                            accentBorder = GlassPalette.DolbyGold,
                                        )
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    GlassGlyph(GlassIcon.Dolby, GlassPalette.DolbyGold, size = 13.dp)
                                    BasicText("DOLBY ATMOS", style = GlassType.Badge.copy(color = GlassPalette.DolbyGold))
                                }
                            } else if (isHiResActive) {
                                GlassBadge(
                                    text = "Hi-Res FLAC",
                                    bgColor = GlassPalette.HiResCyan.copy(alpha = 0.22f),
                                    textColor = GlassPalette.HiResCyan,
                                    borderColor = GlassPalette.HiResCyan,
                                )
                            }
                            BasicText(clockText, style = GlassType.Headline.copy(color = GlassPalette.SecondaryLabel))
                        }
                    }
                }

                // Bottom Ergonomic Liquid Glass Dock (auto-downgrades to SEMI_REALTIME while video plays)
                BiliGlassBackdropBox(
                    corner = 24.dp,
                    blurRadius = 22.dp,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 28.dp, vertical = 20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Row 1: Focusable & Clickable Scrubbable Progress Bar
                        ErgonomicSeekBar(
                            positionMs = positionMs,
                            bufferedMs = bufferedMs,
                            durationMs = durationMs,
                            accentColor = if (isDolbyActive) GlassPalette.DolbyGold else GlassPalette.Accent,
                            onSeekRelative = { seekRelative(it) },
                            onSeekAbsolute = { seekAbsolute(it) },
                        )

                        // Row 2: Clean, spacious 2-cluster action bar (Play/Pause auto-focused!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassIconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    osdInteractionTick = System.currentTimeMillis()
                                },
                                selected = true,
                                accentColor = GlassPalette.Accent,
                                modifier = Modifier.focusRequester(playPauseFocus),
                            ) { tint ->
                                GlassGlyph(if (isPlaying) GlassIcon.Pause else GlassIcon.Play, tint, size = 18.dp)
                            }

                            if (nextPart != null) {
                                GlassIconButton(
                                    onClick = {
                                        loadTarget(bvid, aid, nextPart.cid, 0L, 0L, title, owner, cover)
                                    },
                                ) { tint ->
                                    GlassGlyph(GlassIcon.SkipNext, tint, size = 17.dp)
                                }
                            }

                            GlassIconButton(
                                selected = liked,
                                accentColor = GlassPalette.BiliPink,
                                onClick = {
                                    val targetAid = bundle?.aid ?: aid
                                    if (targetAid > 0L) {
                                        scope.launch {
                                            runCatching { BiliApi.archiveLike(aid = targetAid, like = !liked) }
                                                .onSuccess {
                                                    liked = !liked
                                                    showToast(if (liked) "已點讚" else "已取消點讚")
                                                }
                                        }
                                    }
                                },
                            ) { tint -> GlassGlyph(GlassIcon.ThumbUp, tint, size = 16.dp) }

                            GlassIconButton(
                                selected = coined,
                                accentColor = GlassPalette.DolbyGold,
                                onClick = {
                                    val targetAid = bundle?.aid ?: aid
                                    if (targetAid > 0L && !coined) {
                                        scope.launch {
                                            runCatching { BiliApi.coinAdd(aid = targetAid, multiply = 1, selectLike = true) }
                                                .onSuccess {
                                                    coined = true
                                                    liked = true
                                                    showToast("已投幣並點讚")
                                                }
                                        }
                                    }
                                },
                            ) { tint -> GlassGlyph(GlassIcon.Coin, tint, size = 16.dp) }

                            GlassIconButton(
                                selected = favoured,
                                accentColor = GlassPalette.DolbyGold,
                                onClick = {
                                    val targetAid = bundle?.aid ?: aid
                                    if (targetAid > 0L) {
                                        scope.launch {
                                            runCatching {
                                                val nav = BiliApi.nav()
                                                val myMid = nav.optJSONObject("data")?.optLong("mid", 0L) ?: 0L
                                                if (myMid > 0L) {
                                                    val folders = BiliApi.favFoldersWithState(myMid, targetAid)
                                                    val defFolder = folders.firstOrNull()
                                                    if (defFolder != null) {
                                                        if (favoured) {
                                                            BiliApi.favResourceDeal(targetAid, emptyList(), listOf(defFolder.mediaId))
                                                            favoured = false
                                                            showToast("已移出收藏夾")
                                                        } else {
                                                            BiliApi.favResourceDeal(targetAid, listOf(defFolder.mediaId), emptyList())
                                                            favoured = true
                                                            showToast("已收藏至「${defFolder.title}」")
                                                        }
                                                    }
                                                }
                                            }.onFailure { showToast("收藏失敗，請確認已登入") }
                                        }
                                    }
                                },
                            ) { tint -> GlassGlyph(GlassIcon.Star, tint, size = 16.dp) }

                            GlassIconButton(
                                selected = addedToView,
                                accentColor = GlassPalette.Accent,
                                onClick = {
                                    val targetAid = bundle?.aid ?: aid
                                    val targetBv = bundle?.bvid?.takeIf { it.isNotBlank() } ?: bvid.takeIf { it.isNotBlank() }
                                    if (targetAid > 0L || targetBv != null) {
                                        scope.launch {
                                            runCatching { BiliApi.toViewAdd(bvid = targetBv, aid = targetAid.takeIf { it > 0L }) }
                                                .onSuccess {
                                                    addedToView = true
                                                    showToast("已加入稍後再看")
                                                }
                                                .onFailure { showToast("請先登入以加入稍後再看") }
                                        }
                                    }
                                },
                            ) { tint -> GlassGlyph(GlassIcon.Clock, tint, size = 16.dp) }

                            Spacer(Modifier.weight(1f))

                            GlassPillButton(
                                text = when {
                                    isTripling -> "三連中..."
                                    isTripled -> "已三連"
                                    else -> "三連"
                                },
                                selected = isTripled,
                                accentColor = GlassPalette.Accent,
                                onClick = {
                                    if (isTripling) return@GlassPillButton
                                    if (isTripled) {
                                        showToast("已完成三連")
                                        return@GlassPillButton
                                    }
                                    val targetBvid = bundle?.bvid?.takeIf { it.isNotBlank() } ?: bvid.takeIf { it.isNotBlank() }
                                    val targetAid = (bundle?.aid ?: aid).takeIf { it > 0L }
                                    if (targetBvid == null && targetAid == null) {
                                        showToast("無法取得影片資訊")
                                        return@GlassPillButton
                                    }
                                    isTripling = true
                                    scope.launch {
                                        runCatching { BiliApi.archiveTriple(bvid = targetBvid, aid = targetAid) }
                                            .onSuccess { res ->
                                                liked = res.like
                                                coined = res.coin
                                                favoured = res.fav
                                                isTripled = res.like || res.coin || res.fav
                                                showToast(
                                                    if (res.like && res.coin && res.fav) "一鍵三連成功！"
                                                    else "三連完成（讚:${if (res.like) "✓" else "×"} 幣:${if (res.coin) "✓" else "×"} 藏:${if (res.fav) "✓" else "×"}）",
                                                )
                                            }
                                            .onFailure { err ->
                                                showToast(err.message ?: "一鍵三連失敗")
                                            }
                                        isTripling = false
                                    }
                                },
                            )
                            // Audio pill: Double-D icon ONLY when Dolby Atmos is active; crisp Audio waveform otherwise!
                            GlassPillButton(
                                text = activeAudio?.labelHk ?: "音質",
                                selected = isDolbyActive || drawerTab == PlayerDrawerTab.Audio,
                                accentColor = if (isDolbyActive) GlassPalette.DolbyGold else GlassPalette.Accent,
                                leadingIcon = { tint ->
                                    GlassGlyph(
                                        icon = if (isDolbyActive) GlassIcon.Dolby else GlassIcon.Audio,
                                        tint = tint,
                                        size = 15.dp,
                                    )
                                },
                                onClick = { drawerTab = PlayerDrawerTab.Audio },
                            )
                            GlassPillButton(
                                text = activeVideo?.labelHk ?: "畫質",
                                selected = drawerTab == PlayerDrawerTab.Quality,
                                onClick = { drawerTab = PlayerDrawerTab.Quality },
                            )
                            GlassPillButton(
                                text = "${speed}x",
                                selected = speed != 1.0f || drawerTab == PlayerDrawerTab.Speed,
                                onClick = { drawerTab = PlayerDrawerTab.Speed },
                            )
                            GlassPillButton(
                                text = if (danmakuEnabled) "彈幕開" else "彈幕關",
                                selected = danmakuEnabled,
                                accentColor = GlassPalette.BiliPink,
                                onClick = {
                                    danmakuEnabled = !danmakuEnabled
                                    AerialPrefs.setDanmakuEnabled(danmakuEnabled)
                                },
                            )
                            GlassPillButton(
                                text = "選集/推薦",
                                selected = drawerTab == PlayerDrawerTab.Parts,
                                onClick = { drawerTab = PlayerDrawerTab.Parts },
                            )
                            GlassPillButton(
                                text = "評論",
                                selected = drawerTab == PlayerDrawerTab.Comments,
                                onClick = { drawerTab = PlayerDrawerTab.Comments },
                            )
                            GlassPillButton(
                                text = "診斷",
                                selected = drawerTab == PlayerDrawerTab.Diag,
                                onClick = { drawerTab = PlayerDrawerTab.Diag },
                            )
                        }
                    }
                }
            }
        }

        // 6. Right-side Ergonomic Liquid Glass Control Drawer (strict D-pad focus trap)
            },
            overlay = { _ ->
        AnimatedVisibility(
            visible = drawerTab != null,
            enter = slideInHorizontally(tween(240, easing = GlassMotion.Drawer)) { it } + fadeIn(tween(160)),
            exit = slideOutHorizontally(tween(200, easing = GlassMotion.EaseInOut)) { it } + fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.CenterEnd).padding(18.dp),
        ) {
            val tab = drawerTab ?: PlayerDrawerTab.Audio
            val seasonCount = bundle?.ugcSeasonEpisodes?.size ?: 0
            val relatedCount = bundle?.related?.size ?: 0
            val tabEntries = remember(seasonCount, relatedCount) {
                listOf(
                    PlayerDrawerTab.Audio to "音質",
                    PlayerDrawerTab.Quality to "畫質",
                    PlayerDrawerTab.Speed to "倍速",
                    PlayerDrawerTab.Season to "合集 ($seasonCount)",
                    PlayerDrawerTab.Parts to "推薦 ($relatedCount)",
                    PlayerDrawerTab.Diag to "診斷",
                )
            }
            GlassSurface(
                corner = 24.dp,
                fillColor = GlassPalette.GlassDeep,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(420.dp)
                    .tvFocusGroup(TvFocusBoundary.All),
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BasicText(tab.label, style = GlassType.Title)
                        GlassPillButton(
                            text = "關閉",
                            onClick = { drawerTab = null },
                            modifier = Modifier
                                .focusRequester(drawerCloseFocus)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    left = FocusRequester.Cancel
                                    right = FocusRequester.Cancel
                                    down = drawerTabFocus
                                },
                        )
                    }

                    val hasDrawerContent = when (tab) {
                        PlayerDrawerTab.Audio -> bundle?.audioOptions.orEmpty().isNotEmpty()
                        PlayerDrawerTab.Quality -> bundle?.videoOptions.orEmpty().any { allowDv || !it.isDolbyVision }
                        PlayerDrawerTab.Speed -> true
                        PlayerDrawerTab.Season -> true
                        PlayerDrawerTab.Parts -> parts.size > 1 || bundle?.related.orEmpty().isNotEmpty()
                        PlayerDrawerTab.Comments -> true
                        PlayerDrawerTab.Diag -> true
                    }
                    if (tab != PlayerDrawerTab.Comments) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            tabEntries.forEachIndexed { tIdx, (t, label) ->
                                GlassPillButton(
                                    text = label,
                                    selected = t == tab,
                                    accentColor = if (t == PlayerDrawerTab.Audio && isDolbyActive) GlassPalette.DolbyGold else GlassPalette.Accent,
                                    onClick = { drawerTab = t },
                                    modifier = Modifier
                                        .then(if (t == tab) Modifier.focusRequester(drawerTabFocus) else Modifier)
                                        .focusProperties {
                                            down = when {
                                                !hasDrawerContent -> FocusRequester.Cancel
                                                tab == PlayerDrawerTab.Diag -> drawerFocus
                                                else -> FocusRequester.Default
                                            }
                                            if (tIdx == 0) left = FocusRequester.Cancel
                                            if (tIdx == tabEntries.lastIndex) right = FocusRequester.Cancel
                                        },
                                )
                            }
                        }
                    }

                    when (tab) {
                        PlayerDrawerTab.Audio -> {
                            val audios = bundle?.audioOptions.orEmpty()
                            if (audios.isEmpty()) {
                                BasicText("此影片未提供獨立 DASH 音軌", style = GlassType.Callout)
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                    itemsIndexed(audios, key = { _, it -> it.id }) { idx, opt ->
                                        val kbps = (opt.bandwidth / 1000L).coerceAtLeast(0L)
                                        val isCur = activeAudio?.id == opt.id
                                        GlassPillButton(
                                            text = opt.labelHk,
                                            trailingText = "${opt.codecs} · ${kbps}kbps",
                                            selected = isCur,
                                            accentColor = if (opt.isDolby) GlassPalette.DolbyGold else GlassPalette.Accent,
                                            leadingIcon = { tint ->
                                                GlassGlyph(
                                                    icon = if (opt.isDolby) GlassIcon.Dolby else GlassIcon.Audio,
                                                    tint = tint,
                                                    size = 15.dp,
                                                )
                                            },
                                            onClick = {
                                                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                                activeAudio = opt
                                                AerialPrefs.setPreferredAudioId(opt.id)
                                                prepareMediaSource(exoPlayer, activeVideo, opt, bundle?.progressiveUrl, pos)
                                                showToast("已切換音軌：${opt.labelHk}")
                                                drawerTab = null
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (idx == 0) Modifier.focusRequester(drawerFocus) else Modifier)
                                                .focusProperties {
                                                    left = FocusRequester.Cancel
                                                    right = FocusRequester.Cancel
                                                    if (idx == 0) up = drawerTabFocus
                                                    if (idx == audios.lastIndex) down = FocusRequester.Cancel
                                                },
                                        )
                                    }
                                }
                            }
                        }

                        PlayerDrawerTab.Quality -> {
                            val videos = HdrCompatEngine.preFilterStreams(
                                candidates = bundle?.videoOptions.orEmpty(),
                                profile = hdrProfile,
                                policy = hdrPolicy,
                                blockDvProfile5Override = deviceSnap.recommended.blockDolbyVisionProfile5,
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
                                .groupBy { "${it.qn}_${it.codecid}" }
                                .values
                                .map { it.maxBy { v -> v.bandwidth } }
                                .sortedWith(compareByDescending<DashVideoOption> { it.qn }.thenByDescending { it.bandwidth })
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                itemsIndexed(videos, key = { _, it -> "${it.qn}_${it.codecid}" }) { idx, opt ->
                                    val mbps = String.format(Locale.US, "%.1f Mbps", opt.bandwidth / 1_000_000.0)
                                    val isCur = activeVideo?.qn == opt.qn && activeVideo?.codecid == opt.codecid
                                    GlassPillButton(
                                        text = "${opt.labelHk} (${opt.codecLabel})",
                                        trailingText = "${opt.width}×${opt.height} · $mbps",
                                        selected = isCur,
                                        accentColor = if (opt.isDolbyVision) GlassPalette.DolbyGold else GlassPalette.Accent,
                                        onClick = {
                                            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                            activeVideo = opt
                                            videoFallbackCount = 0
                                            AerialPrefs.setPreferredQn(opt.qn)
                                            prepareMediaSource(exoPlayer, opt, activeAudio, bundle?.progressiveUrl, pos)
                                            showToast("已切換畫質：${opt.labelHk} ${opt.codecLabel}")
                                            drawerTab = null
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (idx == 0) Modifier.focusRequester(drawerFocus) else Modifier)
                                            .focusProperties {
                                                left = FocusRequester.Cancel
                                                right = FocusRequester.Cancel
                                                if (idx == 0) up = drawerTabFocus
                                                if (idx == videos.lastIndex) down = FocusRequester.Cancel
                                            },
                                    )
                                }
                            }
                        }

                        PlayerDrawerTab.Speed -> {
                            val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
                            val resizeModes = listOf(
                                AspectRatioFrameLayout.RESIZE_MODE_FIT to "自適應",
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "鋪滿裁剪",
                                AspectRatioFrameLayout.RESIZE_MODE_FILL to "拉伸填滿",
                            )
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                item { BasicText("畫面比例（適配電視 / 手機 / 平板）", style = GlassType.Headline) }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        resizeModes.forEachIndexed { rIdx, (mode, lbl) ->
                                            GlassPillButton(
                                                text = lbl,
                                                selected = resizeMode == mode,
                                                accentColor = GlassPalette.Accent,
                                                onClick = {
                                                    resizeMode = mode
                                                    showToast("畫面比例：$lbl")
                                                },
                                                modifier = Modifier
                                                    .then(if (rIdx == 0) Modifier.focusRequester(drawerFocus) else Modifier)
                                                    .focusProperties {
                                                        up = drawerTabFocus
                                                        if (rIdx == 0) left = FocusRequester.Cancel
                                                        if (rIdx == resizeModes.lastIndex) right = FocusRequester.Cancel
                                                    },
                                            )
                                        }
                                    }
                                }
                                item { BasicText("彈幕顯示設定", style = GlassType.Headline) }
                                item {
                                    val dmBtns = listOf(
                                        Triple("半透明", kotlin.math.abs(dmOpacity - 0.5f) < 0.05f) {
                                            dmOpacity = 0.5f
                                            AerialPrefs.setDanmakuOpacity(activity, 0.5f)
                                        },
                                        Triple("標準", kotlin.math.abs(dmOpacity - 0.85f) < 0.05f) {
                                            dmOpacity = 0.85f
                                            AerialPrefs.setDanmakuOpacity(activity, 0.85f)
                                        },
                                        Triple("高亮", kotlin.math.abs(dmOpacity - 1.0f) < 0.05f) {
                                            dmOpacity = 1.0f
                                            AerialPrefs.setDanmakuOpacity(activity, 1.0f)
                                        },
                                        Triple("半屏", kotlin.math.abs(dmArea - 0.45f) < 0.05f) {
                                            dmArea = 0.45f
                                            AerialPrefs.setDanmakuArea(activity, 0.45f)
                                        },
                                        Triple("全屏", kotlin.math.abs(dmArea - 1.0f) < 0.05f) {
                                            dmArea = 1.0f
                                            AerialPrefs.setDanmakuArea(activity, 1.0f)
                                        },
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        dmBtns.forEachIndexed { dIdx, (lbl, sel, act) ->
                                            GlassPillButton(
                                                text = lbl,
                                                selected = sel,
                                                accentColor = GlassPalette.BiliPink,
                                                onClick = act,
                                                modifier = Modifier.focusProperties {
                                                    if (dIdx == 0) left = FocusRequester.Cancel
                                                    if (dIdx == dmBtns.lastIndex) right = FocusRequester.Cancel
                                                },
                                            )
                                        }
                                    }
                                }
                                item { BasicText("播放倍速（WSOLA 浮點保真）", style = GlassType.Headline) }
                                itemsIndexed(speeds) { sIdx, spd ->
                                    val isCur = speed == spd
                                    GlassPillButton(
                                        text = "${spd}x",
                                        trailingText = if (spd == 1.0f) "原速直通" else "保真變速",
                                        selected = isCur,
                                        accentColor = GlassPalette.Green,
                                        onClick = {
                                            speed = spd
                                            exoPlayer.setPlaybackSpeed(spd)
                                            showToast("播放倍速：${spd}x")
                                            drawerTab = null
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusProperties {
                                                left = FocusRequester.Cancel
                                                right = FocusRequester.Cancel
                                                if (sIdx == speeds.lastIndex) down = FocusRequester.Cancel
                                            },
                                    )
                                }
                            }
                        }

                        PlayerDrawerTab.Season -> {
                            val seasonEps = bundle?.ugcSeasonEpisodes.orEmpty()
                            val seasonTitle = bundle?.ugcSeasonTitle ?: "視頻合集"
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                item(contentType = "section_header") {
                                    BasicText("$seasonTitle (${seasonEps.size})", style = GlassType.Headline)
                                }
                                if (seasonEps.isEmpty()) {
                                    item(contentType = "empty") {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            BasicText("此影片無所屬合集", style = GlassType.Callout)
                                            GlassPillButton(
                                                text = "前往相關推薦",
                                                selected = true,
                                                accentColor = GlassPalette.Accent,
                                                modifier = Modifier
                                                    .focusRequester(drawerFocus)
                                                    .focusProperties {
                                                        up = drawerTabFocus
                                                        left = FocusRequester.Cancel
                                                        right = FocusRequester.Cancel
                                                        down = FocusRequester.Cancel
                                                    },
                                                onClick = { drawerTab = PlayerDrawerTab.Parts },
                                            )
                                        }
                                    }
                                } else {
                                    itemsIndexed(
                                        seasonEps,
                                        key = { idx, ep -> "${ep.bvid}_${ep.aid}_$idx" },
                                        contentType = { _, _ -> "season_ep" },
                                    ) { eIdx, ep ->
                                        val isCur = (bvid.isNotBlank() && ep.bvid == bvid) || (aid > 0L && ep.aid == aid)
                                        val card = VideoCard(
                                            bvid = ep.bvid,
                                            aid = ep.aid,
                                            cid = ep.cid.takeIf { it > 0L },
                                            title = ep.title,
                                            coverUrl = ep.coverUrl,
                                            durationSec = ep.durationSec,
                                            ownerName = if (isCur) "正在播放" else owner,
                                            ownerFace = null,
                                            view = null,
                                            danmaku = null,
                                            pubDate = null,
                                            pubDateText = null,
                                        )
                                        RelatedVideoRow(
                                            card = card,
                                            modifier = Modifier
                                                .then(if (eIdx == 0) Modifier.focusRequester(drawerFocus) else Modifier)
                                                .focusProperties {
                                                    left = FocusRequester.Cancel
                                                    right = FocusRequester.Cancel
                                                    if (eIdx == 0) up = drawerTabFocus
                                                    if (eIdx == seasonEps.lastIndex) down = FocusRequester.Cancel
                                                },
                                        ) {
                                            loadTarget(
                                                nextBvid = ep.bvid,
                                                nextAid = ep.aid,
                                                nextCid = ep.cid,
                                                nextEpId = 0L,
                                                nextSeasonId = 0L,
                                                nextTitle = ep.title,
                                                nextOwner = owner,
                                                nextCover = ep.coverUrl,
                                                startPosSec = 0,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PlayerDrawerTab.Parts -> {
                            val related = remember(bundle?.related, bvid) {
                                bundle?.related.orEmpty()
                                    .filter { it.bvid.isNotBlank() && it.bvid != bvid }
                                    .distinctBy { it.stableKey() }
                                    .take(20)
                            }
                            val showParts = parts.size > 1
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                if (showParts) {
                                    item(contentType = "section_header") { BasicText("分 P 選集 (${parts.size})", style = GlassType.Headline) }
                                    itemsIndexed(parts, key = { _, p -> p.cid }, contentType = { _, _ -> "part_item" }) { pIdx, p ->
                                        val isCur = p.cid == (bundle?.cid ?: cid)
                                        val isVeryLast = pIdx == parts.lastIndex && related.isEmpty()
                                        GlassPillButton(
                                            text = "P${p.page} · ${p.title}",
                                            trailingText = formatDurationSec(p.durationSec),
                                            selected = isCur,
                                            accentColor = GlassPalette.BiliPink,
                                            onClick = {
                                                loadTarget(bvid, aid, p.cid, 0L, 0L, title, owner, cover)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (pIdx == 0) Modifier.focusRequester(drawerFocus) else Modifier)
                                                .focusProperties {
                                                    left = FocusRequester.Cancel
                                                    right = FocusRequester.Cancel
                                                    if (pIdx == 0) up = drawerTabFocus
                                                    if (isVeryLast) down = FocusRequester.Cancel
                                                },
                                        )
                                    }
                                }
                                if (related.isNotEmpty()) {
                                    item(contentType = "section_header") { BasicText("相關推薦 (${related.size})", style = GlassType.Headline) }
                                    itemsIndexed(related, key = { _, c -> c.stableKey() }, contentType = { _, _ -> "related_video" }) { rIdx, card ->
                                        RelatedVideoRow(
                                            card = card,
                                            modifier = Modifier
                                                .then(if (!showParts && rIdx == 0) Modifier.focusRequester(drawerFocus) else Modifier)
                                                .focusProperties {
                                                    left = FocusRequester.Cancel
                                                    right = FocusRequester.Cancel
                                                    if (!showParts && rIdx == 0) up = drawerTabFocus
                                                    if (rIdx == related.lastIndex) down = FocusRequester.Cancel
                                                },
                                        ) {
                                            loadTarget(
                                                nextBvid = card.bvid,
                                                nextAid = card.aid ?: 0L,
                                                nextCid = card.cid ?: 0L,
                                                nextEpId = card.epId ?: 0L,
                                                nextSeasonId = card.seasonId ?: 0L,
                                                nextTitle = card.title,
                                                nextOwner = card.ownerName,
                                                nextCover = card.coverUrl,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        PlayerDrawerTab.Comments -> {
                            val commentAid = bundle?.aid?.takeIf { it > 0L } ?: aid
                            PlayerCommentsDrawerContent(
                                aid = commentAid,
                                drawerTabFocus = drawerTabFocus,
                            )
                        }

                        PlayerDrawerTab.Diag -> {
                            val fmt = activeAudioFormat
                            val vFmt = activeVideoFormat
                            val modes = DolbyDecoderMode.entries
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GlassSurface(corner = 16.dp, fillColor = GlassPalette.Glass) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        BasicText("實時音畫與解碼鏈路", style = GlassType.Headline.copy(color = GlassPalette.Accent))
                                        BasicText(
                                            text = buildString {
                                                append("晶片平台：${deviceSnap.socModel} (${chipProfile.primaryAbi}) · ${deviceSnap.tier.labelHk}\n")
                                                val hdrLabel = when (hdrProfile.capabilityTier) {
                                                    DisplayHdrCapabilityTier.DUAL_DOLBY_VISION -> "DUAL_DOLBY_VISION"
                                                    DisplayHdrCapabilityTier.HDR10_ONLY -> "HDR10_ONLY"
                                                    DisplayHdrCapabilityTier.SDR_ONLY -> "SDR_ONLY"
                                                }
                                                append("HDR / DV：$hdrLabel (策略=${hdrPolicy.labelHk})\n")
                                                append("目前音軌：${activeAudio?.labelHk ?: "未知"} (id=${activeAudio?.id ?: 0})\n")
                                                append("音訊格式：${fmt?.sampleMimeType ?: activeAudio?.mimeType ?: "-"} (${fmt?.codecs ?: activeAudio?.codecs ?: "-"})\n")
                                                append("聲道 / 採樣：${fmt?.channelCount ?: 0}ch / ${fmt?.sampleRate ?: 0} Hz\n")
                                                append("音訊解碼器：$activeAudioDecoder\n")
                                                append("影片解碼器：$activeVideoDecoder\n")
                                                append("解析度：${vFmt?.width ?: activeVideo?.width ?: 0}×${vFmt?.height ?: activeVideo?.height ?: 0}\n")
                                                append("解碼策略：${decoderMode.labelHk}")
                                            },
                                            style = GlassType.Callout,
                                        )
                                    }
                                }
                                BasicText("即時切換音訊解碼引擎", style = GlassType.Headline)
                                modes.forEachIndexed { mIdx, mode ->
                                    val isCur = decoderMode == mode
                                    GlassPillButton(
                                        text = mode.labelHk,
                                        selected = isCur,
                                        accentColor = GlassPalette.DolbyGold,
                                        onClick = { switchDecoderModeLive(mode) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (mIdx == 0) Modifier.focusRequester(drawerFocus) else Modifier)
                                            .focusProperties {
                                                left = FocusRequester.Cancel
                                                right = FocusRequester.Cancel
                                                if (mIdx == 0) up = drawerTabFocus
                                                if (mIdx == modes.lastIndex) down = FocusRequester.Cancel
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
            },
        )
    }
    }
}

/**
 * Ergonomic TV D-pad + Air Mouse seek bar:
 * - Focusable via D-pad Up from the action row; Left/Right scrubs ±10s with tactile thumb expansion.
 * - Air Mouse tap anywhere along the track jumps immediately to that timestamp.
 */
@Composable
private fun ErgonomicSeekBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    accentColor: Color,
    onSeekRelative: (Long) -> Unit,
    onSeekAbsolute: (Long) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val trackHeight by animateDpAsState(if (focused) 10.dp else 6.dp, tween(140), label = "seekH")
    var trackWidthPx by remember { mutableStateOf(1) }

    val bufFrac = if (durationMs > 0L) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val playFrac = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .focusable(interactionSource = interaction)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.DirectionLeft -> {
                            onSeekRelative(-10_000L)
                            true
                        }
                        Key.DirectionRight -> {
                            onSeekRelative(10_000L)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText(
            text = formatDurationSec((positionMs / 1000L).toInt()),
            style = GlassType.Caption.copy(color = if (focused) accentColor else GlassPalette.Label),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L) {
                            val ratio = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                            onSeekAbsolute((durationMs * ratio).toLong())
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x28182438)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(bufFrac)
                        .fillMaxHeight()
                        .background(Color(0x46182438)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(playFrac)
                        .fillMaxHeight()
                        .background(accentColor),
                )
            }
            if (focused) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(playFrac.coerceAtLeast(0.01f)),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .liquidGlassSurface(corner = 999.dp, fillColor = Color.White, focused = true, accentBorder = accentColor),
                    )
                }
            }
        }
        BasicText(
            text = formatDurationSec((durationMs / 1000L).toInt()),
            style = GlassType.Caption,
        )
    }
}

@Composable
private fun RelatedVideoRow(card: VideoCard, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val softWhite = Color(0xFFF2F4F8)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (focused) GlassPalette.Accent.copy(alpha = 0.24f)
                else Color(0xB8141720),
            )
            .focusable(interactionSource = interaction)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 108.dp, height = 60.dp)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            BiliAsyncImage(
                url = card.coverUrl,
                resizeSuffix = "@320w_180h_1c.webp",
                modifier = Modifier.fillMaxSize(),
            )
            val dur = formatDurationSec(card.durationSec)
            if (dur.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    BasicText(dur, style = GlassType.Badge.copy(color = Color.White))
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BasicText(
                text = card.title,
                style = GlassType.Body.copy(
                    color = if (focused) GlassPalette.Accent else softWhite,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (card.ownerName.isNotBlank()) {
                BasicText(
                    text = card.ownerName,
                    style = GlassType.Caption.copy(color = Color(0xCCCDD5E3)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlayerCommentsDrawerContent(
    aid: Long,
    drawerTabFocus: FocusRequester,
) {
    val scope = rememberCoroutineScope()
    var sortHot by remember(aid) { mutableStateOf(true) }
    var items by remember(aid) { mutableStateOf<List<PlayerCommentItem>>(emptyList()) }
    var page by remember(aid) { mutableStateOf(1) }
    var hasMore by remember(aid) { mutableStateOf(true) }
    var isLoading by remember(aid) { mutableStateOf(false) }
    var errorMsg by remember(aid) { mutableStateOf<String?>(null) }

    var activeRoot by remember(aid) { mutableStateOf<PlayerCommentItem?>(null) }
    var subReplies by remember(aid) { mutableStateOf<List<PlayerCommentItem>>(emptyList()) }
    var subLoading by remember(aid) { mutableStateOf(false) }

    fun parseCommentArray(arr: org.json.JSONArray?): List<PlayerCommentItem> {
        if (arr == null) return emptyList()
        val out = mutableListOf<PlayerCommentItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val rpid = obj.optLong("rpid", 0L)
            if (rpid <= 0L) continue
            val member = obj.optJSONObject("member")
            val content = obj.optJSONObject("content")
            val rc = obj.optJSONObject("reply_control")
            out += PlayerCommentItem(
                rpid = rpid,
                uname = member?.optString("uname", "用戶").orEmpty().ifBlank { "用戶" },
                message = content?.optString("message", "").orEmpty(),
                ctime = obj.optLong("ctime", 0L),
                like = obj.optInt("like", 0),
                rcount = obj.optInt("rcount", 0),
                location = rc?.optString("location", "").orEmpty(),
            )
        }
        return out
    }

    fun loadComments(reset: Boolean, hot: Boolean = sortHot) {
        if (aid <= 0L || isLoading) return
        if (!reset && !hasMore) return
        val nextPn = if (reset) 1 else page + 1
        isLoading = true
        errorMsg = null
        if (reset) {
            items = emptyList()
            page = 1
            hasMore = true
        }
        scope.launch {
            runCatching {
                BiliApi.commentPage(
                    type = 1,
                    oid = aid,
                    sort = if (hot) 1 else 0,
                    pn = nextPn,
                    ps = 20,
                    noHot = 1,
                )
            }.onSuccess { data ->
                val parsed = parseCommentArray(data.optJSONArray("replies"))
                items = if (reset) parsed else (items + parsed).distinctBy { it.rpid }
                page = nextPn
                hasMore = parsed.size >= 15
            }.onFailure { err ->
                errorMsg = err.message ?: "評論載入失敗或已關閉"
                hasMore = false
            }
            isLoading = false
        }
    }

    fun loadSubReplies(root: PlayerCommentItem) {
        activeRoot = root
        subReplies = emptyList()
        subLoading = true
        scope.launch {
            runCatching {
                BiliApi.commentRepliesPage(type = 1, oid = aid, rootRpid = root.rpid, pn = 1, ps = 10)
            }.onSuccess { data ->
                subReplies = parseCommentArray(data.optJSONArray("replies"))
            }
            subLoading = false
        }
    }

    LaunchedEffect(aid, sortHot) {
        if (aid > 0L) loadComments(reset = true, hot = sortHot)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val root = activeRoot
        if (root != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassPillButton(
                    text = "返回評論列表",
                    selected = false,
                    accentColor = GlassPalette.Accent,
                    modifier = Modifier.focusProperties { up = drawerTabFocus },
                    onClick = { activeRoot = null },
                )
                BasicText("樓中樓回覆", style = GlassType.Headline.copy(color = Color(0xFFF2F4F8)))
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "root_${root.rpid}", contentType = "comment_root") {
                    PlayerCommentCard(item = root, isRoot = true, onClick = {})
                }
                if (subLoading) {
                    item(contentType = "loading") {
                        BasicText("正在載入回覆...", style = GlassType.Caption.copy(color = Color(0xCCCDD5E3)))
                    }
                } else if (subReplies.isEmpty()) {
                    item(contentType = "empty") {
                        BasicText("暫無更多回覆", style = GlassType.Caption.copy(color = Color(0xCCCDD5E3)))
                    }
                } else {
                    itemsIndexed(
                        subReplies,
                        key = { _, c -> "sub_${c.rpid}" },
                        contentType = { _, _ -> "comment_sub" },
                    ) { _, c ->
                        PlayerCommentCard(item = c, isRoot = false, onClick = {})
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPillButton(
                    text = "熱門",
                    selected = sortHot,
                    accentColor = GlassPalette.Accent,
                    onClick = { if (!sortHot) sortHot = true },
                )
                GlassPillButton(
                    text = "最新",
                    selected = !sortHot,
                    accentColor = GlassPalette.Accent,
                    onClick = { if (sortHot) sortHot = false },
                )
            }
            if (aid <= 0L) {
                BasicText("無法取得評論（缺少影片 AID）", style = GlassType.Callout.copy(color = Color(0xCCCDD5E3)))
            } else if (items.isEmpty() && isLoading) {
                BasicText("正在載入評論...", style = GlassType.Callout.copy(color = Color(0xCCCDD5E3)))
            } else if (items.isEmpty() && errorMsg != null) {
                BasicText(errorMsg.orEmpty(), style = GlassType.Callout.copy(color = Color(0xCCCDD5E3)))
            } else if (items.isEmpty()) {
                BasicText("暫無評論", style = GlassType.Callout.copy(color = Color(0xCCCDD5E3)))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items,
                        key = { _, c -> c.rpid },
                        contentType = { _, _ -> "comment_item" },
                    ) { idx, c ->
                        if (idx >= items.lastIndex - 3 && hasMore && !isLoading) {
                            LaunchedEffect(idx, items.size) { loadComments(reset = false) }
                        }
                        PlayerCommentCard(
                            item = c,
                            isRoot = false,
                            onClick = { if (c.rcount > 0) loadSubReplies(c) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerCommentCard(
    item: PlayerCommentItem,
    isRoot: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ts = formatBiliTimestamp(item.ctime)
    val metaLine = buildString {
        append(item.uname)
        if (ts.isNotEmpty()) append(" · $ts")
        if (item.location.isNotBlank()) append(" · ${item.location}")
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    focused -> GlassPalette.Accent.copy(alpha = 0.24f)
                    isRoot -> Color(0xCC1E2430)
                    else -> Color(0xB8141720)
                },
            )
            .focusable(interactionSource = interaction)
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        BasicText(
            text = metaLine,
            style = GlassType.Caption.copy(color = Color(0xCCCDD5E3)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BasicText(
            text = item.message,
            style = GlassType.Body.copy(color = Color(0xFFF2F4F8)),
            softWrap = true,
        )
        BasicText(
            text = buildString {
                append("讚 ${item.like}")
                if (item.rcount > 0) append(" · ${item.rcount} 條回覆 ›")
            },
            style = GlassType.Caption.copy(color = if (focused) GlassPalette.Accent else Color(0x99B8C2D4)),
        )
    }
}
