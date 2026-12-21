package blbl.cat3399.aerial.ui

import android.content.Context
import blbl.cat3399.aerial.audio.DolbyDecoderMode
import blbl.cat3399.aerial.audio.DolbyVisionPolicy
import blbl.cat3399.aerial.glass.GlassThemeMode
import blbl.cat3399.aerial.glass.GlassVisualStyle
import blbl.cat3399.core.net.BiliClient

object AerialPrefs {
    private const val FILE = "aerial_bili_prefs"
    private const val KEY_DOLBY_MODE = "dolby_decoder_mode"
    private const val KEY_DV_POLICY = "dolby_vision_policy"
    private const val KEY_VISUAL_STYLE = "visual_style"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_AMBIENT_BACKDROP = "ambient_backdrop"
    private const val KEY_WSOLA_SPEED = "wsola_speed_enabled"
    private const val KEY_AUTO_PLAY_NEXT = "auto_play_next"
    private const val KEY_MATCH_FRAME_RATE = "match_frame_rate"
    private const val KEY_SMART_CODEC = "smart_codec_mode"
    private const val KEY_DM_OPACITY = "dm_opacity"
    private const val KEY_DM_FONT_SP = "dm_font_sp"
    private const val KEY_DM_AREA = "dm_area"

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
}
