package blbl.cat3399.aerial.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import blbl.cat3399.BuildConfig
import blbl.cat3399.aerial.glass.AmbientCoverBackdrop
import blbl.cat3399.aerial.glass.BiliAsyncImage
import blbl.cat3399.aerial.glass.GlassGlyph
import blbl.cat3399.aerial.glass.GlassIcon
import blbl.cat3399.aerial.glass.GlassMotion
import blbl.cat3399.aerial.glass.GlassPalette
import blbl.cat3399.aerial.glass.GlassPillButton
import blbl.cat3399.aerial.glass.GlassType
import blbl.cat3399.aerial.glass.liquidGlassSurface
import blbl.cat3399.aerial.glass.tvInteractive
import blbl.cat3399.aerial.player.AerialPlayerActivity
import blbl.cat3399.core.api.BiliApi
import blbl.cat3399.core.model.BangumiEpisode
import blbl.cat3399.core.model.LiveRoomCard
import blbl.cat3399.core.model.VideoCard
import blbl.cat3399.core.net.BiliClient
import blbl.cat3399.core.update.AppUpdater
import blbl.cat3399.ui.foundation.TvFocusBoundary
import blbl.cat3399.ui.foundation.TvOverlayHost
import blbl.cat3399.ui.foundation.tvFocusGroup
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import blbl.cat3399.ui.theme.BiliGlassBackdropBox
import blbl.cat3399.ui.theme.BiliGlassBackdropHost
import blbl.cat3399.ui.theme.BiliGlassThemeStyle
import blbl.cat3399.ui.theme.BiliGlassTokens
import blbl.cat3399.ui.theme.LocalBiliGlassVisualConfig
import blbl.cat3399.ui.theme.RenderEffectTier
import androidx.compose.runtime.CompositionLocalProvider
import blbl.cat3399.core.ui.Immersive
import blbl.cat3399.feature.live.LivePlayerActivity
import blbl.cat3399.feature.login.QrLoginActivity

private enum class MainTab(val label: String, val icon: GlassIcon) {
    Home("首頁", GlassIcon.Home),
    Dynamic("動態", GlassIcon.Dynamic),
    Bangumi("番劇", GlassIcon.Bangumi),
    Live("直播", GlassIcon.Live),
    Search("搜尋", GlassIcon.Search),
    My("我的", GlassIcon.Person),
    Settings("設定", GlassIcon.Settings),
}

data class PendingUpSpace(val mid: Long, val name: String, val face: String? = null)

class AerialMainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_UP_MID = "open_up_mid"
        const val EXTRA_OPEN_UP_NAME = "open_up_name"
        const val EXTRA_OPEN_UP_FACE = "open_up_face"
    }

    private var accountRefreshKey by mutableIntStateOf(0)
    private var pendingUpSpace by mutableStateOf<PendingUpSpace?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Immersive.apply(this, true)
        consumeUpSpaceIntent(intent)
        setContent {
            AerialMainRoot(
                refreshKey = accountRefreshKey,
                pendingUpSpace = pendingUpSpace,
                onDismissUpSpace = { pendingUpSpace = null },
                onPlayVideo = { openVideo(it) },
                onPlayEpisode = { seasonId, ep, seasonTitle, startPos -> openEpisode(seasonId, ep, seasonTitle, startPos) },
                onPlayLive = { openLive(it) },
                onOpenLogin = { startActivity(Intent(this, QrLoginActivity::class.java)) },
                onLogout = {
                    BiliClient.clearLoginSession()
                    accountRefreshKey++
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeUpSpaceIntent(intent)
    }

    private fun consumeUpSpaceIntent(intent: Intent?) {
        val mid = intent?.getLongExtra(EXTRA_OPEN_UP_MID, 0L) ?: 0L
        if (mid > 0L) {
            val name = intent?.getStringExtra(EXTRA_OPEN_UP_NAME).orEmpty().ifBlank { "UP主 $mid" }
            val face = intent?.getStringExtra(EXTRA_OPEN_UP_FACE)?.takeIf { it.isNotBlank() }
            pendingUpSpace = PendingUpSpace(mid = mid, name = name, face = face)
            intent?.removeExtra(EXTRA_OPEN_UP_MID)
        }
    }

    override fun onResume() {
        super.onResume()
        Immersive.apply(this, true)
        accountRefreshKey++
    }

    private fun openVideo(card: VideoCard) {
        val intent = Intent(this, AerialPlayerActivity::class.java).apply {
            putExtra(AerialPlayerActivity.EXTRA_BVID, card.bvid)
            putExtra(AerialPlayerActivity.EXTRA_AID, card.aid ?: 0L)
            putExtra(AerialPlayerActivity.EXTRA_CID, card.cid ?: 0L)
            putExtra(AerialPlayerActivity.EXTRA_EP_ID, card.epId ?: 0L)
            putExtra(AerialPlayerActivity.EXTRA_SEASON_ID, card.seasonId ?: 0L)
            putExtra(AerialPlayerActivity.EXTRA_TITLE, card.title)
            putExtra(AerialPlayerActivity.EXTRA_OWNER_NAME, card.ownerName)
            putExtra(AerialPlayerActivity.EXTRA_COVER, card.coverUrl)
            putExtra(AerialPlayerActivity.EXTRA_START_POS_SEC, card.progressSec ?: 0)
        }
        startActivity(intent)
    }

    private fun openEpisode(seasonId: Long, ep: BangumiEpisode, seasonTitle: String, startPosSec: Int = 0) {
        val intent = Intent(this, AerialPlayerActivity::class.java).apply {
            putExtra(AerialPlayerActivity.EXTRA_BVID, ep.bvid.orEmpty())
            putExtra(AerialPlayerActivity.EXTRA_AID, ep.aid ?: 0L)
            putExtra(AerialPlayerActivity.EXTRA_CID, ep.cid ?: 0L)
            putExtra(AerialPlayerActivity.EXTRA_EP_ID, ep.epId)
            putExtra(AerialPlayerActivity.EXTRA_SEASON_ID, seasonId)
            val fullTitle = buildString {
                append(seasonTitle)
                if (ep.title.isNotBlank()) append(" · ${ep.title}")
                if (ep.longTitle.isNotBlank()) append(" ${ep.longTitle}")
            }
            putExtra(AerialPlayerActivity.EXTRA_TITLE, fullTitle)
            putExtra(AerialPlayerActivity.EXTRA_COVER, ep.coverUrl.orEmpty())
            putExtra(AerialPlayerActivity.EXTRA_START_POS_SEC, startPosSec)
        }
        startActivity(intent)
    }

    private fun openLive(room: LiveRoomCard) {
        val intent = Intent(this, LivePlayerActivity::class.java).apply {
            putExtra(LivePlayerActivity.EXTRA_ROOM_ID, room.roomId)
            putExtra(LivePlayerActivity.EXTRA_TITLE, room.title)
            putExtra(LivePlayerActivity.EXTRA_UNAME, room.uname)
        }
        startActivity(intent)
    }
}

@Composable
private fun AerialMainRoot(
    refreshKey: Int,
    pendingUpSpace: PendingUpSpace? = null,
    onDismissUpSpace: () -> Unit = {},
    onPlayVideo: (VideoCard) -> Unit,
    onPlayEpisode: (Long, BangumiEpisode, String, Int) -> Unit,
    onPlayLive: (LiveRoomCard) -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val systemDark = isSystemInDarkTheme()
    var visualStyle by remember { mutableStateOf(AerialPrefs.getVisualStyle(context)) }
    var themeMode by remember { mutableStateOf(AerialPrefs.getThemeMode(context)) }
    var glassThemeStyle by remember { mutableStateOf(AerialPrefs.getBiliGlassThemeStyle(context)) }
    val effectiveDark = when (themeMode) {
        blbl.cat3399.aerial.glass.GlassThemeMode.LIGHT -> false
        blbl.cat3399.aerial.glass.GlassThemeMode.DARK -> true
        blbl.cat3399.aerial.glass.GlassThemeMode.SYSTEM -> systemDark
    }
    val visualConfig = remember(glassThemeStyle, effectiveDark) {
        BiliGlassTokens.buildConfig(glassThemeStyle, systemDark = effectiveDark, isPlayingVideo = false)
    }
    LaunchedEffect(glassThemeStyle, visualStyle, themeMode, systemDark) {
        val syncedMode = when (glassThemeStyle) {
            BiliGlassThemeStyle.LIQUID_LIGHT -> blbl.cat3399.aerial.glass.GlassThemeMode.LIGHT
            BiliGlassThemeStyle.LIQUID_DARK -> blbl.cat3399.aerial.glass.GlassThemeMode.DARK
            BiliGlassThemeStyle.GM3_EXPRESSIVE -> themeMode
        }
        val syncedStyle = if (glassThemeStyle == BiliGlassThemeStyle.GM3_EXPRESSIVE) {
            blbl.cat3399.aerial.glass.GlassVisualStyle.M3_TONAL
        } else {
            visualStyle
        }
        GlassPalette.applyTheme(syncedStyle, syncedMode, systemDark)
    }
    var activeTab by remember { mutableStateOf(MainTab.Home) }
    var focusedCover by remember { mutableStateOf<String?>(null) }
    var ambientEnabled by remember { mutableStateOf(AerialPrefs.isAmbientBackdropEnabled(context)) }
    var account by remember { mutableStateOf(AccountSummary(isLogin = BiliClient.cookies.hasSessData())) }
    val updateScope = rememberCoroutineScope()
    var availableUpdate by remember { mutableStateOf<AppUpdater.UpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    fun triggerUpdateCheck(silent: Boolean) {
        if (checkingUpdate) return
        checkingUpdate = true
        if (!silent) updateStatusText = "正在檢查最新版本..."
        updateScope.launch {
            when (val res = AppUpdater.checkLatestRelease()) {
                is AppUpdater.CheckResult.NewVersion -> {
                    availableUpdate = res.info
                    downloadedApk = null
                    updateProgress = 0f
                    updateError = null
                    showUpdateDialog = true
                    updateStatusText = "發現新版本 ${res.info.tagName}"
                }
                AppUpdater.CheckResult.UpToDate -> {
                    if (!silent) updateStatusText = "目前已是最新版本 v${BuildConfig.VERSION_NAME}"
                }
                is AppUpdater.CheckResult.Failure -> {
                    if (!silent) updateStatusText = "檢查失敗：${res.message}"
                }
            }
            checkingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        triggerUpdateCheck(silent = true)
    }

    LaunchedEffect(refreshKey) {
        runCatching { BiliApi.nav() }.onSuccess { json ->
            val data = json.optJSONObject("data")
            val isLogin = data?.optBoolean("isLogin", false) ?: BiliClient.cookies.hasSessData()
            val level = data?.optJSONObject("level_info")?.optInt("current_level", 0) ?: 0
            val vipLabel = data?.optJSONObject("vipLabel")?.optString("text", "").orEmpty()
            account = AccountSummary(
                isLogin = isLogin,
                mid = data?.optLong("mid", 0L) ?: 0L,
                uname = data?.optString("uname", "").orEmpty(),
                face = data?.optString("face", null),
                level = level,
                vipLabel = vipLabel,
            )
        }
    }

    val rootBg = if (glassThemeStyle == BiliGlassThemeStyle.GM3_EXPRESSIVE) {
        visualConfig.m3Tonal.surfaceLowest
    } else {
        GlassPalette.Background
    }
    val updateOverlayOpen = showUpdateDialog && availableUpdate != null
    val upOverlayOpen = pendingUpSpace != null
    val navRailFocusRequester = remember { FocusRequester() }
    val contentFirstFocusRequester = remember { FocusRequester() }
    var upSpaceVideos by remember(pendingUpSpace?.mid) { mutableStateOf<List<VideoCard>>(emptyList()) }
    var upSpaceLoading by remember(pendingUpSpace?.mid) { mutableStateOf(false) }
    var upSpaceError by remember(pendingUpSpace?.mid) { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingUpSpace?.mid) {
        val target = pendingUpSpace ?: return@LaunchedEffect
        upSpaceLoading = true
        upSpaceError = null
        upSpaceVideos = emptyList()
        runCatching { BiliApi.dynamicSpaceVideo(hostMid = target.mid, offset = null) }
            .onSuccess { res -> upSpaceVideos = res.items }
            .onFailure { upSpaceError = it.message ?: "載入失敗" }
        upSpaceLoading = false
    }
    CompositionLocalProvider(LocalBiliGlassVisualConfig provides visualConfig) {
        TvOverlayHost(
            overlayVisible = updateOverlayOpen || upOverlayOpen,
            onDismissOverlay = {
                if (upOverlayOpen) {
                    onDismissUpSpace()
                } else {
                    downloadJob?.cancel()
                    downloadJob = null
                    isDownloadingUpdate = false
                    showUpdateDialog = false
                }
            },
            content = {
                BiliGlassBackdropHost(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(rootBg),
                    enabled = glassThemeStyle != BiliGlassThemeStyle.GM3_EXPRESSIVE,
                    backdrop = {
                        if (ambientEnabled && glassThemeStyle != BiliGlassThemeStyle.GM3_EXPRESSIVE) {
                            AmbientCoverBackdrop(coverUrl = focusedCover)
                        }
                        // Main Content Canvas (full-bleed so content genuinely passes behind the floating capsule island)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 24.dp, end = 22.dp, top = 16.dp, bottom = 14.dp),
                        ) {
                            Crossfade(
                                targetState = activeTab,
                                animationSpec = tween(220, easing = GlassMotion.EaseOut),
                                label = "tabCrossfade",
                            ) { tab ->
                                when (tab) {
                                    MainTab.Home -> HomeFeedPage(onPlayVideo = onPlayVideo, onCoverFocused = { focusedCover = it })
                                    MainTab.Dynamic -> DynamicFeedPage(
                                        account = account,
                                        onPlayVideo = onPlayVideo,
                                        onCoverFocused = { focusedCover = it },
                                        onOpenLogin = onOpenLogin,
                                    )
                                    MainTab.Bangumi -> BangumiPage(
                                        account = account,
                                        onPlayEpisode = onPlayEpisode,
                                        onCoverFocused = { focusedCover = it },
                                        contentFirstFocusRequester = contentFirstFocusRequester,
                                        leftExitRequester = navRailFocusRequester,
                                    )
                                    MainTab.Live -> LiveFeedPage(onPlayLive = onPlayLive, onCoverFocused = { focusedCover = it })
                                    MainTab.Search -> SearchPage(
                                        onPlayVideo = onPlayVideo,
                                        onPlayEpisode = onPlayEpisode,
                                        onPlayLive = onPlayLive,
                                        onCoverFocused = { focusedCover = it },
                                    )
                                    MainTab.My -> MyLibraryPage(
                                        account = account,
                                        onPlayVideo = onPlayVideo,
                                        onCoverFocused = { focusedCover = it },
                                        onOpenLogin = onOpenLogin,
                                    )
                                    MainTab.Settings -> SettingsPage(
                                        ambientEnabled = ambientEnabled,
                                        onAmbientChanged = { ambientEnabled = it },
                                        visualStyle = visualStyle,
                                        onVisualStyleChanged = {
                                            visualStyle = it
                                            glassThemeStyle = AerialPrefs.getBiliGlassThemeStyle(context)
                                        },
                                        themeMode = themeMode,
                                        onThemeModeChanged = {
                                            themeMode = it
                                            glassThemeStyle = AerialPrefs.getBiliGlassThemeStyle(context)
                                        },
                                        glassThemeStyle = glassThemeStyle,
                                        onGlassThemeStyleChanged = { st ->
                                            glassThemeStyle = st
                                            visualStyle = AerialPrefs.getVisualStyle(context)
                                            themeMode = AerialPrefs.getThemeMode(context)
                                            ambientEnabled = AerialPrefs.isAmbientBackdropEnabled(context)
                                        },
                                        onOpenLogin = onOpenLogin,
                                        onLogout = onLogout,
                                        checkingUpdate = checkingUpdate,
                                        updateStatusText = updateStatusText,
                                        onCheckUpdate = { triggerUpdateCheck(silent = false) },
                                    )
                                }
                            }
                        }
                    },
                    overlay = {
                        // Floating Liquid Glass / GM3 Expressive separated capsule navigation island
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(114.dp)
                                .padding(start = 18.dp, top = 16.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BiliGlassBackdropBox(
                                corner = 30.dp,
                                blurRadius = 24.dp,
                                shadowElevation = 16.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    // Brand / Account Avatar Pill at top of floating island
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(GlassPalette.BiliPink.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!account.face.isNullOrBlank()) {
                                            BiliAsyncImage(
                                                url = account.face,
                                                resizeSuffix = "@96w_96h_1c.webp",
                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            )
                                        } else {
                                            BasicText("B", style = GlassType.Title.copy(color = GlassPalette.BiliPink))
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))

                                    MainTab.entries.forEachIndexed { idx, tab ->
                                        NavRailItem(
                                            tab = tab,
                                            selected = activeTab == tab,
                                            onClick = { activeTab = tab },
                                            modifier = Modifier
                                                .then(if (activeTab == tab) Modifier.focusRequester(navRailFocusRequester) else Modifier)
                                                .focusProperties {
                                                    left = FocusRequester.Cancel
                                                    if (idx == 0) up = FocusRequester.Cancel
                                                    if (idx == MainTab.entries.lastIndex) down = FocusRequester.Cancel
                                                    if (activeTab == MainTab.Bangumi) right = contentFirstFocusRequester
                                                },
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
            },
            overlay = { initialFocus ->
                val info = availableUpdate
                val upTarget = pendingUpSpace
                if (upOverlayOpen && upTarget != null) {
                    LaunchedEffect(upTarget.mid, upSpaceLoading) {
                        withFrameNanos { }
                        runCatching { initialFocus.requestFocus() }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xB8000000)),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        BiliGlassBackdropBox(
                            corner = 24.dp,
                            blurRadius = 24.dp,
                            shadowElevation = 20.dp,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(520.dp)
                                .padding(16.dp)
                                .tvFocusGroup(TvFocusBoundary.All),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (!upTarget.face.isNullOrBlank()) {
                                        BiliAsyncImage(
                                            url = upTarget.face,
                                            resizeSuffix = "@120w_120h_1c.webp",
                                            modifier = Modifier.size(36.dp).clip(CircleShape),
                                        )
                                    }
                                    BasicText(
                                        text = "${upTarget.name} · 投稿影片",
                                        style = GlassType.Title,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    GlassPillButton(
                                        text = "關閉",
                                        onClick = onDismissUpSpace,
                                        modifier = Modifier.focusRequester(initialFocus),
                                    )
                                }
                                when {
                                    upSpaceLoading -> BasicText("正在載入 UP 主投稿影片...", style = GlassType.Callout)
                                    upSpaceError != null -> BasicText("載入失敗：$upSpaceError", style = GlassType.Callout)
                                    upSpaceVideos.isEmpty() -> BasicText("暫無公開投稿影片", style = GlassType.Callout)
                                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(
                                            upSpaceVideos,
                                            key = { _, card -> card.stableKey() },
                                            contentType = { _, _ -> "up_video" },
                                        ) { _, card ->
                                            val rowInteraction = remember { MutableInteractionSource() }
                                            val rowFocused by rowInteraction.collectIsFocusedAsState()
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (rowFocused) visualConfig.m3Tonal.accent.copy(alpha = 0.22f)
                                                        else Color.White.copy(alpha = 0.08f),
                                                    )
                                                    .tvInteractive(
                                                        interactionSource = rowInteraction,
                                                        onClick = {
                                                            onDismissUpSpace()
                                                            onPlayVideo(card)
                                                        },
                                                    )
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
                                                            color = if (rowFocused) visualConfig.m3Tonal.accent else visualConfig.m3Tonal.onSurface,
                                                        ),
                                                        maxLines = 2,
                                                    )
                                                    val views = formatCountHk(card.view)
                                                    if (views.isNotEmpty()) {
                                                        BasicText(
                                                            text = "$views 觀看",
                                                            style = GlassType.Caption.copy(color = visualConfig.m3Tonal.onSurfaceVariant),
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (updateOverlayOpen && info != null) {
                    LaunchedEffect(info.tagName) {
                        withFrameNanos { }
                        withFrameNanos { }
                        runCatching { initialFocus.requestFocus() }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x99000000)),
                        contentAlignment = Alignment.Center,
                    ) {
                        BiliGlassBackdropBox(
                            corner = 26.dp,
                            blurRadius = 26.dp,
                            shadowElevation = 24.dp,
                            modifier = Modifier
                                .widthIn(min = 420.dp, max = 560.dp)
                                .padding(24.dp)
                                .tvFocusGroup(TvFocusBoundary.All),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                BasicText(
                                    text = "發現新版本 ${info.tagName}",
                                    style = GlassType.Title,
                                )
                                val sizeLabel = AppUpdater.formatSize(info.sizeBytes).let {
                                    if (it.isNotEmpty()) " · $it" else ""
                                }
                                BasicText(
                                    text = "目前版本 v${BuildConfig.VERSION_NAME} · ${info.assetName}$sizeLabel",
                                    style = GlassType.Caption.copy(color = GlassPalette.SecondaryLabel),
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp),
                                ) {
                                    BasicText(
                                        text = info.body,
                                        style = GlassType.Callout,
                                    )
                                }
                                if (isDownloadingUpdate || downloadedApk != null) {
                                    val pct = (updateProgress * 100f).toInt().coerceIn(0, 100)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color.White.copy(alpha = 0.16f)),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(if (downloadedApk != null) 1f else updateProgress.coerceIn(0f, 1f))
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(GlassPalette.Accent),
                                            )
                                        }
                                        BasicText(
                                            text = if (downloadedApk != null) "下載完成，正在準備安裝..." else "下載進度：$pct%",
                                            style = GlassType.Caption.copy(color = GlassPalette.SecondaryLabel),
                                        )
                                    }
                                }
                                if (!updateError.isNullOrBlank()) {
                                    BasicText(
                                        text = "更新失敗：$updateError",
                                        style = GlassType.Caption.copy(color = GlassPalette.Red),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                                ) {
                                    GlassPillButton(
                                        text = "稍後",
                                        onClick = {
                                            downloadJob?.cancel()
                                            downloadJob = null
                                            isDownloadingUpdate = false
                                            showUpdateDialog = false
                                        },
                                    )
                                    val primaryLabel = when {
                                        downloadedApk != null -> "立即安裝"
                                        isDownloadingUpdate -> "下載中 ${(updateProgress * 100f).toInt()}%"
                                        else -> "立即更新"
                                    }
                                    GlassPillButton(
                                        text = primaryLabel,
                                        selected = true,
                                        accentColor = GlassPalette.Accent,
                                        modifier = Modifier.focusRequester(initialFocus),
                                        onClick = {
                                            val ready = downloadedApk
                                            if (ready != null) {
                                                runCatching { AppUpdater.installApk(context, ready) }
                                                    .onFailure { updateError = it.message ?: "無法啟動安裝器" }
                                            } else if (!isDownloadingUpdate) {
                                                isDownloadingUpdate = true
                                                updateError = null
                                                updateProgress = 0f
                                                downloadJob = updateScope.launch {
                                                    runCatching {
                                                        AppUpdater.downloadApk(context, info) { p ->
                                                            updateProgress = p
                                                        }
                                                    }.onSuccess { file ->
                                                        downloadedApk = file
                                                        isDownloadingUpdate = false
                                                        runCatching { AppUpdater.installApk(context, file) }
                                                            .onFailure { updateError = it.message ?: "無法啟動安裝器" }
                                                    }.onFailure { err ->
                                                        if (err !is kotlinx.coroutines.CancellationException) {
                                                            isDownloadingUpdate = false
                                                            updateError = err.message ?: "下載失敗"
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun NavRailItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 500f),
        label = "railScale",
    )
    val visualConfig = LocalBiliGlassVisualConfig.current
    val isExpressive = visualConfig.effectiveTier == RenderEffectTier.PRESET_ANIM
    val m3 = visualConfig.m3Tonal
    val bg by animateColorAsState(
        targetValue = when {
            focused && isExpressive -> m3.surfaceHigh
            focused -> GlassPalette.Focus
            selected && isExpressive -> m3.pillActiveContainer
            selected -> if (visualConfig.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)
            else -> Color.Transparent
        },
        animationSpec = tween(150),
        label = "railBg",
    )
    val fg = when {
        focused && isExpressive -> m3.onSurface
        focused -> GlassPalette.OnFocus
        selected && isExpressive -> m3.pillActiveContent
        selected -> GlassPalette.Label
        else -> GlassPalette.SecondaryLabel
    }

    Column(
        modifier = modifier
            .width(78.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                corner = if (isExpressive) 20.dp else 18.dp,
                fillColor = bg,
                focused = focused,
            )
            .tvInteractive(interaction, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        GlassGlyph(tab.icon, tint = fg, size = 19.dp)
        BasicText(
            text = tab.label,
            style = GlassType.Caption.copy(color = fg),
            maxLines = 1,
        )
    }
}
