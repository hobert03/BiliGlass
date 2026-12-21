/*
 * Copyright (C) 2026 BiliGlass Contributors
 *
 * Minimal AGSL Rounded-Rectangle SDF Refraction & Specular Highlight shader snippets
 * are adapted from AndroidLiquidGlass (https://github.com/Kyant0/AndroidLiquidGlass),
 * Copyright 2025 Kyant, licensed under the Apache License, Version 2.0.
 *
 * Optical glass surface alpha & specular highlight hierarchy parameters are inspired by
 * Glasmio (https://github.com/NEORUAA/Glasmio), licensed under the Apache License, Version 2.0.
 *
 * This file is part of BiliGlass (https://github.com/hobert03/BiliGlass).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

package blbl.cat3399.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI

/**
 * Three-level LOD rendering tier for BiliGlass surfaces.
 */
@Immutable
enum class RenderEffectTier(val prefValue: String, val labelHk: String) {
    /** Zero shader, zero blur; pure solid M3 Tonal + lightweight `graphicsLayer` preset animation. */
    PRESET_ANIM("preset_anim", "極速省電（純實底仿 M3）"),

    /** Zero idle redraw; plays a ~200ms specular sweep only during D-pad focus transitions. */
    SEMI_REALTIME("semi_realtime", "流暢微光（焦點切換掃光）"),

    /** API 33+ minimal AGSL rounded-rect SDF refraction + specular rim (auto-downgrades on video). */
    REALTIME_GLASS("realtime_glass", "實時液態玻璃（API 33+ AGSL）");

    companion object {
        fun fromPref(value: String?): RenderEffectTier? =
            entries.firstOrNull { it.prefValue == value }
    }
}

/**
 * Four-step low-saturation solid Material 3 Tonal elevation palette + Pill capsule nav tokens.
 * Built purely on Compose Foundation (zero `material3` / `tv-material` dependency).
 */
@Immutable
data class M3TonalTokens(
    val isDark: Boolean,
    /** Step 1: Base canvas / deepest backdrop. */
    val surfaceLowest: Color,
    /** Step 2: Navigation rail & secondary container. */
    val surfaceLow: Color,
    /** Step 3: Default card / settings container. */
    val surfaceContainer: Color,
    /** Step 4: Elevated modal / focused card surface. */
    val surfaceHigh: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outlineSubtle: Color,
    val pillContainer: Color,
    val pillActiveContainer: Color,
    val pillActiveContent: Color,
    val pillFocusedBorder: Color,
    val accent: Color,
    val dolbyGold: Color,
)

/**
 * Optical glass tokens informed by Glasmio's dark/light surface alphas (`0.54f` / `0.64f`)
 * and ambient highlight intensity (`0.38f`), tuned for 10-foot TV anti-glare legibility.
 */
@Immutable
data class GlassOpticalTokens(
    val isDark: Boolean,
    val containerFill: Color,
    val focusedFill: Color,
    val subtleStroke: Color,
    val specularHighlight: Color,
    val ambientHighlightAlpha: Float,
    val bottomShadowTint: Color,
    val focusRim: Color,
)

/**
 * Combined immutable visual token bundle provided via [LocalBiliGlassVisualConfig].
 */
@Immutable
data class BiliGlassVisualConfig(
    val tier: RenderEffectTier = RenderEffectTier.SEMI_REALTIME,
    val isDark: Boolean = true,
    val isPlayingVideo: Boolean = false,
    val m3Tonal: M3TonalTokens = BiliGlassTokens.m3TonalDark(),
    val glassOptical: GlassOpticalTokens = BiliGlassTokens.glassOpticalDark(),
) {
    /**
     * Effective runtime tier:
     * - Automatically downgrades [RenderEffectTier.REALTIME_GLASS] to [RenderEffectTier.SEMI_REALTIME]
     *   whenever [isPlayingVideo] is true (protecting 4K/DV/HDR frame pacing) or on API < 33.
     */
    val effectiveTier: RenderEffectTier
        get() = when (tier) {
            RenderEffectTier.REALTIME_GLASS -> {
                if (isPlayingVideo || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    RenderEffectTier.SEMI_REALTIME
                } else {
                    RenderEffectTier.REALTIME_GLASS
                }
            }
            else -> tier
        }
}

val LocalBiliGlassVisualConfig = compositionLocalOf { BiliGlassVisualConfig() }

object BiliGlassTokens {

    fun m3TonalDark(accent: Color = Color(0xFF7CB8FF)): M3TonalTokens = M3TonalTokens(
        isDark = true,
        surfaceLowest = Color(0xFF0E1116),
        surfaceLow = Color(0xFF151922),
        surfaceContainer = Color(0xFF1C212C),
        surfaceHigh = Color(0xFF252C3A),
        onSurface = Color(0xFFEDF1F7),
        onSurfaceVariant = Color(0xFFA7B1C2),
        outlineSubtle = Color(0x389AA6BC),
        pillContainer = Color(0xFF1B202B),
        pillActiveContainer = Color(0xFF29384D),
        pillActiveContent = Color(0xFFD9EBFF),
        pillFocusedBorder = accent,
        accent = accent,
        dolbyGold = Color(0xFFE5C068),
    )

    fun m3TonalLight(accent: Color = Color(0xFF1B6EF3)): M3TonalTokens = M3TonalTokens(
        isDark = false,
        surfaceLowest = Color(0xFFF1F4F9),
        surfaceLow = Color(0xFFE8EDF5),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceHigh = Color(0xFFE0E7F3),
        onSurface = Color(0xFF161B24),
        onSurfaceVariant = Color(0xFF535D70),
        outlineSubtle = Color(0x33475569),
        pillContainer = Color(0xFFE9EEF6),
        pillActiveContainer = Color(0xFFD6E4FF),
        pillActiveContent = Color(0xFF0F3D8A),
        pillFocusedBorder = accent,
        accent = accent,
        dolbyGold = Color(0xFFB8860B),
    )

    fun glassOpticalDark(accent: Color = Color(0xFF7CB8FF)): GlassOpticalTokens = GlassOpticalTokens(
        isDark = true,
        containerFill = Color(0xFF1C1C1E).copy(alpha = 0.54f),
        focusedFill = Color(0xFF282B33).copy(alpha = 0.68f),
        subtleStroke = Color(0x2BFFFFFF),
        specularHighlight = Color(0xFFFFFFFF),
        ambientHighlightAlpha = 0.34f,
        bottomShadowTint = Color(0x28000000),
        focusRim = accent,
    )

    fun glassOpticalLight(accent: Color = Color(0xFF1B6EF3)): GlassOpticalTokens = GlassOpticalTokens(
        isDark = false,
        containerFill = Color(0xFFF8F8FA).copy(alpha = 0.64f),
        focusedFill = Color(0xFFFFFFFF).copy(alpha = 0.80f),
        subtleStroke = Color.White.copy(alpha = 0.64f),
        specularHighlight = Color(0xFFFFFFFF),
        ambientHighlightAlpha = 0.38f,
        bottomShadowTint = Color(0x14182438),
        focusRim = accent,
    )

    fun buildConfig(
        tier: RenderEffectTier,
        isDark: Boolean,
        isPlayingVideo: Boolean = false,
    ): BiliGlassVisualConfig = BiliGlassVisualConfig(
        tier = tier,
        isDark = isDark,
        isPlayingVideo = isPlayingVideo,
        m3Tonal = if (isDark) m3TonalDark() else m3TonalLight(),
        glassOptical = if (isDark) glassOpticalDark() else glassOpticalLight(),
    )
}

/**
 * Minimal AGSL shaders surgically extracted from AndroidLiquidGlass (`Shaders.kt`, Apache-2.0, Copyright 2025 Kyant).
 * Strictly limited to rounded-rectangle SDF edge refraction and directional specular rim highlight.
 */
internal object MinimalLiquidGlassAgsl {

    private const val ROUNDED_RECT_SDF = """
float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * normalize(max(cornerCoord, 0.0));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}
"""

    /** Rounded-rect SDF backdrop refraction shader (used via `RenderEffect.createRuntimeShaderEffect` on API 33+). */
    const val REFRACTION_SHADER_AGSL: String = """
uniform shader content;
uniform float2 size;
uniform float cornerRadius;
uniform float refractionHeight;
uniform float refractionAmount;

$ROUNDED_RECT_SDF

float circleMap(float x) {
    return 1.0 - sqrt(max(0.0, 1.0 - x * x));
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centered = coord - halfSize;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float sd = sdRoundedRect(centered, halfSize, r);
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);
    float d = circleMap(clamp(1.0 - (-sd / max(refractionHeight, 1.0)), 0.0, 1.0)) * refractionAmount;
    float gradRadius = min(r * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centered, halfSize, gradRadius);
    return content.eval(coord + d * grad);
}
"""

    /** Minimal directional specular rim highlight shader (API 33+, zero backdrop sampling cost). */
    const val SPECULAR_HIGHLIGHT_AGSL: String = """
uniform float2 size;
uniform float cornerRadius;
layout(color) uniform half4 color;
uniform float angle;
uniform float falloff;

$ROUNDED_RECT_SDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centered = coord - halfSize;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float gradRadius = min(r * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centered, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float intensity = pow(abs(dot(grad, normal)), falloff);
    return color * intensity;
}
"""

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createRefractionRenderEffect(
        widthPx: Float,
        heightPx: Float,
        cornerRadiusPx: Float,
        refractionHeightPx: Float,
        refractionAmountPx: Float,
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (widthPx <= 1f || heightPx <= 1f) return null
        return runCatching {
            val shader = RuntimeShader(REFRACTION_SHADER_AGSL).apply {
                setFloatUniform("size", widthPx, heightPx)
                setFloatUniform("cornerRadius", cornerRadiusPx)
                setFloatUniform("refractionHeight", refractionHeightPx)
                setFloatUniform("refractionAmount", refractionAmountPx)
            }
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        }.getOrNull()
    }
}

/**
 * Pure-Foundation LOD surface modifier with `drawWithCache` brush/shader caching.
 *
 * - [RenderEffectTier.PRESET_ANIM]: zero Shader, zero blur, solid M3 Tonal + `graphicsLayer` scale/alpha only.
 * - [RenderEffectTier.SEMI_REALTIME]: zero idle redraw; ~200ms specular sweep only on focus gain.
 * - [RenderEffectTier.REALTIME_GLASS] (API 33+): minimal AGSL SDF refraction + specular highlight,
 *   automatically downgrading to [RenderEffectTier.SEMI_REALTIME] when `config.isPlayingVideo == true`.
 */
fun Modifier.biliGlassSurface(
    corner: Dp = 20.dp,
    focused: Boolean = false,
    selected: Boolean = false,
    accentBorder: Color? = null,
    configOverride: BiliGlassVisualConfig? = null,
): Modifier = composed {
    val config = configOverride ?: LocalBiliGlassVisualConfig.current
    val effectiveTier = config.effectiveTier
    val m3 = config.m3Tonal
    val optical = config.glassOptical

    // Lightweight GPU-only preset focus scale (shared across all tiers, zero layout thrash)
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "biliGlassScale",
    )

    // SEMI_REALTIME one-shot ~200ms focus sweep; idle value = -1f (triggers zero redraws when resting)
    val sweepProgress = remember { Animatable(-1f) }
    LaunchedEffect(focused, effectiveTier) {
        if (focused && effectiveTier == RenderEffectTier.SEMI_REALTIME) {
            sweepProgress.snapTo(0f)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            )
            sweepProgress.snapTo(-1f)
        } else if (!focused) {
            sweepProgress.snapTo(-1f)
        }
    }

    val shape = remember(corner) { RoundedCornerShape(corner) }
    val fillColor = when (effectiveTier) {
        RenderEffectTier.PRESET_ANIM -> when {
            focused -> m3.surfaceHigh
            selected -> m3.pillActiveContainer
            else -> m3.surfaceContainer
        }
        RenderEffectTier.SEMI_REALTIME,
        RenderEffectTier.REALTIME_GLASS -> if (focused) optical.focusedFill else optical.containerFill
    }

    val borderColor = when {
        focused -> accentBorder ?: m3.accent
        accentBorder != null -> accentBorder
        effectiveTier == RenderEffectTier.PRESET_ANIM -> m3.outlineSubtle
        else -> optical.subtleStroke
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            if (effectiveTier == RenderEffectTier.REALTIME_GLASS &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                val rPx = corner.toPx()
                renderEffect = MinimalLiquidGlassAgsl.createRefractionRenderEffect(
                    widthPx = size.width,
                    heightPx = size.height,
                    cornerRadiusPx = rPx,
                    refractionHeightPx = (rPx * 0.65f).coerceIn(8f, 24f),
                    refractionAmountPx = if (focused) 10f else 6f,
                )
            } else {
                renderEffect = null
            }
        }
        .clip(shape)
        .background(fillColor)
        .drawWithCache {
            val r = corner.toPx()
            val cr = CornerRadius(r, r)
            val strokePx = (if (focused) 2.2.dp else 1.dp).toPx()
            val inset = strokePx / 2f
            val innerCr = CornerRadius((r - inset).coerceAtLeast(0f))
            val strokeSize = Size(
                width = (size.width - strokePx).coerceAtLeast(0f),
                height = (size.height - strokePx).coerceAtLeast(0f),
            )

            // Cache static brushes inside drawWithCache so zero allocations occur per frame
            val verticalSheenBrush = if (effectiveTier != RenderEffectTier.PRESET_ANIM) {
                val topAlpha = if (focused) optical.ambientHighlightAlpha else optical.ambientHighlightAlpha * 0.55f
                Brush.verticalGradient(
                    0f to optical.specularHighlight.copy(alpha = topAlpha),
                    0.42f to Color.Transparent,
                    1f to optical.bottomShadowTint,
                )
            } else {
                null
            }

            val agslHighlightBrush: Brush? = if (
                effectiveTier == RenderEffectTier.REALTIME_GLASS &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                size.width > 1f && size.height > 1f
            ) {
                runCatching {
                    val shader = RuntimeShader(MinimalLiquidGlassAgsl.SPECULAR_HIGHLIGHT_AGSL).apply {
                        setFloatUniform("size", size.width, size.height)
                        setFloatUniform("cornerRadius", r)
                        setColorUniform("color", android.graphics.Color.argb(
                            ((if (focused) 0.55f else 0.30f) * 255f).toInt(),
                            255, 255, 255,
                        ))
                        setFloatUniform("angle", (-PI / 4.0).toFloat())
                        setFloatUniform("falloff", 2.0f)
                    }
                    ShaderBrush(shader)
                }.getOrNull()
            } else {
                null
            }

            onDrawWithContent {
                drawContent()

                // 1. Optional vertical glass sheen (skipped completely in PRESET_ANIM)
                if (verticalSheenBrush != null) {
                    drawRoundRect(brush = verticalSheenBrush, cornerRadius = cr)
                }

                // 2. SEMI_REALTIME ~200ms focus sweep (only draws while animating; zero cost when idle)
                val sweep = sweepProgress.value
                if (effectiveTier == RenderEffectTier.SEMI_REALTIME && sweep in 0f..1f) {
                    val bandWidth = size.width * 0.38f
                    val startX = -bandWidth + (size.width + bandWidth * 2f) * sweep
                    val sweepBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            optical.specularHighlight.copy(alpha = 0.28f),
                            Color.Transparent,
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + bandWidth, size.height * 0.6f),
                    )
                    drawRoundRect(brush = sweepBrush, cornerRadius = cr)
                }

                // 3. Rim stroke (AGSL directional specular on REALTIME_GLASS, solid crisp stroke otherwise)
                if (agslHighlightBrush != null && !focused && accentBorder == null) {
                    drawRoundRect(
                        brush = agslHighlightBrush,
                        topLeft = Offset(inset, inset),
                        size = strokeSize,
                        cornerRadius = innerCr,
                        style = Stroke(width = strokePx),
                    )
                } else {
                    drawRoundRect(
                        color = borderColor,
                        topLeft = Offset(inset, inset),
                        size = strokeSize,
                        cornerRadius = innerCr,
                        style = Stroke(width = strokePx),
                    )
                }
            }
        }
}

/**
 * Pure-Foundation LOD surface container wrapping [biliGlassSurface].
 */
@Composable
fun BiliGlassSurface(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    focused: Boolean = false,
    selected: Boolean = false,
    accentBorder: Color? = null,
    configOverride: BiliGlassVisualConfig? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.biliGlassSurface(
            corner = corner,
            focused = focused,
            selected = selected,
            accentBorder = accentBorder,
            configOverride = configOverride,
        ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Pill-capsule navigation item styled with the 4-step M3 Tonal palette or LOD glass surface.
 */
@Composable
fun BiliGlassPillNavItem(
    selected: Boolean,
    focused: Boolean,
    modifier: Modifier = Modifier,
    configOverride: BiliGlassVisualConfig? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val config = configOverride ?: LocalBiliGlassVisualConfig.current
    val m3 = config.m3Tonal
    Row(
        modifier = modifier
            .biliGlassSurface(
                corner = 999.dp,
                focused = focused,
                selected = selected,
                accentBorder = if (focused) m3.pillFocusedBorder else null,
                configOverride = config,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
