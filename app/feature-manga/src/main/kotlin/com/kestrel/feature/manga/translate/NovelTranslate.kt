// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga.translate

import android.content.Context
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object NovelTranslateRuntime {
    private var dir: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inflight = ConcurrentHashMap<String, Deferred<List<String>?>>()

    /** Point at the app's files dir once (the cache lives under it). */
    fun configure(ctx: Context) {
        if (dir == null) {
            dir = File(ctx.applicationContext.filesDir, "novel_translate").apply { mkdirs() }
            scope.launchBlock { prune() }
        }
    }

    private fun CoroutineScope.launchBlock(block: suspend () -> Unit) {
        val job = this.async { block() }
        job.invokeOnCompletion { /* fire and forget */ }
    }

    suspend fun translateChapter(
        pageKey: String,
        paras: List<String>,
        st: MangaTranslateSettings,
    ): List<String>? {
        if (!st.enabled || paras.isEmpty()) return null
        val d = dir ?: return null
        val hk = sha1("$pageKey|${st.cacheKeyTag()}|v4")
        val cacheFile = File(d, "$hk.json")
        // Always perform disk cache read off the main thread
        val cached = withContext(Dispatchers.IO) { readCache(cacheFile, paras.size) }
        if (cached != null) return cached
        val def = inflight.getOrPut(hk) { scope.async { runTranslate(paras, st) } }
        return try {
            val result = def.await()
            if (result != null) {
                withContext(Dispatchers.IO) { writeCache(cacheFile, result) }
            }
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            if (def.isCompleted) inflight.remove(hk, def)
        }
    }

    private suspend fun runTranslate(
        paras: List<String>,
        st: MangaTranslateSettings,
    ): List<String>? = withContext(Dispatchers.IO) {
        val chunkSize = when (st.engine) {
            MangaTranslateEngine.GOOGLE -> 8
            MangaTranslateEngine.LOCAL_LLM -> 8
            else -> 40
        }
        val chunks = paras.chunked(chunkSize)
        val concurrency = if (st.engine == MangaTranslateEngine.LOCAL_LLM) 1 else 3
        val sem = Semaphore(concurrency)
        val translatedChunks = coroutineScope {
            chunks.map { chunk ->
                async {
                    sem.withPermit {
                        val tr = try {
                            MangaTranslateRuntime.translateTexts(chunk, st)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            null
                        }
                        if (tr == null) {
                            chunk to false
                        } else {
                            var chunkTranslated = false
                            val merged = ArrayList<String>(chunk.size)
                            for (i in chunk.indices) {
                                val t = tr.getOrNull(i)?.trim().orEmpty()
                                if (t.isBlank()) {
                                    merged.add(chunk[i])
                                } else {
                                    merged.add(t)
                                    chunkTranslated = true
                                }
                            }
                            merged to chunkTranslated
                        }
                    }
                }
            }.awaitAll()
        }
        val out = ArrayList<String>(paras.size)
        var anyTranslated = false
        for ((chunkOut, ok) in translatedChunks) {
            out.addAll(chunkOut)
            if (ok) anyTranslated = true
        }
        if (!anyTranslated) null else out
    }

    private fun readCache(f: File, size: Int): List<String>? {
        return try {
            if (!f.exists()) return null
            val arr = JSONObject(f.readText()).optJSONArray("paras") ?: return null
            if (arr.length() != size) return null
            ArrayList<String>(arr.length()).also { out ->
                for (i in 0 until arr.length()) out.add(arr.optString(i))
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun writeCache(f: File, paras: List<String>) {
        try {
            val arr = JSONArray()
            for (p in paras) arr.put(p)
            f.writeText(JSONObject().put("paras", arr).toString())
        } catch (e: Exception) {
        }
    }

    private fun prune() {
        try {
            val d = dir ?: return
            val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
            d.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
        } catch (e: Exception) {
        }
    }

    private fun sha1(s: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        return md.digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
