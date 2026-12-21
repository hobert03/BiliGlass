package blbl.cat3399.aerial.audio

import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Float WSOLA time-scale modifier (adapted from QxTeak/bdFun).
 * Changes playback speed without altering pitch and without Sonic's PCM16 metallic artifacts.
 */
internal class WsolaTempoStretcher(
    private val sampleRate: Int,
    private val channels: Int,
    frameMillis: Double = DEFAULT_FRAME_MILLIS,
    overlapMillis: Double = DEFAULT_OVERLAP_MILLIS,
    searchMillis: Double = DEFAULT_SEARCH_MILLIS,
) {
    init {
        require(sampleRate > 0) { "sampleRate must be positive" }
        require(channels > 0) { "channelCount must be positive" }
    }

    var speed: Float = 1f
        set(value) {
            require(value > 0f) { "speed must be positive" }
            field = value.coerceIn(MIN_SPEED, MAX_SPEED)
        }

    private val frameFrames: Int = max(64, (sampleRate * frameMillis / 1000.0).roundToInt())
    private val overlapFrames: Int =
        max(8, min((sampleRate * overlapMillis / 1000.0).roundToInt(), frameFrames / 2 - 1))
    private val hopFrames: Int = frameFrames - overlapFrames
    private val searchFrames: Int = max(1, (sampleRate * searchMillis / 1000.0).roundToInt())

    private val fadeIn = FloatArray(overlapFrames) { index ->
        (0.5 - 0.5 * cos(Math.PI * (index + 0.5) / overlapFrames)).toFloat()
    }
    private val tail = FloatArray(overlapFrames * channels)
    private var tailValid = false
    private var samples = FloatArray(0)
    private var pendingFrames = 0
    private var baseFrame = 0L
    private var readFrame = 0.0

    private val totalFrames: Long get() = baseFrame + pendingFrames

    fun process(
        input: FloatArray,
        offset: Int,
        frames: Int,
        endOfStream: Boolean,
        out: FloatAccumulator,
    ) {
        append(input, offset, frames)
        while (true) {
            val start = floor(readFrame).toLong()
            if (start >= totalFrames) break
            val nextReadFrame = readFrame + hopFrames.toDouble() * speed
            val lookAhead = frameFrames + if (tailValid) searchFrames else 0
            if (!endOfStream && (start + lookAhead > totalFrames || nextReadFrame > totalFrames)) break
            val framesToEmit = if (endOfStream) {
                ((totalFrames - readFrame) / speed).roundToInt().coerceIn(0, hopFrames)
            } else {
                hopFrames
            }
            if (framesToEmit == 0) break
            emitGrain(start, out, framesToEmit)
            readFrame = nextReadFrame
            trimConsumed()
        }
    }

    fun flush() {
        pendingFrames = 0
        baseFrame = 0L
        readFrame = 0.0
        tail.fill(0f)
        tailValid = false
    }

    private fun append(input: FloatArray, offset: Int, frames: Int) {
        if (frames <= 0) return
        require(offset >= 0 && frames <= input.size / channels - offset) { "invalid input range" }
        val required = (pendingFrames + frames) * channels
        if (samples.size < required) {
            samples = samples.copyOf(max(required, max(samples.size * 2, 4096)))
        }
        System.arraycopy(input, offset * channels, samples, pendingFrames * channels, frames * channels)
        pendingFrames += frames
    }

    private fun emitGrain(start: Long, out: FloatAccumulator, frames: Int) {
        val minOffset = -min(searchFrames.toLong(), start - baseFrame).toInt()
        val maxOffset = (totalFrames - start - max(frames, overlapFrames))
            .coerceIn(minOffset.toLong(), searchFrames.toLong()).toInt()
        val bestOffset = if (tailValid) findBestOffset(start, minOffset, maxOffset) else 0
        val candidate = start + bestOffset

        val at = out.begin(frames * channels)
        val data = out.data
        for (index in 0 until frames) {
            if (tailValid && index < overlapFrames) {
                val weight = fadeIn[index]
                val inverse = 1f - weight
                for (channel in 0 until channels) {
                    val previous = tail[channel * overlapFrames + index]
                    val current = sample(candidate + index, channel)
                    data[at + index * channels + channel] = previous * inverse + current * weight
                }
            } else {
                for (channel in 0 until channels) {
                    data[at + index * channels + channel] = sample(candidate + index, channel)
                }
            }
        }
        for (channel in 0 until channels) {
            val base = channel * overlapFrames
            for (index in 0 until overlapFrames) {
                tail[base + index] = sample(candidate + hopFrames + index, channel)
            }
        }
        tailValid = true
    }

    private fun findBestOffset(start: Long, minOffset: Int, maxOffset: Int): Int {
        val nominalOffset = 0.coerceIn(minOffset, maxOffset)
        if (tailEnergy() < SILENCE_ENERGY) return nominalOffset

        val coarseStep = max(1, searchFrames / 16)
        var bestOffset = nominalOffset
        val nominalScore = score(start, nominalOffset)
        var bestScore = nominalScore

        var offset = minOffset
        while (offset <= maxOffset) {
            val current = score(start, offset)
            if (current > bestScore) {
                bestScore = current
                bestOffset = offset
            }
            offset += coarseStep
        }

        val from = max(minOffset, bestOffset - coarseStep)
        val until = min(maxOffset, bestOffset + coarseStep)
        offset = from
        while (offset <= until) {
            val current = score(start, offset)
            if (current > bestScore) {
                bestScore = current
                bestOffset = offset
            }
            offset++
        }

        if (bestOffset != nominalOffset && nominalScore >= bestScore * ZERO_OFFSET_TOLERANCE) {
            return nominalOffset
        }
        return bestOffset
    }

    private fun score(start: Long, offset: Int): Float {
        val candidate = start + offset
        var dot = 0.0
        var energy = SILENCE_ENERGY.toDouble()
        for (channel in 0 until channels) {
            val tailBase = channel * overlapFrames
            for (index in 0 until overlapFrames) {
                val a = tail[tailBase + index]
                val b = sample(candidate + index, channel)
                dot += (a * b).toDouble()
                energy += (b * b).toDouble()
            }
        }
        return (dot / sqrt(energy)).toFloat()
    }

    private fun tailEnergy(): Float {
        var energy = 0f
        for (value in tail) energy += value * value
        return energy
    }

    private fun sample(frame: Long, channel: Int): Float {
        val index = frame - baseFrame
        if (index < 0 || index >= pendingFrames) return 0f
        return samples[(index.toInt() * channels) + channel]
    }

    private fun trimConsumed() {
        val keepFrom = max(0L, floor(readFrame).toLong() - searchFrames)
        val drop = (keepFrom - baseFrame).coerceIn(0L, pendingFrames.toLong()).toInt()
        if (drop <= 0) return
        val remaining = pendingFrames - drop
        if (remaining > 0) {
            System.arraycopy(samples, drop * channels, samples, 0, remaining * channels)
        }
        pendingFrames = remaining
        baseFrame += drop
    }

    private companion object {
        const val DEFAULT_FRAME_MILLIS = 40.0
        const val DEFAULT_OVERLAP_MILLIS = 12.0
        const val DEFAULT_SEARCH_MILLIS = 10.0
        const val MIN_SPEED = 0.1f
        const val MAX_SPEED = 8f
        const val SILENCE_ENERGY = 1e-6f
        const val ZERO_OFFSET_TOLERANCE = 0.98f
    }
}

internal class FloatAccumulator(initialCapacity: Int = 8192) {
    var data: FloatArray = FloatArray(initialCapacity)
        private set
    var size: Int = 0
        private set

    fun begin(extra: Int): Int {
        ensure(size + extra)
        val start = size
        size += extra
        return start
    }

    fun clear() {
        size = 0
    }

    private fun ensure(required: Int) {
        if (data.size >= required) return
        data = data.copyOf(max(required, data.size * 2))
    }
}
