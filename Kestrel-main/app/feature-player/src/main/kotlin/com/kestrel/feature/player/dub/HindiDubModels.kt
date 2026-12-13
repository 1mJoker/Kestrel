// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import androidx.compose.runtime.Immutable

/**
 * Supported Hindi speaking styles for the offline AI anime dubbing engine.
 */
enum class HindiLanguageStyle(
    val displayName: String,
    val nativeLabel: String,
    val description: String
) {
    CONVERSATIONAL(
        displayName = "Normal Conversational Hindi",
        nativeLabel = "सामान्य बोलचाल की हिंदी",
        description = "Natural everyday spoken Hindi with expressive anime flow and familiar words."
    ),
    SHUDDH(
        displayName = "Shuddh Hindi",
        nativeLabel = "शुद्ध हिंदी",
        description = "Pure, grammatically rich Hindi with standard vocabulary and no unnecessary English."
    )
}

/**
 * Active audio routing mode inside Kestrel's streaming player.
 */
enum class DubAudioMode(val label: String) {
    ORIGINAL("Original Audio"),
    HINDI_AI_DUB("Hindi AI Dub")
}

/**
 * Detected character gender & vocal age category inferred from real acoustic pitch (F0),
 * formant brightness, and spectral centroid of the original Japanese/source dialogue.
 */
enum class SpeakerGenderAge(val label: String) {
    FEMALE("Female"),
    MALE("Male"),
    CHILD("Child"),
    ELDERLY_MALE("Old Man"),
    UNKNOWN("Unknown")
}

/**
 * Dialogue emotion inferred from source Japanese/source text + acoustic prosody.
 */
enum class DubEmotion {
    NEUTRAL,
    EXCITED,
    ANGRY,
    SAD,
    FEARFUL,
    SURPRISED,
    WHISPER,
    QUESTION
}

/**
 * Whisper ONNX ASR model size.
 * TINY is the default so 5 minutes of anime dubs in ~1-2 minutes on mobile CPUs.
 */
enum class DubAsrModelSize(
    val id: String,
    val label: String,
    val tarballName: String,
    val approxMb: Int
) {
    TINY(
        id = "whisper-tiny",
        label = "Whisper Tiny INT8 (Fastest · 5 min in ~1–2 min)",
        tarballName = "sherpa-onnx-whisper-tiny.tar.bz2",
        approxMb = 72
    ),
    BASE(
        id = "whisper-base",
        label = "Whisper Base INT8 (Higher Accuracy)",
        tarballName = "sherpa-onnx-whisper-base.tar.bz2",
        approxMb = 142
    )
}

/**
 * Six distinct locally executable neural Hindi TTS voices backed by Sherpa-ONNX Piper VITS
 * neural Hindi voice models + WSOLA formant-coupled character vocal shaping (zero Android/Google
 * system TTS).
 */
enum class HindiDubVoice(
    val voiceId: String,
    val displayName: String,
    val roleLabel: String,
    val genderAge: SpeakerGenderAge,
    val basePiperPack: String,
    val pitchSemitones: Double,
    val baseSpeed: Float,
    val warmthBoostDb: Double,
    val brightnessBoostDb: Double,
    val breathiness: Double
) {
    VOICE_1_FEMALE_NATURAL(
        voiceId = "hi_v1_female_natural",
        displayName = "Voice 1 · Ananya",
        roleLabel = "Female – Natural & Realistic",
        genderAge = SpeakerGenderAge.FEMALE,
        basePiperPack = "vits-piper-hi_IN-priyamvada-medium",
        pitchSemitones = 0.0,
        baseSpeed = 1.00f,
        warmthBoostDb = 1.2,
        brightnessBoostDb = 0.6,
        breathiness = 0.0
    ),
    VOICE_2_FEMALE_EXPRESSIVE(
        voiceId = "hi_v2_female_expressive",
        displayName = "Voice 2 · Kavya",
        roleLabel = "Female – Bright & Expressive",
        genderAge = SpeakerGenderAge.FEMALE,
        basePiperPack = "vits-piper-hi_IN-priyamvada-medium",
        pitchSemitones = 2.15,
        baseSpeed = 1.06f,
        warmthBoostDb = 0.0,
        brightnessBoostDb = 2.5,
        breathiness = 0.02
    ),
    VOICE_3_MALE_NATURAL(
        voiceId = "hi_v3_male_natural",
        displayName = "Voice 3 · Rohan",
        roleLabel = "Male – Natural & Realistic",
        genderAge = SpeakerGenderAge.MALE,
        basePiperPack = "vits-piper-hi_IN-rohan-medium",
        pitchSemitones = 0.0,
        baseSpeed = 1.00f,
        warmthBoostDb = 1.0,
        brightnessBoostDb = 0.4,
        breathiness = 0.0
    ),
    VOICE_4_MALE_DEEP(
        voiceId = "hi_v4_male_deep",
        displayName = "Voice 4 · Pratham",
        roleLabel = "Male – Deep & Serious",
        genderAge = SpeakerGenderAge.MALE,
        basePiperPack = "vits-piper-hi_IN-pratham-medium",
        pitchSemitones = -1.25,
        baseSpeed = 0.96f,
        warmthBoostDb = 2.6,
        brightnessBoostDb = -0.5,
        breathiness = 0.01
    ),
    VOICE_5_CHILD(
        voiceId = "hi_v5_child",
        displayName = "Voice 5 · Aarav",
        roleLabel = "Child – Natural Youthful",
        genderAge = SpeakerGenderAge.CHILD,
        basePiperPack = "vits-piper-hi_IN-priyamvada-medium",
        pitchSemitones = 4.65,
        baseSpeed = 1.08f,
        warmthBoostDb = -1.2,
        brightnessBoostDb = 3.2,
        breathiness = 0.02
    ),
    VOICE_6_ELDERLY(
        voiceId = "hi_v6_old_man",
        displayName = "Voice 6 · Dadaji",
        roleLabel = "Old Man – Mature & Elderly",
        genderAge = SpeakerGenderAge.ELDERLY_MALE,
        basePiperPack = "vits-piper-hi_IN-pratham-medium",
        pitchSemitones = -3.45,
        baseSpeed = 0.89f,
        warmthBoostDb = 3.8,
        brightnessBoostDb = -1.6,
        breathiness = 0.06
    );

    companion object {
        fun fromId(id: String?): HindiDubVoice? = entries.firstOrNull { it.voiceId == id || it.name == id }
    }
}

/**
 * Persisted configuration for Kestrel's offline Hindi AI Dubbing Engine.
 */
@Immutable
data class HindiDubConfig(
    val enabled: Boolean = false,
    val audioMode: DubAudioMode = DubAudioMode.HINDI_AI_DUB,
    val hindiStyle: HindiLanguageStyle = HindiLanguageStyle.CONVERSATIONAL,
    val autoAssignVoices: Boolean = true,
    val manualVoiceOverrides: Map<String, HindiDubVoice> = emptyMap(),
    val speechSpeed: Float = 1.0f,
    val originalDialogueVolume: Float = 0.14f,
    val hindiVoiceVolume: Float = 1.0f,
    val preserveBackgroundMusic: Boolean = true,
    val preferLocalContextLlm: Boolean = true,
    val asrModelSize: DubAsrModelSize = DubAsrModelSize.TINY
)

/**
 * One automatically detected character/speaker tracked across an episode (and persisted per series).
 */
@Immutable
data class DetectedSpeaker(
    val speakerId: String,
    val label: String,
    val genderAge: SpeakerGenderAge,
    val medianPitchHz: Float,
    val assignedVoice: HindiDubVoice,
    val isManualOverride: Boolean = false,
    val utteranceCount: Int = 1
)

/**
 * One timed Hindi dubbed audio segment ready for sample-accurate mixing into ExoPlayer.
 */
data class DubbedSegment(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val speakerId: String,
    val voice: HindiDubVoice,
    val sourceText: String,
    val hindiText: String,
    val emotion: DubEmotion,
    val sampleRate: Int,
    val pcmMono: FloatArray
) {
    val durationMs: Long
        get() = if (sampleRate <= 0) 0L else (pcmMono.size * 1000L) / sampleRate
}

/**
 * Downloadable offline AI model pack identifier.
 */
enum class DubModelPackId(
    val title: String,
    val subtitle: String,
    val approxMb: Int,
    val requiredForOffline: Boolean
) {
    ASR_WHISPER_TINY(
        title = "Whisper Tiny ASR + Silero VAD",
        subtitle = "Fast Japanese & multilingual speech recognition (5 min in ~1–2 min)",
        approxMb = 74,
        requiredForOffline = true
    ),
    ASR_WHISPER_BASE(
        title = "Whisper Base ASR (Optional)",
        subtitle = "Higher Japanese accuracy for dense dialogue scenes",
        approxMb = 142,
        requiredForOffline = false
    ),
    SPEAKER_DIARIZER(
        title = "3D-Speaker Voice Diarizer",
        subtitle = "Separates speakers & preserves character voice identities",
        approxMb = 28,
        requiredForOffline = true
    ),
    HINDI_NEURAL_VOICES(
        title = "6 Hindi Neural VITS Voices",
        subtitle = "Priyamvada, Rohan, Pratham ONNX models + espeak-ng (6 distinct voices)",
        approxMb = 195,
        requiredForOffline = true
    ),
    TRANSLATOR_MLKIT(
        title = "Offline Neural Translator (Light)",
        subtitle = "Fast JA/EN → Hindi offline packs (~60 MB, low-RAM friendly)",
        approxMb = 62,
        requiredForOffline = true
    ),
    TRANSLATOR_GEMMA3_LLM(
        title = "Gemma 3 · 1B Context Translator (GGUF)",
        subtitle = "Highest-quality anime context-aware Shuddh & Conversational Hindi",
        approxMb = 769,
        requiredForOffline = false
    )
}

@Immutable
data class DubModelPackState(
    val id: DubModelPackId,
    val installed: Boolean = false,
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val sizeMb: Long = 0L,
    val statusNote: String = ""
)

@Immutable
data class DubModelInventory(
    val packs: List<DubModelPackState> = DubModelPackId.entries.map { DubModelPackState(it) },
    val totalStorageMb: Long = 0L,
    val isOfflineReady: Boolean = false,
    val hasContextLlm: Boolean = false,
    val lastError: String? = null
) {
    fun pack(id: DubModelPackId): DubModelPackState =
        packs.firstOrNull { it.id == id } ?: DubModelPackState(id)
}

enum class DubProcessingPhase(val label: String) {
    IDLE("Idle"),
    NEEDS_MODELS("Offline models required"),
    INITIALIZING("Loading offline models…"),
    LISTENING("Listening & dubbing ahead…"),
    ACTIVE("Live Hindi AI Dub active"),
    BUFFERING("Catching up with playback…"),
    PAUSED("Paused"),
    ERROR("Engine error")
}

@Immutable
data class DubEngineUiState(
    val config: HindiDubConfig = HindiDubConfig(),
    val phase: DubProcessingPhase = DubProcessingPhase.IDLE,
    val statusDetail: String = "",
    val offlineReady: Boolean = false,
    val bufferedAheadSec: Int = 0,
    val dubbedSegmentsCount: Int = 0,
    val activeHindiCaption: String = "",
    val activeSpeakerLabel: String = "",
    val speakers: List<DetectedSpeaker> = emptyList(),
    val inventory: DubModelInventory = DubModelInventory(),
    val isPreviewingVoice: HindiDubVoice? = null,
    val errorMessage: String? = null
)
