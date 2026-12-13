// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import android.content.Context
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Offline AI model pack downloader, extractor, verifier, and local storage manager.
 *
 * All models are real, locally executable open-source neural models stored in app-private
 * storage (`filesDir/kestrel_dub_models/` and `filesDir/llm_models/`). Once downloaded,
 * zero internet connectivity is required for ASR, speaker diarization, Hindi translation,
 * or 6-voice neural Hindi TTS.
 */
object HindiDubModelManager {

    private const val ASR_RELEASE_BASE =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/"
    private const val SPEAKER_RELEASE_BASE =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/"
    private const val TTS_RELEASE_BASE =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/"

    private const val SILERO_VAD_URL = ASR_RELEASE_BASE + "silero_vad.onnx"
    private const val SPEAKER_MODEL_NAME = "3dspeaker_speech_campplus_sv_zh-cn_16k-common.onnx"
    private const val SPEAKER_MODEL_URL = SPEAKER_RELEASE_BASE + SPEAKER_MODEL_NAME
    private const val ESPEAK_URL = TTS_RELEASE_BASE + "espeak-ng-data.tar.bz2"

    const val GEMMA3_GGUF_FILE = "google_gemma-3-1b-it-Q4_K_M.gguf"
    private const val GEMMA3_GGUF_URL =
        "https://huggingface.co/bartowski/google_gemma-3-1b-it-GGUF/resolve/main/$GEMMA3_GGUF_FILE"

    val PIPER_HINDI_PACKS: List<String> = listOf(
        "vits-piper-hi_IN-priyamvada-medium",
        "vits-piper-hi_IN-rohan-medium",
        "vits-piper-hi_IN-pratham-medium"
    )

    private val _inventory = MutableStateFlow(DubModelInventory())
    val inventory: StateFlow<DubModelInventory> = _inventory.asStateFlow()

    private val downloadingPacks = ConcurrentHashMap<DubModelPackId, Float>()
    private val statusNotes = ConcurrentHashMap<DubModelPackId, String>()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    // ---- Directory layout ----

    fun rootDir(context: Context): File =
        File(context.applicationContext.filesDir, "kestrel_dub_models").apply { mkdirs() }

    fun vadFile(context: Context): File = File(rootDir(context), "asr/silero_vad.onnx")

    fun whisperDir(context: Context, size: DubAsrModelSize): File =
        File(rootDir(context), "asr/${size.id}")

    fun speakerModelFile(context: Context): File =
        File(rootDir(context), "speaker/$SPEAKER_MODEL_NAME")

    fun espeakDir(context: Context): File = File(rootDir(context), "tts/espeak-ng-data")

    fun piperVoiceDir(context: Context, packName: String): File =
        File(rootDir(context), "tts/$packName")

    fun llmModelsDir(context: Context): File =
        File(context.applicationContext.filesDir, "llm_models").apply { mkdirs() }

    fun gemma3GgufFile(context: Context): File = File(llmModelsDir(context), GEMMA3_GGUF_FILE)

    // ---- Verification helpers ----

    fun isWhisperReady(context: Context, size: DubAsrModelSize): Boolean {
        val vad = vadFile(context)
        if (!vad.isFile || vad.length() < 500_000L) return false
        val dir = whisperDir(context, size)
        if (!dir.isDirectory) return false
        val hasEncoder = dir.walkTopDown().any { it.isFile && it.name.contains("encoder") && it.extension == "onnx" }
        val hasDecoder = dir.walkTopDown().any { it.isFile && it.name.contains("decoder") && it.extension == "onnx" }
        val hasTokens = dir.walkTopDown().any { it.isFile && it.name.endsWith("tokens.txt") }
        return hasEncoder && hasDecoder && hasTokens
    }

    fun isSpeakerDiarizerReady(context: Context): Boolean {
        val f = speakerModelFile(context)
        return f.isFile && f.length() > 4_000_000L
    }

    fun isEspeakReady(context: Context): Boolean {
        val d = espeakDir(context)
        return d.isDirectory && File(d, "phontab").isFile
    }

    fun locatePiperPack(context: Context, packName: String): Pair<File, File>? {
        val d = piperVoiceDir(context, packName)
        if (!d.isDirectory) return null
        val onnx = d.walkTopDown().firstOrNull { it.isFile && it.extension == "onnx" && it.length() > 5_000_000L }
            ?: return null
        val tokens = d.walkTopDown().firstOrNull { it.isFile && it.name == "tokens.txt" }
            ?: return null
        return onnx to tokens
    }

    fun isHindiVoicesReady(context: Context): Boolean =
        isEspeakReady(context) && PIPER_HINDI_PACKS.all { locatePiperPack(context, it) != null }

    fun isGemma3LlmReady(context: Context): Boolean {
        val f = gemma3GgufFile(context)
        return f.isFile && f.length() > 200_000_000L
    }

    suspend fun isMlKitOfflineReady(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val mgr = RemoteModelManager.getInstance()
            val downloaded = awaitTask(mgr.getDownloadedModels(TranslateRemoteModel::class.java))
            val codes = downloaded.map { it.language }.toSet()
            TranslateLanguage.JAPANESE in codes && TranslateLanguage.HINDI in codes
        }.getOrDefault(false)
    }

    // ---- Inventory refresh ----

    suspend fun refreshInventory(context: Context, error: String? = null): DubModelInventory =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val mlKitReady = isMlKitOfflineReady()
            val tinyReady = isWhisperReady(app, DubAsrModelSize.TINY)
            val baseReady = isWhisperReady(app, DubAsrModelSize.BASE)
            val speakerReady = isSpeakerDiarizerReady(app)
            val voicesReady = isHindiVoicesReady(app)
            val llmReady = isGemma3LlmReady(app)

            val states = DubModelPackId.entries.map { id ->
                val installed = when (id) {
                    DubModelPackId.ASR_WHISPER_TINY -> tinyReady
                    DubModelPackId.ASR_WHISPER_BASE -> baseReady
                    DubModelPackId.SPEAKER_DIARIZER -> speakerReady
                    DubModelPackId.HINDI_NEURAL_VOICES -> voicesReady
                    DubModelPackId.TRANSLATOR_MLKIT -> mlKitReady
                    DubModelPackId.TRANSLATOR_GEMMA3_LLM -> llmReady
                }
                val bytes = when (id) {
                    DubModelPackId.ASR_WHISPER_TINY -> dirSizeBytes(whisperDir(app, DubAsrModelSize.TINY)) + vadFile(app).length()
                    DubModelPackId.ASR_WHISPER_BASE -> dirSizeBytes(whisperDir(app, DubAsrModelSize.BASE))
                    DubModelPackId.SPEAKER_DIARIZER -> speakerModelFile(app).length()
                    DubModelPackId.HINDI_NEURAL_VOICES ->
                        dirSizeBytes(espeakDir(app)) + PIPER_HINDI_PACKS.sumOf { dirSizeBytes(piperVoiceDir(app, it)) }
                    DubModelPackId.TRANSLATOR_MLKIT -> if (mlKitReady) 62L * 1024L * 1024L else 0L
                    DubModelPackId.TRANSLATOR_GEMMA3_LLM -> gemma3GgufFile(app).length()
                }
                val progress = downloadingPacks[id]
                DubModelPackState(
                    id = id,
                    installed = installed,
                    downloading = progress != null,
                    progress = progress ?: if (installed) 1f else 0f,
                    sizeMb = bytes / (1024L * 1024L),
                    statusNote = statusNotes[id].orEmpty()
                )
            }

            val totalMb = states.sumOf { it.sizeMb }
            val hasAsr = tinyReady || baseReady
            val hasTranslator = llmReady || mlKitReady
            val offlineReady = hasAsr && voicesReady && hasTranslator

            val inv = DubModelInventory(
                packs = states,
                totalStorageMb = totalMb,
                isOfflineReady = offlineReady,
                hasContextLlm = llmReady,
                lastError = error
            )
            _inventory.value = inv
            inv
        }

    // ---- Download operations ----

    suspend fun downloadAllRequired(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        val required = listOf(
            DubModelPackId.ASR_WHISPER_TINY,
            DubModelPackId.SPEAKER_DIARIZER,
            DubModelPackId.HINDI_NEURAL_VOICES,
            DubModelPackId.TRANSLATOR_MLKIT
        )
        for (pack in required) {
            val res = downloadPack(context, pack)
            if (res.isFailure) return@withContext res
        }
        Result.success(Unit)
    }

    suspend fun downloadPack(context: Context, packId: DubModelPackId): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (downloadingPacks.containsKey(packId)) {
                return@withContext Result.success(Unit)
            }
            val app = context.applicationContext
            downloadingPacks[packId] = 0.01f
            statusNotes[packId] = "Starting download…"
            refreshInventory(app)
            try {
                when (packId) {
                    DubModelPackId.ASR_WHISPER_TINY -> downloadWhisperPack(app, DubAsrModelSize.TINY, packId)
                    DubModelPackId.ASR_WHISPER_BASE -> downloadWhisperPack(app, DubAsrModelSize.BASE, packId)
                    DubModelPackId.SPEAKER_DIARIZER -> {
                        val dest = speakerModelFile(app)
                        dest.parentFile?.mkdirs()
                        downloadFile(SPEAKER_MODEL_URL, dest) { p ->
                            updateProgress(app, packId, p, "Downloading 3D-Speaker ONNX…")
                        }
                        if (dest.length() < 4_000_000L) {
                            dest.delete()
                            error("Speaker embedding model download was incomplete.")
                        }
                    }
                    DubModelPackId.HINDI_NEURAL_VOICES -> downloadHindiVoices(app, packId)
                    DubModelPackId.TRANSLATOR_MLKIT -> downloadMlKitOfflineModels(app, packId)
                    DubModelPackId.TRANSLATOR_GEMMA3_LLM -> {
                        val dest = gemma3GgufFile(app)
                        dest.parentFile?.mkdirs()
                        downloadFile(GEMMA3_GGUF_URL, dest) { p ->
                            updateProgress(app, packId, p, "Downloading Gemma 3 1B GGUF…")
                        }
                        if (dest.length() < 200_000_000L) {
                            dest.delete()
                            error("Gemma 3 GGUF download was incomplete.")
                        }
                    }
                }
                downloadingPacks.remove(packId)
                statusNotes.remove(packId)
                refreshInventory(app)
                Result.success(Unit)
            } catch (t: Throwable) {
                downloadingPacks.remove(packId)
                statusNotes[packId] = t.message ?: "Download failed"
                refreshInventory(app, error = t.message ?: "Model download failed")
                Result.failure(t)
            }
        }

    suspend fun deletePack(context: Context, packId: DubModelPackId): Result<Unit> =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            runCatching {
                when (packId) {
                    DubModelPackId.ASR_WHISPER_TINY -> whisperDir(app, DubAsrModelSize.TINY).deleteRecursively()
                    DubModelPackId.ASR_WHISPER_BASE -> whisperDir(app, DubAsrModelSize.BASE).deleteRecursively()
                    DubModelPackId.SPEAKER_DIARIZER -> speakerModelFile(app).delete()
                    DubModelPackId.HINDI_NEURAL_VOICES -> {
                        PIPER_HINDI_PACKS.forEach { piperVoiceDir(app, it).deleteRecursively() }
                        espeakDir(app).deleteRecursively()
                    }
                    DubModelPackId.TRANSLATOR_MLKIT -> {
                        val mgr = RemoteModelManager.getInstance()
                        listOf(TranslateLanguage.JAPANESE, TranslateLanguage.HINDI).forEach { code ->
                            awaitTask(mgr.deleteDownloadedModel(TranslateRemoteModel.Builder(code).build()))
                        }
                    }
                    DubModelPackId.TRANSLATOR_GEMMA3_LLM -> gemma3GgufFile(app).delete()
                }
            }
            statusNotes.remove(packId)
            refreshInventory(app)
            Result.success(Unit)
        }

    private suspend fun downloadWhisperPack(
        app: Context,
        size: DubAsrModelSize,
        packId: DubModelPackId
    ) {
        val vad = vadFile(app)
        if (!vad.isFile || vad.length() < 500_000L) {
            vad.parentFile?.mkdirs()
            downloadFile(SILERO_VAD_URL, vad) { p ->
                updateProgress(app, packId, p * 0.08f, "Downloading Silero VAD…")
            }
        }
        val archive = File(app.cacheDir, "${size.id}.tar.bz2")
        val targetDir = whisperDir(app, size)
        try {
            downloadFile(ASR_RELEASE_BASE + size.tarballName, archive) { p ->
                updateProgress(app, packId, 0.08f + p * 0.72f, "Downloading ${size.id}…")
            }
            updateProgress(app, packId, 0.84f, "Extracting Whisper model…")
            val staging = File(targetDir.parentFile, "${size.id}.tmp")
            staging.deleteRecursively()
            staging.mkdirs()
            extractTarBz2(archive, staging)
            targetDir.deleteRecursively()
            if (!staging.renameTo(targetDir)) {
                staging.copyRecursively(targetDir, overwrite = true)
                staging.deleteRecursively()
            }
            if (!isWhisperReady(app, size)) {
                targetDir.deleteRecursively()
                error("Extracted ${size.id} archive is missing encoder/decoder/tokens.")
            }
        } finally {
            archive.delete()
        }
    }

    private suspend fun downloadHindiVoices(app: Context, packId: DubModelPackId) {
        val totalSteps = PIPER_HINDI_PACKS.size + 1
        var completedSteps = 0

        if (!isEspeakReady(app)) {
            val archive = File(app.cacheDir, "espeak-ng-data.tar.bz2")
            try {
                downloadFile(ESPEAK_URL, archive) { p ->
                    val overall = (completedSteps + p * 0.8f) / totalSteps
                    updateProgress(app, packId, overall, "Downloading Hindi phonemizer…")
                }
                val staging = File(rootDir(app), "tts/espeak_stage")
                staging.deleteRecursively()
                staging.mkdirs()
                extractTarBz2(archive, staging)
                val extractedData = staging.walkTopDown().firstOrNull {
                    it.isDirectory && File(it, "phontab").isFile
                } ?: error("espeak-ng-data phontab missing after extraction")
                val finalDir = espeakDir(app)
                finalDir.deleteRecursively()
                finalDir.parentFile?.mkdirs()
                if (!extractedData.renameTo(finalDir)) {
                    extractedData.copyRecursively(finalDir, overwrite = true)
                }
                staging.deleteRecursively()
            } finally {
                archive.delete()
            }
        }
        completedSteps++

        for (pack in PIPER_HINDI_PACKS) {
            if (locatePiperPack(app, pack) == null) {
                val archive = File(app.cacheDir, "$pack.tar.bz2")
                val targetDir = piperVoiceDir(app, pack)
                try {
                    val label = pack.substringAfter("hi_IN-").substringBefore("-medium")
                        .replaceFirstChar { it.uppercase() }
                    downloadFile("$TTS_RELEASE_BASE$pack.tar.bz2", archive) { p ->
                        val overall = (completedSteps + p * 0.82f) / totalSteps
                        updateProgress(app, packId, overall, "Downloading Hindi voice ($label)…")
                    }
                    updateProgress(app, packId, (completedSteps + 0.90f) / totalSteps, "Extracting $label…")
                    val staging = File(rootDir(app), "tts/${pack}_stage")
                    staging.deleteRecursively()
                    staging.mkdirs()
                    extractTarBz2(archive, staging)
                    targetDir.deleteRecursively()
                    targetDir.parentFile?.mkdirs()
                    if (!staging.renameTo(targetDir)) {
                        staging.copyRecursively(targetDir, overwrite = true)
                        staging.deleteRecursively()
                    }
                    // Also harvest bundled espeak-ng-data if present and missing
                    if (!isEspeakReady(app)) {
                        val bundledEspeak = targetDir.walkTopDown().firstOrNull {
                            it.isDirectory && File(it, "phontab").isFile
                        }
                        if (bundledEspeak != null) {
                            bundledEspeak.copyRecursively(espeakDir(app), overwrite = true)
                        }
                    }
                    if (locatePiperPack(app, pack) == null) {
                        targetDir.deleteRecursively()
                        error("Voice pack $pack missing ONNX or tokens.txt")
                    }
                } finally {
                    archive.delete()
                }
            }
            completedSteps++
        }
    }

    private suspend fun downloadMlKitOfflineModels(app: Context, packId: DubModelPackId) {
        val mgr = RemoteModelManager.getInstance()
        val conditions = DownloadConditions.Builder().build()
        val langs = listOf(
            TranslateLanguage.JAPANESE to "Japanese",
            TranslateLanguage.ENGLISH to "English",
            TranslateLanguage.HINDI to "Hindi"
        )
        langs.forEachIndexed { idx, (code, label) ->
            updateProgress(app, packId, (idx + 0.2f) / langs.size, "Downloading $label neural pack…")
            val model = TranslateRemoteModel.Builder(code).build()
            awaitTask(mgr.download(model, conditions))
            updateProgress(app, packId, (idx + 1f) / langs.size, "$label pack ready")
        }
    }

    private suspend fun updateProgress(
        app: Context,
        packId: DubModelPackId,
        progress: Float,
        note: String
    ) {
        val clamped = progress.coerceIn(0.01f, 0.99f)
        val prev = downloadingPacks[packId] ?: 0f
        if (clamped - prev >= 0.02f || statusNotes[packId] != note) {
            downloadingPacks[packId] = clamped
            statusNotes[packId] = note
            val current = _inventory.value
            _inventory.value = current.copy(
                packs = current.packs.map {
                    if (it.id == packId) it.copy(downloading = true, progress = clamped, statusNote = note)
                    else it
                }
            )
        }
    }

    private fun downloadFile(url: String, dest: File, onProgress: (Float) -> Unit) {
        val part = File(dest.parentFile, "${dest.name}.part")
        part.parentFile?.mkdirs()
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Kestrel-OfflineDub/1.0")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("HTTP ${resp.code} downloading ${dest.name}")
            }
            val body = resp.body ?: error("Empty response body for ${dest.name}")
            val total = body.contentLength()
            var readTotal = 0L
            val buf = ByteArray(64 * 1024)
            body.byteStream().use { input ->
                FileOutputStream(part).use { out ->
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        readTotal += n
                        if (total > 0L) {
                            onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    out.flush()
                }
            }
        }
        if (dest.exists()) dest.delete()
        if (!part.renameTo(dest)) {
            part.copyTo(dest, overwrite = true)
            part.delete()
        }
    }

    private fun extractTarBz2(archive: File, destDir: File) {
        val canonicalDest = destDir.canonicalPath + File.separator
        BufferedInputStream(FileInputStream(archive), 64 * 1024).use { bis ->
            BZip2CompressorInputStream(bis).use { bz ->
                TarArchiveInputStream(bz).use { tar ->
                    var entry = tar.nextEntry
                    val buf = ByteArray(64 * 1024)
                    while (entry != null) {
                        val outFile = File(destDir, entry.name)
                        if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                            entry = tar.nextEntry
                            continue
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                while (true) {
                                    val n = tar.read(buf)
                                    if (n < 0) break
                                    fos.write(buf, 0, n)
                                }
                            }
                        }
                        entry = tar.nextEntry
                    }
                }
            }
        }
    }

    private fun dirSizeBytes(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private suspend fun <T> awaitTask(task: com.google.android.gms.tasks.Task<T>): T =
        suspendCancellableCoroutine { cont ->
            task.addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }.addOnFailureListener { exc ->
                if (cont.isActive) cont.resumeWithException(exc)
            }
        }
}
