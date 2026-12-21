/*
 * Copyright (C) 2026 BiliGlass Contributors
 *
 * Portions of Dolby Vision profile parsing & HDR display dynamic range classification
 * are adapted from Next Player (https://github.com/anilbeesetti/nextplayer),
 * Copyright (C) Anil Beesetti and Next Player Contributors,
 * licensed under the GNU General Public License v3.0 (GPL-3.0).
 *
 * This file is part of BiliGlass (https://github.com/hobert03/BiliGlass).
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */

@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package blbl.cat3399.player.hdr

import android.content.Context
import android.hardware.display.DisplayManager
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.view.Display
import androidx.compose.runtime.Immutable
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * User-configurable HDR / Dolby Vision policy.
 */
@Immutable
enum class HdrModePolicy(val prefValue: String, val labelHk: String) {
    AUTO("auto", "自動檢測"),
    FORCE_OFF("off", "強制關閉（直拉 SDR）"),
    FORCE_ON("on", "強制開啟（直通硬解）");

    companion object {
        fun fromPref(value: String?): HdrModePolicy =
            entries.firstOrNull { it.prefValue == value } ?: AUTO
    }
}

/**
 * Coarse HDR display/decoder tier cached after a single background probe.
 */
@Immutable
enum class DisplayHdrCapabilityTier {
    /** SDR-only panel or no hardware 10-bit HDR decoder. */
    SDR_ONLY,

    /** Panel/SoC supports HDR10 / HLG but NOT end-to-end Dolby Vision. */
    HDR10_ONLY,

    /** True Dual-Dolby: hardware DV decoder + Display HDR_TYPE_DOLBY_VISION + unlocked pipeline. */
    DUAL_DOLBY_VISION,
}

/**
 * Immutable hardware HDR/DV capability snapshot probed once off the main thread.
 * During playback, zero `MediaCodecList` or `Display` IPC calls are ever made.
 */
@Immutable
data class HdrDeviceProfile(
    val hasHwHevcMain10: Boolean,
    val hasHwDolbyVisionDecoder: Boolean,
    val displaySupportsHdr10: Boolean,
    val displaySupportsHdr10Plus: Boolean,
    val displaySupportsHlg: Boolean,
    val displaySupportsDolbyVision: Boolean,
    val isKnownUbootDvLocked: Boolean,
    val capabilityTier: DisplayHdrCapabilityTier,
) {
    val canPassthroughDolbyVision: Boolean
        get() = capabilityTier == DisplayHdrCapabilityTier.DUAL_DOLBY_VISION

    companion object {
        /** Safe conservative fallback if queried synchronously before background probe completes. */
        val SafeSdrFallback = HdrDeviceProfile(
            hasHwHevcMain10 = false,
            hasHwDolbyVisionDecoder = false,
            displaySupportsHdr10 = false,
            displaySupportsHdr10Plus = false,
            displaySupportsHlg = false,
            displaySupportsDolbyVision = false,
            isKnownUbootDvLocked = false,
            capabilityTier = DisplayHdrCapabilityTier.SDR_ONLY,
        )
    }
}

/**
 * Lightweight descriptor of a candidate DASH/HLS video stream prior to Media3 playback.
 */
@Immutable
data class VideoStreamDescriptor(
    val id: String,
    val qn: Int,
    val mimeType: String,
    val codecs: String?,
    val isHdr10OrHlg: Boolean,
    val isDolbyVision: Boolean,
    val dolbyVisionProfile: Int? = HdrCompatEngine.parseDolbyVisionProfile(mimeType, codecs),
)

/**
 * Resolution decision for a single candidate stream under a given [HdrModePolicy].
 */
@Immutable
enum class StreamFilterAction {
    /** Allow native hardware passthrough as-is. */
    ALLOW_PASSTHROUGH,

    /** Smoothly downgrade Dolby Vision Profile 8 (PQ/HLG base layer) to HEVC Main10 (`video/hevc`). */
    DOWNGRADE_DV_P8_TO_HEVC_MAIN10,

    /** Reject stream before track selection (e.g., purple/green-screen DV Profile 5 on HDR10/SDR panel). */
    REJECT,
}

@Immutable
data class StreamFilterResult<T>(
    val item: T,
    val action: StreamFilterAction,
    val effectiveMimeType: String,
)

/**
 * Ultra-lightweight single-file HDR / Dolby Vision compatibility engine.
 *
 * Guarantees:
 * - Probes `MediaCodecList` and `Display.HdrCapabilities` AT MOST ONCE on `Dispatchers.Default`.
 * - Zero binder/IPC calls during active video playback.
 * - Deterministic pre-selection filtering for `AUTO` / `FORCE_OFF` / `FORCE_ON`.
 */
object HdrCompatEngine {

    @Volatile
    private var cachedProfile: HdrDeviceProfile? = null
    private val probeMutex = Mutex()

    /**
     * Returns the already-cached [HdrDeviceProfile] immediately without blocking or IPC,
     * or null if [probeOnce] has not run yet.
     */
    fun peekCachedProfile(): HdrDeviceProfile? = cachedProfile

    /**
     * Performs a single background probe (guarded by a coroutine [Mutex]) and caches
     * the immutable [HdrDeviceProfile] for the lifetime of the process.
     */
    suspend fun probeOnce(context: Context): HdrDeviceProfile {
        cachedProfile?.let { return it }
        val appCtx = context.applicationContext
        return probeMutex.withLock {
            cachedProfile?.let { return@withLock it }
            val probed = withContext(Dispatchers.Default) {
                computeProfileOffMain(appCtx)
            }
            cachedProfile = probed
            probed
        }
    }

    /**
     * Parses Dolby Vision profile number (`5`, `7`, `8`, etc.) from a MIME type + RFC 6381 codec string
     * (`dvhe.05.06`, `dvh1.08.06`, etc.). Adapted from Next Player's `Format.dolbyVisionProfile()`.
     */
    fun parseDolbyVisionProfile(mimeType: String?, codecs: String?): Int? {
        val rawCodecs = codecs?.trim()?.lowercase(Locale.US).orEmpty()
        val isDvMime = mimeType.equals(MimeTypes.VIDEO_DOLBY_VISION, ignoreCase = true)
        val parts = rawCodecs.split('.')
        val prefix = parts.firstOrNull().orEmpty()
        if (!isDvMime && prefix != "dvhe" && prefix != "dvh1") return null
        if (prefix != "dvhe" && prefix != "dvh1") return null
        return parts.getOrNull(1)?.toIntOrNull()
    }

    /**
     * Convenience overload operating directly on a Media3 [Format].
     */
    fun parseDolbyVisionProfile(format: Format): Int? =
        parseDolbyVisionProfile(format.sampleMimeType, format.codecs)

    /**
     * Evaluates a single [VideoStreamDescriptor] against the cached [HdrDeviceProfile],
     * user [HdrModePolicy], and optional device-tier `blockDvProfile5` guard.
     */
    fun evaluateStream(
        stream: VideoStreamDescriptor,
        profile: HdrDeviceProfile,
        policy: HdrModePolicy,
        blockDvProfile5Override: Boolean = false,
    ): StreamFilterAction {
        val isHdrOrDv = stream.isDolbyVision || stream.isHdr10OrHlg

        return when (policy) {
            HdrModePolicy.FORCE_OFF -> {
                // Direct SDR: reject all HDR10 / HLG / Dolby Vision streams upfront.
                if (isHdrOrDv) StreamFilterAction.REJECT else StreamFilterAction.ALLOW_PASSTHROUGH
            }

            HdrModePolicy.FORCE_ON -> {
                // User explicitly forced HDR/DV passthrough; only block P5 if explicitly overridden.
                if (stream.isDolbyVision && blockDvProfile5Override && stream.dolbyVisionProfile == 5) {
                    StreamFilterAction.REJECT
                } else {
                    StreamFilterAction.ALLOW_PASSTHROUGH
                }
            }

            HdrModePolicy.AUTO -> {
                when {
                    // Pure SDR stream is always allowed.
                    !isHdrOrDv -> StreamFilterAction.ALLOW_PASSTHROUGH

                    // Pure SDR display/device: direct SDR only.
                    profile.capabilityTier == DisplayHdrCapabilityTier.SDR_ONLY -> {
                        StreamFilterAction.REJECT
                    }

                    // True Dual-Dolby hardware + display: direct HW passthrough (unless P5 blocked by tier).
                    profile.capabilityTier == DisplayHdrCapabilityTier.DUAL_DOLBY_VISION -> {
                        if (stream.isDolbyVision && blockDvProfile5Override && stream.dolbyVisionProfile == 5) {
                            StreamFilterAction.REJECT
                        } else {
                            StreamFilterAction.ALLOW_PASSTHROUGH
                        }
                    }

                    // HDR10-only display/device:
                    // - Standard HDR10/HLG -> passthrough
                    // - DV Profile 5 (or unknown profile without HDR10 base layer) -> REJECT (prevents purple/green screen)
                    // - DV Profile 8 (HDR10/HLG backward-compatible base layer) -> smooth downgrade to HEVC Main10
                    else -> {
                        if (!stream.isDolbyVision) {
                            StreamFilterAction.ALLOW_PASSTHROUGH
                        } else {
                            when (stream.dolbyVisionProfile) {
                                8 -> if (profile.hasHwHevcMain10) {
                                    StreamFilterAction.DOWNGRADE_DV_P8_TO_HEVC_MAIN10
                                } else {
                                    StreamFilterAction.REJECT
                                }
                                5, null -> StreamFilterAction.REJECT
                                else -> StreamFilterAction.REJECT
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Pre-filters a list of DASH/HLS video candidates before passing to Media3.
     * Falls back to returning the original list as passthrough only if filtering would leave zero tracks.
     */
    fun <T> preFilterStreams(
        candidates: List<T>,
        profile: HdrDeviceProfile,
        policy: HdrModePolicy,
        blockDvProfile5Override: Boolean = false,
        descriptorOf: (T) -> VideoStreamDescriptor,
    ): List<StreamFilterResult<T>> {
        val accepted = candidates.mapNotNull { item ->
            val desc = descriptorOf(item)
            when (val action = evaluateStream(desc, profile, policy, blockDvProfile5Override)) {
                StreamFilterAction.REJECT -> null
                StreamFilterAction.ALLOW_PASSTHROUGH -> StreamFilterResult(
                    item = item,
                    action = action,
                    effectiveMimeType = desc.mimeType,
                )
                StreamFilterAction.DOWNGRADE_DV_P8_TO_HEVC_MAIN10 -> StreamFilterResult(
                    item = item,
                    action = action,
                    effectiveMimeType = MimeTypes.VIDEO_H265,
                )
            }
        }
        if (accepted.isNotEmpty()) return accepted

        // Safety fallback: never return an empty playable list; prefer non-DV streams first.
        val nonDvFallback = candidates.filter { !descriptorOf(it).isDolbyVision }.ifEmpty { candidates }
        return nonDvFallback.map { item ->
            val desc = descriptorOf(item)
            StreamFilterResult(
                item = item,
                action = StreamFilterAction.ALLOW_PASSTHROUGH,
                effectiveMimeType = desc.mimeType,
            )
        }
    }

    /**
     * Applies pre-selection HDR/DV constraints to a Media3 [DefaultTrackSelector.Parameters.Builder]
     * without touching `MediaCodecList` or `Display` during playback.
     */
    fun applyToTrackSelectorParameters(
        builder: DefaultTrackSelector.Parameters.Builder,
        profile: HdrDeviceProfile,
        policy: HdrModePolicy,
    ): DefaultTrackSelector.Parameters.Builder {
        val allowDv = when (policy) {
            HdrModePolicy.FORCE_OFF -> false
            HdrModePolicy.FORCE_ON -> true
            HdrModePolicy.AUTO -> profile.canPassthroughDolbyVision
        }
        if (allowDv) {
            builder.setPreferredVideoMimeTypes(
                MimeTypes.VIDEO_DOLBY_VISION,
                MimeTypes.VIDEO_H265,
                MimeTypes.VIDEO_AV1,
                MimeTypes.VIDEO_H264,
            )
        } else {
            // Keep HEVC Main10 / AV1 / H.264 ahead of Dolby Vision so Media3 avoids DV tracks.
            builder.setPreferredVideoMimeTypes(
                MimeTypes.VIDEO_H265,
                MimeTypes.VIDEO_AV1,
                MimeTypes.VIDEO_H264,
            )
        }
        return builder
    }

    /**
     * Checks whether a Media3 [Format] is Dolby Vision Profile 8 with an HDR10/HLG base layer
     * suitable for smooth HEVC Main10 fallback.
     */
    fun isDowngradableDvProfile8(format: Format): Boolean {
        if (parseDolbyVisionProfile(format) != 8) return false
        val transfer = format.colorInfo?.colorTransfer ?: Format.NO_VALUE
        return transfer == C.COLOR_TRANSFER_ST2084 ||
            transfer == C.COLOR_TRANSFER_HLG ||
            transfer == Format.NO_VALUE
    }

    @Suppress("DEPRECATION")
    private fun computeProfileOffMain(context: Context): HdrDeviceProfile {
        var hasHwHevcMain10 = false
        var hasHwDv = false

        runCatching {
            val codecInfos = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            for (info in codecInfos) {
                if (info.isEncoder) continue
                if (!isHardwareDecoder(info)) continue
                for (type in info.supportedTypes) {
                    if (type.equals(MimeTypes.VIDEO_DOLBY_VISION, ignoreCase = true)) {
                        hasHwDv = true
                    } else if (type.equals(MimeTypes.VIDEO_H265, ignoreCase = true)) {
                        val caps = runCatching { info.getCapabilitiesForType(type) }.getOrNull()
                        val profiles = caps?.profileLevels.orEmpty()
                        if (profiles.any {
                                it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10 ||
                                    it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10 ||
                                    it.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus
                            }
                        ) {
                            hasHwHevcMain10 = true
                        }
                    }
                }
            }
        }

        var hdr10 = false
        var hdr10Plus = false
        var hlg = false
        var hdrDv = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                val types = display?.hdrCapabilities?.supportedHdrTypes ?: IntArray(0)
                hdr10 = types.any { it == Display.HdrCapabilities.HDR_TYPE_HDR10 }
                hdr10Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    types.any { it == Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS }
                hlg = types.any { it == Display.HdrCapabilities.HDR_TYPE_HLG }
                hdrDv = types.any { it == Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION }
            }
        }

        // Known U-Boot DV-locked Amlogic boards (e.g., certain SEI900 / non-certified builds)
        val boardSig = "${Build.BOARD} ${Build.HARDWARE} ${Build.MODEL}".lowercase(Locale.US)
        val ubootDvLocked = boardSig.contains("sei900") && !hdrDv

        val tier = when {
            hasHwDv && hdrDv && !ubootDvLocked -> DisplayHdrCapabilityTier.DUAL_DOLBY_VISION
            hasHwHevcMain10 && (hdr10 || hdr10Plus || hlg) -> DisplayHdrCapabilityTier.HDR10_ONLY
            else -> DisplayHdrCapabilityTier.SDR_ONLY
        }

        return HdrDeviceProfile(
            hasHwHevcMain10 = hasHwHevcMain10,
            hasHwDolbyVisionDecoder = hasHwDv,
            displaySupportsHdr10 = hdr10,
            displaySupportsHdr10Plus = hdr10Plus,
            displaySupportsHlg = hlg,
            displaySupportsDolbyVision = hdrDv,
            isKnownUbootDvLocked = ubootDvLocked,
            capabilityTier = tier,
        )
    }

    private fun isHardwareDecoder(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isHardwareAccelerated
        }
        val name = info.name.lowercase(Locale.US)
        return !name.startsWith("omx.google.") &&
            !name.startsWith("c2.android.") &&
            !name.contains(".sw.") &&
            !name.contains("ffmpeg")
    }
}
