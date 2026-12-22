package blbl.cat3399.aerial.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import blbl.cat3399.aerial.glass.BiliAsyncImage
import blbl.cat3399.aerial.glass.GlassBadge
import blbl.cat3399.aerial.glass.GlassPalette
import blbl.cat3399.aerial.glass.GlassType
import blbl.cat3399.aerial.glass.liquidGlassSurface
import blbl.cat3399.aerial.glass.tvInteractive
import blbl.cat3399.core.model.BangumiSeason
import blbl.cat3399.core.model.LiveRoomCard
import blbl.cat3399.core.model.VideoCard
import java.util.Locale

fun formatCountHk(value: Long?): String {
    if (value == null || value < 0L) return ""
    return when {
        value >= 100_000_000L -> String.format(Locale.US, "%.1f億", value / 100_000_000.0)
        value >= 10_000L -> String.format(Locale.US, "%.1f萬", value / 10_000.0)
        else -> value.toString()
    }
}

fun formatDurationSec(sec: Int): String {
    if (sec <= 0) return ""
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

/**
 * Liquid Glass 16:9 video card inspired by Aerial TV's focus lift + bdFun's crisp cover cards.
 */
@Composable
fun GlassVideoCard(
    card: VideoCard,
    onClick: () -> Unit,
    onFocused: (coverUrl: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) {
        if (focused) onFocused(card.coverUrl)
    }

    val scale by animateFloatAsState(
        targetValue = if (focused) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "cardScale",
    )
    val cardBg by animateColorAsState(
        targetValue = if (focused) GlassPalette.CardFocused else GlassPalette.GlassCard,
        animationSpec = tween(160),
        label = "cardBg",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                corner = 18.dp,
                fillColor = cardBg,
                focused = focused,
            )
            .tvInteractive(interaction, onClick = onClick)
            .padding(bottom = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        ) {
            BiliAsyncImage(
                url = card.coverUrl,
                resizeSuffix = "@480w_270h_1c.webp",
                modifier = Modifier.fillMaxSize(),
            )
            // Bottom gradient scrim for crisp metadata badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color(0xCC06070B),
                        ),
                    ),
            )
            // Top-right badge (VIP / 付費 / 充電)
            val badge = card.accessBadgeText?.takeIf { it.isNotBlank() }
                ?: if (card.isChargingArc) "充電專屬" else null
            if (badge != null) {
                GlassBadge(
                    text = badge,
                    bgColor = if (badge.contains("會員")) GlassPalette.BiliPink.copy(alpha = 0.85f) else Color(0xC014151B),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }
            // Bottom-left views / danmaku
            val stats = buildString {
                val v = formatCountHk(card.view)
                if (v.isNotEmpty()) append("$v 觀看")
                val dm = formatCountHk(card.danmaku)
                if (dm.isNotEmpty()) {
                    if (isNotEmpty()) append(" · ")
                    append("$dm 彈幕")
                }
            }
            if (stats.isNotEmpty()) {
                BasicText(
                    text = stats,
                    style = GlassType.Caption.copy(color = Color(0xE6FFFFFF)),
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 9.dp, vertical = 6.dp),
                )
            }
            // Bottom-right duration pill (aligned with bottom-left stats, high-contrast white on dark scrim)
            val dur = formatDurationSec(card.durationSec)
            if (dur.isNotEmpty()) {
                GlassBadge(
                    text = dur,
                    bgColor = Color.Black.copy(alpha = 0.68f),
                    textColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 9.dp, bottom = 6.dp),
                )
            }
            // Watched progress bar
            val prog = card.progressSec
            if (prog != null && prog > 0 && card.durationSec > 0) {
                val frac = (prog.toFloat() / card.durationSec.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomStart)
                        .background(Color(0x40FFFFFF)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(3.dp)
                            .background(GlassPalette.BiliPink),
                    )
                }
            }
        }

        Spacer(Modifier.height(9.dp))
        BasicText(
            text = card.title,
            style = GlassType.Body.copy(
                color = GlassPalette.Label,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(horizontal = 11.dp)
                .height(38.dp),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!card.ownerFace.isNullOrBlank()) {
                BiliAsyncImage(
                    url = card.ownerFace,
                    resizeSuffix = "@64w_64h_1c.webp",
                    modifier = Modifier.size(16.dp).clip(CircleShape),
                )
                Spacer(Modifier.width(6.dp))
            }
            BasicText(
                text = buildString {
                    append(card.ownerName.ifBlank { "UP 主" })
                    val ts = formatBiliTimestamp(card.pubDate ?: 0L)
                    if (ts.isNotEmpty()) append(" · $ts")
                },
                style = GlassType.Caption.copy(
                    color = if (focused) GlassPalette.Label.copy(alpha = 0.85f) else GlassPalette.SecondaryLabel,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun GlassBangumiCard(
    season: BangumiSeason,
    onClick: () -> Unit,
    onFocused: (coverUrl: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) {
        if (focused) onFocused(season.coverUrl)
    }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "pgcScale",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                corner = 18.dp,
                fillColor = if (focused) GlassPalette.CardFocused else GlassPalette.GlassCard,
                focused = focused,
            )
            .tvInteractive(interaction, onClick = onClick)
            .padding(bottom = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        ) {
            BiliAsyncImage(
                url = season.coverUrl,
                resizeSuffix = "@360w_480h_1c.webp",
                modifier = Modifier.fillMaxSize(),
            )
            season.badge?.takeIf { it.isNotBlank() }?.let { badge ->
                GlassBadge(
                    text = badge,
                    bgColor = GlassPalette.BiliPink.copy(alpha = 0.88f),
                    textColor = Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }
            val sub = season.progressText?.takeIf { it.isNotBlank() } ?: season.badgeEp?.takeIf { it.isNotBlank() }
            if (sub != null) {
                GlassBadge(
                    text = sub,
                    bgColor = Color.Black.copy(alpha = 0.68f),
                    textColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = season.title,
            style = GlassType.Body,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp).height(38.dp),
        )
    }
}

@Composable
fun GlassLiveCard(
    room: LiveRoomCard,
    onClick: () -> Unit,
    onFocused: (coverUrl: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    LaunchedEffect(focused) {
        if (focused) onFocused(room.coverUrl.ifBlank { room.keyframe })
    }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.045f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "liveScale",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                corner = 18.dp,
                fillColor = if (focused) GlassPalette.CardFocused else GlassPalette.GlassCard,
                focused = focused,
            )
            .tvInteractive(interaction, onClick = onClick)
            .padding(bottom = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        ) {
            BiliAsyncImage(
                url = room.coverUrl.ifBlank { room.keyframe },
                resizeSuffix = "@480w_270h_1c.webp",
                modifier = Modifier.fillMaxSize(),
            )
            GlassBadge(
                text = if (room.isLive) "LIVE" else "未開播",
                bgColor = if (room.isLive) GlassPalette.Red.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.68f),
                textColor = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            )
            room.areaName?.takeIf { it.isNotBlank() }?.let { area ->
                GlassBadge(
                    text = area,
                    bgColor = Color.Black.copy(alpha = 0.68f),
                    textColor = Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }
            if (room.online > 0) {
                GlassBadge(
                    text = "${formatCountHk(room.online)} 人氣",
                    bgColor = Color.Black.copy(alpha = 0.68f),
                    textColor = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 9.dp, bottom = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        BasicText(
            text = room.title,
            style = GlassType.Body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp),
        )
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = room.uname,
            style = GlassType.Caption,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp),
        )
    }
}

/**
 * Formats a Bilibili Unix epoch timestamp (seconds) into a concise human-readable label.
 */
fun formatBiliTimestamp(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    val nowSec = System.currentTimeMillis() / 1000L
    val diff = nowSec - epochSeconds
    return when {
        diff in 0L..59L -> "剛剛"
        diff in 60L..3599L -> "${diff / 60L} 分鐘前"
        diff in 3600L..86399L -> "${diff / 3600L} 小時前"
        else -> {
            val targetCal = java.util.Calendar.getInstance().apply { timeInMillis = epochSeconds * 1000L }
            val nowCal = java.util.Calendar.getInstance()
            val pattern = if (targetCal.get(java.util.Calendar.YEAR) == nowCal.get(java.util.Calendar.YEAR)) {
                "MM-dd HH:mm"
            } else {
                "yyyy-MM-dd"
            }
            java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).format(targetCal.time)
        }
    }
}
