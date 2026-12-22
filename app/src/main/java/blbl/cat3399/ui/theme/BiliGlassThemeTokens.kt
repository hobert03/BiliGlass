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

import androidx.compose.foundation.layout.fillMaxSize
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import kotlin.math.PI

/**
 * Four user-selectable visual themes exposed in Settings:
 * 1. [LIQUID_LIGHT]: iOS-style milky frosted separated capsule islands.
 * 2. [LIQUID_DARK]: Anti-glare dark smoked liquid glass for large TVs.
 * 3. [GAPPS_LIGHT]: Pure solid zero-blur GApps-style warm light theme (`0.dp` shadow, no backdrop).
 * 4. [GAPPS_DARK]: Pure solid zero-blur GApps-style warm dark theme (`0.dp` shadow, no backdrop).
 */
@Immutable
enum class BiliGlassThemeStyle(val prefValue: String, val labelHk: String, val descHk: String) {
    LIQUID_LIGHT("liquid_light", "液態玻璃 · 淺色", "iOS 乳白磨砂分離式膠囊島，透底高光與柔和浮空陰影"),
    LIQUID_DARK("liquid_dark", "液態玻璃 · 深色", "大電視防刺眼深色煙燻液態玻璃，分離式膠囊結構"),
    GAPPS_LIGHT("gapps_light", "類 GApps · 淺色", "純實底暖紙淺色分層，零陰影零模糊高對比焦點"),
    GAPPS_DARK("gapps_dark", "類 GApps · 深色", "純實底暖炭深色分層，零陰影零模糊護眼焦點");

    val isGapps: Boolean
        get() = this == GAPPS_LIGHT || this == GAPPS_DARK

    companion object {
        fun fromPref(value: String?): BiliGlassThemeStyle = when (value) {
            LIQUID_LIGHT.prefValue -> LIQUID_LIGHT
            LIQUID_DARK.prefValue -> LIQUID_DARK
            GAPPS_LIGHT.prefValue -> GAPPS_LIGHT
            GAPPS_DARK.prefValue -> GAPPS_DARK
            "gm3_expressive", "m3_tonal" -> GAPPS_LIGHT
            else -> GAPPS_LIGHT
        }
    }
}

/**
 * Six user-selectable accent color styles (DEFAULT preserves warm GApps / Liquid Glass accent).
 */
@Immutable
enum class AccentColorStyle(
    val prefValue: String,
    val labelHk: String,
    val swatchLight: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val swatchDark: Color,
    val darkContainer: Color,
    val darkOnContainer: Color,
) {
    DEFAULT(
        "default", "預設",
        Color(0xFFA44224), Color(0xFFF5D8CC), Color(0xFF3E1D12),
        Color(0xFFF2B48F), Color(0xFF523A2E), Color(0xFFFFE1CE),
    ),
    TVOS(
        "tvos", "類 tvOS",
        Color(0xFF1D222B), Color(0xFFDCE1E8), Color(0xFF12151C),
        Color(0xFFEAEFF5), Color(0xFFE4E9F0), Color(0xFF14171D),
    ),
    AC_PINK(
        "ac_pink", "AC 粉",
        Color(0xFFC23B6B), Color(0xFFFADCE7), Color(0xFF521229),
        Color(0xFFFF8FB3), Color(0xFF592639), Color(0xFFFFD9E5),
    ),
    HYPER_BLUE(
        "hyper_blue", "Hyper 藍",
        Color(0xFF1D63D6), Color(0xFFDAE7FF), Color(0xFF0D2C66),
        Color(0xFF82B4FF), Color(0xFF1E3A66), Color(0xFFDCE9FF),
    ),
    XM_ORANGE(
        "xm_orange", "XM 橙",
        Color(0xFFD4520A), Color(0xFFFDE2D1), Color(0xFF571F03),
        Color(0xFFFFA366), Color(0xFF5C3116), Color(0xFFFFE2CC),
    ),
    OP_GREEN(
        "op_green", "OP 綠",
        Color(0xFF1E824C), Color(0xFFD6F0E0), Color(0xFF0B3D22),
        Color(0xFF74D69D), Color(0xFF1B472E), Color(0xFFD8F7E4),
    );

    companion object {
        fun fromPref(value: String?): AccentColorStyle =
            entries.firstOrNull { it.prefValue == value } ?: DEFAULT
    }
}

/**
 * Exact 8 core color tokens (+ optional hairline divider) for GApps Light/Dark & Settings UI.
 */
@Immutable
data class GappsColorTokens(
    val background: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val focusBorder: Color,
    val divider: Color,
)

/**
 * Holder for the shared backdrop [GraphicsLayer] recorded by [BiliGlassBackdropHost].
 * When `isPlayingVideo == true`, recording is skipped automatically to preserve 4K/DV/HDR pacing.
 */
class BiliGlassBackdropState(
    val layer: GraphicsLayer,
    var rootOffset: Offset = Offset.Zero,
    var enabled: Boolean = true,
    var isRecording: Boolean = false,
)

val LocalBiliGlassBackdropState = compositionLocalOf<BiliGlassBackdropState?> { null }

/**
 * Lightweight Compose Foundation backdrop host using `rememberGraphicsLayer()`.
 * Wrap the main content canvas with this host so floating glass islands (nav rail,
 * Bangumi episode drawer, player bottom bar) can sample real background pixels on API 33+.
 * Automatically stops recording when `config.isPlayingVideo == true`.
 */
@Composable
fun BiliGlassBackdropHost(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backdrop: @Composable BoxScope.() -> Unit,
    overlay: @Composable BoxScope.() -> Unit,
) {
    val config = LocalBiliGlassVisualConfig.current
    val canSample = enabled &&
        !config.isPlayingVideo &&
        config.effectiveTier == RenderEffectTier.REALTIME_GLASS &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val graphicsLayer = rememberGraphicsLayer()
    val state = remember(graphicsLayer) { BiliGlassBackdropState(layer = graphicsLayer) }
    state.enabled = canSample

    CompositionLocalProvider(LocalBiliGlassBackdropState provides state) {
        Box(modifier = modifier) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        state.rootOffset = coords.positionInRoot()
                    }
                    .drawWithContent {
                        if (state.enabled && !state.isRecording) {
                            state.isRecording = true
                            try {
                                graphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                            } finally {
                                state.isRecording = false
                            }
                            drawLayer(graphicsLayer)
                        } else {
                            drawContent()
                        }
                    },
            ) {
                // CRITICAL: Null out LocalBiliGlassBackdropState inside the recorded backdrop subtree
                // so no child can ever drawLayer(backdropState.layer) inside its own record() pass,
                // preventing RenderNode::prepareTreeImpl infinite recursion (SIGSEGV stack overflow).
                CompositionLocalProvider(LocalBiliGlassBackdropState provides null) {
                    backdrop()
                }
            }
            overlay()
        }
    }
}

/**
 * M3 Expressive grouped-card rounded shape:
 * outer corners = 22dp, inner abutting corners = 4dp (pair with 2dp gap).
 */
fun expressiveGroupShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 4.dp
    val isFirst = index == 0
    val isLast = index >= count - 1
    return RoundedCornerShape(
        topStart = if (isFirst) outer else inner,
        topEnd = if (isFirst) outer else inner,
        bottomStart = if (isLast) outer else inner,
        bottomEnd = if (isLast) outer else inner,
    )
}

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
        onSurface = Color(0xFFF2F4F8),
        onSurfaceVariant = Color(0xFFB5BFCE),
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
        // bdfun-style bright translucent frosted glass: lower white alpha lets poster colors shine through cleanly
        containerFill = Color(0xFFFFFFFF).copy(alpha = 0.48f),
        focusedFill = Color(0xFFFFFFFF).copy(alpha = 0.68f),
        subtleStroke = Color.White.copy(alpha = 0.82f),
        specularHighlight = Color(0xFFFFFFFF),
        ambientHighlightAlpha = 0.42f,
        bottomShadowTint = Color(0x10182438),
        focusRim = accent,
    )

    fun gappsLightTokens(): GappsColorTokens = GappsColorTokens(
        background = Color(0xFFF7F3EE),
        surfaceContainer = Color(0xFFEFE9E1),
        surfaceContainerHigh = Color(0xFFE7DFD5),
        secondaryContainer = Color(0xFFF5D8CC),
        onSecondaryContainer = Color(0xFF3E1D12),
        onSurface = Color(0xFF1F1B18),
        onSurfaceVariant = Color(0xFF5A4F46),
        focusBorder = Color(0xFFA44224),
        divider = Color(0xFFD8CFC4),
    )

    fun gappsDarkTokens(): GappsColorTokens = GappsColorTokens(
        background = Color(0xFF141210),
        surfaceContainer = Color(0xFF1F1B18),
        surfaceContainerHigh = Color(0xFF2A2521),
        secondaryContainer = Color(0xFF523A2E),
        onSecondaryContainer = Color(0xFFFFE1CE),
        onSurface = Color(0xFFEDE6DF),
        onSurfaceVariant = Color(0xFFC2B6AB),
        focusBorder = Color(0xFFF2B48F),
        divider = Color(0xFF3A332D),
    )

    fun m3GappsLight(): M3TonalTokens {
        val g = gappsLightTokens()
        return M3TonalTokens(
            isDark = false,
            surfaceLowest = g.background,
            surfaceLow = g.surfaceContainer,
            surfaceContainer = g.surfaceContainer,
            surfaceHigh = g.surfaceContainerHigh,
            onSurface = g.onSurface,
            onSurfaceVariant = g.onSurfaceVariant,
            outlineSubtle = g.divider,
            pillContainer = g.surfaceContainerHigh,
            pillActiveContainer = g.secondaryContainer,
            pillActiveContent = g.onSecondaryContainer,
            pillFocusedBorder = g.focusBorder,
            accent = g.focusBorder,
            dolbyGold = Color(0xFF9C7214),
        )
    }

    fun m3GappsDark(): M3TonalTokens {
        val g = gappsDarkTokens()
        return M3TonalTokens(
            isDark = true,
            surfaceLowest = g.background,
            surfaceLow = g.surfaceContainer,
            surfaceContainer = g.surfaceContainer,
            surfaceHigh = g.surfaceContainerHigh,
            onSurface = g.onSurface,
            onSurfaceVariant = g.onSurfaceVariant,
            outlineSubtle = g.divider,
            pillContainer = g.surfaceContainerHigh,
            pillActiveContainer = g.secondaryContainer,
            pillActiveContent = g.onSecondaryContainer,
            pillFocusedBorder = g.focusBorder,
            accent = g.focusBorder,
            dolbyGold = Color(0xFFE0BD6A),
        )
    }

    fun buildConfig(
        style: BiliGlassThemeStyle,
        systemDark: Boolean = false,
        isPlayingVideo: Boolean = false,
        accentStyle: AccentColorStyle = AccentColorStyle.DEFAULT,
    ): BiliGlassVisualConfig {
        val supportsAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val base = when (style) {
            BiliGlassThemeStyle.LIQUID_LIGHT -> BiliGlassVisualConfig(
                tier = if (supportsAgsl) RenderEffectTier.REALTIME_GLASS else RenderEffectTier.SEMI_REALTIME,
                isDark = false,
                isPlayingVideo = isPlayingVideo,
                m3Tonal = m3TonalLight(),
                glassOptical = glassOpticalLight(),
            )
            BiliGlassThemeStyle.LIQUID_DARK -> BiliGlassVisualConfig(
                tier = if (supportsAgsl) RenderEffectTier.REALTIME_GLASS else RenderEffectTier.SEMI_REALTIME,
                isDark = true,
                isPlayingVideo = isPlayingVideo,
                m3Tonal = m3TonalDark(),
                glassOptical = glassOpticalDark(),
            )
            BiliGlassThemeStyle.GAPPS_LIGHT -> BiliGlassVisualConfig(
                tier = RenderEffectTier.PRESET_ANIM,
                isDark = false,
                isPlayingVideo = isPlayingVideo,
                m3Tonal = m3GappsLight(),
                glassOptical = glassOpticalLight(),
            )
            BiliGlassThemeStyle.GAPPS_DARK -> BiliGlassVisualConfig(
                tier = RenderEffectTier.PRESET_ANIM,
                isDark = true,
                isPlayingVideo = isPlayingVideo,
                m3Tonal = m3GappsDark(),
                glassOptical = glassOpticalDark(),
            )
        }
        if (accentStyle == AccentColorStyle.DEFAULT) return base
        val dark = base.isDark
        val border = if (dark) accentStyle.swatchDark else accentStyle.swatchLight
        val container = if (dark) accentStyle.darkContainer else accentStyle.lightContainer
        val onContainer = if (dark) accentStyle.darkOnContainer else accentStyle.lightOnContainer
        return base.copy(
            m3Tonal = base.m3Tonal.copy(
                accent = border,
                pillFocusedBorder = border,
                pillActiveContainer = container,
                pillActiveContent = onContainer,
            ),
            glassOptical = base.glassOptical.copy(
                focusRim = border,
            ),
        )
    }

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

    /**
     * iOS 26-style Liquid Glass AGSL shader (API 33+):
     * - Background vibrancy (saturation boost + subtle brightness lift)
     * - Nonlinear convex-meniscus SDF edge lens refraction + subtle RGB chromatic dispersion
     * - Surface-normal directional inner specular rim (strong top-left key light + soft bottom-right bounce)
     */
    const val REFRACTION_DISPERSION_AGSL: String = """
uniform shader content;
uniform float2 size;
uniform float cornerRadius;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float dispersion;
uniform float saturationBoost;
uniform float brightnessLift;
uniform float isLight;

$ROUNDED_RECT_SDF

float circleMap(float x) {
    return 1.0 - sqrt(max(0.0, 1.0 - x * x));
}

half3 applyVibrancy(half3 rgb, float satBoost, float lift) {
    float luma = dot(float3(rgb), float3(0.2126, 0.7152, 0.0722));
    float3 boosted = mix(float3(luma), float3(rgb), satBoost) + float3(lift);
    return half3(clamp(boosted, 0.0, 1.0));
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centered = coord - halfSize;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float sd = sdRoundedRect(centered, halfSize, r);
    if (-sd >= refractionHeight) {
        half4 base = content.eval(coord);
        return half4(applyVibrancy(base.rgb, saturationBoost, brightnessLift), base.a);
    }
    sd = min(sd, 0.0);
    float t = clamp(1.0 - (-sd / max(refractionHeight, 1.0)), 0.0, 1.0);
    float edge = circleMap(t);
    float smoothEdge = edge * edge * (3.0 - 2.0 * edge);
    float d = mix(edge, smoothEdge, 0.55) * refractionAmount;
    float gradRadius = min(r * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centered, halfSize, gradRadius);
    // Nonlinear convex lens pull along inward normal + subtle radial edge magnification
    float2 radialPull = centered * (-0.045 * edge);
    float2 shift = -d * grad + radialPull;
    float2 disp = edge * dispersion * grad;
    half4 colR = content.eval(coord + shift + disp);
    half4 colG = content.eval(coord + shift);
    half4 colB = content.eval(coord + shift - disp);
    half3 refracted = applyVibrancy(half3(colR.r, colG.g, colB.b), saturationBoost, brightnessLift);

    // Directional Fresnel specular rim driven by rounded-rect surface normal (top-left bright, bottom-right soft)
    float2 lightDir = float2(-0.7071, -0.7071);
    float topLeftSpec = pow(max(dot(grad, lightDir), 0.0), 2.2);
    float bottomRightSpec = pow(max(dot(grad, -lightDir), 0.0), 2.6);
    float fresnel = pow(t, 2.2);
    float specAlpha = fresnel * (
        topLeftSpec * mix(0.36, 0.58, isLight) +
        bottomRightSpec * mix(0.12, 0.22, isLight)
    );
    half3 finalRgb = clamp(refracted + half3(specAlpha), half3(0.0), half3(1.0));
    return half4(finalRgb, colG.a);
}
"""

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createBackdropGlassEffect(
        widthPx: Float,
        heightPx: Float,
        cornerRadiusPx: Float,
        blurRadiusPx: Float,
        refractionHeightPx: Float,
        refractionAmountPx: Float,
        dispersionPx: Float = 3.2f,
        saturationBoost: Float = 1.30f,
        brightnessLift: Float = 0.04f,
        isLight: Boolean = true,
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (widthPx <= 1f || heightPx <= 1f) return null
        return runCatching {
            val blur = RenderEffect.createBlurEffect(
                blurRadiusPx.coerceAtLeast(1f),
                blurRadiusPx.coerceAtLeast(1f),
                Shader.TileMode.CLAMP,
            )
            val shader = RuntimeShader(REFRACTION_DISPERSION_AGSL).apply {
                setFloatUniform("size", widthPx, heightPx)
                setFloatUniform("cornerRadius", cornerRadiusPx)
                setFloatUniform("refractionHeight", refractionHeightPx)
                setFloatUniform("refractionAmount", refractionAmountPx)
                setFloatUniform("dispersion", dispersionPx)
                setFloatUniform("saturationBoost", saturationBoost)
                setFloatUniform("brightnessLift", brightnessLift)
                setFloatUniform("isLight", if (isLight) 1f else 0f)
            }
            val refract = RenderEffect.createRuntimeShaderEffect(shader, "content")
            RenderEffect.createChainEffect(refract, blur).asComposeRenderEffect()
        }.getOrNull()
    }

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
 * Crisp Liquid Glass floating container:
 * Applies Gaussian blur + SDF refraction/dispersion AGSL ONLY to the sampled backdrop child layer
 * so foreground text and icons remain razor-sharp.
 */
@Composable
fun BiliGlassBackdropBox(
    modifier: Modifier = Modifier,
    corner: Dp = 26.dp,
    shapeOverride: RoundedCornerShape? = null,
    focused: Boolean = false,
    selected: Boolean = false,
    blurRadius: Dp = 24.dp,
    shadowElevation: Dp = 6.dp,
    accentBorder: Color? = null,
    configOverride: BiliGlassVisualConfig? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val config = configOverride ?: LocalBiliGlassVisualConfig.current
    val effectiveTier = config.effectiveTier
    val backdropState = LocalBiliGlassBackdropState.current
    val m3 = config.m3Tonal
    val optical = config.glassOptical
    val shape = shapeOverride ?: remember(corner) { RoundedCornerShape(corner) }
    var myOffset by remember { mutableStateOf(Offset.Zero) }

    val canUseBackdrop = backdropState != null &&
        backdropState.enabled &&
        !backdropState.isRecording &&
        effectiveTier == RenderEffectTier.REALTIME_GLASS &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val fillColor = when (effectiveTier) {
        RenderEffectTier.PRESET_ANIM -> when {
            focused -> m3.surfaceHigh
            selected -> m3.pillActiveContainer
            else -> m3.surfaceContainer
        }
        else -> if (canUseBackdrop) {
            if (config.isDark) {
                Color(0xFF141820).copy(alpha = if (focused) 0.34f else 0.28f)
            } else {
                // bdfun translucent bright white capsule over live backdrop
                Color.White.copy(alpha = if (focused) 0.52f else 0.38f)
            }
        } else {
            if (focused) optical.focusedFill else optical.containerFill
        }
    }

    val rimColor = when {
        focused -> accentBorder ?: m3.accent
        accentBorder != null -> accentBorder
        effectiveTier == RenderEffectTier.PRESET_ANIM -> m3.outlineSubtle
        config.isDark -> Color.White.copy(alpha = 0.40f)
        else -> Color.White.copy(alpha = 0.85f)
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords -> myOffset = coords.positionInRoot() }
            .graphicsLayer {
                this.shape = shape
                clip = true
                this.shadowElevation = if (effectiveTier == RenderEffectTier.PRESET_ANIM) 0f else (shadowElevation * 0.65f).toPx()
                this.ambientShadowColor = if (config.isDark) Color.Black.copy(alpha = 0.26f) else Color(0xFF1A2438).copy(alpha = 0.10f)
                this.spotShadowColor = if (config.isDark) Color.Black.copy(alpha = 0.32f) else Color(0xFF1A2438).copy(alpha = 0.14f)
            },
        contentAlignment = contentAlignment,
    ) {
        // Layer 1: sampled & blurred/refracted backdrop ONLY (foreground stays sharp!)
        if (canUseBackdrop && backdropState != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val rPx = corner.toPx()
                            renderEffect = MinimalLiquidGlassAgsl.createBackdropGlassEffect(
                                widthPx = size.width,
                                heightPx = size.height,
                                cornerRadiusPx = rPx,
                                blurRadiusPx = blurRadius.toPx().coerceIn(22.dp.toPx(), 26.dp.toPx()),
                                refractionHeightPx = (rPx * 0.65f).coerceIn(16f, 24f),
                                refractionAmountPx = if (focused) 28f else 22f,
                                dispersionPx = if (focused) 3.6f else 2.8f,
                                saturationBoost = 1.32f,
                                brightnessLift = if (config.isDark) 0.02f else 0.06f,
                                isLight = !config.isDark,
                            )
                        }
                    }
                    .drawWithContent {
                        val dx = backdropState.rootOffset.x - myOffset.x
                        val dy = backdropState.rootOffset.y - myOffset.y
                        translate(left = dx, top = dy) {
                            drawLayer(backdropState.layer)
                        }
                    },
            )
        }
        // Layer 2: bright frosted tint + subtle luminous sheen + crisp 1dp specular white rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(fillColor, shape)
                .drawWithCache {
                    val r = corner.toPx()
                    val cr = CornerRadius(r, r)
                    val strokePx = (if (focused) 1.8.dp else 1.dp).toPx()
                    val inset = strokePx / 2f
                    val innerCr = CornerRadius((r - inset).coerceAtLeast(0f))
                    val strokeSize = Size(
                        width = (size.width - strokePx).coerceAtLeast(0f),
                        height = (size.height - strokePx).coerceAtLeast(0f),
                    )
                    val sheenBrush = if (effectiveTier != RenderEffectTier.PRESET_ANIM) {
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (config.isDark) 0.14f else 0.22f),
                            0.30f to Color.Transparent,
                            1f to if (config.isDark) Color.Black.copy(alpha = 0.12f) else Color.Transparent,
                        )
                    } else null
                    val specularRimBrush = if (effectiveTier != RenderEffectTier.PRESET_ANIM && !focused && accentBorder == null) {
                        if (config.isDark) {
                            Brush.linearGradient(
                                colorStops = arrayOf(
                                    0f to Color.White.copy(alpha = 0.52f),
                                    0.5f to Color.White.copy(alpha = 0.18f),
                                    1f to Color.White.copy(alpha = 0.08f),
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            )
                        } else {
                            Brush.linearGradient(
                                colorStops = arrayOf(
                                    0f to Color.White.copy(alpha = 0.94f),
                                    0.5f to Color.White.copy(alpha = 0.85f),
                                    1f to Color.White.copy(alpha = 0.72f),
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            )
                        }
                    } else null

                    onDrawWithContent {
                        if (sheenBrush != null) {
                            drawRoundRect(brush = sheenBrush, cornerRadius = cr)
                        }
                        if (specularRimBrush != null) {
                            drawRoundRect(
                                brush = specularRimBrush,
                                topLeft = Offset(inset, inset),
                                size = strokeSize,
                                cornerRadius = innerCr,
                                style = Stroke(width = strokePx),
                            )
                        } else {
                            drawRoundRect(
                                color = rimColor,
                                topLeft = Offset(inset, inset),
                                size = strokeSize,
                                cornerRadius = innerCr,
                                style = Stroke(width = strokePx),
                            )
                        }
                    }
                },
        )
        // Layer 3: razor-sharp foreground content
        content()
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
    val backdropState = LocalBiliGlassBackdropState.current
    val hasLiveBackdrop = backdropState != null &&
        backdropState.enabled &&
        effectiveTier == RenderEffectTier.REALTIME_GLASS &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val fillColor = when (effectiveTier) {
        RenderEffectTier.PRESET_ANIM -> when {
            focused -> m3.surfaceHigh
            selected -> m3.pillActiveContainer
            else -> m3.surfaceContainer
        }
        RenderEffectTier.SEMI_REALTIME,
        RenderEffectTier.REALTIME_GLASS -> if (hasLiveBackdrop) {
            if (config.isDark) Color(0xFF1C1C1E).copy(alpha = if (focused) 0.34f else 0.26f)
            else Color.White.copy(alpha = if (focused) 0.55f else 0.45f)
        } else {
            if (focused) optical.focusedFill else optical.containerFill
        }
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
                    refractionHeightPx = (rPx * 0.65f).coerceIn(16f, 24f),
                    refractionAmountPx = if (focused) 20f else 16f,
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
