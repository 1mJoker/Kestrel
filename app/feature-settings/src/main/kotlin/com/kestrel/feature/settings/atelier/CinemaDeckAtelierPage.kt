// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.parseHexColorOrNull
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierPlayerHudPreset
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

@Composable
fun CinemaDeckAtelierPage(
    settings: AnisuUiRedesignSettings,
    previewArtworkUrl: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val cinema = atelier.cinemaDeck
    val accent = rememberAtelierAccentColor(settings)

    var showHudModal by remember { mutableStateOf(false) }
    var showJsonThemeModal by remember { mutableStateOf(false) }
    var showGestureZonesModal by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Cinema Deck",
            subtitle = "Player HUD, touch zones & chapter automation",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { AtelierSectionHeader("HUD & Overlay Deck") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.PlayCircleOutline,
                            title = "Player HUD Preset",
                            subtitle = cinema.hudPreset.label,
                            accent = accent,
                            onClick = { showHudModal = true }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Code,
                            title = "JSON Theme Manager",
                            subtitle = if (cinema.customJsonThemeName.isNotBlank()) {
                                "Active custom JSON: ${cinema.customJsonThemeName}"
                            } else {
                                "Import and apply custom player JSON themes"
                            },
                            accent = accent,
                            onClick = { showJsonThemeModal = true }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Gesture,
                            title = "Touch Gesture Zones",
                            subtitle = "Brightness ${cinema.brightnessAreaPercent}% · Overlay ${cinema.overlayTapAreaPercent}% · Volume ${cinema.volumeAreaPercent}%",
                            accent = accent,
                            onClick = { showGestureZonesModal = true }
                        )
                    }
                }

                item { AtelierSectionHeader("Transport & Touch Controls") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.Brightness6,
                            title = "Vertical Swipe Brightness & Volume",
                            subtitle = "Drag vertically in left/right touch zones to adjust levels",
                            checked = cinema.gestureBrightnessVolume,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(gestureBrightnessVolume = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Speed,
                            title = "Hold to Speed Up",
                            subtitle = "Press and hold player viewport for temporary ${cinema.holdSpeedMultiplier}x boost",
                            checked = cinema.holdToSpeedUp,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(holdToSpeedUp = enabled) }
                            }
                        )
                        if (cinema.holdToSpeedUp) {
                            AtelierRowDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(
                                    text = "Hold Boost Speed",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(8.dp))
                                AtelierSegmentedBar(
                                    options = listOf(1.5f to "1.5x", 2.0f to "2.0x", 2.5f to "2.5x", 3.0f to "3.0x"),
                                    selected = cinema.holdSpeedMultiplier,
                                    accent = accent,
                                    onSelect = { speed ->
                                        KestrelAtelierStore.updateCinemaDeck { it.copy(holdSpeedMultiplier = speed) }
                                    }
                                )
                            }
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Swipe,
                            title = "Swipe to Seek",
                            subtitle = "Drag horizontally across viewport to scrub timeline",
                            checked = cinema.swipeToSeek,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(swipeToSeek = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.VideoLibrary,
                            title = "Timeline Seek Preview",
                            subtitle = "Display live frame preview bubble while scrubbing",
                            checked = cinema.seekPreviewEnabled,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(seekPreviewEnabled = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.FastForward,
                            title = "MegaSkip Duration",
                            subtitle = "Jump length for the quick OP/recap forward button",
                            value = cinema.megaSkipSeconds.toFloat(),
                            valueRange = 15f..150f,
                            steps = 26,
                            displayValue = "${cinema.megaSkipSeconds}s",
                            accent = accent,
                            onValueChange = { raw ->
                                val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(15, 150)
                                KestrelAtelierStore.updateCinemaDeck { it.copy(megaSkipSeconds = snapped) }
                            }
                        )
                    }
                }

                item { AtelierSectionHeader("Chapter Skip & Watch Threshold") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.SkipNext,
                            title = "Smart Chapter Skip Prompts",
                            subtitle = "Detect OP, ED, and recap segments via AniSkip timestamps",
                            checked = cinema.enableChapterSkipPrompts,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(enableChapterSkipPrompts = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.FastForward,
                            title = "Auto-Skip Opening",
                            subtitle = "Skip opening sequence immediately when detected",
                            checked = cinema.autoSkipOpening,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipOpening = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.FastForward,
                            title = "Auto-Skip Ending",
                            subtitle = "Skip ending credits automatically at segment boundary",
                            checked = cinema.autoSkipEnding,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipEnding = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.FastForward,
                            title = "Auto-Skip Recap",
                            subtitle = "Bypass previously-on recap segments automatically",
                            checked = cinema.autoSkipRecap,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipRecap = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Tune,
                            title = "Auto-Skip Once Per Episode",
                            subtitle = "Allow rewinding into skipped segments without re-triggering",
                            checked = cinema.autoSkipOnceOnly,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipOnceOnly = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.SkipNext,
                            title = "Skip Filler Segments",
                            subtitle = "Bypass marked non-canon filler timestamps when available",
                            checked = cinema.autoSkipFiller,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipFiller = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.DoneAll,
                            title = "Mark Episode Watched",
                            subtitle = "Progress threshold to sync completion to tracker & library",
                            value = cinema.markAsWatchedPercent.toFloat(),
                            valueRange = 50f..100f,
                            steps = 9,
                            displayValue = "${cinema.markAsWatchedPercent}%",
                            accent = accent,
                            onValueChange = { raw ->
                                val pct = ((raw / 5f).roundToInt() * 5).coerceIn(50, 100)
                                KestrelAtelierStore.updateCinemaDeck { it.copy(markAsWatchedPercent = pct) }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showHudModal) {
        PlayerHudPresetDialog(
            currentPreset = cinema.hudPreset,
            customAccentHex = cinema.customJsonAccentHex,
            previewArtworkUrl = previewArtworkUrl,
            accent = accent,
            onSelect = { preset ->
                KestrelAtelierStore.updateCinemaDeck { it.copy(hudPreset = preset) }
            },
            onDismiss = { showHudModal = false }
        )
    }

    if (showJsonThemeModal) {
        JsonPlayerThemeDialog(
            activeName = cinema.customJsonThemeName,
            activeHex = cinema.customJsonAccentHex,
            accent = accent,
            onApply = { name, hex ->
                KestrelAtelierStore.updateCinemaDeck {
                    it.copy(customJsonThemeName = name, customJsonAccentHex = hex)
                }
                showJsonThemeModal = false
            },
            onClear = {
                KestrelAtelierStore.updateCinemaDeck {
                    it.copy(customJsonThemeName = "", customJsonAccentHex = "")
                }
                showJsonThemeModal = false
            },
            onDismiss = { showJsonThemeModal = false }
        )
    }

    if (showGestureZonesModal) {
        TouchGestureZonesDialog(
            initialBrightness = cinema.brightnessAreaPercent,
            initialOverlay = cinema.overlayTapAreaPercent,
            initialVolume = cinema.volumeAreaPercent,
            previewArtworkUrl = previewArtworkUrl,
            accent = accent,
            onSave = { b, o, v ->
                KestrelAtelierStore.updateCinemaDeck {
                    it.copy(
                        brightnessAreaPercent = b,
                        overlayTapAreaPercent = o,
                        volumeAreaPercent = v
                    )
                }
                showGestureZonesModal = false
            },
            onDismiss = { showGestureZonesModal = false }
        )
    }
}

@Composable
private fun PlayerHudPresetDialog(
    currentPreset: AtelierPlayerHudPreset,
    customAccentHex: String,
    previewArtworkUrl: String?,
    accent: Color,
    onSelect: (AtelierPlayerHudPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val effectiveAccent = parseHexColorOrNull(customAccentHex) ?: accent
    val onAccent = computeOnAccent(accent)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "Player HUD Preset",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Preview", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                Text(currentPreset.label, color = effectiveAccent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))

            // Live 16:9 HUD preview card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            ) {
                if (!previewArtworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = previewArtworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Black.copy(alpha = 0.18f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                val isNetflix = currentPreset == AtelierPlayerHudPreset.NETFLIX_DESKTOP ||
                    currentPreset == AtelierPlayerHudPreset.NETFLIX_MOBILE
                val barAccent = if (isNetflix) Color(0xFFE50914) else effectiveAccent
                val pillBg = when (currentPreset) {
                    AtelierPlayerHudPreset.IOS_26 -> Color.White.copy(alpha = 0.22f)
                    AtelierPlayerHudPreset.IOS_LEGACY -> Color.Black.copy(alpha = 0.45f)
                    AtelierPlayerHudPreset.KESTREL_NATIVE -> Color(0xFF0E121B).copy(alpha = 0.75f)
                    else -> Color.Transparent
                }

                // Top player bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(pillBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EP 12 · Sky Observatory",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(pillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(pillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Settings, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                }

                // Center transport controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.FastRewind, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(if (currentPreset == AtelierPlayerHudPreset.IOS_26) Color.White.copy(alpha = 0.28f) else barAccent.copy(alpha = 0.90f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            null,
                            tint = if (currentPreset == AtelierPlayerHudPreset.IOS_26) Color.White else computeOnAccent(barAccent),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.FastForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                // Bottom scrubber + skip chip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text("+85s Skip", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (currentPreset == AtelierPlayerHudPreset.IOS_26) 6.dp else 4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.42f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(barAccent)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("09:42", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp)
                        Text(
                            text = when (currentPreset) {
                                AtelierPlayerHudPreset.NETFLIX_MOBILE -> "1.0x  ·  Episodes  ·  Audio"
                                AtelierPlayerHudPreset.NETFLIX_DESKTOP -> "CC  ·  Next Ep  ·  23:50"
                                else -> "23:50"
                            },
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 9.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AtelierPlayerHudPreset.entries.forEach { preset ->
                    val selected = preset == currentPreset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
                            .border(
                                1.dp,
                                if (selected) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.07f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(preset) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.label,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = preset.subtitle,
                                color = Color.White.copy(alpha = 0.54f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (selected) accent else Color.White.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun JsonPlayerThemeDialog(
    activeName: String,
    activeHex: String,
    accent: Color,
    onApply: (name: String, accentHex: String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val defaultSample = remember(activeName, activeHex) {
        val name = activeName.ifBlank { "Kestrel Midnight Frost" }
        val hex = activeHex.ifBlank { "#7DD3FC" }
        """{"name": "$name", "accentHex": "$hex"}"""
    }
    var rawJson by remember { mutableStateOf(defaultSample) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Text("JSON Theme Manager", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Paste a JSON object with \"name\" and \"accentHex\" (#RRGGBB) to override player HUD accenting.",
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = rawJson,
                onValueChange = {
                    rawJson = it
                    errorMsg = null
                },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            if (errorMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMsg!!, color = Color(0xFFFF6B6B), fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeName.isNotBlank()) {
                    TextButton(onClick = onClear) {
                        Text("Reset", color = Color(0xFFFF8A80))
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
                Button(
                    onClick = {
                        val parsed = runCatching { Json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
                        if (parsed == null) {
                            errorMsg = "Invalid JSON object syntax."
                            return@Button
                        }
                        val name = parsed["name"]?.jsonPrimitive?.content?.trim().orEmpty()
                        val hex = parsed["accentHex"]?.jsonPrimitive?.content?.trim().orEmpty()
                        if (name.isBlank()) {
                            errorMsg = "Missing \"name\" string field."
                            return@Button
                        }
                        if (parseHexColorOrNull(hex) == null) {
                            errorMsg = "Invalid \"accentHex\" — use #RRGGBB format."
                            return@Button
                        }
                        onApply(name, hex)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TouchGestureZonesDialog(
    initialBrightness: Int,
    initialOverlay: Int,
    initialVolume: Int,
    previewArtworkUrl: String?,
    accent: Color,
    onSave: (brightness: Int, overlay: Int, volume: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var brightness by remember { mutableIntStateOf(initialBrightness) }
    var overlay by remember { mutableIntStateOf(initialOverlay) }
    var volume by remember { mutableIntStateOf(initialVolume) }

    fun rebalanceFromBrightness(target: Int) {
        val b = target.coerceIn(10, 70)
        val remaining = 100 - b
        val currentOther = (overlay + volume).coerceAtLeast(1)
        val newOverlay = ((remaining * overlay.toFloat() / currentOther).roundToInt()).coerceIn(10, remaining - 10)
        brightness = b
        overlay = newOverlay
        volume = 100 - b - newOverlay
    }

    fun rebalanceFromOverlay(target: Int) {
        val o = target.coerceIn(10, 70)
        val remaining = 100 - o
        val currentOther = (brightness + volume).coerceAtLeast(1)
        val newBrightness = ((remaining * brightness.toFloat() / currentOther).roundToInt()).coerceIn(10, remaining - 10)
        overlay = o
        brightness = newBrightness
        volume = 100 - o - newBrightness
    }

    fun rebalanceFromVolume(target: Int) {
        val v = target.coerceIn(10, 70)
        val remaining = 100 - v
        val currentOther = (brightness + overlay).coerceAtLeast(1)
        val newBrightness = ((remaining * brightness.toFloat() / currentOther).roundToInt()).coerceIn(10, remaining - 10)
        volume = v
        brightness = newBrightness
        overlay = 100 - v - newBrightness
    }

    val brightnessTint = Color(0xFF9CD3DB)
    val overlayTint = accent
    val volumeTint = Color(0xFFB8C9B1)
    val onAccent = computeOnAccent(accent)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Text(
                text = "Touch Gesture Zones",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        brightness = 35
                        overlay = 30
                        volume = 35
                    }
                ) {
                    Text("Reset Default", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Live 3-zone interactive visual map
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            ) {
                if (!previewArtworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = previewArtworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(brightness.toFloat().coerceAtLeast(10f))
                            .fillMaxHeight()
                            .background(brightnessTint.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Brightness6, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Brightness", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("$brightness%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(overlay.toFloat().coerceAtLeast(10f))
                            .fillMaxHeight()
                            .background(overlayTint.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.TouchApp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Overlay", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("$overlay%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(Color.White.copy(alpha = 0.85f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(volume.toFloat().coerceAtLeast(10f))
                            .fillMaxHeight()
                            .background(volumeTint.copy(alpha = 0.26f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Volume", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("$volume%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            GestureZoneSlider(
                label = "Brightness Area",
                percent = brightness,
                tint = brightnessTint,
                onChange = { rebalanceFromBrightness(it.roundToInt()) }
            )
            GestureZoneSlider(
                label = "Overlay Area (Tap)",
                percent = overlay,
                tint = overlayTint,
                onChange = { rebalanceFromOverlay(it.roundToInt()) }
            )
            GestureZoneSlider(
                label = "Volume Area",
                percent = volume,
                tint = volumeTint,
                onChange = { rebalanceFromVolume(it.roundToInt()) }
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Cancel", color = Color.White)
                }
                Button(
                    onClick = { onSave(brightness, overlay, volume) },
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GestureZoneSlider(
    label: String,
    percent: Int,
    tint: Color,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Spacer(Modifier.width(8.dp))
            Text(label, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("$percent%", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = percent.toFloat(),
            onValueChange = onChange,
            valueRange = 10f..70f,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
            )
        )
    }
}
