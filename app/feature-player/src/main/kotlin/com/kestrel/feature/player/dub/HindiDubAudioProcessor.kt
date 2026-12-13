// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentSkipListMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Lock-free live PCM tap chunk emitted by [HindiDubAudioProcessor] at 16 kHz mono
 * for real-time Silero VAD + Whisper ASR when streaming sources cannot be pre-decoded ahead.
 */
data class LivePcmChunk(
    val mediaPositionMs: Long,
    val samples16k: FloatArray
)

/**
 * Real-time Media3 [AudioProcessor] integrated directly into Kestrel's ExoPlayer audio pipeline.
 *
 * Responsibilities on the audio render thread (zero allocations per frame after warmup):
 * 1. Captures live 16 kHz mono PCM windows into an optional callback for real-time VAD/ASR.
 * 2. Preserves background music (BGM) and sound effects (SFX) while suppressing original spoken
 *    dialogue whenever a Hindi dubbed segment is active:
 *      - For 5.1 / 7.1 surround: attenuates the center dialogue channel (`ch[2]`) while keeping
 *        L / R / LFE / Ls / Rs intact.
 *      - For 2.0 stereo: uses cascaded biquad band-split Mid-Side vocal cancellation inside the
 *        180 Hz – 4.2 kHz vocal formant band, leaving stereo side signals (music/ambience) and
 *        bass/air untouched.
 * 3. Mixes sample-accurate Hindi neural TTS PCM frames synchronized to ExoPlayer's live playback
 *    position with smooth 25 ms crossfade ramps and a soft-clipping `tanh` studio limiter.
 */
@UnstableApi
class HindiDubAudioProcessor : AudioProcessor {

    companion object {
        private const val VOCAL_LOW_HZ = 180.0
        private const val VOCAL_HIGH_HZ = 4200.0
        private const val CAPTURE_TARGET_RATE = 16_000
        private const val CAPTURE_CHUNK_SAMPLES = 16_000 // 1.0 second chunks
    }

    // ---- Shared state written from engine/UI thread, read on ExoPlayer audio thread ----

    @Volatile
    var dubActive: Boolean = false

    @Volatile
    var preserveBackgroundMusic: Boolean = true

    @Volatile
    var originalDialogueVolume: Float = 0.14f

    @Volatile
    var hindiVoiceVolume: Float = 1.0f

    @Volatile
    var liveCaptureEnabled: Boolean = false

    @Volatile
    var onLivePcmChunk: ((LivePcmChunk) -> Unit)? = null

    @Volatile
    private var syncedPositionMs: Long = 0L

    @Volatile
    private var syncedUpdatedNano: Long = System.nanoTime()

    @Volatile
    private var playbackSpeed: Float = 1.0f

    @Volatile
    private var isPlayingNow: Boolean = false

    @Volatile
    var activeSegmentListener: ((DubbedSegment?) -> Unit)? = null

    private val timeline = ConcurrentSkipListMap<Long, DubbedSegment>()

    // ---- ExoPlayer AudioProcessor internal state ----

    private var inputFormat: AudioProcessor.AudioFormat = AudioProcessor.AudioFormat.NOT_SET
    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var scratchBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded: Boolean = false
    private var supported: Boolean = false
    private var channelCount: Int = 2
    private var sampleRate: Int = 48_000
    private var isFloatPcm: Boolean = false

    // Smooth ducking envelope (0 = original untouched, 1 = full vocal suppression)
    private var duckEnvelope: Float = 0f
    private var envelopeAlpha: Float = 0.0008f

    // 2nd-order Butterworth high-pass (180 Hz) and low-pass (4200 Hz) for vocal-band mid isolation
    private var hpB0 = 1.0; private var hpB1 = 0.0; private var hpB2 = 0.0
    private var hpA1 = 0.0; private var hpA2 = 0.0
    private var hpX1 = 0.0; private var hpX2 = 0.0; private var hpY1 = 0.0; private var hpY2 = 0.0

    private var lpB0 = 1.0; private var lpB1 = 0.0; private var lpB2 = 0.0
    private var lpA1 = 0.0; private var lpA2 = 0.0
    private var lpX1 = 0.0; private var lpX2 = 0.0; private var lpY1 = 0.0; private var lpY2 = 0.0

    // Live 16 kHz resampler accumulator
    private var captureBuf = FloatArray(CAPTURE_CHUNK_SAMPLES)
    private var captureFill = 0
    private var captureStartPosMs = 0L
    private var resamplePhase = 0.0
    private var lastReportedSegId: String? = null

    // ---- Public engine API ----

    fun updatePlaybackClock(positionMs: Long, playing: Boolean, speed: Float) {
        syncedPositionMs = positionMs.coerceAtLeast(0L)
        syncedUpdatedNano = System.nanoTime()
        isPlayingNow = playing
        playbackSpeed = speed.coerceIn(0.25f, 3.0f)
    }

    fun putSegment(segment: DubbedSegment) {
        timeline[segment.startMs] = segment
        // Keep memory bounded: prune segments more than 90 seconds behind current playback
        val pruneBefore = syncedPositionMs - 90_000L
        if (pruneBefore > 0L && timeline.size > 48) {
            val staleKeys = timeline.headMap(pruneBefore, false).keys.toList()
            for (k in staleKeys) timeline.remove(k)
        }
    }

    fun clearTimeline() {
        timeline.clear()
        lastReportedSegId = null
        activeSegmentListener?.invoke(null)
    }

    fun countBufferedAheadMs(fromPositionMs: Long): Long {
        var furthestEnd = fromPositionMs
        for ((start, seg) in timeline.tailMap(fromPositionMs - 4_000L, true)) {
            val end = maxOf(seg.endMs, start + seg.durationMs)
            if (end > furthestEnd) furthestEnd = end
        }
        return (furthestEnd - fromPositionMs).coerceAtLeast(0L)
    }

    fun segmentCount(): Int = timeline.size

    // ---- Media3 AudioProcessor implementation ----

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val enc = inputAudioFormat.encoding
        val validEnc = enc == C.ENCODING_PCM_16BIT || enc == C.ENCODING_PCM_FLOAT
        val validCh = inputAudioFormat.channelCount >= 1
        val validRate = inputAudioFormat.sampleRate > 0
        supported = validEnc && validCh && validRate
        if (!supported) {
            inputFormat = AudioProcessor.AudioFormat.NOT_SET
            return AudioProcessor.AudioFormat.NOT_SET
        }
        inputFormat = inputAudioFormat
        channelCount = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        isFloatPcm = enc == C.ENCODING_PCM_FLOAT
        envelopeAlpha = (1.0 - exp(-1.0 / (0.025 * sampleRate))).toFloat()
        computeVocalBandFilters(sampleRate.toDouble())
        resetFilterState()
        return inputAudioFormat
    }

    override fun isActive(): Boolean = supported && inputFormat != AudioProcessor.AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        if (scratchBuffer.capacity() < remaining) {
            scratchBuffer = ByteBuffer.allocateDirect(remaining + 8192).order(ByteOrder.nativeOrder())
        } else {
            scratchBuffer.clear()
        }

        val bytesPerSample = if (isFloatPcm) 4 else 2
        val frameBytes = bytesPerSample * channelCount
        val frameCount = remaining / frameBytes

        // Estimate media position at start of this audio buffer
        val elapsedMs = if (isPlayingNow) {
            ((System.nanoTime() - syncedUpdatedNano) / 1_000_000.0 * playbackSpeed).toLong()
        } else {
            0L
        }
        val basePosMs = (syncedPositionMs + elapsedMs).coerceAtLeast(0L)

        // Find active dubbed segment covering basePosMs
        val activeSeg = if (dubActive && isPlayingNow) findSegmentAt(basePosMs) else null
        val activeId = activeSeg?.id
        if (activeId != lastReportedSegId) {
            lastReportedSegId = activeId
            activeSegmentListener?.invoke(activeSeg)
        }

        val targetDuck = if (activeSeg != null) 1f else 0f
        val origVol = originalDialogueVolume.coerceIn(0f, 1f)
        val hindiVol = hindiVoiceVolume.coerceIn(0f, 1.5f)
        val preserveBgm = preserveBackgroundMusic
        val captureOn = liveCaptureEnabled && onLivePcmChunk != null
        val resampleStep = CAPTURE_TARGET_RATE.toDouble() / sampleRate.toDouble()

        val segPcm = activeSeg?.pcmMono
        val segRate = activeSeg?.sampleRate ?: 22050
        val segStartMs = activeSeg?.startMs ?: 0L

        val frameSamples = FloatArray(channelCount)

        for (f in 0 until frameCount) {
            var monoSum = 0f
            for (ch in 0 until channelCount) {
                val s = readSample(inputBuffer)
                frameSamples[ch] = s
                monoSum += s
            }
            val mono = monoSum / channelCount

            // 1. Live 16 kHz mono capture for real-time ASR fallback
            if (captureOn) {
                if (captureFill == 0) {
                    captureStartPosMs = basePosMs + (f * 1000L) / sampleRate
                }
                resamplePhase += resampleStep
                if (resamplePhase >= 1.0) {
                    resamplePhase -= 1.0
                    captureBuf[captureFill++] = mono
                    if (captureFill >= CAPTURE_CHUNK_SAMPLES) {
                        val emitted = captureBuf.copyOf()
                        val ts = captureStartPosMs
                        captureFill = 0
                        onLivePcmChunk?.invoke(LivePcmChunk(ts, emitted))
                    }
                }
            }

            // 2. Smooth vocal ducking envelope
            duckEnvelope += (targetDuck - duckEnvelope) * envelopeAlpha

            // 3. Sample Hindi TTS audio locked to current frame timestamp
            var dubSample = 0f
            if (segPcm != null && segPcm.isNotEmpty()) {
                val framePosMs = basePosMs + (f * 1000.0 / sampleRate * playbackSpeed)
                val offsetSec = (framePosMs - segStartMs) / 1000.0
                if (offsetSec >= 0.0) {
                    val idxFloat = offsetSec * segRate
                    val i0 = idxFloat.toInt()
                    if (i0 in 0 until segPcm.size - 1) {
                        val frac = (idxFloat - i0).toFloat()
                        dubSample = (segPcm[i0] * (1f - frac) + segPcm[i0 + 1] * frac) * hindiVol
                    } else if (i0 == segPcm.size - 1) {
                        dubSample = segPcm[i0] * hindiVol
                    }
                }
            }

            // 4. Dialogue separation / BGM preservation + Hindi mixing
            if (duckEnvelope > 0.0005f || abs(dubSample) > 0.0001f) {
                val suppression = duckEnvelope * (1f - origVol)
                when {
                    channelCount == 2 && preserveBgm -> {
                        val l = frameSamples[0]
                        val r = frameSamples[1]
                        val mid = 0.5f * (l + r)
                        val side = 0.5f * (l - r)
                        // Isolate 180 Hz – 4.2 kHz vocal formant band inside the center (mid) channel
                        val vocalMid = filterVocalBand(mid.toDouble()).toFloat()
                        val nonVocalMid = mid - vocalMid
                        val processedMid = nonVocalMid * (1f - 0.15f * duckEnvelope) +
                            vocalMid * (1f - suppression)
                        // Preserve stereo side (music + SFX) with slight warmth compensation
                        val preservedSide = side * (1f + 0.08f * duckEnvelope)
                        frameSamples[0] = softLimit(processedMid + preservedSide + dubSample)
                        frameSamples[1] = softLimit(processedMid - preservedSide + dubSample)
                    }
                    channelCount >= 6 && preserveBgm -> {
                        // Standard 5.1 / 7.1 layout: L=0, R=1, C=2 (dialogue), LFE=3, Ls=4, Rs=5
                        val bgGain = 1f - 0.12f * duckEnvelope
                        for (ch in 0 until channelCount) {
                            frameSamples[ch] = when (ch) {
                                2 -> softLimit(frameSamples[ch] * (1f - suppression) + dubSample)
                                0, 1 -> softLimit(frameSamples[ch] * bgGain + dubSample * 0.28f)
                                else -> softLimit(frameSamples[ch] * bgGain)
                            }
                        }
                    }
                    else -> {
                        val gain = 1f - suppression
                        for (ch in 0 until channelCount) {
                            frameSamples[ch] = softLimit(frameSamples[ch] * gain + dubSample)
                        }
                    }
                }
            }

            for (ch in 0 until channelCount) {
                writeSample(scratchBuffer, frameSamples[ch])
            }
        }

        // Copy any trailing partial bytes unmodified
        while (inputBuffer.hasRemaining()) {
            scratchBuffer.put(inputBuffer.get())
        }
        scratchBuffer.flip()
        outputBuffer = scratchBuffer
    }

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val out = outputBuffer
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        return out
    }

    override fun isEnded(): Boolean = inputEnded && outputBuffer === AudioProcessor.EMPTY_BUFFER

    override fun flush() {
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
        duckEnvelope = 0f
        captureFill = 0
        resamplePhase = 0.0
        resetFilterState()
    }

    override fun reset() {
        flush()
        scratchBuffer = AudioProcessor.EMPTY_BUFFER
        inputFormat = AudioProcessor.AudioFormat.NOT_SET
        supported = false
    }

    // ---- Internal DSP helpers ----

    private fun findSegmentAt(posMs: Long): DubbedSegment? {
        val floor = timeline.floorEntry(posMs)?.value
        if (floor != null) {
            val end = maxOf(floor.endMs, floor.startMs + floor.durationMs)
            if (posMs <= end + 120L) return floor
        }
        return null
    }

    private fun readSample(buf: ByteBuffer): Float =
        if (isFloatPcm) buf.getFloat() else buf.getShort() * (1f / 32768f)

    private fun writeSample(buf: ByteBuffer, sample: Float) {
        if (isFloatPcm) {
            buf.putFloat(sample.coerceIn(-1f, 1f))
        } else {
            val v = (sample.coerceIn(-1f, 1f) * 32767f).toInt().coerceIn(-32768, 32767)
            buf.putShort(v.toShort())
        }
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        return if (ax <= 0.88f) x else tanh(x.toDouble()).toFloat()
    }

    private fun computeVocalBandFilters(fs: Double) {
        // 2nd-order Butterworth High-Pass at VOCAL_LOW_HZ
        val wHp = 2.0 * PI * VOCAL_LOW_HZ / fs
        val cosHp = cos(wHp)
        val alphaHp = sin(wHp) / 1.41421356237
        val a0Hp = 1.0 + alphaHp
        hpB0 = ((1.0 + cosHp) * 0.5) / a0Hp
        hpB1 = (-(1.0 + cosHp)) / a0Hp
        hpB2 = ((1.0 + cosHp) * 0.5) / a0Hp
        hpA1 = (-2.0 * cosHp) / a0Hp
        hpA2 = (1.0 - alphaHp) / a0Hp

        // 2nd-order Butterworth Low-Pass at VOCAL_HIGH_HZ
        val wLp = 2.0 * PI * VOCAL_HIGH_HZ / fs
        val cosLp = cos(wLp)
        val alphaLp = sin(wLp) / 1.41421356237
        val a0Lp = 1.0 + alphaLp
        lpB0 = ((1.0 - cosLp) * 0.5) / a0Lp
        lpB1 = (1.0 - cosLp) / a0Lp
        lpB2 = ((1.0 - cosLp) * 0.5) / a0Lp
        lpA1 = (-2.0 * cosLp) / a0Lp
        lpA2 = (1.0 - alphaLp) / a0Lp
    }

    private fun filterVocalBand(x: Double): Double {
        val hp = hpB0 * x + hpB1 * hpX1 + hpB2 * hpX2 - hpA1 * hpY1 - hpA2 * hpY2
        hpX2 = hpX1; hpX1 = x; hpY2 = hpY1; hpY1 = hp

        val lp = lpB0 * hp + lpB1 * lpX1 + lpB2 * lpX2 - lpA1 * lpY1 - lpA2 * lpY2
        lpX2 = lpX1; lpX1 = hp; lpY2 = lpY1; lpY1 = lp
        return lp
    }

    private fun resetFilterState() {
        hpX1 = 0.0; hpX2 = 0.0; hpY1 = 0.0; hpY2 = 0.0
        lpX1 = 0.0; lpX2 = 0.0; lpY1 = 0.0; lpY2 = 0.0
    }
}
