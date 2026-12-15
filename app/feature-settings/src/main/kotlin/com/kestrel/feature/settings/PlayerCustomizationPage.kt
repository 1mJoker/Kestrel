// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.preferences.CinemaConsoleConfig
import com.kestrel.core.preferences.KestrelStudioConfigStore
import com.kestrel.core.preferences.ReadingStudioConfig
import com.kestrel.domain.model.PlayerCustomizationSettings
import com.kestrel.domain.model.PlayerIconSlot
import kotlin.math.roundToInt

/**
 * Unified Kestrel Studio Settings Host wired directly into Settings -> Playback & Player -> Player Customizer
 * (for both Aura Glass and Classic Settings shells).
 * Hosts:
 *  - Tab 0: Cinema Console (all playback, gestures, captions, SuperScale & hardware settings)
 *  - Tab 1: Reading Studio (all comic/manga & prose/novel reader settings, Touch Grid & TTS)
 *  - Tab 2: Icon Lab (vector slot customizer & legacy PlayerCustomizationSettings controls)
 */
@Composable
fun PlayerCustomizationPage(
    initialSettings: PlayerCustomizationSettings,
    onBack: () -> Unit,
    onApplyChanges: (PlayerCustomizationSettings) -> Unit,
    onResetToDefault: () -> Unit,
    onOpenIconCreator: (PlayerIconSlot, PlayerCustomizationSettings) -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val accent = Color(0xFFD5B5FF)
    val onAccent = Color(0xFF1C102B)

    var selectedTab by remember { mutableIntStateOf(0) }
    var draft by remember(initialSettings) { mutableStateOf(initialSettings) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF151020), Color(0xFF0E0B16), Color(0xFF130F1E))
                )
            )
            .statusBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF231D33))
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (selectedTab) {
                        0 -> "Cinema Console"
                        1 -> "Reading Studio"
                        else -> "HUD Icon Lab"
                    },
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (selectedTab) {
                        0 -> "Playback deck, gestures, captions, shaders & pipeline"
                        1 -> "Comic canvas, touch grid, prose typography & narration"
                        else -> "Custom vector controls & icon scaling"
                    },
                    color = Color(0xFFA49BB8),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = {
                    when (selectedTab) {
                        0 -> store.updateCinema { CinemaConsoleConfig() }
                        1 -> store.updateReading { ReadingStudioConfig() }
                        else -> onResetToDefault()
                    }
                },
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF231D33))
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Reset Studio", tint = accent)
            }
        }

        // Studio Switcher Segmented Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF1E182B))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Cinema Console", "Reading Studio", "Icon Lab").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) accent else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 9.dp, horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) onAccent else Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Active Tab Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> KestrelCinemaConsolePage(modifier = Modifier.fillMaxSize())
                1 -> KestrelReadingStudioPage(modifier = Modifier.fillMaxSize())
                else -> IconLabPanel(
                    draft = draft,
                    accent = accent,
                    onAccent = onAccent,
                    onUpdateDraft = { draft = it },
                    onApply = { onApplyChanges(draft) },
                    onOpenIconCreator = { slot -> onOpenIconCreator(slot, draft) }
                )
            }
        }
    }
}

@Composable
private fun IconLabPanel(
    draft: PlayerCustomizationSettings,
    accent: Color,
    onAccent: Color,
    onUpdateDraft: (PlayerCustomizationSettings) -> Unit,
    onApply: () -> Unit,
    onOpenIconCreator: (PlayerIconSlot) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionCaption("HUD ICON TUNING")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioSliderTile(
                    icon = Icons.Outlined.Tune,
                    title = "HUD Icon Scale",
                    valueLabel = "${(draft.iconScale * 100).roundToInt()}% scale",
                    badgeText = "${(draft.iconScale * 100).roundToInt()}%",
                    value = draft.iconScale,
                    range = 0.75f..1.45f,
                    accent = accent,
                    onValueChange = { v -> onUpdateDraft(draft.copy(iconScale = v)) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.VolumeUp,
                    title = "Audio Gain Booster (200%)",
                    subtitle = "Allow right-edge swipe to boost audio up to 200%",
                    checked = draft.volumeBoosterEnabled,
                    accent = accent,
                    onCheckedChange = { v -> onUpdateDraft(draft.copy(volumeBoosterEnabled = v)) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Subtitles,
                    title = "Auto-Enable Captions Track",
                    subtitle = "Automatically select preferred captions on playback start",
                    checked = draft.subtitlesOnByDefault,
                    accent = accent,
                    onCheckedChange = { v -> onUpdateDraft(draft.copy(subtitlesOnByDefault = v)) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.WbSunny,
                    title = "Swap Luminance & Acoustic Edges",
                    subtitle = "Flip left and right edge vertical sliders",
                    checked = draft.swapSideBars,
                    accent = accent,
                    onCheckedChange = { v -> onUpdateDraft(draft.copy(swapSideBars = v)) }
                )
            }
        }

        item {
            StudioSectionCaption("VECTOR ICON CREATOR")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                PlayerIconSlot.entries.take(8).forEachIndexed { idx, slot ->
                    StudioNavTile(
                        icon = defaultMaterialIconFor(slot),
                        title = slot.displayName,
                        subtitle = if (draft.customIcons.containsKey(slot)) "Custom vector assigned" else "Tap to draw or swap vector icon",
                        accent = accent,
                        onClick = { onOpenIconCreator(slot) }
                    )
                    if (idx < 7) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                    }
                }
            }
        }

        item {
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Save Icon Lab Changes", fontWeight = FontWeight.Bold)
            }
        }
    }
}

internal fun defaultMaterialIconFor(slot: PlayerIconSlot): ImageVector = when (slot) {
    PlayerIconSlot.PLAY -> Icons.Outlined.PlayArrow
    PlayerIconSlot.PAUSE -> Icons.Outlined.Pause
    PlayerIconSlot.NEXT -> Icons.Outlined.SkipNext
    PlayerIconSlot.PREVIOUS -> Icons.Outlined.SkipPrevious
    PlayerIconSlot.REWIND_10 -> Icons.Outlined.Replay10
    PlayerIconSlot.FORWARD_10 -> Icons.Outlined.Forward10
    PlayerIconSlot.VOLUME -> Icons.Outlined.VolumeUp
    PlayerIconSlot.MUTE -> Icons.Outlined.VolumeOff
    PlayerIconSlot.BRIGHTNESS -> Icons.Outlined.WbSunny
    PlayerIconSlot.SUBTITLES -> Icons.Outlined.Subtitles
    PlayerIconSlot.SETTINGS -> Icons.Outlined.Settings
    PlayerIconSlot.SERVER -> Icons.Outlined.Dns
    PlayerIconSlot.CAST -> Icons.Outlined.Cast
    PlayerIconSlot.PIP -> Icons.Outlined.PictureInPictureAlt
    PlayerIconSlot.FULLSCREEN -> Icons.Outlined.Fullscreen
    PlayerIconSlot.LOCK -> Icons.Outlined.Lock
    PlayerIconSlot.WATCH_PARTY -> Icons.Outlined.Group
    PlayerIconSlot.MORE -> Icons.Outlined.MoreVert
}
