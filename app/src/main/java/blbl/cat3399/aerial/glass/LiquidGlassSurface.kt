package blbl.cat3399.aerial.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Dual-engine pure-Foundation surface modifier:
 * - Liquid Glass mode: translucent glass refraction, specular top sheen & gradient rim lighting.
 * - M3 Tonal mode: crisp solid Material 3 tonal surface with zero glass sheen/blur for ultra-fast
 *   low-power rendering on budget TV boxes & OLED dark mode.
 */
fun Modifier.liquidGlassSurface(
    corner: Dp = 20.dp,
    fillColor: Color = GlassPalette.Glass,
    focused: Boolean = false,
    accentBorder: Color? = null,
): Modifier {
    val isM3 = GlassPalette.isM3Tonal
    val isDark = GlassPalette.isDark
    val focusColor = GlassPalette.Accent
    val hairline = GlassPalette.Hairline
    val specTop = GlassPalette.SpecularTop
    val specBot = GlassPalette.SpecularBottom

    return this
        .clip(RoundedCornerShape(corner))
        .background(fillColor)
        .drawWithContent {
            drawContent()
            val r = corner.toPx()
            val cr = CornerRadius(r, r)
            if (isM3) {
                // Material 3 Tonal: clean solid card with crisp outline only (zero sheen/overdraw)
                val borderCol = when {
                    focused -> accentBorder ?: focusColor
                    accentBorder != null -> accentBorder
                    else -> hairline.copy(alpha = 0.55f)
                }
                val sw = if (focused) 2.2.dp.toPx() else 1.dp.toPx()
                val inset = sw / 2f
                drawRoundRect(
                    color = borderCol,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - sw, size.height - sw),
                    cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                    style = Stroke(width = sw),
                )
            } else {
                // Soft inner top sheen (Liquid Glass light refraction)
                val topSheen = if (isDark) {
                    if (focused) Color(0x36FFFFFF) else Color(0x20FFFFFF)
                } else {
                    if (focused) Color(0x80FFFFFF) else Color(0x58FFFFFF)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0f to topSheen,
                        0.42f to Color.Transparent,
                        1f to Color(if (isDark) 0x26000000 else 0x14182438),
                    ),
                    cornerRadius = cr,
                )
                // Specular rim border
                val strokeWidth = if (focused) 2.2.dp.toPx() else 1.1.dp.toPx()
                val inset = strokeWidth / 2f
                val topCol = accentBorder ?: if (focused) focusColor else specTop
                val midCol = if (focused) focusColor.copy(alpha = 0.72f) else hairline
                val botCol = accentBorder?.copy(alpha = 0.65f)
                    ?: if (focused) focusColor.copy(alpha = 0.50f) else specBot
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(topCol, midCol, botCol),
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.35f, size.height),
                    ),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                    style = Stroke(width = strokeWidth),
                )
            }
        }
}

/**
 * Unified TV D-pad + Air Mouse interactive modifier.
 */
fun Modifier.tvInteractive(
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
): Modifier = this
    .focusable(interactionSource = interactionSource)
    .onKeyEvent { event ->
        if (event.type == KeyEventType.KeyUp) {
            when (event.key) {
                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                    onClick()
                    true
                }
                Key.Menu -> {
                    onLongClick?.invoke()
                    onLongClick != null
                }
                else -> false
            }
        } else {
            false
        }
    }
    .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
    )

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    fillColor: Color = GlassPalette.Glass,
    focused: Boolean = false,
    accentBorder: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.liquidGlassSurface(
            corner = corner,
            fillColor = fillColor,
            focused = focused,
            accentBorder = accentBorder,
        ),
        content = content,
    )
}

/**
 * tvOS / bdFun pill button: shifts to luminous near-white plate with dark ink on D-pad focus.
 */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentColor: Color? = null,
    leadingIcon: (@Composable (tint: Color) -> Unit)? = null,
    trailingText: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.055f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "pillScale",
    )
    val bg by animateColorAsState(
        targetValue = when {
            focused -> GlassPalette.Focus
            selected && accentColor != null -> accentColor.copy(alpha = if (GlassPalette.isM3Tonal) 0.24f else 0.18f)
            selected -> GlassPalette.SelectedSurface
            else -> GlassPalette.GlassPill
        },
        animationSpec = tween(150, easing = GlassMotion.EaseOut),
        label = "pillBg",
    )
    val fg by animateColorAsState(
        targetValue = when {
            focused -> if (GlassPalette.isM3Tonal) GlassPalette.OnFocus else (accentColor ?: GlassPalette.OnFocus)
            selected && accentColor != null -> accentColor
            else -> GlassPalette.Label
        },
        animationSpec = tween(150),
        label = "pillFg",
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                corner = 999.dp,
                fillColor = bg,
                focused = focused,
                accentBorder = if (selected && !focused) accentColor else null,
            )
            .tvInteractive(interaction, onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            leadingIcon(fg)
            Spacer(Modifier.width(7.dp))
        }
        BasicText(
            text = text,
            style = GlassType.Body.copy(color = fg),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(6.dp))
            BasicText(
                text = trailingText,
                style = GlassType.Caption.copy(color = if (focused) GlassPalette.OnFocus.copy(alpha = 0.72f) else GlassPalette.SecondaryLabel),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    selected: Boolean = false,
    accentColor: Color? = null,
    icon: @Composable (tint: Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "iconScale",
    )
    val bg by animateColorAsState(
        targetValue = when {
            focused -> GlassPalette.Focus
            selected && accentColor != null -> accentColor.copy(alpha = if (GlassPalette.isM3Tonal) 0.24f else 0.18f)
            selected -> GlassPalette.SelectedSurface
            else -> GlassPalette.GlassPill
        },
        animationSpec = tween(150),
        label = "iconBg",
    )
    val fg = when {
        focused -> if (GlassPalette.isM3Tonal) GlassPalette.OnFocus else (accentColor ?: GlassPalette.OnFocus)
        selected && accentColor != null -> accentColor
        else -> GlassPalette.Label
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassSurface(
                corner = 999.dp,
                fillColor = bg,
                focused = focused,
                accentBorder = if (selected && !focused) accentColor else null,
            )
            .tvInteractive(interaction, onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon(fg)
    }
}

@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color = Color(0xAA0A0B10),
    textColor: Color = GlassPalette.Label,
    borderColor: Color? = null,
) {
    Box(
        modifier = modifier
            .liquidGlassSurface(
                corner = 8.dp,
                fillColor = bgColor,
                accentBorder = borderColor,
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = GlassType.Badge.copy(color = textColor),
            maxLines = 1,
        )
    }
}

@Composable
fun GlassSegmentedBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .liquidGlassSurface(corner = 999.dp, fillColor = GlassPalette.Glass)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        content = content,
    )
}
