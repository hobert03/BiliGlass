package blbl.cat3399.aerial.ui

import android.content.Context
import blbl.cat3399.aerial.audio.DolbyDecoderMode
import blbl.cat3399.aerial.audio.DolbyVisionPolicy
import blbl.cat3399.aerial.glass.GlassThemeMode
import blbl.cat3399.aerial.glass.GlassVisualStyle
import blbl.cat3399.core.device.AudioDecodeRecommendation
import blbl.cat3399.core.device.DeviceProfileEngine
import blbl.cat3399.core.device.RecommendedDeviceDefaults
import blbl.cat3399.core.net.BiliClient
import blbl.cat3399.player.hdr.HdrModePolicy
import blbl.cat3399.ui.theme.AccentColorStyle
import blbl.cat3399.ui.theme.BiliGlassThemeStyle
import blbl.cat3399.ui.theme.RenderEffectTier

object AerialPrefs {
    private const val FILE = "aerial_bili_prefs"
    private const val KEY_DOLBY_MODE = "dolby_decoder_mode"
    private const val KEY_DV_POLICY = "dolby_vision_policy"
    private const val KEY_VISUAL_STYLE = "visual_style"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_BILIGLASS_THEME_STYLE = "biliglass_theme_style"
    private const val KEY_ACCENT_COLOR_STYLE = "accent_color_style"
    private const val KEY_AMBIENT_BACKDROP = "ambient_backdrop"
    private const val KEY_WSOLA_SPEED = "wsola_speed_enabled"
    private const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
    private const val KEY_SINGLE_LOOP = "single_loop_enabled"
    private const val KEY_MATCH_FRAME_RATE = "match_frame_rate"
    private const val KEY_SMART_CODEC = "smart_codec_mode"
    private const val KEY_DM_OPACITY = "dm_opacity"
    private const val KEY_DM_FONT_SP = "dm_font_sp"
    private const val KEY_DM_AREA = "dm_area"
    private const val KEY_FIRST_RUN_PROFILE_APPLIED = "first_run_device_profile_applied"
    private const val KEY_LAST_UPDATE_CHECK_AT_MS = "last_update_check_at_ms"
    const val UPDATE_CHECK_INTERVAL_MS = 7L * 24L * 60L * 60L * 1000L

    private fun sp(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun getDolbyDecoderMode(context: Context): DolbyDecoderMode =
        DolbyDecoderMode.fromPref(sp(context).getString(KEY_DOLBY_MODE, DolbyDecoderMode.PREFER_FFMPEG.prefValue))

    fun setDolbyDecoderMode(context: Context, mode: DolbyDecoderMode) {
        sp(context).edit().putString(KEY_DOLBY_MODE, mode.prefValue).apply()
    }

    fun getDolbyVisionPolicy(context: Context): DolbyVisionPolicy =
        DolbyVisionPolicy.fromPref(sp(context).getString(KEY_DV_POLICY, DolbyVisionPolicy.AUTO.prefValue))

    fun setDolbyVisionPolicy(context: Context, policy: DolbyVisionPolicy) {
        sp(context).edit().putString(KEY_DV_POLICY, policy.prefValue).apply()
    }

    fun getVisualStyle(context: Context): GlassVisualStyle =
        GlassVisualStyle.fromPref(sp(context).getString(KEY_VISUAL_STYLE, GlassVisualStyle.LIQUID_GLASS.prefValue))

    fun setVisualStyle(context: Context, style: GlassVisualStyle) {
        sp(context).edit().putString(KEY_VISUAL_STYLE, style.prefValue).apply()
    }

    fun getThemeMode(context: Context): GlassThemeMode =
        GlassThemeMode.fromPref(sp(context).getString(KEY_THEME_MODE, GlassThemeMode.LIGHT.prefValue))

    fun setThemeMode(context: Context, mode: GlassThemeMode) {
        sp(context).edit().putString(KEY_THEME_MODE, mode.prefValue).apply()
    }

    /**
     * 4 selectable themes: LIQUID_LIGHT, LIQUID_DARK, GAPPS_LIGHT, GAPPS_DARK.
     * Smoothly migrates legacy `gm3_expressive` / `m3_tonal` values to GAPPS_LIGHT.
     */
    fun getBiliGlassThemeStyle(context: Context): BiliGlassThemeStyle {
        val raw = sp(context).getString(KEY_BILIGLASS_THEME_STYLE, null)
        if (!raw.isNullOrBlank()) {
            val resolved = BiliGlassThemeStyle.fromPref(raw)
            if (resolved.prefValue != raw) {
                sp(context).edit().putString(KEY_BILIGLASS_THEME_STYLE, resolved.prefValue).apply()
            }
            return resolved
        }
        return when {
            getVisualStyle(context) == GlassVisualStyle.M3_TONAL -> BiliGlassThemeStyle.GAPPS_LIGHT
            getThemeMode(context) == GlassThemeMode.DARK -> BiliGlassThemeStyle.LIQUID_DARK
            else -> BiliGlassThemeStyle.LIQUID_LIGHT
        }
    }

    fun setBiliGlassThemeStyle(context: Context, style: BiliGlassThemeStyle) {
        val (vis, mode) = when (style) {
            BiliGlassThemeStyle.LIQUID_LIGHT -> GlassVisualStyle.LIQUID_GLASS to GlassThemeMode.LIGHT
            BiliGlassThemeStyle.LIQUID_DARK -> GlassVisualStyle.LIQUID_GLASS to GlassThemeMode.DARK
            BiliGlassThemeStyle.GAPPS_LIGHT -> GlassVisualStyle.M3_TONAL to GlassThemeMode.LIGHT
            BiliGlassThemeStyle.GAPPS_DARK -> GlassVisualStyle.M3_TONAL to GlassThemeMode.DARK
        }
        sp(context).edit()
            .putString(KEY_BILIGLASS_THEME_STYLE, style.prefValue)
            .putString(KEY_VISUAL_STYLE, vis.prefValue)
            .putString(KEY_THEME_MODE, mode.prefValue)
            .putBoolean(KEY_AMBIENT_BACKDROP, !style.isGapps)
            .apply()
    }

    fun getAccentColorStyle(context: Context): AccentColorStyle =
        AccentColorStyle.fromPref(sp(context).getString(KEY_ACCENT_COLOR_STYLE, AccentColorStyle.DEFAULT.prefValue))

    fun setAccentColorStyle(context: Context, style: AccentColorStyle) {
        sp(context).edit().putString(KEY_ACCENT_COLOR_STYLE, style.prefValue).apply()
    }

    fun isAmbientBackdropEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_AMBIENT_BACKDROP, true)

    fun setAmbientBackdropEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_AMBIENT_BACKDROP, enabled).apply()
    }

    fun isWsolaEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_WSOLA_SPEED, true)

    fun setWsolaEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_WSOLA_SPEED, enabled).apply()
    }

    fun isAutoPlayNextEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_AUTO_PLAY_NEXT, true)

    fun setAutoPlayNextEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_AUTO_PLAY_NEXT, enabled).apply()
    }

    fun isSingleLoopEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_SINGLE_LOOP, false)

    fun setSingleLoopEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_SINGLE_LOOP, enabled).apply()
    }

    fun getLastUpdateCheckAtMs(context: Context): Long =
        sp(context).getLong(KEY_LAST_UPDATE_CHECK_AT_MS, 0L)

    fun setLastUpdateCheckAtMs(context: Context, timestampMs: Long) {
        sp(context).edit().putLong(KEY_LAST_UPDATE_CHECK_AT_MS, timestampMs).apply()
    }

    fun isMatchFrameRateEnabled(context: Context): Boolean =
        sp(context).getBoolean(KEY_MATCH_FRAME_RATE, false)

    fun setMatchFrameRateEnabled(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_MATCH_FRAME_RATE, enabled).apply()
    }

    /** "AUTO" (chip-aware), "HEVC", "AV1", or "AVC". */
    fun getPreferredCodecMode(context: Context): String =
        sp(context).getString(KEY_SMART_CODEC, "AUTO") ?: "AUTO"

    fun setPreferredCodecMode(context: Context, mode: String) {
        sp(context).edit().putString(KEY_SMART_CODEC, mode).apply()
        if (mode != "AUTO") setPreferredCodec(mode)
    }

    fun getDanmakuOpacity(context: Context): Float =
        sp(context).getFloat(KEY_DM_OPACITY, 0.85f).coerceIn(0.25f, 1.0f)

    fun setDanmakuOpacity(context: Context, opacity: Float) {
        sp(context).edit().putFloat(KEY_DM_OPACITY, opacity.coerceIn(0.25f, 1.0f)).apply()
    }

    fun getDanmakuFontSizeSp(context: Context): Float =
        sp(context).getFloat(KEY_DM_FONT_SP, 18f).coerceIn(14f, 26f)

    fun setDanmakuFontSizeSp(context: Context, spVal: Float) {
        sp(context).edit().putFloat(KEY_DM_FONT_SP, spVal.coerceIn(14f, 26f)).apply()
    }

    fun getDanmakuArea(context: Context): Float =
        sp(context).getFloat(KEY_DM_AREA, 0.65f).coerceIn(0.25f, 1.0f)

    fun setDanmakuArea(context: Context, area: Float) {
        sp(context).edit().putFloat(KEY_DM_AREA, area.coerceIn(0.25f, 1.0f)).apply()
    }

    fun preferredAudioId(): Int = BiliClient.prefs.playerPreferredAudioId
    fun setPreferredAudioId(id: Int) {
        BiliClient.prefs.playerPreferredAudioId = id
    }

    fun preferredQn(): Int = BiliClient.prefs.playerPreferredQn
    fun setPreferredQn(qn: Int) {
        BiliClient.prefs.playerPreferredQn = qn
    }

    fun preferredCodec(): String = BiliClient.prefs.playerPreferredCodec
    fun setPreferredCodec(codec: String) {
        BiliClient.prefs.playerPreferredCodec = codec
    }

    fun danmakuEnabled(): Boolean = BiliClient.prefs.danmakuEnabled
    fun setDanmakuEnabled(enabled: Boolean) {
        BiliClient.prefs.danmakuEnabled = enabled
    }

    /**
     * Applies [DeviceProfileEngine] recommended defaults once on first launch.
     * Never overwrites settings that the user has already customized.
     */
    fun applyFirstRunDeviceDefaultsIfNeeded(context: Context): Boolean {
        val prefs = sp(context)
        if (prefs.getBoolean(KEY_FIRST_RUN_PROFILE_APPLIED, false)) return false
        val snap = DeviceProfileEngine.getSnapshot(context)
        writeRecommendedDefaults(context, snap.recommended, markOnlyMissing = true)
        prefs.edit().putBoolean(KEY_FIRST_RUN_PROFILE_APPLIED, true).apply()
        return true
    }

    /**
     * One-click "Restore Recommended Settings" for the detected hardware tier.
     */
    fun restoreDeviceRecommendedDefaults(context: Context): RecommendedDeviceDefaults {
        val snap = DeviceProfileEngine.getSnapshot(context)
        val rec = DeviceProfileEngine.recommendedDefaults(snap.tier)
        writeRecommendedDefaults(context, rec, markOnlyMissing = false)
        sp(context).edit().putBoolean(KEY_FIRST_RUN_PROFILE_APPLIED, true).apply()
        return rec
    }

    private fun writeRecommendedDefaults(
        context: Context,
        rec: RecommendedDeviceDefaults,
        markOnlyMissing: Boolean,
    ) {
        val prefs = sp(context)
        val editor = prefs.edit()
        val style = if (rec.renderEffectTier == RenderEffectTier.PRESET_ANIM) {
            GlassVisualStyle.M3_TONAL
        } else {
            GlassVisualStyle.LIQUID_GLASS
        }
        val theme = if (rec.preferDarkTheme) GlassThemeMode.DARK else GlassThemeMode.LIGHT
        val dvPol = when (rec.hdrPolicy) {
            HdrModePolicy.AUTO -> DolbyVisionPolicy.AUTO
            HdrModePolicy.FORCE_OFF -> DolbyVisionPolicy.OFF
            HdrModePolicy.FORCE_ON -> DolbyVisionPolicy.FORCE_ON
        }
        val audioMode = when (rec.audioDecode) {
            AudioDecodeRecommendation.AUTO -> DolbyDecoderMode.AUTO_MS12_FFMPEG
            AudioDecodeRecommendation.FFMPEG_SW -> DolbyDecoderMode.PREFER_FFMPEG
        }
        if (!markOnlyMissing || !prefs.contains(KEY_VISUAL_STYLE)) {
            editor.putString(KEY_VISUAL_STYLE, style.prefValue)
        }
        if (!markOnlyMissing || !prefs.contains(KEY_THEME_MODE)) {
            editor.putString(KEY_THEME_MODE, theme.prefValue)
        }
        if (!markOnlyMissing || !prefs.contains(KEY_AMBIENT_BACKDROP)) {
            editor.putBoolean(KEY_AMBIENT_BACKDROP, rec.renderEffectTier != RenderEffectTier.PRESET_ANIM)
        }
        if (!markOnlyMissing || !prefs.contains(KEY_DV_POLICY)) {
            editor.putString(KEY_DV_POLICY, dvPol.prefValue)
        }
        if (!markOnlyMissing || !prefs.contains(KEY_DOLBY_MODE)) {
            editor.putString(KEY_DOLBY_MODE, audioMode.prefValue)
        }
        editor.apply()
    }
}
