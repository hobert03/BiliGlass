/*
 * Copyright (C) 2026 BiliGlass Contributors
 *
 * This file is part of BiliGlass (https://github.com/hobert03/BiliGlass).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

package blbl.cat3399.core.device

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import blbl.cat3399.player.hdr.HdrModePolicy
import blbl.cat3399.ui.theme.RenderEffectTier
import java.util.Locale

/**
 * Four-tier TV / AR-box hardware classification used strictly for first-run defaults
 * and one-click "Restore Recommended Settings". Never overrides user manual choices.
 */
@Immutable
enum class DeviceTier(val labelHk: String) {
    /** RayNeo Pocket TV 2 / S905X5M portable AR-glass media hub. */
    POCKET_TV_2("Pocket TV 2 / S905X5M"),

    /** High-end dual-Dolby TVs & boxes (MT9653, MT9655, S928X, S905X4, etc.). */
    FLAGSHIP_TV("旗艦大屏 / 雙杜比晶片"),

    /** Mainstream mid-range Amlogic boxes (S905X3, S905X2, S905Y4, etc.). */
    MID_S905_TV("中階 S905 電視盒"),

    /** Entry-level / low-RAM / legacy Android TV boxes (S905L3, Hi3751, RAM <= 2.2GB, API <= 28). */
    LEGACY_LOW_RAM("輕量省電 / 低記憶體設備"),
}

@Immutable
enum class PlayerChromeStyle(val prefValue: String, val labelHk: String) {
    TvOsGlassPlayerChrome("tvos_glass", "tvOS 液態玻璃播控"),
    ClassicTvPlayerChrome("classic_tv", "經典電視播控"),
    M3TonalPlayerChrome("m3_tonal", "M3 純實底省電播控");

    companion object {
        fun fromPref(value: String?): PlayerChromeStyle? =
            entries.firstOrNull { it.prefValue == value }
    }
}

@Immutable
enum class AudioDecodeRecommendation(val prefValue: String, val labelHk: String) {
    AUTO("auto", "自動硬解優先"),
    FFMPEG_SW("ffmpeg_sw", "FFmpeg 軟解相容");

    companion object {
        fun fromPref(value: String?): AudioDecodeRecommendation? =
            entries.firstOrNull { it.prefValue == value }
    }
}

@Immutable
data class ImageCacheRecommendation(
    val maxMemoryMb: Int,
    val preferRgb565: Boolean,
)

/**
 * Immutable first-run recommendation bundle derived from [DeviceTier].
 * Also serves as the authoritative payload for one-click "Restore Recommended Defaults".
 */
@Immutable
data class RecommendedDeviceDefaults(
    val tier: DeviceTier,
    val renderEffectTier: RenderEffectTier,
    val preferDarkTheme: Boolean,
    val downgradeGlassDuringPlayback: Boolean,
    val playerChrome: PlayerChromeStyle,
    val hdrPolicy: HdrModePolicy,
    val blockDolbyVisionProfile5: Boolean,
    val audioDecode: AudioDecodeRecommendation,
    val imageCache: ImageCacheRecommendation,
)

/**
 * Immutable snapshot of lightweight static hardware signals.
 * Collected once without spawning any shell subprocesses (`Runtime.exec` is strictly forbidden).
 */
@Immutable
data class DeviceHardwareSnapshot(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val board: String,
    val hardware: String,
    val socModel: String,
    val sdkInt: Int,
    val totalRamMb: Int,
    val isLowRamDevice: Boolean,
    val tier: DeviceTier,
    val recommended: RecommendedDeviceDefaults,
)

/**
 * User-persisted overrides (null field = not manually modified by user, so tier default applies).
 */
@Immutable
data class UserConfigOverrides(
    val renderEffectTier: RenderEffectTier? = null,
    val preferDarkTheme: Boolean? = null,
    val playerChrome: PlayerChromeStyle? = null,
    val hdrPolicy: HdrModePolicy? = null,
    val audioDecode: AudioDecodeRecommendation? = null,
)

/**
 * Effective runtime configuration after merging [RecommendedDeviceDefaults] with
 * [UserConfigOverrides] so manual user tweaks are never silently overwritten.
 */
@Immutable
data class EffectiveDeviceConfig(
    val tier: DeviceTier,
    val renderEffectTier: RenderEffectTier,
    val preferDarkTheme: Boolean,
    val downgradeGlassDuringPlayback: Boolean,
    val playerChrome: PlayerChromeStyle,
    val hdrPolicy: HdrModePolicy,
    val blockDolbyVisionProfile5: Boolean,
    val audioDecode: AudioDecodeRecommendation,
    val imageCache: ImageCacheRecommendation,
)

/**
 * Ultra-lightweight device profiler.
 * Strictly reads `android.os.Build.*`, `Build.SOC_MODEL` (API 31+), and
 * `ActivityManager.MemoryInfo` once, caching the immutable result in memory.
 */
object DeviceProfileEngine {

    private const val LEGACY_RAM_THRESHOLD_MB = 2253 // ~2.2 GiB
    private const val LEGACY_SDK_THRESHOLD = 28      // Android 9 (Pie)

    @Volatile
    private var appContextRef: Context? = null

    private val cachedSnapshot: DeviceHardwareSnapshot by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val ctx = requireNotNull(appContextRef) {
            "DeviceProfileEngine.init(context) or getSnapshot(context) must be called first."
        }
        detectInternal(ctx)
    }

    /**
     * Optional early initializer (e.g., from `BlblApp.onCreate`). Safe to call repeatedly.
     */
    fun init(context: Context): DeviceHardwareSnapshot {
        if (appContextRef == null) {
            appContextRef = context.applicationContext
        }
        return cachedSnapshot
    }

    /**
     * Returns the lazily probed, permanently cached [DeviceHardwareSnapshot].
     */
    fun getSnapshot(context: Context): DeviceHardwareSnapshot {
        if (appContextRef == null) {
            appContextRef = context.applicationContext
        }
        return cachedSnapshot
    }

    /**
     * Returns the pure default recommendation object for any [DeviceTier] (useful for
     * one-click "Restore Recommended Defaults" UI actions or unit testing).
     */
    fun recommendedDefaults(tier: DeviceTier, sdkInt: Int = Build.VERSION.SDK_INT): RecommendedDeviceDefaults {
        val supportsAgsl = sdkInt >= Build.VERSION_CODES.TIRAMISU
        return when (tier) {
            DeviceTier.POCKET_TV_2 -> RecommendedDeviceDefaults(
                tier = tier,
                renderEffectTier = if (supportsAgsl) RenderEffectTier.REALTIME_GLASS else RenderEffectTier.SEMI_REALTIME,
                preferDarkTheme = false,
                downgradeGlassDuringPlayback = true,
                playerChrome = PlayerChromeStyle.TvOsGlassPlayerChrome,
                hdrPolicy = HdrModePolicy.AUTO,
                blockDolbyVisionProfile5 = false,
                audioDecode = AudioDecodeRecommendation.AUTO,
                imageCache = ImageCacheRecommendation(maxMemoryMb = 64, preferRgb565 = false),
            )

            DeviceTier.FLAGSHIP_TV -> RecommendedDeviceDefaults(
                tier = tier,
                renderEffectTier = if (supportsAgsl) RenderEffectTier.REALTIME_GLASS else RenderEffectTier.SEMI_REALTIME,
                preferDarkTheme = true, // Anti-glare dark glass for large living-room TVs
                downgradeGlassDuringPlayback = true,
                playerChrome = PlayerChromeStyle.TvOsGlassPlayerChrome,
                hdrPolicy = HdrModePolicy.AUTO,
                blockDolbyVisionProfile5 = false,
                audioDecode = AudioDecodeRecommendation.AUTO,
                imageCache = ImageCacheRecommendation(maxMemoryMb = 64, preferRgb565 = false),
            )

            DeviceTier.MID_S905_TV -> RecommendedDeviceDefaults(
                tier = tier,
                renderEffectTier = RenderEffectTier.SEMI_REALTIME,
                preferDarkTheme = true,
                downgradeGlassDuringPlayback = true,
                playerChrome = PlayerChromeStyle.ClassicTvPlayerChrome,
                hdrPolicy = HdrModePolicy.AUTO,
                blockDolbyVisionProfile5 = true, // Prevent purple/green screen on mid-range S905
                audioDecode = AudioDecodeRecommendation.AUTO,
                imageCache = ImageCacheRecommendation(maxMemoryMb = 36, preferRgb565 = true),
            )

            DeviceTier.LEGACY_LOW_RAM -> RecommendedDeviceDefaults(
                tier = tier,
                renderEffectTier = RenderEffectTier.PRESET_ANIM,
                preferDarkTheme = true,
                downgradeGlassDuringPlayback = true,
                playerChrome = PlayerChromeStyle.M3TonalPlayerChrome,
                hdrPolicy = HdrModePolicy.FORCE_OFF, // Direct SDR to avoid tone-map stalls
                blockDolbyVisionProfile5 = true,
                audioDecode = AudioDecodeRecommendation.FFMPEG_SW,
                imageCache = ImageCacheRecommendation(maxMemoryMb = 22, preferRgb565 = true),
            )
        }
    }

    /**
     * Merges first-run [RecommendedDeviceDefaults] with any explicit [UserConfigOverrides].
     * Non-null user overrides always take precedence and are never overwritten.
     */
    fun resolveEffectiveConfig(
        defaults: RecommendedDeviceDefaults,
        overrides: UserConfigOverrides,
    ): EffectiveDeviceConfig = EffectiveDeviceConfig(
        tier = defaults.tier,
        renderEffectTier = overrides.renderEffectTier ?: defaults.renderEffectTier,
        preferDarkTheme = overrides.preferDarkTheme ?: defaults.preferDarkTheme,
        downgradeGlassDuringPlayback = defaults.downgradeGlassDuringPlayback,
        playerChrome = overrides.playerChrome ?: defaults.playerChrome,
        hdrPolicy = overrides.hdrPolicy ?: defaults.hdrPolicy,
        blockDolbyVisionProfile5 = defaults.blockDolbyVisionProfile5,
        audioDecode = overrides.audioDecode ?: defaults.audioDecode,
        imageCache = defaults.imageCache,
    )

    internal fun classifyTier(
        fingerprintLower: String,
        totalRamMb: Int,
        isLowRamDevice: Boolean,
        sdkInt: Int,
    ): DeviceTier {
        // 1. Pocket TV 2 / RayNeo / S905X5M
        if (
            fingerprintLower.contains("rayneo") ||
            fingerprintLower.contains("pocket tv") ||
            fingerprintLower.contains("pocket_tv") ||
            fingerprintLower.contains("s905x5m") ||
            fingerprintLower.contains("s905x5")
        ) {
            return DeviceTier.POCKET_TV_2
        }

        // 2. Legacy / Low-RAM devices (hard guard first before mid/flagship checks)
        if (
            fingerprintLower.contains("s905l3") ||
            fingerprintLower.contains("hi3751") ||
            fingerprintLower.contains("hi3798") ||
            isLowRamDevice ||
            totalRamMb <= LEGACY_RAM_THRESHOLD_MB ||
            sdkInt <= LEGACY_SDK_THRESHOLD
        ) {
            return DeviceTier.LEGACY_LOW_RAM
        }

        // 3. Flagship dual-Dolby TVs & high-end SoCs
        if (
            fingerprintLower.contains("mt9653") ||
            fingerprintLower.contains("mt9655") ||
            fingerprintLower.contains("mt9970") ||
            fingerprintLower.contains("pentonic") ||
            fingerprintLower.contains("s928x") ||
            fingerprintLower.contains("s905x4") ||
            fingerprintLower.contains("t982") ||
            fingerprintLower.contains("tegra") ||
            fingerprintLower.contains("shield") ||
            (totalRamMb >= 3800 && sdkInt >= Build.VERSION_CODES.TIRAMISU)
        ) {
            return DeviceTier.FLAGSHIP_TV
        }

        // 4. Mid-range S905 series (S905X3 / S905X2 / S905Y4 / fallback mid-tier)
        if (
            fingerprintLower.contains("s905x3") ||
            fingerprintLower.contains("s905x2") ||
            fingerprintLower.contains("s905y4") ||
            fingerprintLower.contains("s905y2") ||
            fingerprintLower.contains("s905") ||
            fingerprintLower.contains("rk3566") ||
            fingerprintLower.contains("rk3528")
        ) {
            return DeviceTier.MID_S905_TV
        }

        return DeviceTier.MID_S905_TV
    }

    private fun detectInternal(context: Context): DeviceHardwareSnapshot {
        val mfr = Build.MANUFACTURER.orEmpty().trim()
        val brand = Build.BRAND.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val device = Build.DEVICE.orEmpty().trim()
        val board = Build.BOARD.orEmpty().trim()
        val hardware = Build.HARDWARE.orEmpty().trim()
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty().trim()
        } else {
            ""
        }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = if (memInfo.totalMem > 0L) {
            (memInfo.totalMem / (1024L * 1024L)).toInt()
        } else {
            2048
        }
        val isLowRam = am?.isLowRamDevice == true

        val fingerprint = "$mfr $brand $model $device $board $hardware $socModel".lowercase(Locale.US)
        val tier = classifyTier(
            fingerprintLower = fingerprint,
            totalRamMb = totalRamMb,
            isLowRamDevice = isLowRam,
            sdkInt = Build.VERSION.SDK_INT,
        )
        val recommended = recommendedDefaults(tier = tier, sdkInt = Build.VERSION.SDK_INT)

        return DeviceHardwareSnapshot(
            manufacturer = mfr,
            brand = brand,
            model = model,
            device = device,
            board = board,
            hardware = hardware,
            socModel = socModel.ifBlank { board.ifBlank { hardware } },
            sdkInt = Build.VERSION.SDK_INT,
            totalRamMb = totalRamMb,
            isLowRamDevice = isLowRam,
            tier = tier,
            recommended = recommended,
        )
    }
}
