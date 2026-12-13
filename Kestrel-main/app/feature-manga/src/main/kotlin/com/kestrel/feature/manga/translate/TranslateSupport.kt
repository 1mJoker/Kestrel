// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga.translate

import android.content.Context
import android.util.Log
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal object TranslateLog {
    fun log(tag: String, msg: String) {
        Log.d("KestrelTL/$tag", msg)
    }
}

internal object TranslateHttp {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun getQuiet(url: String, headers: Map<String, String> = emptyMap()): Response {
        val builder = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
        for ((k, v) in headers) {
            builder.header(k, v)
        }
        return client.newCall(builder.build()).execute()
    }

    fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): Response {
        val builder = Request.Builder()
            .url(url)
            .post(body.toRequestBody(jsonMediaType))
        for ((k, v) in headers) {
            builder.header(k, v)
        }
        return client.newCall(builder.build()).execute()
    }

    /**
     * Fetches a manga page image into a stable cache file (reusing cached bytes when present)
     * so Hikari's OCR + bubble geometry + overlay renderer can read it locally.
     */
    fun fetchPageFile(
        context: Context,
        imageUrl: String,
        headers: Map<String, String> = emptyMap()
    ): File? {
        if (imageUrl.isBlank()) return null
        val dir = File(context.cacheDir, "manga_tl_pages").apply { mkdirs() }
        val key = sha1Hex(imageUrl)
        val existing = File(dir, "$key.img")
        if (existing.isFile && existing.length() > 128L) {
            return existing
        }
        return runCatching {
            val tmp = File(dir, "$key.part")
            getQuiet(imageUrl, headers).use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                tmp.outputStream().use { out ->
                    body.byteStream().use { input ->
                        input.copyTo(out)
                    }
                }
            }
            if (tmp.length() <= 128L) {
                tmp.delete()
                return null
            }
            if (existing.exists()) existing.delete()
            if (tmp.renameTo(existing)) existing else tmp
        }.getOrNull()
    }

    private fun sha1Hex(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            for (b in bytes) append("%02x".format(b.toInt() and 0xFF))
        }
    }
}
