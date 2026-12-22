package blbl.cat3399.aerial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import blbl.cat3399.aerial.glass.BiliAsyncImage
import blbl.cat3399.aerial.glass.GlassType
import blbl.cat3399.core.api.BiliApi
import blbl.cat3399.core.model.VideoCard
import blbl.cat3399.ui.theme.LocalBiliGlassVisualConfig
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private enum class UpChannelTab(val label: String) {
    ALL_VIDEOS("全部影片"),
    COLLECTIONS("合集與系列"),
}

private enum class ArcOrder(val value: String, val label: String) {
    PUBDATE("pubdate", "最新發布"),
    CLICK("click", "最多播放"),
    STOW("stow", "最多收藏"),
}

private data class UpCollectionItem(
    val id: Long,
    val title: String,
    val coverUrl: String,
    val total: Int,
    val isSeason: Boolean,
)

@Composable
fun AerialUpChannelPage(
    mid: Long,
    initName: String,
    initFace: String?,
    onBack: () -> Unit,
    onPlayVideo: (VideoCard) -> Unit,
) {
    val visualConfig = LocalBiliGlassVisualConfig.current
    val m3 = visualConfig.m3Tonal
    val scope = rememberCoroutineScope()
    val backFocus = remember { FocusRequester() }

    var name by remember(mid) { mutableStateOf(initName) }
    var face by remember(mid) { mutableStateOf(initFace) }
    var bio by remember(mid) { mutableStateOf("") }
    var tab by remember(mid) { mutableStateOf(UpChannelTab.ALL_VIDEOS) }
    var order by remember(mid) { mutableStateOf(ArcOrder.PUBDATE) }

    // All Videos state with anti-reentry lock
    var videos by remember(mid) { mutableStateOf<List<VideoCard>>(emptyList()) }
    var videoPage by remember(mid) { mutableIntStateOf(1) }
    var videoHasMore by remember(mid) { mutableStateOf(true) }
    var videoLoading by remember(mid) { mutableStateOf(false) }
    var videoError by remember(mid) { mutableStateOf<String?>(null) }

    // Collections & Series state
    var collections by remember(mid) { mutableStateOf<List<UpCollectionItem>>(emptyList()) }
    var colLoading by remember(mid) { mutableStateOf(false) }
    var colError by remember(mid) { mutableStateOf<String?>(null) }
    var selectedCol by remember(mid) { mutableStateOf<UpCollectionItem?>(null) }
    var colVideos by remember(mid) { mutableStateOf<List<VideoCard>>(emptyList()) }
    var colVideoPage by remember(mid) { mutableIntStateOf(1) }
    var colVideoHasMore by remember(mid) { mutableStateOf(false) }
    var colVideoLoading by remember(mid) { mutableStateOf(false) }

    val gridState = rememberLazyGridState()

    fun loadVideos(reset: Boolean, targetOrder: ArcOrder = order) {
        if (videoLoading) return
        if (!reset && !videoHasMore) return
        val nextPage = if (reset) 1 else videoPage + 1
        videoLoading = true
        videoError = null
        if (reset) {
            videos = emptyList()
            videoHasMore = true
            videoPage = 1
        }
        scope.launch {
            runCatching {
                BiliApi.spaceArcSearchPage(mid = mid, pn = nextPage, ps = 30, order = targetOrder.value)
            }.onSuccess { res ->
                videos = if (reset) res.items else (videos + res.items).distinctBy { it.stableKey() }
                videoPage = res.page
                videoHasMore = res.hasMore
            }.onFailure { err ->
                videoError = err.message ?: "載入失敗"
                videoHasMore = false
            }
            videoLoading = false
        }
    }

    fun loadCollections() {
        if (colLoading) return
        colLoading = true
        colError = null
        scope.launch {
            runCatching {
                BiliApi.seasonsSeriesList(mid = mid, pageNum = 1, pageSize = 20)
            }.onSuccess { json ->
                val itemsList = json.optJSONObject("data")?.optJSONObject("items_lists") ?: JSONObject()
                val out = mutableListOf<UpCollectionItem>()
                itemsList.optJSONArray("seasons_list")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val meta = arr.optJSONObject(i)?.optJSONObject("meta") ?: continue
                        val sid = meta.optLong("season_id", 0L)
                        if (sid > 0L) {
                            out += UpCollectionItem(
                                id = sid,
                                title = meta.optString("name", "合集"),
                                coverUrl = meta.optString("cover", ""),
                                total = meta.optInt("total", 0),
                                isSeason = true,
                            )
                        }
                    }
                }
                itemsList.optJSONArray("series_list")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val meta = arr.optJSONObject(i)?.optJSONObject("meta") ?: continue
                        val sid = meta.optLong("series_id", 0L)
                        if (sid > 0L) {
                            out += UpCollectionItem(
                                id = sid,
                                title = meta.optString("name", "系列"),
                                coverUrl = meta.optString("cover", ""),
                                total = meta.optInt("total", 0),
                                isSeason = false,
                            )
                        }
                    }
                }
                collections = out
            }.onFailure { err ->
                colError = err.message ?: "載入合集失敗"
            }
            colLoading = false
        }
    }

    fun loadCollectionArchives(item: UpCollectionItem, reset: Boolean) {
        if (colVideoLoading) return
        if (!reset && !colVideoHasMore) return
        val nextPage = if (reset) 1 else colVideoPage + 1
        colVideoLoading = true
        if (reset) {
            colVideos = emptyList()
            colVideoPage = 1
            colVideoHasMore = true
        }
        scope.launch {
            runCatching {
                if (item.isSeason) {
                    BiliApi.seasonsArchivesList(mid = mid, seasonId = item.id, pageNum = nextPage, pageSize = 30)
                } else {
                    BiliApi.seriesArchives(mid = mid, seriesId = item.id, pageNum = nextPage, pageSize = 30)
                }
            }.onSuccess { json ->
                val data = json.optJSONObject("data") ?: JSONObject()
                val arr = data.optJSONArray("archives") ?: JSONArray()
                val parsed = mutableListOf<VideoCard>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val bv = obj.optString("bvid", "").trim()
                    val aidVal = obj.optLong("aid", 0L)
                    if (bv.isBlank() && aidVal <= 0L) continue
                    val stat = obj.optJSONObject("stat")
                    parsed += VideoCard(
                        bvid = bv,
                        aid = aidVal.takeIf { it > 0L },
                        cid = null,
                        title = obj.optString("title", bv),
                        coverUrl = obj.optString("pic", ""),
                        durationSec = obj.optInt("duration", 0),
                        ownerName = name,
                        ownerFace = face,
                        view = stat?.optLong("view", 0L)?.takeIf { it > 0L },
                        danmaku = stat?.optLong("danmaku", 0L)?.takeIf { it > 0L },
                        pubDate = obj.optLong("pubdate", 0L).takeIf { it > 0L },
                        pubDateText = null,
                    )
                }
                val total = data.optJSONObject("page")?.optInt("total", 0) ?: 0
                colVideos = if (reset) parsed else (colVideos + parsed).distinctBy { it.stableKey() }
                colVideoPage = nextPage
                colVideoHasMore = parsed.isNotEmpty() && (if (total > 0) nextPage * 30 < total else parsed.size >= 30)
            }.onFailure {
                colVideoHasMore = false
            }
            colVideoLoading = false
        }
    }

    LaunchedEffect(mid) {
        runCatching { BiliApi.spaceAccInfo(mid) }.onSuccess { info ->
            if (info.name.isNotBlank()) name = info.name
            if (!info.faceUrl.isNullOrBlank()) face = info.faceUrl
            bio = info.sign.orEmpty()
        }
        loadVideos(reset = true, targetOrder = order)
        runCatching { backFocus.requestFocus() }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= (layout.totalItemsCount - 6).coerceAtLeast(0) && layout.totalItemsCount > 0
        }
    }
    LaunchedEffect(shouldLoadMore, tab, selectedCol) {
        if (!shouldLoadMore) return@LaunchedEffect
        when {
            selectedCol != null -> selectedCol?.let { loadCollectionArchives(it, reset = false) }
            tab == UpChannelTab.ALL_VIDEOS -> loadVideos(reset = false)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(m3.surfaceLowest)
            .padding(horizontal = 32.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Channel Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(m3.surfaceContainer)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ChannelPillButton(
                text = if (selectedCol != null) "返回合集" else "返回",
                selected = false,
                onClick = {
                    if (selectedCol != null) {
                        selectedCol = null
                        colVideos = emptyList()
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.focusRequester(backFocus),
            )
            if (!face.isNullOrBlank()) {
                BiliAsyncImage(
                    url = face.orEmpty(),
                    resizeSuffix = "@160w_160h_1c.webp",
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                BasicText(
                    text = name,
                    style = GlassType.Title.copy(color = m3.onSurface, fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = bio.ifBlank { "UID：$mid" },
                    style = GlassType.Caption.copy(color = m3.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Tabs & Sort Order Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selectedCol == null) {
                UpChannelTab.entries.forEach { t ->
                    ChannelPillButton(
                        text = t.label,
                        selected = tab == t,
                        onClick = {
                            tab = t
                            if (t == UpChannelTab.COLLECTIONS && collections.isEmpty()) {
                                loadCollections()
                            }
                        },
                    )
                }
                if (tab == UpChannelTab.ALL_VIDEOS) {
                    Spacer(Modifier.width(12.dp))
                    ArcOrder.entries.forEach { ord ->
                        ChannelPillButton(
                            text = ord.label,
                            selected = order == ord,
                            onClick = {
                                if (order != ord) {
                                    order = ord
                                    scope.launch { gridState.scrollToItem(0) }
                                    loadVideos(reset = true, targetOrder = ord)
                                }
                            },
                        )
                    }
                }
            } else {
                BasicText(
                    text = "${selectedCol?.title.orEmpty()} · ${colVideos.size} 部影片",
                    style = GlassType.Headline.copy(color = m3.onSurface),
                )
            }
        }

        // Main Content Grid
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                selectedCol != null -> {
                    if (colVideos.isEmpty() && colVideoLoading) {
                        BasicText("正在載入合集影片...", style = GlassType.Callout.copy(color = m3.onSurfaceVariant))
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            state = gridState,
                            contentPadding = PaddingValues(bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                colVideos,
                                key = { _, c -> "col_${c.stableKey()}" },
                                contentType = { _, _ -> "channel_video" },
                            ) { _, card ->
                                ChannelVideoTile(card = card, onClick = { onPlayVideo(card) })
                            }
                        }
                    }
                }
                tab == UpChannelTab.ALL_VIDEOS -> {
                    when {
                        videos.isEmpty() && videoLoading -> BasicText("正在載入投稿影片...", style = GlassType.Callout.copy(color = m3.onSurfaceVariant))
                        videos.isEmpty() && videoError != null -> BasicText("載入失敗：$videoError", style = GlassType.Callout.copy(color = m3.onSurfaceVariant))
                        videos.isEmpty() -> BasicText("暫無公開投稿影片", style = GlassType.Callout.copy(color = m3.onSurfaceVariant))
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            state = gridState,
                            contentPadding = PaddingValues(bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                videos,
                                key = { _, c -> c.stableKey() },
                                contentType = { _, _ -> "channel_video" },
                            ) { _, card ->
                                ChannelVideoTile(card = card, onClick = { onPlayVideo(card) })
                            }
                        }
                    }
                }
                else -> {
                    when {
                        collections.isEmpty() && colLoading -> BasicText("正在載入合集與系列...", style = GlassType.Callout.copy(color = m3.onSurfaceVariant))
                        collections.isEmpty() && colError != null -> BasicText("載入失敗：$colError", style = GlassType.Callout.copy(color = m3.onSurfaceVariant))
                        collections.isEmpty() -> BasicText("暫無合集或系列", style = GlassType.Callout.copy(color = m3.onSurfaceVariant))
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                collections,
                                key = { _, item -> "${if (item.isSeason) "s" else "r"}_${item.id}" },
                                contentType = { _, _ -> "channel_collection" },
                            ) { _, item ->
                                ChannelCollectionTile(
                                    item = item,
                                    onClick = {
                                        selectedCol = item
                                        loadCollectionArchives(item, reset = true)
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

@Composable
private fun ChannelPillButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val m3 = LocalBiliGlassVisualConfig.current.m3Tonal
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val bg = if (selected) m3.pillActiveContainer else m3.pillContainer
    val fg = if (selected) m3.pillActiveContent else m3.onSurface
    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .then(
                if (focused) Modifier.border(2.dp, m3.pillFocusedBorder, RoundedCornerShape(999.dp))
                else Modifier,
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
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = GlassType.Caption.copy(color = fg, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal), maxLines = 1)
    }
}

@Composable
private fun ChannelVideoTile(
    card: VideoCard,
    onClick: () -> Unit,
) {
    val m3 = LocalBiliGlassVisualConfig.current.m3Tonal
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(
        modifier = Modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(m3.surfaceContainer)
            .then(
                if (focused) Modifier.border(2.dp, m3.pillFocusedBorder, RoundedCornerShape(16.dp))
                else Modifier,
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
            .padding(bottom = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
        ) {
            BiliAsyncImage(
                url = card.coverUrl,
                resizeSuffix = "@480w_270h_1c.webp",
                modifier = Modifier.fillMaxSize(),
            )
            val dur = formatDurationSec(card.durationSec)
            if (dur.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    BasicText(dur, style = GlassType.Badge.copy(color = Color.White))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = card.title,
            style = GlassType.Body.copy(color = m3.onSurface),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp).height(38.dp),
        )
        val ts = formatBiliTimestamp(card.pubDate ?: 0L)
        if (ts.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            BasicText(
                text = ts,
                style = GlassType.Caption.copy(color = m3.onSurfaceVariant),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
    }
}

@Composable
private fun ChannelCollectionTile(
    item: UpCollectionItem,
    onClick: () -> Unit,
) {
    val m3 = LocalBiliGlassVisualConfig.current.m3Tonal
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(
        modifier = Modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(m3.surfaceContainer)
            .then(
                if (focused) Modifier.border(2.dp, m3.pillFocusedBorder, RoundedCornerShape(16.dp))
                else Modifier,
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
            .padding(bottom = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
        ) {
            BiliAsyncImage(
                url = item.coverUrl,
                resizeSuffix = "@480w_270h_1c.webp",
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 8.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                BasicText(
                    text = "${if (item.isSeason) "合集" else "系列"} · ${item.total} 部",
                    style = GlassType.Badge.copy(color = Color.White),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = item.title,
            style = GlassType.Body.copy(color = m3.onSurface),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp).height(38.dp),
        )
    }
}
