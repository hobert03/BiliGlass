package blbl.cat3399.aerial.glass

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import blbl.cat3399.R

enum class GlassVisualStyle(val prefValue: String, val labelHk: String) {
    LIQUID_GLASS("liquid_glass", "液態玻璃"),
    M3_TONAL("m3_tonal", "M3 實色省電");

    companion object {
        fun fromPref(value: String?): GlassVisualStyle =
            entries.firstOrNull { it.prefValue == value } ?: LIQUID_GLASS
    }
}

enum class GlassThemeMode(val prefValue: String, val labelHk: String) {
    LIGHT("light", "淺色"),
    DARK("dark", "深色"),
    SYSTEM("system", "跟隨系統");

    companion object {
        fun fromPref(value: String?): GlassThemeMode =
            entries.firstOrNull { it.prefValue == value } ?: LIGHT
    }
}

data class GlassColorTokens(
    val isDark: Boolean,
    val isM3Tonal: Boolean,
    val background: Color,
    val glass: Color,
    val glassDeep: Color,
    val glassCard: Color,
    val cardFocused: Color,
    val glassPill: Color,
    val selectedSurface: Color,
    val osdSurface: Color,
    val fill: Color,
    val fillStrong: Color,
    val hairline: Color,
    val specularTop: Color,
    val specularBottom: Color,
    val label: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val focus: Color,
    val onFocus: Color,
    val accent: Color,
    val biliPink: Color,
    val dolbyGold: Color,
    val dolbyBg: Color,
    val hiResCyan: Color,
    val green: Color,
    val orange: Color,
    val red: Color,
)

private val LightLiquidGlassTokens = GlassColorTokens(
    isDark = false,
    isM3Tonal = false,
    background = Color(0xFFDCE5F2),
    glass = Color(0xC9F6F9FF),
    glassDeep = Color(0xE6F1F5FC),
    glassCard = Color(0xBDFFFFFF),
    cardFocused = Color(0xF5FFFFFF),
    glassPill = Color(0xA6FFFFFF),
    selectedSurface = Color(0xD8FFFFFF),
    osdSurface = Color(0xD6F1F6FC),
    fill = Color(0x1E182438),
    fillStrong = Color(0x30182438),
    hairline = Color(0x361E2A3F),
    specularTop = Color(0xF5FFFFFF),
    specularBottom = Color(0x52FFFFFF),
    label = Color(0xFF141924),
    secondaryLabel = Color(0xA8263146),
    tertiaryLabel = Color(0x7034425B),
    focus = Color(0xFFFFFFFF),
    onFocus = Color(0xFF0A66E6),
    accent = Color(0xFF007AFF),
    biliPink = Color(0xFFE94D7A),
    dolbyGold = Color(0xFFC47F00),
    dolbyBg = Color(0x33F6B93B),
    hiResCyan = Color(0xFF0088CC),
    green = Color(0xFF1FA64A),
    orange = Color(0xFFD97706),
    red = Color(0xFFD93025),
)

private val DarkLiquidGlassTokens = GlassColorTokens(
    isDark = true,
    isM3Tonal = false,
    background = Color(0xFF0C1018),
    glass = Color(0xBA1E2636),
    glassDeep = Color(0xE6171E2C),
    glassCard = Color(0xAE202838),
    cardFocused = Color(0xE82A3448),
    glassPill = Color(0x99252F42),
    selectedSurface = Color(0xCC314059),
    osdSurface = Color(0xD6151C28),
    fill = Color(0x28FFFFFF),
    fillStrong = Color(0x3DFFFFFF),
    hairline = Color(0x38FFFFFF),
    specularTop = Color(0x88FFFFFF),
    specularBottom = Color(0x26FFFFFF),
    label = Color(0xFFF3F6FC),
    secondaryLabel = Color(0xB8C5D1E5),
    tertiaryLabel = Color(0x829AA8C0),
    focus = Color(0xFFF5F7FB),
    onFocus = Color(0xFF0D1420),
    accent = Color(0xFF4DA3FF),
    biliPink = Color(0xFFFF6699),
    dolbyGold = Color(0xFFF6C244),
    dolbyBg = Color(0x3DF6B93B),
    hiResCyan = Color(0xFF38BDF8),
    green = Color(0xFF34D399),
    orange = Color(0xFFFBBF24),
    red = Color(0xFFF87171),
)

// Material 3 Tonal Elevation solid tokens (zero glass sheen, zero backdrop blur — fast & low-power)
private val LightM3TonalTokens = GlassColorTokens(
    isDark = false,
    isM3Tonal = true,
    background = Color(0xFFF4F6FB),         // M3 Surface
    glass = Color(0xFFE9EEF7),              // M3 Surface Container
    glassDeep = Color(0xFFE1E8F4),          // M3 Surface Container High
    glassCard = Color(0xFFFFFFFF),          // M3 Surface Container Lowest
    cardFocused = Color(0xFFD3E3FD),        // M3 Primary Container
    glassPill = Color(0xFFEDF1F9),          // M3 Surface Container Low
    selectedSurface = Color(0xFFD3E3FD),    // M3 Secondary/Primary Container
    osdSurface = Color(0xF2E9EEF7),
    fill = Color(0xFFDEE4F0),
    fillStrong = Color(0xFFCFD8EA),
    hairline = Color(0xFFC4CDDC),           // M3 Outline Variant
    specularTop = Color(0xFFC4CDDC),
    specularBottom = Color(0xFFC4CDDC),
    label = Color(0xFF191C20),              // M3 On Surface
    secondaryLabel = Color(0xFF44474F),     // M3 On Surface Variant
    tertiaryLabel = Color(0xFF74777F),      // M3 Outline
    focus = Color(0xFF0B57D0),              // M3 Primary
    onFocus = Color(0xFFFFFFFF),            // M3 On Primary
    accent = Color(0xFF0B57D0),
    biliPink = Color(0xFFD83B6A),
    dolbyGold = Color(0xFFB47000),
    dolbyBg = Color(0x28F6B93B),
    hiResCyan = Color(0xFF006783),
    green = Color(0xFF146C2E),
    orange = Color(0xFFB25E02),
    red = Color(0xFFB3261E),
)

private val DarkM3TonalTokens = GlassColorTokens(
    isDark = true,
    isM3Tonal = true,
    background = Color(0xFF111318),         // M3 Dark Surface
    glass = Color(0xFF1D2026),              // M3 Dark Surface Container
    glassDeep = Color(0xFF23272F),          // M3 Dark Surface Container High
    glassCard = Color(0xFF191C22),          // M3 Dark Surface Container Low
    cardFocused = Color(0xFF2A313E),        // M3 Dark Surface Container Highest
    glassPill = Color(0xFF252932),          // M3 Dark Tonal Pill
    selectedSurface = Color(0xFF284777),    // M3 Dark Primary Container
    osdSurface = Color(0xF01B1E24),
    fill = Color(0xFF2A2E37),
    fillStrong = Color(0xFF353A45),
    hairline = Color(0xFF434752),           // M3 Dark Outline Variant
    specularTop = Color(0xFF434752),
    specularBottom = Color(0xFF434752),
    label = Color(0xFFE2E2E9),              // M3 Dark On Surface
    secondaryLabel = Color(0xFFC4C6D0),     // M3 Dark On Surface Variant
    tertiaryLabel = Color(0xFF8E9099),      // M3 Dark Outline
    focus = Color(0xFFA8C7FA),              // M3 Dark Primary
    onFocus = Color(0xFF062E6F),            // M3 Dark On Primary
    accent = Color(0xFFA8C7FA),
    biliPink = Color(0xFFFF88AC),
    dolbyGold = Color(0xFFF6C244),
    dolbyBg = Color(0x36F6B93B),
    hiResCyan = Color(0xFF7BD0FF),
    green = Color(0xFF6DD58C),
    orange = Color(0xFFFFB74D),
    red = Color(0xFFF2B8B5),
)

/**
 * Dynamic reactive palette supporting:
 * - Visual Style: Liquid Glass vs Material 3 Tonal (solid, zero-blur low-power mode)
 * - Theme Mode: Light / Dark / Follow System
 */
object GlassPalette {
    var tokens by mutableStateOf(LightLiquidGlassTokens)
        private set

    fun applyTheme(style: GlassVisualStyle, mode: GlassThemeMode, systemDark: Boolean) {
        val dark = when (mode) {
            GlassThemeMode.LIGHT -> false
            GlassThemeMode.DARK -> true
            GlassThemeMode.SYSTEM -> systemDark
        }
        tokens = when {
            style == GlassVisualStyle.M3_TONAL && dark -> DarkM3TonalTokens
            style == GlassVisualStyle.M3_TONAL -> LightM3TonalTokens
            dark -> DarkLiquidGlassTokens
            else -> LightLiquidGlassTokens
        }
    }

    val isDark: Boolean get() = tokens.isDark
    val isM3Tonal: Boolean get() = tokens.isM3Tonal
    val Background: Color get() = tokens.background
    val Glass: Color get() = tokens.glass
    val GlassDeep: Color get() = tokens.glassDeep
    val GlassCard: Color get() = tokens.glassCard
    val CardFocused: Color get() = tokens.cardFocused
    val GlassPill: Color get() = tokens.glassPill
    val SelectedSurface: Color get() = tokens.selectedSurface
    val OsdSurface: Color get() = tokens.osdSurface
    val Fill: Color get() = tokens.fill
    val FillStrong: Color get() = tokens.fillStrong
    val Hairline: Color get() = tokens.hairline
    val SpecularTop: Color get() = tokens.specularTop
    val SpecularBottom: Color get() = tokens.specularBottom
    val Label: Color get() = tokens.label
    val SecondaryLabel: Color get() = tokens.secondaryLabel
    val TertiaryLabel: Color get() = tokens.tertiaryLabel
    val Focus: Color get() = tokens.focus
    val OnFocus: Color get() = tokens.onFocus
    val Accent: Color get() = tokens.accent
    val BiliPink: Color get() = tokens.biliPink
    val DolbyGold: Color get() = tokens.dolbyGold
    val DolbyBg: Color get() = tokens.dolbyBg
    val HiResCyan: Color get() = tokens.hiResCyan
    val Green: Color get() = tokens.green
    val Orange: Color get() = tokens.orange
    val Red: Color get() = tokens.red
}

object GlassMotion {
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val Drawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
}

@OptIn(ExperimentalTextApi::class)
private fun interFont(opticalSize: Float): FontFamily =
    if (Build.VERSION.SDK_INT < 26) {
        FontFamily.SansSerif
    } else {
        FontFamily(
            listOf(400, 500, 600, 700).map { w ->
                Font(
                    resId = R.font.inter,
                    weight = FontWeight(w),
                    variationSettings = FontVariation.Settings(
                        FontVariation.weight(w),
                        FontVariation.Setting("opsz", opticalSize),
                    ),
                )
            },
        )
    }

val InterText: FontFamily = interFont(14f)
val InterDisplay: FontFamily = interFont(32f)

object GlassType {
    val LargeTitle: TextStyle
        get() = TextStyle(
            fontFamily = InterDisplay,
            fontWeight = FontWeight.W700,
            fontSize = 26.sp,
            letterSpacing = (-0.015).em,
            color = GlassPalette.Label,
        )
    val Title: TextStyle
        get() = TextStyle(
            fontFamily = InterDisplay,
            fontWeight = FontWeight.W600,
            fontSize = 19.sp,
            letterSpacing = (-0.01).em,
            color = GlassPalette.Label,
        )
    val Headline: TextStyle
        get() = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.W600,
            fontSize = 15.sp,
            letterSpacing = (-0.005).em,
            color = GlassPalette.Label,
        )
    val Body: TextStyle
        get() = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.W500,
            fontSize = 14.sp,
            color = GlassPalette.Label,
        )
    val Callout: TextStyle
        get() = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.W500,
            fontSize = 12.sp,
            color = GlassPalette.SecondaryLabel,
        )
    val Caption: TextStyle
        get() = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.W500,
            fontSize = 11.sp,
            letterSpacing = 0.01.em,
            color = GlassPalette.SecondaryLabel,
        )
    val Badge: TextStyle
        get() = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.W700,
            fontSize = 10.sp,
            letterSpacing = 0.03.em,
            color = Color.White,
        )
}
