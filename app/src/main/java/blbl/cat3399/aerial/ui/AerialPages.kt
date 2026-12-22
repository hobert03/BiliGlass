package blbl.cat3399.aerial.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import blbl.cat3399.BuildConfig
import blbl.cat3399.aerial.audio.AerialDolbyRenderersFactory
import blbl.cat3399.aerial.audio.ChipsetProfile
import blbl.cat3399.aerial.audio.DolbyDecoderMode
import blbl.cat3399.aerial.audio.DolbyVisionPolicy
import blbl.cat3399.aerial.glass.BiliAsyncImage
import blbl.cat3399.aerial.glass.BiliImageCache
import blbl.cat3399.aerial.glass.GlassBadge
import blbl.cat3399.aerial.glass.GlassGlyph
import blbl.cat3399.aerial.glass.GlassIcon
import blbl.cat3399.aerial.glass.GlassIconButton
import blbl.cat3399.aerial.glass.GlassPalette
import blbl.cat3399.aerial.glass.GlassPillButton
import blbl.cat3399.aerial.glass.GlassSegmentedBar
import blbl.cat3399.aerial.glass.GlassSurface
import blbl.cat3399.aerial.glass.GlassThemeMode
import blbl.cat3399.aerial.glass.GlassType
import blbl.cat3399.aerial.glass.GlassVisualStyle
import blbl.cat3399.aerial.glass.liquidGlassSurface
import blbl.cat3399.aerial.glass.tvInteractive
import blbl.cat3399.core.api.BiliApi
import blbl.cat3399.core.device.DeviceProfileEngine
import blbl.cat3399.player.hdr.HdrCompatEngine
import blbl.cat3399.player.hdr.HdrDeviceProfile
import blbl.cat3399.player.hdr.DisplayHdrCapabilityTier
import blbl.cat3399.ui.foundation.TvOverlayHost
import blbl.cat3399.ui.foundation.TvScrollableSettingsColumn
import blbl.cat3399.ui.foundation.tvBringIntoViewOnFocus
import blbl.cat3399.ui.foundation.tvFocusAnchor
import blbl.cat3399.ui.foundation.tvFocusGroup
import blbl.cat3399.ui.foundation.TvFocusBoundary
import blbl.cat3399.ui.theme.BiliGlassBackdropBox
import blbl.cat3399.ui.theme.BiliGlassBackdropHost
import blbl.cat3399.ui.theme.BiliGlassThemeStyle
import blbl.cat3399.ui.theme.LocalBiliGlassVisualConfig
import blbl.cat3399.ui.theme.RenderEffectTier
import blbl.cat3399.ui.theme.expressiveGroupShape
import androidx.compose.foundation.shape.RoundedCornerShape
import blbl.cat3399.core.model.BangumiEpisode
import blbl.cat3399.core.model.BangumiSeason
import blbl.cat3399.core.model.BangumiSeasonDetail
import blbl.cat3399.core.model.FavFolder
import blbl.cat3399.core.model.Following
import blbl.cat3399.core.model.HistoryEntry
import blbl.cat3399.core.model.LiveRoomCard
import blbl.cat3399.core.model.VideoCard
import blbl.cat3399.core.net.BiliClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class AccountSummary(
    val isLogin: Boolean = false,
    val mid: Long = 0L,
    val uname: String = "",
    val face: String? = null,
    val level: Int = 0,
    val vipLabel: String = "",
)

private data class HomeCategory(val label: String, val rid: Int?)

private val HOME_CATEGORIES = listOf(
    HomeCategory("推薦", null),
    HomeCategory("熱門", -1),
    HomeCategory("音樂", 3),
    HomeCategory("動畫", 1),
    HomeCategory("科技", 188),
    HomeCategory("電影", 23),
    HomeCategory("紀錄片", 177),
)

@Composable
fun HomeFeedPage(
    onPlayVideo: (VideoCard) -> Unit,
    onCoverFocused: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    var catIndex by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var loadJob by remember { mutableStateOf<Job?>(null) }

    fun load(reset: Boolean, targetCatIndex: Int = catIndex) {
        val cat = HOME_CATEGORIES[targetCatIndex]
        val targetPage = if (reset) 1 else page + 1
        if (reset) {
            loadJob?.cancel()
            items = emptyList()
            loading = true
            loadingMore = false
            errorMsg = null
            page = 1
        } else {
            if (loadingMore || loading) return
            loadingMore = true
        }
        loadJob = scope.launch {
            try {
                val fetched = when (cat.rid) {
                    null -> BiliApi.recommend(freshIdx = targetPage, ps = 20, fetchRow = targetPage)
                    -1 -> BiliApi.popular(pn = targetPage, ps = 20)
                    else -> BiliApi.regionLatest(rid = cat.rid, pn = targetPage, ps = 20)
                }
                if (targetCatIndex != catIndex) return@launch
                val merged = if (reset) fetched else (items + fetched).distinctBy { it.stableKey() }
                items = merged
                page = targetPage
                errorMsg = null
                if (reset) {
                    gridState.scrollToItem(0)
                    if (fetched.isNotEmpty()) onCoverFocused(fetched.first().coverUrl)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (err: Throwable) {
                if (targetCatIndex != catIndex) return@launch
                if (reset) {
                    items = emptyList()
                    errorMsg = err.message ?: "載入失敗"
                }
            } finally {
                if (targetCatIndex == catIndex) {
                    loading = false
                    loadingMore = false
                }
            }
        }
    }

    LaunchedEffect(catIndex) {
        load(reset = true, targetCatIndex = catIndex)
    }

    BiliGlassBackdropHost(
        modifier = Modifier.fillMaxSize(),
        backdrop = {
            VideoGridBody(
                items = items,
                loading = loading,
                errorMsg = errorMsg,
                emptyText = "暫無${HOME_CATEGORIES[catIndex].label}影片",
                onRetry = { load(reset = true, targetCatIndex = catIndex) },
                onLoadMore = { load(reset = false, targetCatIndex = catIndex) },
                onPlayVideo = onPlayVideo,
                onCoverFocused = onCoverFocused,
                topPadding = 64.dp,
                gridState = gridState,
            )
        },
        overlay = {
            // Floating Liquid Glass top segmented capsule bar over scrolling video grid
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(start = 108.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BiliGlassBackdropBox(
                    corner = 999.dp,
                    blurRadius = 24.dp,
                    shadowElevation = 6.dp,
                ) {
                    val visualCfg = LocalBiliGlassVisualConfig.current
                    val isGapps = visualCfg.effectiveTier == RenderEffectTier.PRESET_ANIM
                    val tabBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
                    val targetPair = tabBounds[catIndex]
                    val animX by animateFloatAsState(
                        targetValue = targetPair?.first ?: 0f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                        label = "pillX",
                    )
                    val animW by animateFloatAsState(
                        targetValue = targetPair?.second ?: 0f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                        label = "pillW",
                    )
                    val moveDelta = if (targetPair != null) abs(targetPair.first - animX) else 0f
                    val stretchFactor = if (isGapps) 0f else (moveDelta / 120f).coerceIn(0f, 1f)
                    val density = androidx.compose.ui.platform.LocalDensity.current

                    Box(modifier = Modifier.padding(4.dp)) {
                        // Shared Liquid Sliding Pill indicator (zero nested Backdrop sampling)
                        if (targetPair != null && animW > 1f) {
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(animX.roundToInt(), 0) }
                                    .width(with(density) { animW.toDp() })
                                    .height(34.dp)
                                    .graphicsLayer {
                                        scaleX = 1f + 0.06f * stretchFactor
                                        scaleY = 1f - 0.04f * stretchFactor
                                    }
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isGapps) visualCfg.m3Tonal.pillActiveContainer
                                        else visualCfg.m3Tonal.accent.copy(alpha = if (visualCfg.isDark) 0.28f else 0.20f),
                                    ),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HOME_CATEGORIES.forEachIndexed { idx, cat ->
                                Box(
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        tabBounds[idx] = coords.positionInParent().x to coords.size.width.toFloat()
                                    },
                                ) {
                                    LightweightCapsuleTab(
                                        text = cat.label,
                                        selected = idx == catIndex,
                                        onClick = {
                                            if (catIndex != idx) {
                                                catIndex = idx
                                            } else {
                                                load(reset = true, targetCatIndex = idx)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                GlassIconButton(
                    onClick = { load(reset = true, targetCatIndex = catIndex) },
                    size = 42.dp,
                ) { tint ->
                    GlassGlyph(GlassIcon.Refresh, tint, size = 18.dp)
                }
            }
        },
    )
}

@Composable
fun DynamicFeedPage(
    account: AccountSummary,
    onPlayVideo: (VideoCard) -> Unit,
    onCoverFocused: (String?) -> Unit,
    onOpenLogin: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var followings by remember { mutableStateOf<List<Following>>(emptyList()) }
    var recentUpMids by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedUpMid by remember { mutableStateOf<Long?>(null) } // null = 全部動態
    var nextOffset by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val loggedIn = BiliClient.cookies.hasSessData()

    fun loadFollowings() {
        if (!loggedIn || account.mid <= 0L) return
        scope.launch {
            val recent = runCatching { BiliApi.dynamicRecentUpdateUpMids() }.getOrDefault(emptySet())
            recentUpMids = recent
            runCatching { BiliApi.followings(vmid = account.mid, pn = 1, ps = 50) }
                .onSuccess { list ->
                    // Put UPs with fresh updates at the front of the filter bar
                    followings = list.sortedByDescending { if (it.mid in recent) 1 else 0 }
                }
        }
    }

    fun load(reset: Boolean, targetMid: Long? = selectedUpMid) {
        if (!loggedIn) return
        if (reset) {
            loading = true
            errorMsg = null
            if (targetMid != null && targetMid in recentUpMids) {
                recentUpMids = recentUpMids - targetMid
                scope.launch { runCatching { BiliApi.consumeDynamicRecentUpdate(targetMid) } }
            }
        } else {
            if (loadingMore || loading || nextOffset.isNullOrBlank()) return
            loadingMore = true
        }
        scope.launch {
            runCatching {
                if (targetMid == null) {
                    BiliApi.dynamicAllVideo(offset = if (reset) null else nextOffset)
                } else {
                    BiliApi.dynamicSpaceVideo(hostMid = targetMid, offset = if (reset) null else nextOffset)
                }
            }.onSuccess { res ->
                items = if (reset) res.items else (items + res.items).distinctBy { it.stableKey() }
                nextOffset = res.nextOffset
                if (reset && res.items.isNotEmpty()) onCoverFocused(res.items.first().coverUrl)
            }.onFailure { err ->
                if (reset) errorMsg = err.message ?: "動態載入失敗"
            }
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(loggedIn, account.mid) {
        if (loggedIn) {
            loadFollowings()
        }
    }

    LaunchedEffect(loggedIn, selectedUpMid) {
        if (loggedIn) load(reset = true, targetMid = selectedUpMid)
    }

    if (!loggedIn) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 108.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    text = "動態更新",
                    style = GlassType.LargeTitle,
                )
                GlassIconButton(onClick = {
                    loadFollowings()
                    load(reset = true, targetMid = selectedUpMid)
                }) { tint ->
                    GlassGlyph(GlassIcon.Refresh, tint, size = 18.dp)
                }
            }
            EmptyGlassPrompt(
                title = "登入 Bilibili 以查看關注 UP 主動態",
                actionLabel = "掃碼登入",
                onAction = onOpenLogin,
            )
        }
    } else {
        BiliGlassBackdropHost(
            modifier = Modifier.fillMaxSize(),
            backdrop = {
                VideoGridBody(
                    items = items,
                    loading = loading,
                    errorMsg = errorMsg,
                    emptyText = if (selectedUpMid != null) "此 UP 主暫無新動態影片" else "暫無新動態影片",
                    onRetry = { load(reset = true, targetMid = selectedUpMid) },
                    onLoadMore = { load(reset = false, targetMid = selectedUpMid) },
                    onPlayVideo = onPlayVideo,
                    onCoverFocused = onCoverFocused,
                    topPadding = 112.dp,
                )
            },
            overlay = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 108.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val selectedName = selectedUpMid?.let { mid -> followings.firstOrNull { it.mid == mid }?.name }
                        BiliGlassBackdropBox(
                            corner = 999.dp,
                            blurRadius = 24.dp,
                            shadowElevation = 6.dp,
                        ) {
                            BasicText(
                                text = if (selectedName != null) "動態 · $selectedName" else "動態更新",
                                style = GlassType.Title,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            )
                        }
                        GlassIconButton(onClick = {
                            loadFollowings()
                            load(reset = true, targetMid = selectedUpMid)
                        }) { tint ->
                            GlassGlyph(GlassIcon.Refresh, tint, size = 18.dp)
                        }
                    }
                    // Horizontal Liquid Glass UP Account Filter Strip floating over video grid
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(start = 108.dp, bottom = 12.dp, end = 2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item(key = "all_ups") {
                            GlassPillButton(
                                text = "全部 UP 主",
                                selected = selectedUpMid == null,
                                accentColor = GlassPalette.Accent,
                                onClick = {
                                    if (selectedUpMid != null) selectedUpMid = null
                                    else load(reset = true, targetMid = null)
                                },
                            )
                        }
                        items(followings, key = { it.mid }) { up ->
                            val hasNew = up.mid in recentUpMids
                            GlassPillButton(
                                text = up.name,
                                selected = selectedUpMid == up.mid,
                                accentColor = if (hasNew) GlassPalette.BiliPink else GlassPalette.Accent,
                                leadingIcon = { _ ->
                                    Box(modifier = Modifier.size(20.dp)) {
                                        if (!up.avatarUrl.isNullOrBlank()) {
                                            BiliAsyncImage(
                                                url = up.avatarUrl,
                                                resizeSuffix = "@64w_64h_1c.webp",
                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxSize().clip(CircleShape).background(GlassPalette.FillStrong),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                GlassGlyph(GlassIcon.Person, GlassPalette.Label, size = 12.dp)
                                            }
                                        }
                                        if (hasNew) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .align(Alignment.TopEnd)
                                                    .clip(CircleShape)
                                                    .background(GlassPalette.BiliPink),
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    if (selectedUpMid != up.mid) selectedUpMid = up.mid
                                    else load(reset = true, targetMid = up.mid)
                                },
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun rememberResponsiveColumns(tvDefault: Int = 4): Int {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 600 -> (tvDefault - 2).coerceAtLeast(2)
        widthDp < 840 -> (tvDefault - 1).coerceAtLeast(3)
        else -> tvDefault
    }
}

@Composable
fun BangumiPage(
    account: AccountSummary,
    onPlayEpisode: (seasonId: Long, ep: BangumiEpisode, seasonTitle: String, startPosSec: Int) -> Unit,
    onCoverFocused: (String?) -> Unit,
    contentFirstFocusRequester: FocusRequester = remember { FocusRequester() },
    leftExitRequester: FocusRequester? = null,
) {
    val scope = rememberCoroutineScope()
    val cols = rememberResponsiveColumns(tvDefault = 5)
    val gridState = rememberLazyGridState()
    val firstTabRequester = remember { FocusRequester() }
    var tab by remember { mutableIntStateOf(0) } // 0=番劇 1=影視 2=我的追番
    var seasons by remember { mutableStateOf<List<BangumiSeason>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var selectedDetail by remember { mutableStateOf<BangumiSeasonDetail?>(null) }
    var detailFollowed by remember { mutableStateOf(false) }
    var loadingDetail by remember { mutableStateOf(false) }

    fun loadTab() {
        loading = true
        errorMsg = null
        scope.launch {
            runCatching {
                when (tab) {
                    0 -> BiliApi.pgcBangumiPage(null).items
                    1 -> BiliApi.pgcCinemaTabPage(null).items
                    else -> {
                        if (account.isLogin && account.mid > 0L) {
                            BiliApi.bangumiFollowList(vmid = account.mid, type = 1, pn = 1, ps = 24).items
                        } else {
                            emptyList()
                        }
                    }
                }
            }.onSuccess { list ->
                seasons = list
                if (list.isNotEmpty()) onCoverFocused(list.first().coverUrl)
            }.onFailure { err ->
                errorMsg = err.message ?: "載入番劇失敗"
            }
            loading = false
        }
    }

    LaunchedEffect(tab, account.mid) {
        loadTab()
    }

    val detailOpen = selectedDetail != null
    val firstCardAttached = seasons.isNotEmpty() && gridState.firstVisibleItemIndex == 0
    TvOverlayHost(
        overlayVisible = detailOpen,
        onDismissOverlay = { selectedDetail = null },
        content = {
        BiliGlassBackdropHost(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties {
                    canFocus = false
                    onEnter = { if (detailOpen) cancelFocusChange() }
                }
                .focusGroup(),
            backdrop = {
                when {
                    loading && seasons.isEmpty() -> CenteredStatusText("正在載入番劇...")
                    errorMsg != null && seasons.isEmpty() -> EmptyGlassPrompt(errorMsg!!, "重試") { loadTab() }
                    seasons.isEmpty() -> CenteredStatusText(if (tab == 2 && !account.isLogin) "請先登入以查看追番列表" else "暫無番劇內容")
                    else -> {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(cols),
                            contentPadding = PaddingValues(top = 64.dp, bottom = 28.dp, start = 108.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(seasons, key = { idx, s -> "pgc_${s.seasonId}_$idx" }) { idx, season ->
                                val cardRequester = remember(season.seasonId, idx) { FocusRequester() }
                                val col = idx % cols
                                val isLeftEdge = col == 0
                                val isRightEdge = col == cols - 1 || idx == seasons.lastIndex
                                val isTopRow = idx < cols
                                val isBottomRow = idx + cols >= seasons.size
                                GlassBangumiCard(
                                    season = season,
                                    onFocused = onCoverFocused,
                                    onClick = {
                                        loadingDetail = true
                                        scope.launch {
                                            runCatching { BiliApi.bangumiSeasonDetail(season.seasonId) }
                                                .onSuccess {
                                                    selectedDetail = it
                                                    detailFollowed = it.isFollowed == true
                                                }
                                            loadingDetail = false
                                        }
                                    },
                                    modifier = Modifier
                                        .then(if (idx == 0 && firstCardAttached) Modifier.focusRequester(contentFirstFocusRequester) else Modifier)
                                        .tvFocusAnchor(cardRequester)
                                        .focusProperties {
                                            if (isLeftEdge && leftExitRequester != null) left = leftExitRequester
                                            if (isRightEdge) right = FocusRequester.Cancel
                                            if (isTopRow) up = firstTabRequester
                                            if (isBottomRow) down = FocusRequester.Cancel
                                        },
                                )
                            }
                        }
                    }
                }
            },
            overlay = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(start = 108.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BiliGlassBackdropBox(
                        corner = 999.dp,
                        blurRadius = 24.dp,
                        shadowElevation = 6.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf("番劇推薦", "電影 / 紀錄片", "我的追番").forEachIndexed { idx, label ->
                                LightweightCapsuleTab(
                                    text = label,
                                    selected = tab == idx,
                                    onClick = { tab = idx },
                                    modifier = Modifier
                                        .then(if (idx == 0) Modifier.focusRequester(firstTabRequester) else Modifier)
                                        .then(if (idx == 0 && !firstCardAttached) Modifier.focusRequester(contentFirstFocusRequester) else Modifier)
                                        .focusProperties {
                                            up = FocusRequester.Cancel
                                            if (idx == 0 && leftExitRequester != null) left = leftExitRequester
                                            if (idx == 0 && firstCardAttached) down = contentFirstFocusRequester
                                            else if (seasons.isEmpty() && errorMsg == null) down = FocusRequester.Cancel
                                        },
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier.tvFocusGroup(
                            boundary = TvFocusBoundary(
                                trapUp = true,
                                trapRight = true,
                                trapDown = seasons.isEmpty() && errorMsg == null,
                            ),
                        ),
                    ) {
                        GlassIconButton(onClick = { loadTab() }) { tint ->
                            GlassGlyph(GlassIcon.Refresh, tint, size = 18.dp)
                        }
                    }
                }
            },
        )

        // Slide-over Liquid Glass Episode Picker (hosted by TvOverlayHost for deterministic focus trap & restore)
        },
        overlay = { initialFocus ->
            val detail = selectedDetail
            if (detail != null) {
                val followFocus = remember { FocusRequester() }
                val closeFocus = remember { FocusRequester() }
                val firstEpFocus = initialFocus
                val hasEpisodes = detail.episodes.isNotEmpty()
                val topAnchorFocus = if (account.isLogin) followFocus else closeFocus

                LaunchedEffect(detail.seasonId, hasEpisodes) {
                    withFrameNanos { }
                    withFrameNanos { }
                    val ok = runCatching {
                        if (hasEpisodes) firstEpFocus.requestFocus() else topAnchorFocus.requestFocus()
                        true
                    }.getOrDefault(false)
                    if (!ok) {
                        kotlinx.coroutines.delay(32L)
                        runCatching {
                            if (hasEpisodes) firstEpFocus.requestFocus() else topAnchorFocus.requestFocus()
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x66000000)),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    BiliGlassBackdropBox(
                        corner = 26.dp,
                        blurRadius = 26.dp,
                        shadowElevation = 20.dp,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(440.dp)
                            .padding(16.dp)
                            .tvFocusGroup(TvFocusBoundary.All),
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText(
                                    text = detail.title,
                                    style = GlassType.Title,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(12.dp))
                                if (account.isLogin) {
                                    GlassPillButton(
                                        text = if (detailFollowed) "已追番" else "追番",
                                        selected = detailFollowed,
                                        accentColor = GlassPalette.BiliPink,
                                        onClick = {
                                            scope.launch {
                                                runCatching {
                                                    if (detailFollowed) BiliApi.pgcFollowDel(detail.seasonId)
                                                    else BiliApi.pgcFollowAdd(detail.seasonId)
                                                }.onSuccess { detailFollowed = !detailFollowed }
                                            }
                                        },
                                        modifier = Modifier
                                            .focusRequester(followFocus)
                                            .focusProperties {
                                                up = FocusRequester.Cancel
                                                left = FocusRequester.Cancel
                                                right = closeFocus
                                                down = if (hasEpisodes) firstEpFocus else FocusRequester.Cancel
                                            },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                GlassPillButton(
                                    text = "關閉",
                                    onClick = { selectedDetail = null },
                                    modifier = Modifier
                                        .focusRequester(closeFocus)
                                        .focusProperties {
                                            up = FocusRequester.Cancel
                                            right = FocusRequester.Cancel
                                            left = if (account.isLogin) followFocus else FocusRequester.Cancel
                                            down = if (hasEpisodes) firstEpFocus else FocusRequester.Cancel
                                        },
                                )
                            }
                            detail.evaluate?.takeIf { it.isNotBlank() }?.let { desc ->
                                Spacer(Modifier.height(8.dp))
                                BasicText(
                                    text = desc,
                                    style = GlassType.Callout,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            BasicText("選集 (${detail.episodes.size})", style = GlassType.Headline)
                            Spacer(Modifier.height(10.dp))
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .tvFocusGroup(TvFocusBoundary.All),
                            ) {
                                itemsIndexed(detail.episodes, key = { _, ep -> ep.epId }) { idx, ep ->
                                    val epLabel = buildString {
                                        append(ep.title)
                                        if (ep.longTitle.isNotBlank()) append(" · ${ep.longTitle}")
                                    }
                                    val isLast = idx == detail.episodes.lastIndex
                                    GlassPillButton(
                                        text = epLabel,
                                        trailingText = ep.badge,
                                        selected = detail.progressLastEpId == ep.epId,
                                        accentColor = GlassPalette.BiliPink,
                                        onClick = {
                                            val resumeSec = if (detail.progressLastEpId == ep.epId) {
                                                (detail.progressLastTimeSec ?: 0L).toInt().coerceAtLeast(0)
                                            } else 0
                                            selectedDetail = null
                                            onPlayEpisode(detail.seasonId, ep, detail.title, resumeSec)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (idx == 0) Modifier.focusRequester(firstEpFocus) else Modifier)
                                            .focusProperties {
                                                left = FocusRequester.Cancel
                                                right = FocusRequester.Cancel
                                                if (idx == 0) up = topAnchorFocus
                                                if (isLast) down = FocusRequester.Cancel
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (loadingDetail) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GlassBadge("正在讀取劇集列表...", bgColor = GlassPalette.GlassDeep)
                }
            }
        },
    )
}

@Composable
fun LiveFeedPage(
    onPlayLive: (LiveRoomCard) -> Unit,
    onCoverFocused: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) } // 0=推薦直播 1=關注直播
    var rooms by remember { mutableStateOf<List<LiveRoomCard>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun load() {
        loading = true
        errorMsg = null
        scope.launch {
            runCatching {
                if (tab == 0) BiliApi.liveRecommend(page = 1)
                else BiliApi.liveFollowing(page = 1, pageSize = 24).items
            }.onSuccess { list ->
                rooms = list
                list.firstOrNull()?.let { onCoverFocused(it.coverUrl.ifBlank { it.keyframe }) }
            }.onFailure { err ->
                errorMsg = err.message ?: "直播載入失敗"
            }
            loading = false
        }
    }

    LaunchedEffect(tab) { load() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 108.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlassSegmentedBar {
                GlassPillButton(text = "熱門直播", selected = tab == 0, onClick = { tab = 0 })
                GlassPillButton(text = "我的關注", selected = tab == 1, onClick = { tab = 1 })
            }
            GlassIconButton(onClick = { load() }) { tint ->
                GlassGlyph(GlassIcon.Refresh, tint, size = 18.dp)
            }
        }
        when {
            loading && rooms.isEmpty() -> CenteredStatusText("正在載入直播間...")
            errorMsg != null && rooms.isEmpty() -> EmptyGlassPrompt(errorMsg!!, "重試") { load() }
            rooms.isEmpty() -> CenteredStatusText("暫無直播間")
            else -> {
                val liveCols = rememberResponsiveColumns(tvDefault = 4)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(liveCols),
                    contentPadding = PaddingValues(start = 108.dp, top = 4.dp, end = 4.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(rooms, key = { idx, r -> "live_${r.roomId}_$idx" }) { _, room ->
                        GlassLiveCard(room = room, onClick = { onPlayLive(room) }, onFocused = onCoverFocused)
                    }
                }
            }
        }
    }
}

@Composable
fun SearchPage(
    onPlayVideo: (VideoCard) -> Unit,
    onPlayEpisode: (seasonId: Long, ep: BangumiEpisode, seasonTitle: String, startPosSec: Int) -> Unit,
    onPlayLive: (LiveRoomCard) -> Unit,
    onCoverFocused: (String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val gridCols = rememberResponsiveColumns(tvDefault = 4)
    val pgcCols = rememberResponsiveColumns(tvDefault = 5)
    var query by remember { mutableStateOf("") }
    var searchTab by remember { mutableIntStateOf(0) } // 0=影片 1=番劇 2=直播 3=UP主
    var hotWords by remember { mutableStateOf<List<String>>(emptyList()) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var results by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var bangumiResults by remember { mutableStateOf<List<BangumiSeason>>(emptyList()) }
    var liveResults by remember { mutableStateOf<List<LiveRoomCard>>(emptyList()) }
    var userResults by remember { mutableStateOf<List<Following>>(emptyList()) }
    var selectedBangumi by remember { mutableStateOf<BangumiSeasonDetail?>(null) }
    var selectedUser by remember { mutableStateOf<Following?>(null) }
    var selectedUserVideos by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var activeQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        runCatching { BiliApi.searchHot(limit = 12) }.onSuccess { hotWords = it }
    }

    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.length in 1..24 && trimmed != activeQuery) {
            kotlinx.coroutines.delay(260L)
            runCatching { BiliApi.searchSuggest(trimmed) }
                .onSuccess { suggestions = it.take(8) }
        } else {
            suggestions = emptyList()
        }
    }

    fun executeSearch(kw: String, reset: Boolean, tabOverride: Int = searchTab) {
        val clean = kw.trim()
        if (clean.isEmpty()) return

        // Direct BV / AV quick jump!
        val bvMatch = Regex("(?i)\\b(BV1[0-9A-Za-z]{9})\\b").find(clean)
        if (reset && bvMatch != null) {
            val bv = bvMatch.groupValues[1]
            onPlayVideo(VideoCard(bvid = bv, cid = null, title = bv, coverUrl = "", durationSec = 0, ownerName = "", ownerFace = null, view = null, danmaku = null, pubDate = null, pubDateText = null))
            return
        }
        val avMatch = Regex("(?i)^av(\\d+)$").find(clean)
        if (reset && avMatch != null) {
            val aidVal = avMatch.groupValues[1].toLongOrNull() ?: 0L
            if (aidVal > 0L) {
                onPlayVideo(VideoCard(bvid = "", cid = null, aid = aidVal, title = "av$aidVal", coverUrl = "", durationSec = 0, ownerName = "", ownerFace = null, view = null, danmaku = null, pubDate = null, pubDateText = null))
                return
            }
        }

        val targetPage = if (reset) 1 else page + 1
        activeQuery = clean
        query = clean
        suggestions = emptyList()
        if (reset) {
            loading = true
            errorMsg = null
        }
        scope.launch {
            runCatching {
                when (tabOverride) {
                    0 -> {
                        val res = BiliApi.searchVideo(keyword = clean, page = targetPage)
                        results = if (reset) res.items else (results + res.items).distinctBy { it.stableKey() }
                        if (reset && res.items.isNotEmpty()) onCoverFocused(res.items.first().coverUrl)
                    }
                    1 -> {
                        val res = BiliApi.searchMediaBangumi(keyword = clean, page = targetPage)
                        bangumiResults = if (reset) res.items else (bangumiResults + res.items).distinctBy { it.seasonId }
                        if (reset && res.items.isNotEmpty()) onCoverFocused(res.items.first().coverUrl)
                    }
                    2 -> {
                        val res = BiliApi.searchLiveRoom(keyword = clean, page = targetPage)
                        liveResults = if (reset) res.items else (liveResults + res.items).distinctBy { it.roomId }
                        if (reset && res.items.isNotEmpty()) onCoverFocused(res.items.first().coverUrl)
                    }
                    else -> {
                        val res = BiliApi.searchUser(keyword = clean, page = targetPage)
                        userResults = if (reset) res.items else (userResults + res.items).distinctBy { it.mid }
                    }
                }
            }.onSuccess {
                page = targetPage
            }.onFailure { err ->
                if (reset) errorMsg = err.message ?: "搜尋失敗"
            }
            loading = false
        }
    }

    val searchOverlayOpen = selectedBangumi != null || selectedUser != null
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .focusProperties {
                    canFocus = false
                    onEnter = { if (searchOverlayOpen) cancelFocusChange() }
                }
                .focusGroup(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 108.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .liquidGlassSurface(corner = 999.dp, fillColor = GlassPalette.Glass)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        BasicText("輸入關鍵字、BV / av 號直接跳轉播放...", style = GlassType.Body.copy(color = GlassPalette.TertiaryLabel))
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = GlassType.Body.copy(color = GlassPalette.Label),
                        cursorBrush = SolidColor(GlassPalette.Accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { executeSearch(query, reset = true) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                GlassPillButton(
                    text = "搜尋",
                    accentColor = GlassPalette.Accent,
                    selected = true,
                    leadingIcon = { tint -> GlassGlyph(GlassIcon.Search, tint, size = 15.dp) },
                    onClick = { executeSearch(query, reset = true) },
                )
                GlassPillButton(
                    text = "杜比測試",
                    accentColor = GlassPalette.DolbyGold,
                    selected = activeQuery == "杜比全景声",
                    leadingIcon = { tint -> GlassGlyph(GlassIcon.Dolby, tint, size = 15.dp) },
                    onClick = {
                        searchTab = 0
                        executeSearch("杜比全景声", reset = true, tabOverride = 0)
                    },
                )
            }

            // Multi-category search tabs
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 108.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassSegmentedBar {
                    listOf("影片", "番劇", "直播", "UP 主").forEachIndexed { idx, label ->
                        GlassPillButton(
                            text = label,
                            selected = searchTab == idx,
                            onClick = {
                                if (searchTab != idx) {
                                    searchTab = idx
                                    if (activeQuery.isNotBlank()) executeSearch(activeQuery, reset = true, tabOverride = idx)
                                }
                            },
                        )
                    }
                }
            }

            val chipWords = if (suggestions.isNotEmpty()) suggestions else hotWords
            if (chipWords.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(start = 108.dp, bottom = 12.dp),
                ) {
                    items(chipWords) { word ->
                        GlassPillButton(
                            text = word,
                            selected = activeQuery == word,
                            onClick = { executeSearch(word, reset = true) },
                        )
                    }
                }
            }

            if (activeQuery.isEmpty()) {
                CenteredStatusText("選擇熱搜詞、輸入關鍵字或直接貼入 BV 號即可播放")
            } else {
                when (searchTab) {
                    0 -> VideoGridBody(
                        items = results,
                        loading = loading,
                        errorMsg = errorMsg,
                        emptyText = "找不到「$activeQuery」相關影片",
                        onRetry = { executeSearch(activeQuery, reset = true) },
                        onLoadMore = { executeSearch(activeQuery, reset = false) },
                        onPlayVideo = onPlayVideo,
                        onCoverFocused = onCoverFocused,
                    )
                    1 -> when {
                        loading && bangumiResults.isEmpty() -> CenteredStatusText("正在搜尋番劇...")
                        bangumiResults.isEmpty() -> CenteredStatusText("找不到「$activeQuery」相關番劇")
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(pgcCols),
                            contentPadding = PaddingValues(start = 108.dp, top = 4.dp, end = 4.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(bangumiResults, key = { idx, s -> "s_pgc_${s.seasonId}_$idx" }) { _, season ->
                                GlassBangumiCard(
                                    season = season,
                                    onFocused = onCoverFocused,
                                    onClick = {
                                        scope.launch {
                                            runCatching { BiliApi.bangumiSeasonDetail(season.seasonId) }
                                                .onSuccess { selectedBangumi = it }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    2 -> when {
                        loading && liveResults.isEmpty() -> CenteredStatusText("正在搜尋直播間...")
                        liveResults.isEmpty() -> CenteredStatusText("找不到「$activeQuery」相關直播")
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(gridCols),
                            contentPadding = PaddingValues(start = 108.dp, top = 4.dp, end = 4.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(liveResults, key = { idx, r -> "s_live_${r.roomId}_$idx" }) { _, room ->
                                GlassLiveCard(room = room, onClick = { onPlayLive(room) }, onFocused = onCoverFocused)
                            }
                        }
                    }
                    else -> when {
                        loading && userResults.isEmpty() -> CenteredStatusText("正在搜尋 UP 主...")
                        userResults.isEmpty() -> CenteredStatusText("找不到「$activeQuery」相關 UP 主")
                        else -> LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(start = 108.dp, bottom = 28.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(userResults, key = { it.mid }) { up ->
                                GlassPillButton(
                                    text = up.name,
                                    trailingText = up.sign?.take(36),
                                    leadingIcon = { _ ->
                                        if (!up.avatarUrl.isNullOrBlank()) {
                                            BiliAsyncImage(
                                                url = up.avatarUrl,
                                                resizeSuffix = "@64w_64h_1c.webp",
                                                modifier = Modifier.size(28.dp).clip(CircleShape),
                                            )
                                        } else {
                                            GlassGlyph(GlassIcon.Person, GlassPalette.Label, size = 18.dp)
                                        }
                                    },
                                    onClick = {
                                        selectedUser = up
                                        selectedUserVideos = emptyList()
                                        scope.launch {
                                            runCatching { BiliApi.dynamicSpaceVideo(hostMid = up.mid, offset = null) }
                                                .onSuccess { selectedUserVideos = it.items }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Slide-over Bangumi episode picker from search (isolated Dialog + focus trap)
        selectedBangumi?.let { detail ->
            Dialog(
                onDismissRequest = { selectedBangumi = null },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                val closeFocus = remember { FocusRequester() }
                val firstEpFocus = remember { FocusRequester() }
                val hasEps = detail.episodes.isNotEmpty()
                LaunchedEffect(detail.seasonId, hasEps) {
                    withFrameNanos { }
                    withFrameNanos { }
                    val ok = runCatching {
                        if (hasEps) firstEpFocus.requestFocus() else closeFocus.requestFocus()
                        true
                    }.getOrDefault(false)
                    if (!ok) {
                        kotlinx.coroutines.delay(32L)
                        runCatching { if (hasEps) firstEpFocus.requestFocus() else closeFocus.requestFocus() }
                    }
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0x99000000)),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    GlassSurface(
                        corner = 24.dp,
                        fillColor = GlassPalette.GlassDeep,
                        modifier = Modifier.fillMaxHeight().width(440.dp).padding(16.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText(detail.title, style = GlassType.Title, maxLines = 2, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(10.dp))
                                GlassPillButton(
                                    text = "關閉",
                                    onClick = { selectedBangumi = null },
                                    modifier = Modifier
                                        .focusRequester(closeFocus)
                                        .focusProperties {
                                            up = FocusRequester.Cancel
                                            left = FocusRequester.Cancel
                                            right = FocusRequester.Cancel
                                            down = if (hasEps) firstEpFocus else FocusRequester.Cancel
                                        },
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.tvFocusGroup(TvFocusBoundary.All),
                            ) {
                                itemsIndexed(detail.episodes, key = { _, ep -> ep.epId }) { idx, ep ->
                                    GlassPillButton(
                                        text = "${ep.title}${if (ep.longTitle.isNotBlank()) " · ${ep.longTitle}" else ""}",
                                        trailingText = ep.badge,
                                        accentColor = GlassPalette.BiliPink,
                                        onClick = {
                                            selectedBangumi = null
                                            onPlayEpisode(detail.seasonId, ep, detail.title, 0)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (idx == 0) Modifier.focusRequester(firstEpFocus) else Modifier)
                                            .focusProperties {
                                                left = FocusRequester.Cancel
                                                right = FocusRequester.Cancel
                                                if (idx == 0) up = closeFocus
                                                if (idx == detail.episodes.lastIndex) down = FocusRequester.Cancel
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Slide-over UP Space video picker from search (isolated Dialog + focus trap)
        selectedUser?.let { up ->
            Dialog(
                onDismissRequest = { selectedUser = null },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                val closeFocus = remember { FocusRequester() }
                val firstVidFocus = remember { FocusRequester() }
                val hasVids = selectedUserVideos.isNotEmpty()
                LaunchedEffect(up.mid, hasVids) {
                    kotlinx.coroutines.delay(60L)
                    runCatching { if (hasVids) firstVidFocus.requestFocus() else closeFocus.requestFocus() }
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0x99000000)),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    GlassSurface(
                        corner = 24.dp,
                        fillColor = GlassPalette.GlassDeep,
                        modifier = Modifier.fillMaxHeight().width(480.dp).padding(16.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                BasicText("${up.name} · 投稿影片", style = GlassType.Title, maxLines = 1, modifier = Modifier.weight(1f))
                                GlassPillButton(
                                    text = "關閉",
                                    onClick = { selectedUser = null },
                                    modifier = Modifier
                                        .focusRequester(closeFocus)
                                        .focusProperties {
                                            this.up = FocusRequester.Cancel
                                            left = FocusRequester.Cancel
                                            right = FocusRequester.Cancel
                                            down = if (hasVids) firstVidFocus else FocusRequester.Cancel
                                        },
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            if (!hasVids) {
                                CenteredStatusText("正在載入 UP 主影片...")
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(selectedUserVideos, key = { _, card -> card.stableKey() }) { idx, card ->
                                        GlassPillButton(
                                            text = card.title,
                                            trailingText = formatDurationSec(card.durationSec),
                                            onClick = {
                                                selectedUser = null
                                                onPlayVideo(card)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (idx == 0) Modifier.focusRequester(firstVidFocus) else Modifier)
                                                .focusProperties {
                                                    left = FocusRequester.Cancel
                                                    right = FocusRequester.Cancel
                                                    if (idx == 0) this.up = closeFocus
                                                    if (idx == selectedUserVideos.lastIndex) down = FocusRequester.Cancel
                                                },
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
}

@Composable
fun MyLibraryPage(
    account: AccountSummary,
    onPlayVideo: (VideoCard) -> Unit,
    onCoverFocused: (String?) -> Unit,
    onOpenLogin: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) } // 0=歷史記錄 1=稍後再看 2=收藏夾
    var videos by remember { mutableStateOf<List<VideoCard>>(emptyList()) }
    var favFolders by remember { mutableStateOf<List<FavFolder>>(emptyList()) }
    var activeFavId by remember { mutableStateOf<Long?>(null) }
    var histCursor by remember { mutableStateOf<BiliApi.HistoryCursor?>(null) }
    var favPage by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun loadLibrary(reset: Boolean = true) {
        if (!account.isLogin) return
        if (reset) {
            loading = true
            errorMsg = null
        } else {
            if (loadingMore || loading) return
            if (tab == 1) return
            if (tab == 0 && histCursor == null) return
            loadingMore = true
        }
        scope.launch {
            runCatching {
                when (tab) {
                    0 -> {
                        val c = if (reset) null else histCursor
                        val page = BiliApi.historyCursor(
                            max = c?.max ?: 0L,
                            business = c?.business,
                            viewAt = c?.viewAt ?: 0L,
                            ps = 24,
                        )
                        histCursor = page.cursor
                        page.items.mapNotNull { (it as? HistoryEntry.Video)?.card }
                    }
                    1 -> BiliApi.toViewList()
                    else -> {
                        val folders = favFolders.ifEmpty {
                            if (account.mid > 0L) BiliApi.favFolders(account.mid) else emptyList()
                        }
                        favFolders = folders
                        val fid = activeFavId ?: folders.firstOrNull()?.mediaId
                        activeFavId = fid
                        val targetPn = if (reset) 1 else favPage + 1
                        val res = if (fid != null) BiliApi.favFolderResources(mediaId = fid, pn = targetPn, ps = 24).items else emptyList()
                        if (res.isNotEmpty()) favPage = targetPn
                        res
                    }
                }
            }.onSuccess { list ->
                videos = if (reset) list else (videos + list).distinctBy { it.stableKey() }
                if (reset && list.isNotEmpty()) onCoverFocused(list.first().coverUrl)
            }.onFailure { err ->
                if (reset) errorMsg = err.message ?: "載入失敗"
            }
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(tab, activeFavId, account.isLogin, account.mid) {
        histCursor = null
        favPage = 1
        loadLibrary(reset = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Liquid Glass Account Header Card
        GlassSurface(
            corner = 20.dp,
            fillColor = GlassPalette.Glass,
            modifier = Modifier.fillMaxWidth().padding(start = 108.dp, bottom = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!account.face.isNullOrBlank()) {
                    BiliAsyncImage(
                        url = account.face,
                        resizeSuffix = "@120w_120h_1c.webp",
                        modifier = Modifier.size(48.dp).clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(GlassPalette.FillStrong),
                        contentAlignment = Alignment.Center,
                    ) {
                        GlassGlyph(GlassIcon.Person, GlassPalette.Label, size = 24.dp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BasicText(
                            text = if (account.isLogin) account.uname.ifBlank { "Bilibili 用戶" } else "未登入",
                            style = GlassType.Title,
                        )
                        if (account.isLogin && account.level > 0) {
                            GlassBadge("LV${account.level}", bgColor = GlassPalette.FillStrong)
                        }
                        if (account.vipLabel.isNotBlank()) {
                            GlassBadge(account.vipLabel, bgColor = GlassPalette.BiliPink.copy(alpha = 0.85f))
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = if (account.isLogin) "已同步播放記錄、收藏夾與大會員杜比全景聲權限" else "掃碼登入以啟用 4K、杜比全景聲及雲端同步",
                        style = GlassType.Callout,
                    )
                }
                GlassPillButton(
                    text = if (account.isLogin) "切換帳號" else "掃碼登入",
                    accentColor = GlassPalette.BiliPink,
                    selected = !account.isLogin,
                    onClick = onOpenLogin,
                )
            }
        }

        if (!account.isLogin) {
            EmptyGlassPrompt("登入後可瀏覽歷史記錄、稍後再看與收藏夾", "立即掃碼登入", onOpenLogin)
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 108.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GlassSegmentedBar {
                GlassPillButton(text = "歷史記錄", selected = tab == 0, onClick = { tab = 0 })
                GlassPillButton(text = "稍後再看", selected = tab == 1, onClick = { tab = 1 })
                GlassPillButton(text = "我的收藏", selected = tab == 2, onClick = { tab = 2 })
            }
            GlassIconButton(onClick = { loadLibrary() }) { tint ->
                GlassGlyph(GlassIcon.Refresh, tint, size = 18.dp)
            }
        }

        if (tab == 2 && favFolders.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(start = 108.dp, bottom = 10.dp),
            ) {
                items(favFolders, key = { it.mediaId }) { folder ->
                    GlassPillButton(
                        text = folder.title,
                        trailingText = "${folder.mediaCount}",
                        selected = activeFavId == folder.mediaId,
                        onClick = { activeFavId = folder.mediaId },
                    )
                }
            }
        }

        VideoGridBody(
            items = videos,
            loading = loading,
            errorMsg = errorMsg,
            emptyText = "此分類暫無影片",
            onRetry = { loadLibrary(reset = true) },
            onLoadMore = { loadLibrary(reset = false) },
            onPlayVideo = onPlayVideo,
            onCoverFocused = onCoverFocused,
        )
    }
}

@Composable
fun SettingsPage(
    ambientEnabled: Boolean,
    onAmbientChanged: (Boolean) -> Unit,
    visualStyle: GlassVisualStyle,
    onVisualStyleChanged: (GlassVisualStyle) -> Unit,
    themeMode: GlassThemeMode,
    onThemeModeChanged: (GlassThemeMode) -> Unit,
    glassThemeStyle: BiliGlassThemeStyle = BiliGlassThemeStyle.LIQUID_LIGHT,
    onGlassThemeStyleChanged: (BiliGlassThemeStyle) -> Unit = {},
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    checkingUpdate: Boolean = false,
    updateStatusText: String? = null,
    onCheckUpdate: () -> Unit = {},
) {
    val context = LocalContext.current
    val deviceSnap = remember { DeviceProfileEngine.getSnapshot(context) }
    val chip = remember { ChipsetProfile.probe(context, forceRefresh = true) }
    val caps = remember { AerialDolbyRenderersFactory.probeCapabilities(context) }
    var hdrProfile by remember { mutableStateOf(HdrCompatEngine.peekCachedProfile() ?: HdrDeviceProfile.SafeSdrFallback) }
    LaunchedEffect(Unit) {
        hdrProfile = HdrCompatEngine.probeOnce(context)
    }
    var dolbyMode by remember { mutableStateOf(AerialPrefs.getDolbyDecoderMode(context)) }
    var dvPolicy by remember { mutableStateOf(AerialPrefs.getDolbyVisionPolicy(context)) }
    var prefAudio by remember { mutableIntStateOf(AerialPrefs.preferredAudioId()) }
    var prefQn by remember { mutableIntStateOf(AerialPrefs.preferredQn()) }
    var prefCodec by remember { mutableStateOf(AerialPrefs.getPreferredCodecMode(context)) }
    var danmakuOn by remember { mutableStateOf(AerialPrefs.danmakuEnabled()) }
    var dmOpacity by remember { mutableStateOf(AerialPrefs.getDanmakuOpacity(context)) }
    var dmFontSp by remember { mutableStateOf(AerialPrefs.getDanmakuFontSizeSp(context)) }
    var wsolaOn by remember { mutableStateOf(AerialPrefs.isWsolaEnabled(context)) }
    var autoNext by remember { mutableStateOf(AerialPrefs.isAutoPlayNextEnabled(context)) }
    var singleLoop by remember { mutableStateOf(AerialPrefs.isSingleLoopEnabled(context)) }
    var matchFps by remember { mutableStateOf(AerialPrefs.isMatchFrameRateEnabled(context)) }
    var cacheMbText by remember { mutableStateOf(String.format(java.util.Locale.US, "%.1f MB", BiliImageCache.cacheUsageMb())) }

    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()
    val labelColor = LocalBiliGlassVisualConfig.current.m3Tonal.onSurfaceVariant
    val isExpressive = glassThemeStyle.isGapps
    val cardGap = if (isExpressive) 2.dp else 14.dp

    TvScrollableSettingsColumn(
        scrollState = scrollState,
        contentPadding = PaddingValues(start = 108.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(cardGap),
        boundary = TvFocusBoundary(trapUp = true, trapDown = true, trapRight = true),
        modifier = Modifier.fillMaxSize(),
    ) {
        BasicText("設定 · BiliGlass 全晶片版", style = GlassType.LargeTitle)

        // Universal Multi-Chip Hardware, DeviceTier & HDR/Dolby Diagnostics Card
        GlassSurface(
            corner = 20.dp,
            fillColor = GlassPalette.Glass,
            accentBorder = if (caps.canDecodeDolbyAtmos) GlassPalette.DolbyGold else GlassPalette.Accent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val hdrTierLabel = when (hdrProfile.capabilityTier) {
                DisplayHdrCapabilityTier.DUAL_DOLBY_VISION -> "雙杜比就緒 (DV)"
                DisplayHdrCapabilityTier.HDR10_ONLY -> "HDR10 / HLG（DV P8 自動轉 HEVC Main10）"
                DisplayHdrCapabilityTier.SDR_ONLY -> "SDR 直出"
            }
            val liveVisualCfg = LocalBiliGlassVisualConfig.current
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassGlyph(GlassIcon.Dolby, GlassPalette.DolbyGold, size = 22.dp)
                    BasicText("晶片硬件能力與杜比引擎檢測", style = GlassType.Title)
                    Spacer(Modifier.weight(1f))
                    GlassBadge(
                        text = deviceSnap.tier.labelHk,
                        bgColor = GlassPalette.FillStrong,
                        textColor = GlassPalette.Accent,
                    )
                    GlassBadge(
                        text = if (caps.canDecodeDolbyAtmos) "杜比已就緒" else "標準音訊",
                        bgColor = if (caps.canDecodeDolbyAtmos) GlassPalette.DolbyBg else GlassPalette.FillStrong,
                        textColor = if (caps.canDecodeDolbyAtmos) GlassPalette.DolbyGold else GlassPalette.Label,
                        borderColor = if (caps.canDecodeDolbyAtmos) GlassPalette.DolbyGold else null,
                    )
                }
                BasicText(
                    text = buildString {
                        append("識別機型：${deviceSnap.manufacturer} ${deviceSnap.model} · SoC：${deviceSnap.socModel} (${deviceSnap.totalRamMb} MB)\n")
                        append("分級：${deviceSnap.tier.name} · 顯示 HDR：$hdrTierLabel\n")
                        append("視覺管線：${liveVisualCfg.effectiveTier.name} (API ${android.os.Build.VERSION.SDK_INT}) · Backdrop=${if (liveVisualCfg.effectiveTier == RenderEffectTier.REALTIME_GLASS && android.os.Build.VERSION.SDK_INT >= 33) "ON" else "OFF"}\n")
                        append(chip.hardwareSummaryHk)
                        append("\n系統 E-AC-3 解碼：${caps.systemEac3CodecName ?: "無"} · 內置 FFmpeg：${if (caps.ffmpegSupportsEac3) "可用 (${chip.primaryAbi})" else "不可用"}")
                    },
                    style = GlassType.Callout,
                )
            }
        }

        // Group 1: 外觀與視覺
        SettingsSectionHeader("外觀與視覺", "主題風格、動態背景與視覺管線")
        SettingsCard(
            title = "視覺主題與明暗",
            subtitle = "支援「液態玻璃 · 淺色 / 深色」與「GM3 Expressive 純實底零模糊連體圓角卡片」",
            groupIndex = 0,
            groupCount = 1,
            onFocused = { scrollScope.launch { scrollState.animateScrollTo(0) } },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("視覺主題", style = GlassType.Caption.copy(color = labelColor))
                    BiliGlassThemeStyle.entries.forEach { st ->
                        GlassPillButton(
                            text = st.labelHk,
                            selected = glassThemeStyle == st,
                            accentColor = GlassPalette.Accent,
                            onClick = {
                                AerialPrefs.setBiliGlassThemeStyle(context, st)
                                onGlassThemeStyleChanged(st)
                            },
                            modifier = Modifier.focusProperties {
                                up = FocusRequester.Cancel
                            },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("明暗細節", style = GlassType.Caption.copy(color = labelColor))
                    GlassThemeMode.entries.forEach { tm ->
                        GlassPillButton(
                            text = tm.labelHk,
                            selected = themeMode == tm,
                            accentColor = GlassPalette.Accent,
                            onClick = {
                                AerialPrefs.setThemeMode(context, tm)
                                onThemeModeChanged(tm)
                            },
                        )
                    }
                    GlassPillButton(
                        text = if (ambientEnabled && visualStyle == GlassVisualStyle.LIQUID_GLASS) "動態背景：開" else "動態背景：關",
                        selected = ambientEnabled && visualStyle == GlassVisualStyle.LIQUID_GLASS,
                        accentColor = GlassPalette.Accent,
                        onClick = {
                            val next = !ambientEnabled
                            AerialPrefs.setAmbientBackdropEnabled(context, next)
                            onAmbientChanged(next)
                        },
                    )
                }
            }
        }

        // Group 2: 播放與音訊解碼
        SettingsSectionHeader("播放與音訊解碼", "杜比全景聲、HDR / DV 策略、畫質編碼與彈幕偏好")
        SettingsCard(
            title = "杜比全景聲解碼引擎",
            subtitle = dolbyMode.descHk,
            groupIndex = 0,
            groupCount = 6,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DolbyDecoderMode.entries.forEach { mode ->
                    GlassPillButton(
                        text = mode.labelHk,
                        selected = dolbyMode == mode,
                        accentColor = GlassPalette.DolbyGold,
                        onClick = {
                            dolbyMode = mode
                            AerialPrefs.setDolbyDecoderMode(context, mode)
                        },
                    )
                }
            }
        }

        // Dolby Vision Policy (auto-adapts across Snapdragon / MediaTek / Shield / TV / Amlogic)
        val dvHint = when {
            chip.isKnownUbootDvLocked -> "偵測到此機型 U-Boot 鎖定杜比視界，自動模式會優先選 4K HDR10 避免報錯"
            chip.hasHwDolbyVision -> "偵測到此晶片支援硬件杜比視界解碼，自動模式已開啟杜比視界支援"
            else -> "偵測到此晶片無獨立杜比視界解碼器，自動模式會以 4K / HDR10 硬件解碼播放"
        }
        SettingsCard(title = "杜比視界（Dolby Vision）策略", subtitle = dvHint, groupIndex = 1, groupCount = 6) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DolbyVisionPolicy.entries.forEach { pol ->
                    GlassPillButton(
                        text = pol.labelHk,
                        selected = dvPolicy == pol,
                        accentColor = GlassPalette.DolbyGold,
                        onClick = {
                            dvPolicy = pol
                            AerialPrefs.setDolbyVisionPolicy(context, pol)
                        },
                    )
                }
            }
        }

        // Preferred Audio Track
        SettingsCard(title = "默認音質偏好", subtitle = "選擇「杜比全景聲 (30250)」會於影片提供杜比音軌時自動優先啟用", groupIndex = 2, groupCount = 6) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    30250 to "杜比全景聲",
                    30251 to "Hi-Res 無損",
                    30280 to "192K 高品質",
                    30232 to "132K 標準",
                ).forEach { (id, label) ->
                    GlassPillButton(
                        text = label,
                        selected = prefAudio == id,
                        accentColor = if (id == 30250) GlassPalette.DolbyGold else GlassPalette.Accent,
                        onClick = {
                            prefAudio = id
                            AerialPrefs.setPreferredAudioId(id)
                        },
                    )
                }
            }
        }

        // Preferred Video Quality
        SettingsCard(title = "默認畫質偏好", subtitle = "會配合晶片硬件解碼上限自動匹配最高流暢畫質，失敗自動降級唔卡頓", groupIndex = 3, groupCount = 6) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    126 to "杜比視界",
                    125 to "HDR 真彩",
                    120 to "4K 超清",
                    116 to "1080P60",
                    112 to "1080P+",
                    80 to "1080P",
                    64 to "720P",
                ).forEach { (qn, label) ->
                    GlassPillButton(
                        text = label,
                        selected = prefQn == qn,
                        accentColor = if (qn == 126) GlassPalette.DolbyGold else GlassPalette.Accent,
                        onClick = {
                            prefQn = qn
                            AerialPrefs.setPreferredQn(qn)
                        },
                    )
                }
            }
        }

        // Smart Video Codec Preference
        SettingsCard(
            title = "影片編碼偏好（全晶片適配）",
            subtitle = "「自動智能」會按晶片實測硬件能力優先 HEVC / AV1 硬解，跳過無硬解嘅軟解編碼防止掉幀",
            groupIndex = 4,
            groupCount = 6,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AUTO" to "自動智能", "HEVC" to "HEVC", "AV1" to "AV1", "AVC" to "AVC 相容").forEach { (code, label) ->
                    GlassPillButton(
                        text = label,
                        selected = prefCodec == code,
                        accentColor = GlassPalette.Accent,
                        onClick = {
                            prefCodec = code
                            AerialPrefs.setPreferredCodecMode(context, code)
                        },
                    )
                }
            }
        }

        // Playback & Danmaku Defaults
        SettingsCard(title = "播放體驗與彈幕偏好", subtitle = "支援斷點續播、自動連播下一 P、WSOLA 浮點倍速、分段彈幕及電視無縫幀率匹配", groupIndex = 5, groupCount = 6) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        text = if (autoNext) "自動連播下一個：開" else "自動連播下一個：關",
                        selected = autoNext,
                        accentColor = GlassPalette.Accent,
                        onClick = {
                            autoNext = !autoNext
                            AerialPrefs.setAutoPlayNextEnabled(context, autoNext)
                        },
                    )
                    GlassPillButton(
                        text = if (singleLoop) "單片循環播放：開" else "單片循環播放：關",
                        selected = singleLoop,
                        accentColor = GlassPalette.Accent,
                        onClick = {
                            singleLoop = !singleLoop
                            AerialPrefs.setSingleLoopEnabled(context, singleLoop)
                        },
                    )
                    GlassPillButton(
                        text = if (matchFps) "自動幀率匹配：開" else "自動幀率匹配：關",
                        selected = matchFps,
                        accentColor = GlassPalette.Accent,
                        onClick = {
                            matchFps = !matchFps
                            AerialPrefs.setMatchFrameRateEnabled(context, matchFps)
                        },
                    )
                    GlassPillButton(
                        text = if (wsolaOn) "WSOLA 浮點倍速：開" else "WSOLA 浮點倍速：關",
                        selected = wsolaOn,
                        accentColor = GlassPalette.Green,
                        onClick = {
                            wsolaOn = !wsolaOn
                            AerialPrefs.setWsolaEnabled(context, wsolaOn)
                        },
                    )
                    GlassPillButton(
                        text = if (danmakuOn) "默認彈幕：開" else "默認彈幕：關",
                        selected = danmakuOn,
                        accentColor = GlassPalette.BiliPink,
                        onClick = {
                            danmakuOn = !danmakuOn
                            AerialPrefs.setDanmakuEnabled(danmakuOn)
                        },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicText("彈幕透明度", style = GlassType.Caption.copy(color = labelColor))
                    listOf(0.5f to "50%", 0.7f to "70%", 0.85f to "85%", 1.0f to "100%").forEach { (v, lbl) ->
                        GlassPillButton(
                            text = lbl,
                            selected = kotlin.math.abs(dmOpacity - v) < 0.05f,
                            accentColor = GlassPalette.BiliPink,
                            onClick = {
                                dmOpacity = v
                                AerialPrefs.setDanmakuOpacity(context, v)
                            },
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    BasicText("字號", style = GlassType.Caption.copy(color = labelColor))
                    listOf(16f to "小", 18f to "標準", 22f to "大").forEach { (v, lbl) ->
                        GlassPillButton(
                            text = lbl,
                            selected = kotlin.math.abs(dmFontSp - v) < 0.5f,
                            accentColor = GlassPalette.BiliPink,
                            onClick = {
                                dmFontSp = v
                                AerialPrefs.setDanmakuFontSizeSp(context, v)
                            },
                        )
                    }
                }
            }
        }

        // Group 3: 系統與更新
        SettingsSectionHeader("系統與更新", "版本更新、快取管理、推薦配置與帳號登入")
        SettingsCard(
            title = "帳號與版本",
            subtitle = "當前版本 v${BuildConfig.VERSION_NAME} · 全架構通吃（arm64-v8a / armeabi-v7a / x86_64）· 支援手機、平板、Android TV 與各品牌盒子",
            groupIndex = 0,
            groupCount = 1,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassPillButton(
                        text = if (checkingUpdate) "檢查更新中..." else "檢查更新",
                        accentColor = GlassPalette.Green,
                        onClick = { if (!checkingUpdate) onCheckUpdate() },
                        modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                    )
                    GlassPillButton(
                        text = "清除圖片快取 ($cacheMbText)",
                        onClick = {
                            BiliImageCache.clearCache()
                            cacheMbText = "0.0 MB"
                        },
                        modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                    )
                    GlassPillButton(
                        text = "一鍵恢復本機推薦配置",
                        accentColor = GlassPalette.Accent,
                        onClick = {
                            AerialPrefs.restoreDeviceRecommendedDefaults(context)
                            dolbyMode = AerialPrefs.getDolbyDecoderMode(context)
                            dvPolicy = AerialPrefs.getDolbyVisionPolicy(context)
                            onVisualStyleChanged(AerialPrefs.getVisualStyle(context))
                            onThemeModeChanged(AerialPrefs.getThemeMode(context))
                            onAmbientChanged(AerialPrefs.isAmbientBackdropEnabled(context))
                        },
                        modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                    )
                    GlassPillButton(
                        text = "掃碼登入 / 切換帳號",
                        accentColor = GlassPalette.BiliPink,
                        onClick = onOpenLogin,
                        modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                    )
                    GlassPillButton(
                        text = "清除登入 Cookie",
                        accentColor = GlassPalette.Red,
                        onClick = onLogout,
                        modifier = Modifier.focusProperties { down = FocusRequester.Cancel },
                    )
                }
                if (!updateStatusText.isNullOrBlank()) {
                    BasicText(
                        text = updateStatusText,
                        style = GlassType.Caption.copy(color = GlassPalette.SecondaryLabel),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String) {
    val visualConfig = LocalBiliGlassVisualConfig.current
    Column(
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BasicText(
            text = title,
            style = GlassType.Title.copy(color = visualConfig.m3Tonal.accent),
        )
        BasicText(
            text = subtitle,
            style = GlassType.Caption.copy(color = GlassPalette.SecondaryLabel),
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    groupIndex: Int = 0,
    groupCount: Int = 1,
    onFocused: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val visualConfig = LocalBiliGlassVisualConfig.current
    val isExpressive = visualConfig.effectiveTier == RenderEffectTier.PRESET_ANIM
    val cardMod = Modifier
        .fillMaxWidth()
        .onFocusChanged { state ->
            if (state.hasFocus && onFocused != null) {
                onFocused()
            }
        }
        .tvBringIntoViewOnFocus(bringIntoViewRequester)
        .focusGroup()

    if (isExpressive) {
        val shape = if (groupCount > 1) expressiveGroupShape(groupIndex, groupCount) else RoundedCornerShape(22.dp)
        Box(
            modifier = cardMod
                .background(visualConfig.m3Tonal.surfaceContainer, shape),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(title, style = GlassType.Headline.copy(color = visualConfig.m3Tonal.onSurface))
                BasicText(subtitle, style = GlassType.Callout.copy(color = visualConfig.m3Tonal.onSurfaceVariant))
                content()
            }
        }
    } else {
        GlassSurface(
            corner = 20.dp,
            fillColor = GlassPalette.Glass,
            modifier = cardMod,
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText(title, style = GlassType.Headline)
                BasicText(subtitle, style = GlassType.Callout)
                content()
            }
        }
    }
}

@Composable
private fun LightweightCapsuleTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val visualConfig = LocalBiliGlassVisualConfig.current
    val isExpressive = visualConfig.effectiveTier == RenderEffectTier.PRESET_ANIM
    val m3 = visualConfig.m3Tonal
    val pillShape = RoundedCornerShape(999.dp)
    val bgColor = when {
        focused && isExpressive -> m3.surfaceHigh
        focused -> if (visualConfig.isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.12f)
        selected && isExpressive -> m3.pillActiveContainer
        selected -> if (visualConfig.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f)
        else -> Color.Transparent
    }
    val fgColor = when {
        focused && isExpressive -> m3.onSurface
        focused -> if (visualConfig.isDark) Color.White else Color(0xFF0E141E)
        selected && isExpressive -> m3.pillActiveContent
        selected -> if (visualConfig.isDark) Color.White else m3.accent
        else -> GlassPalette.Label
    }
    Box(
        modifier = modifier
            .clip(pillShape)
            .background(bgColor)
            .then(
                if (focused) Modifier.border(1.5.dp, m3.accent, pillShape) else Modifier
            )
            .tvInteractive(interaction, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = GlassType.Callout.copy(color = fgColor),
            maxLines = 1,
        )
    }
}

@Composable
private fun VideoGridBody(
    items: List<VideoCard>,
    loading: Boolean,
    errorMsg: String?,
    emptyText: String,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onPlayVideo: (VideoCard) -> Unit,
    onCoverFocused: (String?) -> Unit,
    topPadding: Dp = 4.dp,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val cols = rememberResponsiveColumns(tvDefault = 4)
    when {
        loading && items.isEmpty() -> CenteredStatusText("正在載入影片...")
        errorMsg != null && items.isEmpty() -> EmptyGlassPrompt(errorMsg, "重試", onRetry)
        items.isEmpty() -> CenteredStatusText(emptyText)
        else -> {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(top = topPadding, bottom = 28.dp, start = 108.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(items, key = { idx, card -> "${card.stableKey()}_$idx" }) { index, card ->
                    if (index >= items.size - 8) {
                        LaunchedEffect(items.size) { onLoadMore() }
                    }
                    GlassVideoCard(
                        card = card,
                        onClick = { onPlayVideo(card) },
                        onFocused = onCoverFocused,
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredStatusText(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassSurface(corner = 18.dp, fillColor = GlassPalette.Glass) {
            BasicText(text, style = GlassType.Body, modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp))
        }
    }
}

@Composable
private fun EmptyGlassPrompt(title: String, actionLabel: String, onAction: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GlassSurface(corner = 22.dp, fillColor = GlassPalette.Glass) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BasicText(title, style = GlassType.Headline)
                GlassPillButton(text = actionLabel, accentColor = GlassPalette.Accent, selected = true, onClick = onAction)
            }
        }
    }
}
