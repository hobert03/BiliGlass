@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package blbl.cat3399.aerial.audio

import android.app.ActivityManager
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.view.Display
import android.view.WindowManager
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.audio.AudioCapabilities
import java.util.Locale

enum class DolbyVisionPolicy(val prefValue: String, val labelHk: String) {
    AUTO("auto", "自動檢測"),
    OFF("off", "強制關閉"),
    FORCE_ON("on", "強制開啟");

    companion object {
        fun fromPref(value: String?): DolbyVisionPolicy =
            entries.firstOrNull { it.prefValue == value } ?: AUTO
    }
}

data class ChipsetProfile(
    val socVendor: String,
    val socModel: String,
    val primaryAbi: String,
    val totalRamMb: Int,
    val isLowRam: Boolean,
    val hasHwAvc: Boolean,
    val hasHwHevc: Boolean,
    val maxHevcWidth: Int,
    val hasHwAv1: Boolean,
    val hasHwDolbyVision: Boolean,
    val isKnownUbootDvLocked: Boolean,
    val displaySupportsHdr10: Boolean,
    val displaySupportsDolbyVision: Boolean,
    val systemEac3CodecName: String?,
    val isUsbOrHeadphoneOutput: Boolean,
    val hasMultichannelHdmi: Boolean,
) {
    fun canUseDolbyVision(policy: DolbyVisionPolicy): Boolean = when (policy) {
        DolbyVisionPolicy.OFF -> false
        DolbyVisionPolicy.FORCE_ON -> true
        DolbyVisionPolicy.AUTO -> hasHwDolbyVision && !isKnownUbootDvLocked
    }

    val hardwareSummaryHk: String
        get() = buildString {
            val decoders = buildList {
                if (hasHwHevc) add(if (maxHevcWidth >= 3840) "HEVC 4K" else "HEVC 1080P")
                if (hasHwAv1) add("AV1 硬解")
                if (hasHwAvc) add("AVC")
                if (hasHwDolbyVision && !isKnownUbootDvLocked) add("杜比視界")
            }.ifEmpty { listOf("軟解相容模式") }
            append("$socVendor $socModel · $primaryAbi · ${totalRamMb}MB RAM\n")
            append("硬件視訊解碼：${decoders.joinToString(" / ")}")
            if (isKnownUbootDvLocked) append("（U-Boot 鎖定 DV，已自動切 HDR10/4K）")
            append("\n")
            val hdr = buildList {
                if (displaySupportsHdr10) add("HDR10")
                if (displaySupportsDolbyVision && !isKnownUbootDvLocked) add("Dolby Vision")
            }.ifEmpty { listOf("SDR / VPP 映射") }
            append("顯示動態範圍：${hdr.joinToString(" / ")} · ")
            append(
                when {
                    hasMultichannelHdmi -> "HDMI 多聲道直出"
                    isUsbOrHeadphoneOutput -> "USB-C / 藍牙 / 耳機（5.1→2.0 無損下混）"
                    else -> "內置揚聲器 / 立體聲電視（5.1→2.0 無損下混）"
                },
            )
        }

    companion object {
        @Volatile
        private var cached: ChipsetProfile? = null

        fun probe(context: Context, forceRefresh: Boolean = false): ChipsetProfile {
            if (!forceRefresh) cached?.let { return it }
            val appCtx = context.applicationContext
            val profile = computeProfile(appCtx)
            cached = profile
            return profile
        }

        private fun isHardwareDecoder(info: MediaCodecInfo): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                return info.isHardwareAccelerated
            }
            val n = info.name.lowercase(Locale.US)
            return !n.startsWith("omx.google.") &&
                !n.startsWith("c2.android.") &&
                !n.contains(".sw.") &&
                !n.contains("ffmpeg")
        }

        private fun detectSocInfo(): Pair<String, String> {
            val socRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL.orEmpty().trim()
            } else {
                ""
            }
            val hw = Build.HARDWARE.orEmpty().trim()
            val board = Build.BOARD.orEmpty().trim()
            val mfr = Build.MANUFACTURER.orEmpty().trim()
            val combined = "$socRaw $hw $board $mfr ${Build.MODEL}".lowercase(Locale.US)

            val vendor = when {
                combined.contains("qcom") || combined.contains("qualcomm") || combined.contains("snapdragon") ||
                    Regex("\\b(sm|sdm|msm|apq)\\d{3,4}").containsMatchIn(combined) -> "Qualcomm Snapdragon"
                combined.contains("mediatek") || combined.contains("dimensity") || combined.contains("pentonic") ||
                    Regex("\\bmt\\d{4}").containsMatchIn(combined) -> "MediaTek"
                combined.contains("amlogic") || combined.contains("meson") || combined.contains("sei900") ||
                    combined.contains("s905") || combined.contains("s928") || combined.contains("t982") -> "Amlogic"
                combined.contains("rockchip") || Regex("\\brk\\d{4}").containsMatchIn(combined) -> "Rockchip"
                combined.contains("allwinner") || combined.contains("sun50i") || combined.contains("sun55i") ||
                    combined.contains("h618") || combined.contains("h616") -> "Allwinner"
                combined.contains("tegra") || combined.contains("nvidia") -> "NVIDIA Tegra"
                combined.contains("tensor") || combined.contains("gs101") || combined.contains("gs201") ||
                    combined.contains("zuma") -> "Google Tensor"
                combined.contains("exynos") || combined.contains("s5e") -> "Samsung Exynos"
                combined.contains("kirin") || combined.contains("hisilicon") -> "HiSilicon Kirin"
                (Build.SUPPORTED_ABIS.firstOrNull().orEmpty()).startsWith("x86") -> "x86 / x86_64"
                else -> mfr.ifBlank { "Android" }
            }
            val model = socRaw.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                ?: board.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                ?: hw.ifBlank { Build.MODEL.orEmpty() }
            return vendor to model
        }

        private fun computeProfile(context: Context): ChipsetProfile {
            val (vendor, model) = detectSocInfo()
            val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "armeabi-v7a"

            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalRamMb = if (memInfo.totalMem > 0L) (memInfo.totalMem / (1024L * 1024L)).toInt() else 2048
            val isLowRam = (am?.isLowRamDevice == true) || totalRamMb <= 3200

            var hasHwAvc = false
            var hasHwHevc = false
            var maxHevcWidth = 1920
            var hasHwAv1 = false
            var hasHwDv = false
            var eac3Codec: String? = null

            runCatching {
                val codecs = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
                for (info in codecs) {
                    if (info.isEncoder) continue
                    val hw = isHardwareDecoder(info)
                    for (type in info.supportedTypes) {
                        val t = type.lowercase(Locale.US)
                        when (t) {
                            MimeTypes.VIDEO_H264 -> if (hw) hasHwAvc = true
                            MimeTypes.VIDEO_H265 -> if (hw) {
                                hasHwHevc = true
                                runCatching {
                                    val w = info.getCapabilitiesForType(type).videoCapabilities?.supportedWidths?.upper ?: 1920
                                    if (w > maxHevcWidth) maxHevcWidth = w
                                }
                            }
                            MimeTypes.VIDEO_AV1 -> if (hw) hasHwAv1 = true
                            MimeTypes.VIDEO_DOLBY_VISION -> if (hw) hasHwDv = true
                            MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> {
                                if (eac3Codec == null) eac3Codec = info.name
                            }
                        }
                    }
                }
            }

            // Detect Pocket TV 2 (U-Boot locks dovi disable -> Error 0x80000000 on DV Profile 5)
            val deviceSig = "${Build.MODEL} ${Build.DEVICE} ${Build.PRODUCT}".uppercase(Locale.US)
            val isUbootDvLocked = deviceSig.contains("BOX02CN") || deviceSig.contains("SEI900G2RN")

            var hdr10 = false
            var hdrDv = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                    @Suppress("DEPRECATION")
                    val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        runCatching { context.display }.getOrNull() ?: wm?.defaultDisplay
                    } else {
                        wm?.defaultDisplay
                    }
                    val types = display?.hdrCapabilities?.supportedHdrTypes ?: IntArray(0)
                    hdr10 = types.any {
                        it == Display.HdrCapabilities.HDR_TYPE_HDR10 ||
                            it == Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS ||
                            it == Display.HdrCapabilities.HDR_TYPE_HLG
                    }
                    hdrDv = types.any { it == Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION }
                }
            }

            var isUsbOrHp = false
            var hasMultiHdmi = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching {
                    val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    val outputs = audioMgr?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
                    isUsbOrHp = outputs.any { dev ->
                        dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                            dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                            (Build.VERSION.SDK_INT >= 31 && dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
                    }
                    val hdmiArcOrAvr = outputs.any { dev ->
                        (dev.type == AudioDeviceInfo.TYPE_HDMI ||
                            dev.type == AudioDeviceInfo.TYPE_HDMI_ARC ||
                            (Build.VERSION.SDK_INT >= 31 && dev.type == AudioDeviceInfo.TYPE_HDMI_EARC)) &&
                            (dev.channelCounts.any { it >= 6 } ||
                                dev.encodings.any { it == AudioFormat.ENCODING_E_AC3 || it == AudioFormat.ENCODING_E_AC3_JOC })
                    }
                    val caps = AudioCapabilities.getCapabilities(context, androidx.media3.common.AudioAttributes.DEFAULT, null)
                    hasMultiHdmi = !isUsbOrHp && hdmiArcOrAvr && caps.maxChannelCount >= 6
                }
            }

            return ChipsetProfile(
                socVendor = vendor,
                socModel = model,
                primaryAbi = primaryAbi,
                totalRamMb = totalRamMb,
                isLowRam = isLowRam,
                hasHwAvc = hasHwAvc,
                hasHwHevc = hasHwHevc,
                maxHevcWidth = maxHevcWidth,
                hasHwAv1 = hasHwAv1,
                hasHwDolbyVision = hasHwDv,
                isKnownUbootDvLocked = isUbootDvLocked,
                displaySupportsHdr10 = hdr10,
                displaySupportsDolbyVision = hdrDv,
                systemEac3CodecName = eac3Codec,
                isUsbOrHeadphoneOutput = isUsbOrHp,
                hasMultichannelHdmi = hasMultiHdmi,
            )
        }
    }
}
