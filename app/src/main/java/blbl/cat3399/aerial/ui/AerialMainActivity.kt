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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import blbl.cat3399.aerial.glass.AmbientCoverBackdrop
import blbl.cat3399.aerial.glass.BiliAsyncImage
import blbl.cat3399.aerial.glass.GlassGlyph
import blbl.cat3399.aerial.glass.GlassIcon
import blbl.cat3399.aerial.glass.GlassMotion
import blbl.cat3399.aerial.glass.GlassPalette
import blbl.cat3399.aerial.glass.GlassType
import blbl.cat3399.aerial.glass.liquidGlassSurface
import blbl.cat3399.aerial.glass.tvInteractive
import blbl.cat3399.aerial.player.AerialPlayerActivity
import blbl.cat3399.core.api.BiliApi
import blbl.cat3399.core.model.BangumiEpisode
import blbl.cat3399.core.model.LiveRoomCard
import blbl.cat3399.core.model.VideoCard
import blbl.cat3399.core.net.BiliClient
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

class AerialMainActivity : ComponentActivity() {
    private var accountRefreshKey by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Immersive.apply(this, true)
        setContent {
            AerialMainRoot(
                refreshKey = accountRefreshKey,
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
    LaunchedEffect(visualStyle, themeMode, systemDark) {
        GlassPalette.applyTheme(visualStyle, themeMode, systemDark)
    }
    var activeTab by remember { mutableStateOf(MainTab.Home) }
    var focusedCover by remember { mutableStateOf<String?>(null) }
    var ambientEnabled by remember { mutableStateOf(AerialPrefs.isAmbientBackdropEnabled(context)) }
    var account by remember { mutableStateOf(AccountSummary(isLogin = BiliClient.cookies.hasSessData())) }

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

    Box(modifier = Modifier.fillMaxSize().background(GlassPalette.Background)) {
        if (ambientEnabled) {
            AmbientCoverBackdrop(coverUrl = focusedCover)
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 18.dp, end = 22.dp, top = 16.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Floating Liquid Glass Navigation Rail (Aerial tvOS x bdFun floating capsule)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(96.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .liquidGlassSurface(corner = 28.dp, fillColor = GlassPalette.Glass)
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Brand / Account Avatar Pill at top of floating rail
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

                    MainTab.entries.forEach { tab ->
                        NavRailItem(
                            tab = tab,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                        )
                    }
                }
            }

            // Main Content Canvas
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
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
                            onVisualStyleChanged = { visualStyle = it },
                            themeMode = themeMode,
                            onThemeModeChanged = { themeMode = it },
                            onOpenLogin = onOpenLogin,
                            onLogout = onLogout,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavRailItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 500f),
        label = "railScale",
    )
    val bg by animateColorAsState(
        targetValue = when {
            focused -> GlassPalette.Focus
            selected -> GlassPalette.SelectedSurface
            else -> Color.Transparent
        },
        animationSpec = tween(150),
        label = "railBg",
    )
    val fg = when {
        focused -> GlassPalette.OnFocus
        selected -> GlassPalette.Label
        else -> GlassPalette.SecondaryLabel
    }

    Column(
        modifier = Modifier
            .width(78.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                corner = 18.dp,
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
