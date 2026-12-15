// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.parseAccentHex
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierBrightness
import com.kestrel.core.preferences.AtelierChromaOrigin
import com.kestrel.core.preferences.AtelierCrestMotion
import com.kestrel.core.preferences.AtelierGrainLevel
import com.kestrel.core.preferences.AtelierTonalHarmony
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings

private val AtelierAccentPresets = listOf(
    "Sage" to "#8EE596",
    "Coral" to "#F97316",
    "Crimson" to "#F28B82",
    "Blush" to "#F4A5C1",
    "Sky" to "#38BDF8",
    "Amber" to "#FBBF24",
    "Teal" to "#2DD4BF",
    "Chalk" to "#F5F5F7"
)

@Composable
fun ChromaBackdropAtelierPage(
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    var showHarmonyDialog by remember { mutableStateOf(false) }
    var showMotionDialog by remember { mutableStateOf(false) }
    var showHexDialog by remember { mutableStateOf(false) }
    var hexDraft by remember { mutableStateOf(chroma.customAccentHex) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            KestrelAtelierStore.updateChroma {
                it.copy(
                    customWallpaperUri = uri.toString(),
                    useBundledSkyWallpaper = false,
                    liquidGlassEnabled = true
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Daylight vs Obsidian Dark visual window cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        listOf(
                            AtelierBrightness.DAYLIGHT to "Daylight",
                            AtelierBrightness.OBSIDIAN to "Obsidian Dark"
                        ).forEach { (mode, title) ->
                            val selected = chroma.brightness == mode
                            val isLight = mode == AtelierBrightness.DAYLIGHT
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFF141720).copy(alpha = 0.80f))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accent else Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .clickable {
                                        KestrelAtelierStore.updateChroma { it.copy(brightness = mode) }
                                    }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(74.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isLight) Color(0xFFF5F6FA) else Color(0xFF0E1016))
                                        .padding(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFF87171)))
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFBBF24)))
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                                    }
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Box(
                                            Modifier
                                                .weight(1.4f)
                                                .height(10.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isLight) Color(0xFFCBD5E1)
                                                    else Color.White.copy(alpha = 0.18f)
                                                )
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = title,
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Chroma Origin & Swatches
                item {
                    AtelierSectionHeader("Chroma Source")
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Outlined.Palette,
                            title = "Kestrel Native Palette",
                            subtitle = "Preserve Kestrel's default signature swatch system",
                            checked = chroma.chromaOrigin == AtelierChromaOrigin.NATIVE_KESTREL,
                            accent = accent,
                            onCheckedChange = { checked ->
                                KestrelAtelierStore.updateChroma {
                                    it.copy(
                                        chromaOrigin = if (checked) AtelierChromaOrigin.NATIVE_KESTREL
                                        else AtelierChromaOrigin.CUSTOM_SWATCH
                                    )
                                }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.Image,
                            title = "Wallpaper Dynamic Tone",
                            subtitle = "Sample accent tones directly from your active sky backdrop",
                            checked = chroma.chromaOrigin == AtelierChromaOrigin.WALLPAPER_DYNAMIC,
                            accent = accent,
                            onCheckedChange = { checked ->
                                KestrelAtelierStore.updateChroma {
                                    it.copy(
                                        chromaOrigin = if (checked) AtelierChromaOrigin.WALLPAPER_DYNAMIC
                                        else AtelierChromaOrigin.NATIVE_KESTREL
                                    )
                                }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.ColorLens,
                            title = "Custom Accent Swatch",
                            subtitle = "Pick a dedicated highlight hue for buttons, tabs, and sliders",
                            checked = chroma.chromaOrigin == AtelierChromaOrigin.CUSTOM_SWATCH,
                            accent = accent,
                            onCheckedChange = { checked ->
                                KestrelAtelierStore.updateChroma {
                                    it.copy(
                                        chromaOrigin = if (checked) AtelierChromaOrigin.CUSTOM_SWATCH
                                        else AtelierChromaOrigin.NATIVE_KESTREL
                                    )
                                }
                            }
                        )
                        if (chroma.chromaOrigin == AtelierChromaOrigin.CUSTOM_SWATCH) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                                        .clickable {
                                            hexDraft = chroma.customAccentHex
                                            showHexDialog = true
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.sweepGradient(
                                                    listOf(
                                                        Color(0xFFF87171),
                                                        Color(0xFFFBBF24),
                                                        Color(0xFF4ADE80),
                                                        Color(0xFF38BDF8),
                                                        Color(0xFFF472B6),
                                                        Color(0xFFF87171)
                                                    )
                                                )
                                            )
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("Hex", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                                }
                                AtelierAccentPresets.forEach { (label, hex) ->
                                    val swatchColor = parseAccentHex(hex, accent)
                                    val isChosen = chroma.customAccentHex.equals(hex, ignoreCase = true)
                                    Column(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White.copy(alpha = if (isChosen) 0.11f else 0.04f))
                                            .border(
                                                width = if (isChosen) 1.5.dp else 1.dp,
                                                color = if (isChosen) swatchColor else Color.White.copy(alpha = 0.10f),
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable {
                                                KestrelAtelierStore.updateChroma {
                                                    it.copy(customAccentHex = hex)
                                                }
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isChosen) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = computeOnAccent(swatchColor),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(label, color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Surface Appearance
                item {
                    AtelierSectionHeader("Surface & Texture")
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Outlined.AutoAwesome,
                            title = "Ambient Bloom",
                            subtitle = "Soft radial luminescence behind floating surfaces",
                            checked = chroma.bloomEnabled,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateChroma { it.copy(bloomEnabled = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Outlined.Contrast,
                            title = "Tonal Harmony",
                            subtitle = chroma.tonalHarmony.label,
                            accent = accent,
                            onClick = { showHarmonyDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.Grain,
                            title = "Analog Film Grain",
                            subtitle = "Apply a subtle cinema grain texture across surfaces",
                            checked = chroma.grainEnabled,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateChroma { it.copy(grainEnabled = v) }
                            }
                        )
                        if (chroma.grainEnabled) {
                            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                                Text(
                                    text = "Grain Density",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(8.dp))
                                AtelierSegmentedBar(
                                    options = AtelierGrainLevel.entries.map { it to it.label },
                                    selected = chroma.grainLevel,
                                    accent = accent,
                                    onSelect = { lvl ->
                                        KestrelAtelierStore.updateChroma { it.copy(grainLevel = lvl) }
                                    }
                                )
                            }
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.DarkMode,
                            title = "True OLED Black",
                            subtitle = "Use pitch-black #000000 canvas for AMOLED screens",
                            checked = chroma.oledBlack,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateChroma { it.copy(oledBlack = v) }
                            }
                        )
                    }
                }

                // Provided Sky Background & Liquid Glass Mode
                item {
                    AtelierSectionHeader("Liquid Backdrop & Wallpaper")
                    AtelierCardGroup {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                                .height(152.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                        ) {
                            if (chroma.customWallpaperUri.isNotBlank()) {
                                AsyncImage(
                                    model = chroma.customWallpaperUri,
                                    contentDescription = "Selected custom wallpaper",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                                    contentDescription = "Default Kestrel sky observatory wallpaper",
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
                                                Color.Transparent,
                                                Color.Black.copy(alpha = if (chroma.retainOriginalWallpaperColor) 0.52f else 0.76f)
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = if (chroma.customWallpaperUri.isNotBlank()) "Custom Gallery Wallpaper"
                                    else "Kestrel Sky Observatory Wallpaper",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (chroma.retainOriginalWallpaperColor) "Original image fidelity preserved"
                                    else "Adaptive accent tint scrim active",
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.WaterDrop,
                            title = "Liquid Glass Canvas",
                            subtitle = "Enable translucent glass cards and dock over your wallpaper",
                            checked = chroma.liquidGlassEnabled,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateChroma { it.copy(liquidGlassEnabled = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Outlined.Image,
                            title = "Choose Liquid Background",
                            subtitle = "Pick a custom high-resolution wallpaper from device photos",
                            accent = accent,
                            onClick = {
                                wallpaperPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.ColorLens,
                            title = "Retain Original Wallpaper Color",
                            subtitle = "Preserve crisp native colors and contrast without heavy tinting",
                            checked = chroma.retainOriginalWallpaperColor,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateChroma {
                                    it.copy(retainOriginalWallpaperColor = v)
                                }
                            }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Outlined.RestartAlt,
                            title = "Reset to Provided Sky Picture",
                            subtitle = "Restore Kestrel's bundled sky-ocean background image",
                            accent = accent,
                            onClick = {
                                KestrelAtelierStore.updateChroma {
                                    it.copy(
                                        customWallpaperUri = "",
                                        useBundledSkyWallpaper = true,
                                        retainOriginalWallpaperColor = true
                                    )
                                }
                            }
                        )
                    }
                }

                // Miscellaneous
                item {
                    AtelierSectionHeader("Brand Emblem")
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Outlined.AutoAwesome,
                            title = "Crest Motion Style",
                            subtitle = chroma.crestMotion.label,
                            accent = accent,
                            onClick = { showMotionDialog = true }
                        )
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Chroma & Backdrop",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )
    }

    if (showHarmonyDialog) {
        AlertDialog(
            onDismissRequest = { showHarmonyDialog = false },
            containerColor = Color(0xFF141720),
            title = { Text("Tonal Harmonies", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtelierTonalHarmony.entries.forEach { harmony ->
                        val active = chroma.tonalHarmony == harmony
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                                .clickable {
                                    KestrelAtelierStore.updateChroma { it.copy(tonalHarmony = harmony) }
                                    showHarmonyDialog = false
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                harmony.previewColors.forEach { hexLong ->
                                    Box(
                                        Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(hexLong))
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(harmony.label, color = Color.White, modifier = Modifier.weight(1f))
                            if (active) {
                                Icon(Icons.Rounded.Check, null, tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHarmonyDialog = false }) {
                    Text("Close", color = accent)
                }
            }
        )
    }

    if (showMotionDialog) {
        AlertDialog(
            onDismissRequest = { showMotionDialog = false },
            containerColor = Color(0xFF141720),
            title = { Text("Crest Motion Style", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AtelierCrestMotion.entries.forEach { motion ->
                        val active = chroma.crestMotion == motion
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                                .clickable {
                                    KestrelAtelierStore.updateChroma { it.copy(crestMotion = motion) }
                                    showMotionDialog = false
                                }
                                .padding(12.dp)
                        ) {
                            Text(motion.label, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(motion.subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMotionDialog = false }) {
                    Text("Done", color = accent)
                }
            }
        )
    }

    if (showHexDialog) {
        AlertDialog(
            onDismissRequest = { showHexDialog = false },
            containerColor = Color(0xFF141720),
            title = { Text("Custom Accent Hex", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { hexDraft = it },
                    singleLine = true,
                    label = { Text("Hex Color (e.g. #8EE596)") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = hexDraft.trim().let { if (it.startsWith("#")) it else "#$it" }
                        if (cleaned.length == 7 && cleaned.drop(1).all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                            KestrelAtelierStore.updateChroma { it.copy(customAccentHex = cleaned) }
                            showHexDialog = false
                        }
                    }
                ) {
                    Text("Apply", color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHexDialog = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
            }
        )
    }
}
