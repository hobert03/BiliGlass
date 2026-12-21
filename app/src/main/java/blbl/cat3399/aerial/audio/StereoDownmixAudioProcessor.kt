@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package blbl.cat3399.aerial.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.tanh

/**
 * High-precision multichannel (5.1 / 7.1 Dolby Atmos E-AC-3) to Stereo (2.0) downmix processor.
 * Ensures 6ch/8ch PCM decoded by FFmpeg or Codec2 plays cleanly at full volume on 2-channel
 * USB-C AR glasses (StarV View) and Bluetooth headsets before entering system Dolby Atmos 0 DoF DSP.
 */
internal class StereoDownmixAudioProcessor : AudioProcessor {
    private var inputFormat: AudioFormat = AudioFormat.NOT_SET
    private var outputFormat: AudioFormat = AudioFormat.NOT_SET
    private var outBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var pendingOutput: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded = false

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT && enc != C.ENCODING_PCM_FLOAT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        inputFormat = inputAudioFormat
        outputFormat = if (inputAudioFormat.channelCount > 2) {
            AudioFormat(inputAudioFormat.sampleRate, 2, enc)
        } else {
            inputAudioFormat
        }
        return outputFormat
    }

    override fun isActive(): Boolean = inputFormat != AudioFormat.NOT_SET && inputFormat.channelCount > 2

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return
        val inCh = inputFormat.channelCount
        val isFloat = inputFormat.encoding == C.ENCODING_PCM_FLOAT
        val bps = if (isFloat) 4 else 2
        val frames = remaining / (inCh * bps)
        if (frames <= 0) {
            inputBuffer.position(inputBuffer.position() + remaining)
            return
        }

        val outBytes = frames * 2 * bps
        var target = outBuffer
        if (target.capacity() < outBytes) {
            target = ByteBuffer.allocateDirect(outBytes).order(ByteOrder.LITTLE_ENDIAN)
            outBuffer = target
        }
        target.clear()
        target.order(ByteOrder.LITTLE_ENDIAN)

        val startPos = inputBuffer.position()
        for (f in 0 until frames) {
            val base = startPos + f * inCh * bps
            fun readSample(ch: Int): Float {
                if (ch >= inCh) return 0f
                val off = base + ch * bps
                return if (isFloat) inputBuffer.getFloat(off) else inputBuffer.getShort(off) / 32768f
            }

            // Standard ITU-R BS.775 / Dolby 5.1 & 7.1 downmix (FL, FR, FC, LFE, BL/SL, BR/SR, [SL2, SR2])
            val fl = readSample(0)
            val fr = readSample(1)
            val fc = readSample(2)
            val lfe = if (inCh >= 6) readSample(3) else 0f
            val ls = when {
                inCh >= 6 -> readSample(4)
                inCh == 4 -> readSample(2)
                inCh == 5 -> readSample(3)
                else -> 0f
            }
            val rs = when {
                inCh >= 6 -> readSample(5)
                inCh == 4 -> readSample(3)
                inCh == 5 -> readSample(4)
                else -> 0f
            }
            val lb = if (inCh >= 8) readSample(6) else 0f
            val rb = if (inCh >= 8) readSample(7) else 0f

            // Gentle normalization + soft limiter so dialogue & bass stay rich without clipping
            val rawL = (fl + 0.7071f * fc + 0.5f * lfe + 0.7071f * ls + 0.5f * lb) * 0.78f
            val rawR = (fr + 0.7071f * fc + 0.5f * lfe + 0.7071f * rs + 0.5f * rb) * 0.78f
            val outL = softClip(rawL)
            val outR = softClip(rawR)

            if (isFloat) {
                target.putFloat(outL)
                target.putFloat(outR)
            } else {
                target.putShort((outL * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
                target.putShort((outR * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
            }
        }
        inputBuffer.position(startPos + frames * inCh * bps)
        target.flip()
        pendingOutput = target
    }

    private fun softClip(x: Float): Float = if (x > -0.92f && x < 0.92f) x else tanh(x.toDouble()).toFloat()

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val out = pendingOutput
        pendingOutput = AudioProcessor.EMPTY_BUFFER
        return out
    }

    override fun isEnded(): Boolean = inputEnded && !pendingOutput.hasRemaining()

    override fun flush() {
        pendingOutput = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
    }

    override fun reset() {
        flush()
        inputFormat = AudioFormat.NOT_SET
        outputFormat = AudioFormat.NOT_SET
    }
}
