// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.lang.reflect.Method
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Kestrel Fully Offline Real-Time Hindi AI Anime Dubbing Engine.
 *
 * Architecture designed to dub 5 minutes of streaming anime in ~1–2 minutes completely offline
 * without downloading the full video first:
 *
 * - Stage 1 (Look-Ahead Audio Extractor + Silero VAD + Whisper INT8 ONNX + 3D-Speaker Diarizer):
 *   Decodes a sliding 5-minute look-ahead audio window directly from the live stream URL (with
 *   the player's exact HTTP headers) in parallel chunks — OR consumes live 16 kHz PCM from
 *   [HindiDubAudioProcessor] if a stream cannot be opened ahead.
 * - Stage 2 (Batched Context-Aware Translator):
 *   Translates groups of 4–6 speech segments with rolling 6-line dialogue memory in either
 *   Normal Conversational Hindi (default) or Shuddh Hindi.
 * - Stage 3 (Neural Hindi VITS TTS + WSOLA Emotion DSP):
 *   Synthesizes 6 distinct, gender/age-matched realistic neural Hindi voices (zero system TTS)
 *   and schedules them sample-accurately into [HindiDubAudioProcessor] for live playback mixing
 *   with BGM/SFX preservation.
 */
@UnstableApi
class HindiDubEngine(
    private val context: Context,
    val audioProcessor: HindiDubAudioProcessor
) {

    companion object {
        private const val LOOKAHEAD_WINDOW_MS = 300_000L // 5-minute look-ahead window
        private const val CHUNK_DECODE_MS = 10_000L
        private const val TRANSLATE_BATCH_SIZE = 4
    }

    private val appContext = context.applicationContext
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _uiState = MutableStateFlow(
        DubEngineUiState(config = HindiDubPreferencesStore.ensureLoaded(appContext))
    )
    val uiState: StateFlow<DubEngineUiState> = _uiState.asStateFlow()

    private val translator = HindiDubTranslator(appContext)
    private val neuralTts = HindiDubNeuralTts(appContext)
    private var diarizer: HindiDubSpeakerDiarizer? = null
    private var asrSession: ReflectiveSherpaWhisper? = null

    private var pipelineJob: Job? = null
    private var modelMonitorJob: Job? = null

    private var activeMediaUrl: String = ""
    private var activeHeaders: Map<String, String> = emptyMap()
    private var activeSeriesKey: String = ""
    private var activeEpisodeKey: String = ""

    private val currentPlaybackMs = AtomicLong(0L)
    private val dubbedCoverageUntilMs = AtomicLong(0L)
    private val processedSegmentStarts = ConcurrentHashMap.newKeySet<Long>()
    private val livePcmChannel = Channel<LivePcmChunk>(capacity = 24)

    init {
        applyAudioProcessorConfig(_uiState.value.config)
        audioProcessor.activeSegmentListener = { seg ->
            _uiState.update {
                it.copy(
                    activeHindiCaption = seg?.hindiText.orEmpty(),
                    activeSpeakerLabel = seg?.voice?.displayName.orEmpty()
                )
            }
        }
        audioProcessor.onLivePcmChunk = { chunk ->
            livePcmChannel.trySend(chunk)
        }
        modelMonitorJob = engineScope.launch {
            HindiDubModelManager.refreshInventory(appContext)
            HindiDubModelManager.inventory.collect { inv ->
                _uiState.update { st ->
                    val phase = when {
                        !st.config.enabled -> DubProcessingPhase.IDLE
                        !inv.isOfflineReady -> DubProcessingPhase.NEEDS_MODELS
                        else -> st.phase
                    }
                    st.copy(
                        inventory = inv,
                        offlineReady = inv.isOfflineReady,
                        phase = phase
                    )
                }
            }
        }
    }

    // ---- Lifecycle & Playback Hooks ----

    fun bindEpisode(
        seriesKey: String,
        episodeKey: String,
        streamUrl: String,
        headers: Map<String, String>
    ) {
        val episodeChanged = episodeKey != activeEpisodeKey || streamUrl != activeMediaUrl
        activeSeriesKey = seriesKey
        activeEpisodeKey = episodeKey
        activeMediaUrl = streamUrl
        activeHeaders = headers

        if (episodeChanged) {
            stopPipeline(clearTimeline = true)
            diarizer?.release()
            diarizer = HindiDubSpeakerDiarizer(appContext, seriesKey)
            translator.clearContext()
            processedSegmentStarts.clear()
            dubbedCoverageUntilMs.set(0L)
            _uiState.update {
                it.copy(
                    speakers = emptyList(),
                    bufferedAheadSec = 0,
                    dubbedSegmentsCount = 0,
                    activeHindiCaption = "",
                    activeSpeakerLabel = ""
                )
            }
            if (_uiState.value.config.enabled) {
                startPipelineFrom(currentPlaybackMs.get())
            }
        }
    }

    fun onPlaybackClockTick(positionMs: Long, isPlaying: Boolean, playbackSpeed: Float) {
        val prev = currentPlaybackMs.getAndSet(positionMs.coerceAtLeast(0L))
        audioProcessor.updatePlaybackClock(positionMs, isPlaying, playbackSpeed)

        val cfg = _uiState.value.config
        if (!cfg.enabled) return

        // Detect significant seek (> 6 seconds jump) and re-anchor look-ahead pipeline cleanly
        if (abs(positionMs - prev) > 6_500L && pipelineJob?.isActive == true) {
            val aheadMs = audioProcessor.countBufferedAheadMs(positionMs)
            if (aheadMs < 4_000L) {
                dubbedCoverageUntilMs.set(positionMs)
                startPipelineFrom(positionMs)
            }
        }

        val aheadSec = (audioProcessor.countBufferedAheadMs(positionMs) / 1000L).toInt()
        val segCount = audioProcessor.segmentCount()
        val currentPhase = _uiState.value.phase
        val updatedPhase = when {
            !_uiState.value.offlineReady -> DubProcessingPhase.NEEDS_MODELS
            !isPlaying && currentPhase == DubProcessingPhase.ACTIVE -> DubProcessingPhase.PAUSED
            isPlaying && cfg.audioMode == DubAudioMode.HINDI_AI_DUB && aheadSec > 0 -> DubProcessingPhase.ACTIVE
            isPlaying && currentPhase == DubProcessingPhase.PAUSED -> DubProcessingPhase.ACTIVE
            else -> currentPhase
        }
        if (aheadSec != _uiState.value.bufferedAheadSec ||
            segCount != _uiState.value.dubbedSegmentsCount ||
            updatedPhase != currentPhase
        ) {
            _uiState.update {
                it.copy(
                    bufferedAheadSec = aheadSec,
                    dubbedSegmentsCount = segCount,
                    phase = updatedPhase
                )
            }
        }
    }

    // ---- User Controls ----

    fun updateConfig(transform: (HindiDubConfig) -> HindiDubConfig) {
        val previous = _uiState.value.config
        val updated = HindiDubPreferencesStore.update(appContext, transform)
        applyAudioProcessorConfig(updated)
        _uiState.update { it.copy(config = updated, errorMessage = null) }

        val styleChanged = previous.hindiStyle != updated.hindiStyle
        val asrChanged = previous.asrModelSize != updated.asrModelSize
        val speedChanged = abs(previous.speechSpeed - updated.speechSpeed) > 0.04f

        if (!updated.enabled) {
            stopPipeline(clearTimeline = false)
            _uiState.update { it.copy(phase = DubProcessingPhase.IDLE, statusDetail = "AI Dubbing disabled") }
            return
        }

        if (asrChanged) {
            asrSession?.release()
            asrSession = null
        }

        if (styleChanged || speedChanged || !previous.enabled) {
            if (styleChanged || speedChanged) {
                audioProcessor.clearTimeline()
                processedSegmentStarts.clear()
                translator.clearContext()
            }
            startPipelineFrom(currentPlaybackMs.get())
        }
    }

    fun reassignSpeakerVoice(speakerId: String, voice: HindiDubVoice) {
        diarizer?.reassignSpeakerVoice(speakerId, voice)
        val newOverrides = _uiState.value.config.manualVoiceOverrides.toMutableMap().apply {
            put(speakerId, voice)
        }
        updateConfig { it.copy(manualVoiceOverrides = newOverrides) }
        _uiState.update { it.copy(speakers = diarizer?.currentSpeakers().orEmpty()) }
    }

    fun previewVoice(voice: HindiDubVoice) {
        engineScope.launch {
            _uiState.update { it.copy(isPreviewingVoice = voice) }
            runCatching {
                neuralTts.previewVoice(voice, _uiState.value.config.hindiStyle)
            }
            _uiState.update { it.copy(isPreviewingVoice = null) }
        }
    }

    fun downloadPack(packId: DubModelPackId) {
        engineScope.launch {
            HindiDubModelManager.downloadPack(appContext, packId)
        }
    }

    fun downloadAllRequiredPacks() {
        engineScope.launch {
            val res = HindiDubModelManager.downloadAllRequired(appContext)
            if (res.isSuccess && _uiState.value.config.enabled && activeMediaUrl.isNotBlank()) {
                startPipelineFrom(currentPlaybackMs.get())
            }
        }
    }

    fun deletePack(packId: DubModelPackId) {
        engineScope.launch {
            if (packId == DubModelPackId.ASR_WHISPER_TINY || packId == DubModelPackId.ASR_WHISPER_BASE) {
                asrSession?.release()
                asrSession = null
            }
            if (packId == DubModelPackId.HINDI_NEURAL_VOICES) {
                neuralTts.releaseAll()
            }
            HindiDubModelManager.deletePack(appContext, packId)
        }
    }

    fun release() {
        stopPipeline(clearTimeline = true)
        audioProcessor.activeSegmentListener = null
        audioProcessor.onLivePcmChunk = null
        audioProcessor.liveCaptureEnabled = false
        asrSession?.release()
        asrSession = null
        diarizer?.release()
        diarizer = null
        neuralTts.releaseAll()
        translator.release()
        modelMonitorJob?.cancel()
        engineScope.cancel()
    }

    // ---- Internal Pipeline Orchestration ----

    private fun applyAudioProcessorConfig(cfg: HindiDubConfig) {
        audioProcessor.dubActive = cfg.enabled && cfg.audioMode == DubAudioMode.HINDI_AI_DUB
        audioProcessor.preserveBackgroundMusic = cfg.preserveBackgroundMusic
        audioProcessor.originalDialogueVolume = cfg.originalDialogueVolume
        audioProcessor.hindiVoiceVolume = cfg.hindiVoiceVolume
    }

    private fun stopPipeline(clearTimeline: Boolean) {
        pipelineJob?.cancel()
        pipelineJob = null
        audioProcessor.liveCaptureEnabled = false
        if (clearTimeline) {
            audioProcessor.clearTimeline()
        }
    }

    private fun startPipelineFrom(startPosMs: Long) {
        pipelineJob?.cancel()
        if (activeMediaUrl.isBlank()) return

        pipelineJob = engineScope.launch {
            val inv = HindiDubModelManager.refreshInventory(appContext)
            if (!inv.isOfflineReady) {
                _uiState.update {
                    it.copy(
                        phase = DubProcessingPhase.NEEDS_MODELS,
                        statusDetail = "Download offline Hindi dubbing packs to begin."
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    phase = DubProcessingPhase.INITIALIZING,
                    statusDetail = "Loading Whisper ASR, 3D-Speaker & Hindi VITS models…"
                )
            }

            val cfg = _uiState.value.config
            val asr = ensureAsrLoaded(cfg.asrModelSize)
            if (asr == null) {
                _uiState.update {
                    it.copy(
                        phase = DubProcessingPhase.ERROR,
                        errorMessage = "Could not initialize offline Whisper ASR model.",
                        statusDetail = "Verify Whisper & Silero VAD packs."
                    )
                }
                return@launch
            }

            val activeDiarizer = diarizer ?: HindiDubSpeakerDiarizer(appContext, activeSeriesKey).also {
                diarizer = it
            }
            activeDiarizer.initialize(threads = 2)

            _uiState.update {
                it.copy(
                    phase = DubProcessingPhase.LISTENING,
                    statusDetail = "Dubbing 5-minute window ahead offline…"
                )
            }

            // Bounded channels forming a 3-stage concurrent pipeline:
            // Stage 1 (Decode + Silero VAD + Whisper + Speaker Diarizer)
            //   -> Stage 2 (Batched Context-Aware Hindi Translator)
            //   -> Stage 3 (Neural Hindi VITS TTS + WSOLA Emotion DSP -> AudioProcessor)
            val speechQueue = Channel<RecognizedSpeechUnit>(capacity = 24)
            val translatedQueue = Channel<TranslatedSpeechUnit>(capacity = 24)

            val stage2 = launch(Dispatchers.Default) {
                val batch = mutableListOf<RecognizedSpeechUnit>()
                suspend fun flushBatch() {
                    if (batch.isEmpty()) return
                    val currentCfg = _uiState.value.config
                    val inputs = batch.map {
                        DialogueInputLine(
                            sourceText = it.sourceText,
                            sourceLangHint = it.detectedLang,
                            speakerLabel = it.speaker.label,
                            rmsEnergy = it.rmsEnergy
                        )
                    }
                    val translated = translator.translateBatch(
                        lines = inputs,
                        style = currentCfg.hindiStyle,
                        preferLocalLlm = currentCfg.preferLocalContextLlm
                    )
                    for (i in batch.indices) {
                        val u = batch[i]
                        val tr = translated.getOrNull(i) ?: continue
                        if (tr.hindiText.isNotBlank()) {
                            translatedQueue.send(
                                TranslatedSpeechUnit(
                                    startMs = u.startMs,
                                    endMs = u.endMs,
                                    speaker = u.speaker,
                                    sourceText = u.sourceText,
                                    hindiText = tr.hindiText,
                                    emotion = tr.emotion
                                )
                            )
                        }
                    }
                    batch.clear()
                }

                for (unit in speechQueue) {
                    batch.add(unit)
                    if (batch.size >= TRANSLATE_BATCH_SIZE || speechQueue.isEmpty) {
                        flushBatch()
                    }
                }
                flushBatch()
                translatedQueue.close()
            }

            val stage3 = launch(Dispatchers.Default) {
                for (item in translatedQueue) {
                    val currentCfg = _uiState.value.config
                    val assignedVoice = currentCfg.manualVoiceOverrides[item.speaker.speakerId]
                        ?: item.speaker.assignedVoice
                    val slotMs = (item.endMs - item.startMs).coerceAtLeast(900L)
                    val speech = neuralTts.synthesize(
                        hindiText = item.hindiText,
                        voice = assignedVoice,
                        emotion = item.emotion,
                        userSpeed = currentCfg.speechSpeed,
                        maxSlotDurationMs = slotMs
                    ) ?: continue

                    val seg = DubbedSegment(
                        id = "${item.startMs}_${item.speaker.speakerId}",
                        startMs = item.startMs,
                        endMs = maxOf(item.endMs, item.startMs + (speech.pcmMono.size * 1000L / speech.sampleRate)),
                        speakerId = item.speaker.speakerId,
                        voice = assignedVoice,
                        sourceText = item.sourceText,
                        hindiText = item.hindiText,
                        emotion = item.emotion,
                        sampleRate = speech.sampleRate,
                        pcmMono = speech.pcmMono
                    )
                    audioProcessor.putSegment(seg)
                    dubbedCoverageUntilMs.set(maxOf(dubbedCoverageUntilMs.get(), seg.endMs))

                    val aheadSec = (audioProcessor.countBufferedAheadMs(currentPlaybackMs.get()) / 1000L).toInt()
                    _uiState.update {
                        it.copy(
                            phase = if (it.config.audioMode == DubAudioMode.HINDI_AI_DUB) {
                                DubProcessingPhase.ACTIVE
                            } else {
                                DubProcessingPhase.LISTENING
                            },
                            bufferedAheadSec = aheadSec,
                            dubbedSegmentsCount = audioProcessor.segmentCount(),
                            statusDetail = "Offline Hindi dub · ${aheadSec}s dubbed ahead"
                        )
                    }
                }
            }

            // Stage 1: Try fast ahead-of-time stream audio extraction first (5 min in 1-2 min!).
            // If extractor cannot read the stream directly (e.g. encrypted HLS), seamlessly switch
            // to live ExoPlayer PCM tap from HindiDubAudioProcessor.
            val extractedOk = runAheadOfTimeAudioExtraction(
                startPosMs = startPosMs,
                asr = asr,
                diarizer = activeDiarizer,
                output = speechQueue
            )
            if (!extractedOk && isActive) {
                _uiState.update {
                    it.copy(statusDetail = "Listening live from player audio stream…")
                }
                runLivePcmFallback(asr = asr, diarizer = activeDiarizer, output = speechQueue)
            }

            speechQueue.close()
            stage2.join()
            stage3.join()
        }
    }

    private data class RecognizedSpeechUnit(
        val startMs: Long,
        val endMs: Long,
        val sourceText: String,
        val detectedLang: String,
        val speaker: DetectedSpeaker,
        val rmsEnergy: Float
    )

    private data class TranslatedSpeechUnit(
        val startMs: Long,
        val endMs: Long,
        val speaker: DetectedSpeaker,
        val sourceText: String,
        val hindiText: String,
        val emotion: DubEmotion
    )

    /**
     * Decodes audio directly ahead of playback using Android MediaExtractor + MediaCodec in
     * fast bursts (sliding 5-minute look-ahead horizon), passing every Silero-VAD speech segment
     * into Whisper INT8 ONNX + 3D-Speaker diarization.
     */
    private suspend fun runAheadOfTimeAudioExtraction(
        startPosMs: Long,
        asr: ReflectiveSherpaWhisper,
        diarizer: HindiDubSpeakerDiarizer,
        output: Channel<RecognizedSpeechUnit>
    ): Boolean {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            if (activeMediaUrl.startsWith("http://", true) || activeMediaUrl.startsWith("https://", true)) {
                extractor.setDataSource(activeMediaUrl, activeHeaders)
            } else {
                extractor.setDataSource(activeMediaUrl)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            if (startPosMs > 0L) {
                extractor.seekTo(startPosMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return false
            val srcRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val srcChannels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var baseSampleOriginMs = startPosMs
            var totalSamples16kFed = 0L
            var resamplePhase = 0.0
            val resampleStep = 16_000.0 / srcRate.toDouble()
            val vadChunk = FloatArray(512)
            var vadFill = 0

            asr.resetVad()

            while (!outputDone && engineScope.isActive) {
                // Sliding 5-minute horizon: pause ahead-decoding once 5 minutes ahead is already dubbed
                val playPos = currentPlaybackMs.get()
                val horizonMs = playPos + LOOKAHEAD_WINDOW_MS
                val decodedPosMs = baseSampleOriginMs + (totalSamples16kFed * 1000L) / 16_000L
                if (decodedPosMs > horizonMs) {
                    delay(1_200L)
                    continue
                }

                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                                if (totalSamples16kFed == 0L && ptsUs > 0L) {
                                    baseSampleOriginMs = ptsUs / 1000L
                                }
                                codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)

                        val totalShorts = bufferInfo.size / 2
                        val frames = totalShorts / srcChannels
                        for (f in 0 until frames) {
                            var sum = 0f
                            for (c in 0 until srcChannels) {
                                sum += outBuf.short * (1f / 32768f)
                            }
                            val mono = sum / srcChannels
                            resamplePhase += resampleStep
                            if (resamplePhase >= 1.0) {
                                resamplePhase -= 1.0
                                vadChunk[vadFill++] = mono
                                totalSamples16kFed++
                                if (vadFill == vadChunk.size) {
                                    asr.acceptVad(vadChunk)
                                    vadFill = 0
                                    drainVadSegments(asr, diarizer, baseSampleOriginMs, output)
                                }
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            asr.flushVad()
            drainVadSegments(asr, diarizer, baseSampleOriginMs, output)
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Real-time fallback consuming live 16 kHz PCM captured by [HindiDubAudioProcessor]
     * whenever the stream cannot be pre-extracted ahead (e.g. tokenized/segmented streams).
     */
    private suspend fun runLivePcmFallback(
        asr: ReflectiveSherpaWhisper,
        diarizer: HindiDubSpeakerDiarizer,
        output: Channel<RecognizedSpeechUnit>
    ) {
        audioProcessor.liveCaptureEnabled = true
        asr.resetVad()
        var originMs = -1L
        var totalSamples = 0L
        try {
            for (chunk in livePcmChannel) {
                if (originMs < 0L) originMs = chunk.mediaPositionMs
                // Feed 512-sample Silero VAD frames
                var off = 0
                while (off + 512 <= chunk.samples16k.size) {
                    val frame = chunk.samples16k.copyOfRange(off, off + 512)
                    asr.acceptVad(frame)
                    off += 512
                    totalSamples += 512
                    drainVadSegments(asr, diarizer, originMs, output)
                }
            }
        } finally {
            audioProcessor.liveCaptureEnabled = false
        }
    }

    private suspend fun drainVadSegments(
        asr: ReflectiveSherpaWhisper,
        diarizer: HindiDubSpeakerDiarizer,
        baseOriginMs: Long,
        output: Channel<RecognizedSpeechUnit>
    ) {
        while (asr.hasSegment()) {
            val (startSample, samples) = asr.takeSegment() ?: continue
            if (samples.size < 4_800) continue // Ignore < 300 ms transient clicks

            val segStartMs = baseOriginMs + (startSample * 1000L) / 16_000L
            val segEndMs = segStartMs + (samples.size * 1000L) / 16_000L
            val bucketKey = segStartMs / 400L
            if (!processedSegmentStarts.add(bucketKey)) continue

            val (rawText, detectedLang) = asr.transcribe(samples)
            val cleanText = rawText.trim()
            if (cleanText.length < 2 || isNonDialogueArtifact(cleanText)) continue

            val cfg = _uiState.value.config
            val speaker = diarizer.identifyAndAssign(
                pcm16k = samples,
                autoAssign = cfg.autoAssignVoices,
                manualOverrides = cfg.manualVoiceOverrides
            )
            _uiState.update { it.copy(speakers = diarizer.currentSpeakers()) }

            val rms = computeRms(samples)
            output.send(
                RecognizedSpeechUnit(
                    startMs = segStartMs,
                    endMs = segEndMs,
                    sourceText = cleanText,
                    detectedLang = detectedLang.ifBlank { "ja" },
                    speaker = speaker,
                    rmsEnergy = rms
                )
            )
        }
    }

    private fun ensureAsrLoaded(size: DubAsrModelSize): ReflectiveSherpaWhisper? {
        asrSession?.let { return it }
        val chosenSize = if (HindiDubModelManager.isWhisperReady(appContext, size)) {
            size
        } else if (HindiDubModelManager.isWhisperReady(appContext, DubAsrModelSize.TINY)) {
            DubAsrModelSize.TINY
        } else if (HindiDubModelManager.isWhisperReady(appContext, DubAsrModelSize.BASE)) {
            DubAsrModelSize.BASE
        } else {
            return null
        }
        val modelDir = HindiDubModelManager.whisperDir(appContext, chosenSize)
        val vad = HindiDubModelManager.vadFile(appContext)
        val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 4)
        return runCatching {
            ReflectiveSherpaWhisper(
                modelDir = modelDir,
                vadModel = vad,
                language = "ja",
                threads = threads
            ).also { asrSession = it }
        }.getOrNull()
    }

    private fun computeRms(pcm: FloatArray): Float {
        var sumSq = 0.0
        for (s in pcm) sumSq += s * s
        return sqrt(sumSq / pcm.size.coerceAtLeast(1)).toFloat()
    }

    private fun isNonDialogueArtifact(text: String): Boolean {
        val lower = text.lowercase()
        return lower == "thank you." ||
            lower == "thanks for watching!" ||
            lower == "[music]" ||
            lower == "(music)" ||
            lower == "♪" ||
            lower.all { !it.isLetterOrDigit() }
    }
}

/**
 * Sherpa-ONNX Silero VAD + Whisper INT8 ONNX offline recognizer bridge.
 * Auto-discovers int8 or fp32 encoder/decoder ONNX filenames inside the extracted Whisper folder.
 */
internal class ReflectiveSherpaWhisper(
    modelDir: File,
    vadModel: File,
    language: String,
    threads: Int
) {
    private val vad: Any
    private val recognizer: Any
    private val vAccept: Method
    private val vEmpty: Method
    private val vFront: Method
    private val vPop: Method
    private val vFlush: Method
    private val vReset: Method?
    private val vRelease: Method?
    private val rCreateStream: Method
    private val rDecode: Method
    private val rGetResult: Method
    private val rRelease: Method?
    private val sAccept: Method
    private val sRelease: Method?

    init {
        val encoder = modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("encoder") && it.name.contains("int8") && it.extension == "onnx"
        } ?: modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("encoder") && it.extension == "onnx"
        } ?: error("Whisper encoder ONNX missing in ${modelDir.absolutePath}")

        val decoder = modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("decoder") && it.name.contains("int8") && it.extension == "onnx"
        } ?: modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("decoder") && it.extension == "onnx"
        } ?: error("Whisper decoder ONNX missing in ${modelDir.absolutePath}")

        val tokens = modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.endsWith("tokens.txt")
        } ?: error("Whisper tokens.txt missing in ${modelDir.absolutePath}")

        val silero = make("SileroVadModelConfig")
        put(silero, "model", vadModel.absolutePath)
        putOpt(silero, "threshold", 0.48f)
        putOpt(silero, "minSilenceDuration", 0.42f)
        putOpt(silero, "minSpeechDuration", 0.28f)
        putOpt(silero, "windowSize", 512)
        putOpt(silero, "maxSpeechDuration", 12.0f)

        val vadCfg = make("VadModelConfig")
        put(vadCfg, "sileroVadModelConfig", silero)
        putOpt(vadCfg, "sampleRate", 16_000)
        putOpt(vadCfg, "numThreads", 1)
        putOpt(vadCfg, "provider", "cpu")
        putOpt(vadCfg, "debug", false)

        val vadCls = cls("Vad")
        vad = construct(vadCls, vadCfg)
        vAccept = method(vadCls, "acceptWaveform", 1)
        vEmpty = method(vadCls, "empty", 0)
        vFront = method(vadCls, "front", 0)
        vPop = method(vadCls, "pop", 0)
        vFlush = method(vadCls, "flush", 0)
        vReset = methodOrNull(vadCls, "reset", 0)
        vRelease = methodOrNull(vadCls, "release", 0)

        val whisper = make("OfflineWhisperModelConfig")
        put(whisper, "encoder", encoder.absolutePath)
        put(whisper, "decoder", decoder.absolutePath)
        putOpt(whisper, "language", language)
        putOpt(whisper, "task", "transcribe")

        val modelCfg = make("OfflineModelConfig")
        put(modelCfg, "whisper", whisper)
        put(modelCfg, "tokens", tokens.absolutePath)
        putOpt(modelCfg, "numThreads", threads)
        putOpt(modelCfg, "provider", "cpu")
        putOpt(modelCfg, "debug", false)
        putOpt(modelCfg, "modelType", "whisper")

        val recCfg = make("OfflineRecognizerConfig")
        put(recCfg, "modelConfig", modelCfg)
        runCatching {
            val feat = make("FeatureConfig")
            putOpt(feat, "sampleRate", 16_000)
            putOpt(feat, "featureDim", 80)
            putOpt(recCfg, "featConfig", feat)
        }

        val recCls = cls("OfflineRecognizer")
        recognizer = try {
            construct(recCls, recCfg)
        } catch (t: Throwable) {
            runCatching { vRelease?.invoke(vad) }
            throw t
        }
        rCreateStream = method(recCls, "createStream", 0)
        rDecode = method(recCls, "decode", 1)
        rGetResult = method(recCls, "getResult", 1)
        rRelease = methodOrNull(recCls, "release", 0)
        val streamCls = rCreateStream.returnType
        sAccept = method(streamCls, "acceptWaveform", 2)
        sRelease = methodOrNull(streamCls, "release", 0)
    }

    fun acceptVad(frame512: FloatArray) {
        vAccept.invoke(vad, frame512)
    }

    fun flushVad() {
        runCatching { vFlush.invoke(vad) }
    }

    fun resetVad() {
        runCatching { vReset?.invoke(vad) }
    }

    fun hasSegment(): Boolean = (vEmpty.invoke(vad) as? Boolean) == false

    fun takeSegment(): Pair<Long, FloatArray>? {
        val seg = vFront.invoke(vad)
        if (seg == null) {
            vPop.invoke(vad)
            return null
        }
        val start = (seg.javaClass.methods.firstOrNull {
            it.name == "getStart" && it.parameterTypes.isEmpty()
        }?.invoke(seg) as? Number)?.toLong() ?: 0L
        val samples = seg.javaClass.methods.firstOrNull {
            it.name == "getSamples" && it.parameterTypes.isEmpty()
        }?.invoke(seg) as? FloatArray
        vPop.invoke(vad)
        return if (samples != null) start to samples else null
    }

    fun transcribe(samples16k: FloatArray): Pair<String, String> {
        val stream = rCreateStream.invoke(recognizer) ?: return "" to ""
        return try {
            sAccept.invoke(stream, samples16k, 16_000)
            rDecode.invoke(recognizer, stream)
            val res = rGetResult.invoke(recognizer, stream) ?: return "" to ""
            val text = (res.javaClass.methods.firstOrNull {
                it.name == "getText" && it.parameterTypes.isEmpty()
            }?.invoke(res) as? String).orEmpty()
            val lang = (res.javaClass.methods.firstOrNull {
                it.name == "getLang" && it.parameterTypes.isEmpty()
            }?.invoke(res) as? String).orEmpty()
            text to lang
        } finally {
            runCatching { sRelease?.invoke(stream) }
        }
    }

    fun release() {
        runCatching { vRelease?.invoke(vad) }
        runCatching { rRelease?.invoke(recognizer) }
    }

    companion object {
        private const val PKG = "com.k2fsa.sherpa.onnx."

        private fun cls(name: String): Class<*> = Class.forName(PKG + name)

        private fun make(name: String): Any {
            val c = cls(name)
            return c.getDeclaredConstructor().newInstance()
        }

        private fun construct(target: Class<*>, cfg: Any): Any {
            val cfgCls = cfg.javaClass
            val ctor = target.constructors.filter { !it.isSynthetic }.firstOrNull { c ->
                c.parameterTypes.isNotEmpty() && c.parameterTypes.last().isAssignableFrom(cfgCls)
            } ?: error("No matching constructor for ${target.simpleName}")
            val args = arrayOfNulls<Any>(ctor.parameterTypes.size)
            args[args.lastIndex] = cfg
            return ctor.newInstance(*args)
        }

        private fun method(cls: Class<*>, name: String, params: Int): Method =
            methodOrNull(cls, name, params) ?: error("Missing method ${cls.simpleName}.$name($params)")

        private fun methodOrNull(cls: Class<*>, name: String, params: Int): Method? =
            cls.methods.firstOrNull { it.name == name && it.parameterTypes.size == params && !it.isSynthetic }

        private fun put(obj: Any, field: String, value: Any) {
            if (!putOpt(obj, field, value)) {
                error("Missing property $field on ${obj.javaClass.simpleName}")
            }
        }

        private fun putOpt(obj: Any, field: String, value: Any): Boolean {
            val setterName = "set" + field.replaceFirstChar { it.uppercase() }
            val setter = obj.javaClass.methods.firstOrNull {
                it.name == setterName && it.parameterTypes.size == 1 && !it.isSynthetic
            }
            if (setter != null) {
                setter.invoke(obj, value)
                return true
            }
            return runCatching {
                val f = obj.javaClass.getDeclaredField(field)
                f.isAccessible = true
                f.set(obj, value)
                true
            }.getOrDefault(false)
        }
    }
}
