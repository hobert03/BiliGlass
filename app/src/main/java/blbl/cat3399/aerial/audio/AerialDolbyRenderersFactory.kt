@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package blbl.cat3399.aerial.audio

import android.content.Context
import android.os.Handler
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioCapabilities
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import blbl.cat3399.aerial.ui.AerialPrefs
import blbl.cat3399.core.log.AppLog
import blbl.cat3399.player.hdr.HdrCompatEngine

enum class DolbyDecoderMode(val prefValue: String, val labelHk: String, val descHk: String) {
    PREFER_FFMPEG(
        "ffmpeg",
        "內置 FFmpeg 軟解（全晶片最穩）",
        "跨晶片通用：由內置 FFmpeg 解碼杜比全景聲 / FLAC 為高保真 PCM，手機、平板、電視盒與 AR 眼鏡零無聲問題",
    ),
    AUTO_MS12_FFMPEG(
        "auto",
        "自動（系統解碼優先 + FFmpeg 後備）",
        "優先使用晶片內置系統 E-AC-3 / MS12 解碼器，失敗或無授權時自動無縫切換至內置 FFmpeg",
    ),
    SYSTEM_MS12_ONLY(
        "ms12",
        "僅系統硬件解碼 / HDMI 直通",
        "僅使用系統 MediaCodec / MS12 解碼器，適合搭配支援杜比直通的 AV 功放或 Soundbar",
    );

    companion object {
        fun fromPref(value: String?): DolbyDecoderMode =
            entries.firstOrNull { it.prefValue == value } ?: PREFER_FFMPEG
    }
}

data class DolbyCapabilityReport(
    val hasSystemEac3: Boolean,
    val systemEac3CodecName: String?,
    val hasFfmpegLibrary: Boolean,
    val ffmpegSupportsEac3: Boolean,
    val isUsbOrHeadphoneOutput: Boolean,
    val hasMultichannelHdmi: Boolean,
) {
    val canDecodeDolbyAtmos: Boolean
        get() = hasSystemEac3 || (hasFfmpegLibrary && ffmpegSupportsEac3)
}

/**
 * Universal Multi-Chip RenderersFactory for BiliGlass:
 * - Works seamlessly across Qualcomm Snapdragon, MediaTek/Pentonic, Amlogic, Rockchip,
 *   Allwinner, NVIDIA Tegra, Exynos, Tensor, Kirin, and x86_64 devices.
 * - Guaranteed Dolby Atmos (E-AC-3 / E-AC-3 JOC 30250) & Hi-Res FLAC (30251) playback via
 *   bundled multi-ABI Jellyfin Media3 FFmpeg + system Codec2 fallback.
 * - Intelligently applies ITU-R BS.775 5.1/7.1 -> 2.0 stereo downmix on phones, tablets,
 *   stereo TVs, Bluetooth headsets, and USB-C AR glasses so dialogue & bass never drop out,
 *   while preserving multichannel output when connected to a true HDMI AVR / eARC Soundbar.
 * - Respects user's WSOLA float tempo preference (1.0x bit-perfect passthrough).
 */
class AerialDolbyRenderersFactory(
    context: Context,
    private val decoderMode: DolbyDecoderMode = DolbyDecoderMode.PREFER_FFMPEG,
    private val enableWsola: Boolean = AerialPrefs.isWsolaEnabled(context),
) : DefaultRenderersFactory(context) {

    init {
        setEnableDecoderFallback(true)
        setExtensionRendererMode(
            when (decoderMode) {
                DolbyDecoderMode.AUTO_MS12_FFMPEG -> EXTENSION_RENDERER_MODE_ON
                DolbyDecoderMode.PREFER_FFMPEG -> EXTENSION_RENDERER_MODE_PREFER
                DolbyDecoderMode.SYSTEM_MS12_ONLY -> EXTENSION_RENDERER_MODE_OFF
            },
        )
        setMediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val primary = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder,
            )
            if (primary.isNotEmpty()) {
                primary
            } else if (mimeType.equals(MimeTypes.AUDIO_E_AC3_JOC, ignoreCase = true)) {
                MediaCodecSelector.DEFAULT.getDecoderInfos(
                    MimeTypes.AUDIO_E_AC3,
                    requiresSecureDecoder,
                    requiresTunnelingDecoder,
                )
            } else if (mimeType.equals(MimeTypes.VIDEO_DOLBY_VISION, ignoreCase = true)) {
                // Fallback Dolby Vision Profile 8.1/8.4 base layer to hardware HEVC Main10 when no DV codec exists
                val hdrProfile = HdrCompatEngine.peekCachedProfile()
                if (hdrProfile == null || hdrProfile.hasHwHevcMain10) {
                    MediaCodecSelector.DEFAULT.getDecoderInfos(
                        MimeTypes.VIDEO_H265,
                        requiresSecureDecoder,
                        requiresTunnelingDecoder,
                    )
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }
    }

    override fun buildAudioRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        audioSink: AudioSink,
        eventHandler: Handler,
        eventListener: AudioRendererEventListener,
        out: ArrayList<Renderer>,
    ) {
        val ffmpegAvailable = runCatching { FfmpegLibrary.isAvailable() }.getOrDefault(false)
        if (extensionRendererMode == EXTENSION_RENDERER_MODE_PREFER && ffmpegAvailable) {
            out.add(FfmpegAudioRenderer(eventHandler, eventListener, audioSink))
            AppLog.i("AerialDolby", "Added FfmpegAudioRenderer (PREFER) ffmpeg=${FfmpegLibrary.getVersion()}")
        }
        super.buildAudioRenderers(
            context,
            EXTENSION_RENDERER_MODE_OFF,
            mediaCodecSelector,
            enableDecoderFallback,
            audioSink,
            eventHandler,
            eventListener,
            out,
        )
        if (extensionRendererMode == EXTENSION_RENDERER_MODE_ON && ffmpegAvailable) {
            out.add(FfmpegAudioRenderer(eventHandler, eventListener, audioSink))
            AppLog.i("AerialDolby", "Added FfmpegAudioRenderer (FALLBACK) ffmpeg=${FfmpegLibrary.getVersion()}")
        }
    }

    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean,
    ): AudioSink {
        val profile = ChipsetProfile.probe(context, forceRefresh = true)
        // Downmix 5.1/7.1 to crisp 2.0 PCM on all stereo outputs (phones, tablets, stereo TVs,
        // USB-C glasses, Bluetooth) so center-channel dialogue never disappears & AudioTrack never fails.
        // Only bypass downmix when an HDMI AVR / eARC multichannel sink is active and not in FFmpeg-stereo mode.
        val needStereoDownmix = !profile.hasMultichannelHdmi || decoderMode == DolbyDecoderMode.PREFER_FFMPEG
        val downmix = StereoDownmixAudioProcessor()

        val builder = DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(enableFloatOutput)
            .setEnableAudioTrackPlaybackParams(false)

        if (enableWsola) {
            val tempo = TempoAudioProcessor()
            val processors: Array<AudioProcessor> =
                if (needStereoDownmix) arrayOf(downmix, tempo) else arrayOf(tempo)
            builder.setAudioProcessorChain(TempoAudioProcessorChain(processors, tempo))
        } else if (needStereoDownmix) {
            builder.setAudioProcessors(arrayOf(downmix))
        }

        if (needStereoDownmix) {
            builder.setAudioCapabilities(AudioCapabilities.DEFAULT_AUDIO_CAPABILITIES)
        }
        return builder.build()
    }

    companion object {
        fun probeCapabilities(context: Context): DolbyCapabilityReport {
            val profile = ChipsetProfile.probe(context, forceRefresh = true)
            val ffmpegAvail = runCatching { FfmpegLibrary.isAvailable() }.getOrDefault(false)
            val ffmpegEac3 = runCatching {
                ffmpegAvail && (
                    FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_E_AC3) ||
                        FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_E_AC3_JOC)
                    )
            }.getOrDefault(false)
            return DolbyCapabilityReport(
                hasSystemEac3 = profile.systemEac3CodecName != null,
                systemEac3CodecName = profile.systemEac3CodecName,
                hasFfmpegLibrary = ffmpegAvail,
                ffmpegSupportsEac3 = ffmpegEac3,
                isUsbOrHeadphoneOutput = profile.isUsbOrHeadphoneOutput,
                hasMultichannelHdmi = profile.hasMultichannelHdmi,
            )
        }
    }
}
