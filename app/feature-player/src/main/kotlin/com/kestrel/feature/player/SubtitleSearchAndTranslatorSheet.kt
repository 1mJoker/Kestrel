// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.KestrelThemeSwitch
import com.kestrel.core.designsystem.kestrelThemeSliderColors
import com.kestrel.core.designsystem.rememberAuraResolvedStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder

data class SubtitleStylingConfig(
    val fontSizeSp: Int = 20,
    val textColorHex: Long = 0xFFFFFFFF,
    val backgroundOpacity: Float = 0.65f,
    val bottomOffsetDp: Int = 36
)

data class SubtitleApiKeysConfig(
    val defaultLanguage: String = "en",
    val openSubtitlesApiKey: String = "",
    val subDlApiKey: String = "",
    val subSourceApiKey: String = "",
    val autoFetchOnPlay: Boolean = true
)

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

/**
 * High-speed Google Translator SRT/VTT pipeline (< 12 seconds total budget).
 * Pipeline: Source Sub -> Parsed Text Chunks -> Parallel Google Translate GTX API -> Rebuilt VTT -> Player.
 */
class KestrelSubtitleTranslatorEngine(
    private val okHttpClient: OkHttpClient
) {
    suspend fun translateSrtOrVttWithin12s(
        cues: List<SubtitleCue>,
        targetLanguageCode: String
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        withTimeout(11_500L) {
            val batchSize = 20
            val batches = cues.chunked(batchSize)
            val translatedBatches = coroutineScope {
                batches.map { batch ->
                    async {
                        val joined = batch.joinToString("\n||KESTREL_SEP||\n") { it.text.replace('\n', ' ') }
                        val encoded = URLEncoder.encode(joined, "UTF-8")
                        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLanguageCode&dt=t&q=$encoded"
                        val req = Request.Builder().url(url).get().build()
                        val body = okHttpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
                        }
                        val outer = JSONArray(body)
                        val sentenceArray = outer.getJSONArray(0)
                        val fullTranslated = buildString {
                            for (i in 0 until sentenceArray.length()) {
                                append(sentenceArray.getJSONArray(i).optString(0))
                            }
                        }
                        val parts = fullTranslated.split("||KESTREL_SEP||").map { it.trim() }
                        batch.mapIndexed { idx, cue ->
                            cue.copy(text = parts.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: cue.text)
                        }
                    }
                }.awaitAll()
            }
            translatedBatches.flatten()
        }
    }
}

@Composable
fun InPlayerSubtitleAndTranslatorDrawer(
    okHttpClient: OkHttpClient,
    activeCues: List<SubtitleCue>,
    styling: SubtitleStylingConfig,
    onStylingChange: (SubtitleStylingConfig) -> Unit,
    onTranslatedCuesReady: (String, List<SubtitleCue>) -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val scope = rememberCoroutineScope()

    var targetLang by remember { mutableStateOf("bn") }
    var isTranslating by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // Translator Card matching Player UI
        AnisuFrostedCard(blurSettings = style.blurSettings, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Subtitle Translator (< 12s)", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("bn" to "Bengali", "hi" to "Hindi", "es" to "Spanish", "ar" to "Arabic", "en" to "English").forEach { (code, name) ->
                        val selected = targetLang == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                .clickable { targetLang = code }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (selected) onAccent else Color.White)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent)
                        .clickable(enabled = !isTranslating && activeCues.isNotEmpty()) {
                            isTranslating = true
                            val startMs = System.currentTimeMillis()
                            scope.launch {
                                val res = runCatching {
                                    KestrelSubtitleTranslatorEngine(okHttpClient).translateSrtOrVttWithin12s(activeCues, targetLang)
                                }
                                val elapsedSec = ((System.currentTimeMillis() - startMs) / 100f).toInt() / 10f
                                isTranslating = false
                                res.onSuccess { translated ->
                                    onTranslatedCuesReady(targetLang, translated)
                                    statusText = "Translated & injected into player in ${elapsedSec}s"
                                }.onFailure { err ->
                                    statusText = "Translation failed: ${err.message}"
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isTranslating) {
                        CircularProgressIndicator(modifier = Modifier.height(18.dp), strokeWidth = 2.dp, color = onAccent)
                    } else {
                        Text("Translate & Load Subtitles", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = onAccent)
                    }
                }
                statusText?.let { Text(it, fontSize = 11.5.sp, color = accent) }
            }
        }

        // Custom Subtitle Styling Controls
        AnisuFrostedCard(blurSettings = style.blurSettings, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Subtitle Appearance", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Font Size (${styling.fontSizeSp}sp)", fontSize = 12.sp, color = style.textSecondary)
                Slider(
                    value = styling.fontSizeSp.toFloat(),
                    valueRange = 14f..34f,
                    onValueChange = { onStylingChange(styling.copy(fontSizeSp = it.toInt())) },
                    colors = kestrelThemeSliderColors()
                )
                Text("Background Opacity (${(styling.backgroundOpacity * 100).toInt()}%)", fontSize = 12.sp, color = style.textSecondary)
                Slider(
                    value = styling.backgroundOpacity,
                    valueRange = 0f..1f,
                    onValueChange = { onStylingChange(styling.copy(backgroundOpacity = it)) },
                    colors = kestrelThemeSliderColors()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(0xFFFFFFFFL, 0xFFFDE047L, 0xFF38BDF8L, 0xFFF97316L).forEach { hex ->
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(hex))
                                .border(2.dp, if (styling.textColorHex == hex) accent else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { onStylingChange(styling.copy(textColorHex = hex)) }
                        )
                    }
                }
            }
        }
    }
}
