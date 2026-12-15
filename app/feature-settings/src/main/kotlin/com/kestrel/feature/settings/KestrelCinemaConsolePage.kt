// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kestrel.core.preferences.AudioOutputDriver
import com.kestrel.core.preferences.CaptionEdgeStyle
import com.kestrel.core.preferences.CaptionTypeface
import com.kestrel.core.preferences.CinemaConsoleConfig
import com.kestrel.core.preferences.CinemaFrameFit
import com.kestrel.core.preferences.CinemaOrientationLock
import com.kestrel.core.preferences.CinemaOverlaySkin
import com.kestrel.core.preferences.CinemaSkinBlueprint
import com.kestrel.core.preferences.CinemaTonePalette
import com.kestrel.core.preferences.FrameCompositorEngine
import com.kestrel.core.preferences.GestureMeterSkin
import com.kestrel.core.preferences.GpuPerformanceTier
import com.kestrel.core.preferences.HardwareDecodeMode
import com.kestrel.core.preferences.HudDockSlot
import com.kestrel.core.preferences.KestrelStudioConfigStore
import com.kestrel.core.preferences.SuperScalePipelineMode
import com.kestrel.core.preferences.TimelineRailStyle
import com.kestrel.core.preferences.rememberCinemaConsoleConfig
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class CinemaSubPage {
    ROOT,
    CONTROLS_GESTURES,
    CAPTIONS_LOCALIZATION,
    SUPERSCALE_TONE,
    PIPELINE_HARDWARE
}

private enum class CinemaDialogKind {
    NONE,
    ORIENTATION,
    TEMPO,
    FRAME_FIT,
    OVERLAY_SKIN,
    BLUEPRINT_VAULT,
    GESTURE_METER,
    TIMELINE_RAIL,
    TOUCH_ZONES,
    PREFERRED_CAPTION_LANG,
    TRANSLATE_TARGET_LANG,
    CAPTION_TYPEFACE,
    CAPTION_EDGE_STYLE,
    CAPTION_TEXT_COLOR,
    CAPTION_EDGE_COLOR,
    CAPTION_BACKDROP_COLOR,
    DECODE_STRATEGY,
    FRAME_COMPOSITOR,
    AUDIO_DRIVER
}

@Composable
fun KestrelCinemaConsolePage(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val config = rememberCinemaConsoleConfig()
    val accent = Color(0xFFD5B5FF)
    val onAccent = Color(0xFF1C102B)

    var subPage by remember { mutableStateOf(CinemaSubPage.ROOT) }
    var activeDialog by remember { mutableStateOf(CinemaDialogKind.NONE) }

    BackHandler(enabled = subPage != CinemaSubPage.ROOT) {
        subPage = CinemaSubPage.ROOT
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (subPage != CinemaSubPage.ROOT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = { subPage = CinemaSubPage.ROOT },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF231E30))
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = when (subPage) {
                        CinemaSubPage.CONTROLS_GESTURES -> "Controls & Gestures"
                        CinemaSubPage.CAPTIONS_LOCALIZATION -> "Captions & Localization"
                        CinemaSubPage.SUPERSCALE_TONE -> "SuperScale & Tone Grading"
                        CinemaSubPage.PIPELINE_HARDWARE -> "Core Pipeline & Hardware"
                        CinemaSubPage.ROOT -> "Cinema Console"
                    },
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        when (subPage) {
            CinemaSubPage.ROOT -> CinemaConsoleRootContent(
                config = config,
                accent = accent,
                onOpenDialog = { activeDialog = it },
                onNavigateSub = { subPage = it },
                onToggleExternalHandoff = { v -> store.updateCinema { it.copy(handoffExternalApp = v) } }
            )
            CinemaSubPage.CONTROLS_GESTURES -> CinemaControlsGesturesContent(
                config = config,
                store = store,
                accent = accent,
                onAccent = onAccent,
                onOpenDialog = { activeDialog = it }
            )
            CinemaSubPage.CAPTIONS_LOCALIZATION -> CinemaCaptionsContent(
                config = config,
                store = store,
                accent = accent,
                onOpenDialog = { activeDialog = it }
            )
            CinemaSubPage.SUPERSCALE_TONE -> CinemaSuperScaleContent(
                config = config,
                store = store,
                accent = accent,
                onAccent = onAccent
            )
            CinemaSubPage.PIPELINE_HARDWARE -> CinemaPipelineHardwareContent(
                config = config,
                store = store,
                accent = accent,
                onOpenDialog = { activeDialog = it }
            )
        }
    }

    // =========================================================================
    // DIALOGS
    // =========================================================================

    when (activeDialog) {
        CinemaDialogKind.ORIENTATION -> StudioRadioPickerDialog(
            title = "Screen Lock Orientation",
            options = CinemaOrientationLock.entries,
            selected = config.screenLockMode,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(screenLockMode = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.TEMPO -> StudioRadioPickerDialog(
            title = "Base Playback Tempo",
            options = CinemaConsoleConfig.AVAILABLE_TEMPOS,
            selected = config.baseTempo,
            labelOf = { "${it}x" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(baseTempo = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.FRAME_FIT -> StudioRadioPickerDialog(
            title = "Frame Fit Mode",
            options = CinemaFrameFit.entries,
            selected = config.frameFitStyle,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(frameFitStyle = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.OVERLAY_SKIN -> OverlaySkinPreviewDialog(
            current = config.overlaySkin,
            accent = accent,
            onAccent = onAccent,
            onSelect = { v -> store.updateCinema { it.copy(overlaySkin = v, activeBlueprintId = null) } },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.BLUEPRINT_VAULT -> SkinBlueprintVaultDialog(
            config = config,
            store = store,
            accent = accent,
            onAccent = onAccent,
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.GESTURE_METER -> GestureMeterPreviewDialog(
            current = config.gestureMeterSkin,
            accent = accent,
            onAccent = onAccent,
            onSelect = { v -> store.updateCinema { it.copy(gestureMeterSkin = v) } },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.TIMELINE_RAIL -> TimelineRailStyleDialog(
            current = config.timelineRailStyle,
            accent = accent,
            onAccent = onAccent,
            onSelect = { v -> store.updateCinema { it.copy(timelineRailStyle = v) } },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.TOUCH_ZONES -> TouchZonePartitionDialog(
            config = config,
            accent = accent,
            onAccent = onAccent,
            onSave = { lum, top, vol ->
                store.updateCinema {
                    it.copy(
                        luminanceZonePercent = lum,
                        topChromeZonePercent = top,
                        acousticZonePercent = vol
                    )
                }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.PREFERRED_CAPTION_LANG -> StudioRadioPickerDialog(
            title = "Preferred Caption Track",
            options = CinemaConsoleConfig.CAPTION_LANGUAGES,
            selected = CinemaConsoleConfig.CAPTION_LANGUAGES.firstOrNull { it.first == config.preferredCaptionLang }
                ?: CinemaConsoleConfig.CAPTION_LANGUAGES.first(),
            labelOf = { it.second },
            accent = accent,
            onAccent = onAccent,
            onSelect = { (code, _) ->
                store.updateCinema { it.copy(preferredCaptionLang = code) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.TRANSLATE_TARGET_LANG -> {
            val targets = CinemaConsoleConfig.CAPTION_LANGUAGES.filterNot { it.first == "none" }
            StudioRadioPickerDialog(
                title = "Localization Target Language",
                options = targets,
                selected = targets.firstOrNull { it.first == config.translateTargetLang } ?: targets.first(),
                labelOf = { it.second },
                accent = accent,
                onAccent = onAccent,
                onSelect = { (code, _) ->
                    store.updateCinema { it.copy(translateTargetLang = code) }
                    activeDialog = CinemaDialogKind.NONE
                },
                onDismiss = { activeDialog = CinemaDialogKind.NONE }
            )
        }
        CinemaDialogKind.CAPTION_TYPEFACE -> StudioRadioPickerDialog(
            title = "Caption Typeface",
            options = CaptionTypeface.entries,
            selected = config.captionTypeface,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(captionTypeface = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.CAPTION_EDGE_STYLE -> StudioRadioPickerDialog(
            title = "Caption Edge Style",
            options = CaptionEdgeStyle.entries,
            selected = config.captionEdgeStyle,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(captionEdgeStyle = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.CAPTION_TEXT_COLOR -> CaptionColorSwatchDialog(
            title = "Caption Text Color",
            currentHex = config.captionTextColorHex,
            accent = accent,
            onAccent = onAccent,
            onSelect = { hex ->
                store.updateCinema { it.copy(captionTextColorHex = hex) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.CAPTION_EDGE_COLOR -> CaptionColorSwatchDialog(
            title = "Caption Edge Color",
            currentHex = config.captionEdgeColorHex,
            accent = accent,
            onAccent = onAccent,
            onSelect = { hex ->
                store.updateCinema { it.copy(captionEdgeColorHex = hex) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.CAPTION_BACKDROP_COLOR -> CaptionColorSwatchDialog(
            title = "Caption Backdrop Color",
            currentHex = config.captionBackdropColorHex,
            accent = accent,
            onAccent = onAccent,
            onSelect = { hex ->
                store.updateCinema { it.copy(captionBackdropColorHex = hex) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.DECODE_STRATEGY -> StudioRadioPickerDialog(
            title = "Decode Strategy",
            options = HardwareDecodeMode.entries,
            selected = config.decodeStrategy,
            labelOf = { "${it.displayName} (${it.badge})" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(decodeStrategy = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.FRAME_COMPOSITOR -> StudioRadioPickerDialog(
            title = "Frame Compositor",
            options = FrameCompositorEngine.entries,
            selected = config.frameCompositor,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(frameCompositor = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.AUDIO_DRIVER -> StudioRadioPickerDialog(
            title = "Sound Output Route",
            options = AudioOutputDriver.entries,
            selected = config.audioOutputRoute,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(audioOutputRoute = v) }
                activeDialog = CinemaDialogKind.NONE
            },
            onDismiss = { activeDialog = CinemaDialogKind.NONE }
        )
        CinemaDialogKind.NONE -> Unit
    }
}

@Composable
private fun CinemaConsoleRootContent(
    config: CinemaConsoleConfig,
    accent: Color,
    onOpenDialog: (CinemaDialogKind) -> Unit,
    onNavigateSub: (CinemaSubPage) -> Unit,
    onToggleExternalHandoff: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionCaption("QUICK DEFAULTS")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.ScreenRotation,
                    title = "Screen Lock Orientation",
                    subtitle = config.screenLockMode.displayName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.ORIENTATION) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Speed,
                    title = "Base Playback Tempo",
                    subtitle = String.format(Locale.US, "%.2fx", config.baseTempo),
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.TEMPO) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.AspectRatio,
                    title = "Frame Fit Mode",
                    subtitle = config.frameFitStyle.displayName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.FRAME_FIT) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.OpenInNew,
                    title = "External App Handoff",
                    subtitle = "Launch video streams in an external player by default",
                    checked = config.handoffExternalApp,
                    accent = accent,
                    onCheckedChange = onToggleExternalHandoff
                )
            }
        }

        item {
            StudioSectionCaption("STUDIO MODULES")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.Gesture,
                    title = "Controls & Gestures",
                    subtitle = "${config.overlaySkin.displayName} · ${config.gestureMeterSkin.displayName} · Docks & Seeking",
                    accent = accent,
                    onClick = { onNavigateSub(CinemaSubPage.CONTROLS_GESTURES) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                val prefLangName = CinemaConsoleConfig.CAPTION_LANGUAGES
                    .firstOrNull { it.first == config.preferredCaptionLang }?.second ?: "None"
                StudioNavTile(
                    icon = Icons.Outlined.Subtitles,
                    title = "Captions & Localization",
                    subtitle = "$prefLangName · ${config.captionTypeface.displayName} · Live Translate",
                    accent = accent,
                    onClick = { onNavigateSub(CinemaSubPage.CAPTIONS_LOCALIZATION) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "SuperScale & Tone Grading",
                    subtitle = "${config.shaderPipelineMode.displayName} · ${config.tonePalette.displayName}",
                    accent = accent,
                    onClick = { onNavigateSub(CinemaSubPage.SUPERSCALE_TONE) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Memory,
                    title = "Core Pipeline & Hardware",
                    subtitle = "${config.decodeStrategy.displayName} · ${config.frameCompositor.displayName} · Lab Directives",
                    accent = accent,
                    onClick = { onNavigateSub(CinemaSubPage.PIPELINE_HARDWARE) }
                )
            }
        }
    }
}

@Composable
private fun CinemaControlsGesturesContent(
    config: CinemaConsoleConfig,
    store: KestrelStudioConfigStore,
    accent: Color,
    onAccent: Color,
    onOpenDialog: (CinemaDialogKind) -> Unit
) {
    var selectedDockTab by remember { mutableStateOf(HudDockSlot.TOP_DOCK) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionCaption("SKINS & OVERLAY")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.Palette,
                    title = "Overlay Skin",
                    subtitle = config.overlaySkin.displayName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.OVERLAY_SKIN) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Code,
                    title = "Skin Blueprint Vault",
                    subtitle = "${config.importedBlueprints.size} imported skin blueprint(s)",
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.BLUEPRINT_VAULT) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Tune,
                    title = "Gesture Meter Skin",
                    subtitle = config.gestureMeterSkin.displayName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.GESTURE_METER) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.LinearScale,
                    title = "Timeline Rail Style",
                    subtitle = config.timelineRailStyle.displayName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.TIMELINE_RAIL) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Force Custom Timeline Rail",
                    subtitle = "Apply selected rail style over the active Overlay Skin",
                    checked = config.forceCustomTimelineRail,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(forceCustomTimelineRail = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Gesture,
                    title = "Smooth Chrome Transitions",
                    subtitle = "Disable to toggle cinema controls instantaneously",
                    checked = config.smoothOverlayMotion,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(smoothOverlayMotion = v) } }
                )
            }
        }

        item {
            StudioSectionCaption("TOUCH & SEEKING")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.TouchApp,
                    title = "Touch Zone Partition",
                    subtitle = "Luminance ${config.luminanceZonePercent}% · Top ${config.topChromeZonePercent}% · Acoustic ${config.acousticZonePercent}%",
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.TOUCH_ZONES) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.WbSunny,
                    title = "Edge Luminance & Acoustic Swipes",
                    subtitle = "Vertical drag along left & right edges to adjust levels",
                    checked = config.verticalEdgeSliders,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(verticalEdgeSliders = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Speed,
                    title = "Press-Hold Turbo Speed",
                    subtitle = "Press and hold playback viewport for temporary 2.0x boost",
                    checked = config.pressHoldTurbo,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(pressHoldTurbo = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Swipe,
                    title = "Horizontal Scrub Swipe",
                    subtitle = "Swipe across screen horizontally to scrub timeline",
                    checked = config.horizontalScrubSwipe,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(horizontalScrubSwipe = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSliderTile(
                    icon = Icons.Outlined.FastForward,
                    title = "Quick Hop Interval",
                    valueLabel = "Double-tap jump length (${config.quickHopSeconds}s)",
                    badgeText = "${config.quickHopSeconds}",
                    value = config.quickHopSeconds.toFloat(),
                    range = 5f..30f,
                    accent = accent,
                    onValueChange = { v -> store.updateCinema { it.copy(quickHopSeconds = v.roundToInt()) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSliderTile(
                    icon = Icons.Outlined.SkipNext,
                    title = "Burst Jump Span",
                    valueLabel = "One-tap long skip duration (${config.burstJumpSeconds}s)",
                    badgeText = "${config.burstJumpSeconds}",
                    value = config.burstJumpSeconds.toFloat(),
                    range = 15f..120f,
                    accent = accent,
                    onValueChange = { v -> store.updateCinema { it.copy(burstJumpSeconds = v.roundToInt()) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Image,
                    title = "Live Scrub Preview",
                    subtitle = "Show floating timestamp scrub preview while seeking",
                    checked = config.liveFrameScrubPreview,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(liveFrameScrubPreview = v) } }
                )
            }
        }

        item {
            StudioSectionCaption("SMART BYPASS & COMPLETION")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioSwitchTile(
                    icon = Icons.Outlined.SkipNext,
                    title = "Enable Smart Segment Skip",
                    subtitle = "Display intro, outro & summary bypass pills in player",
                    checked = config.smartBypassEnabled,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(smartBypassEnabled = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.FastForward,
                    title = "Auto-Bypass Intro",
                    subtitle = "Automatically leap past opening sequences",
                    checked = config.autoBypassOpening,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(autoBypassOpening = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.FastForward,
                    title = "Auto-Bypass Outro",
                    subtitle = "Automatically leap past ending credits",
                    checked = config.autoBypassEnding,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(autoBypassEnding = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.FastForward,
                    title = "Auto-Bypass Summary",
                    subtitle = "Automatically jump over episode recaps",
                    checked = config.autoBypassRecap,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(autoBypassRecap = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Refresh,
                    title = "Bypass Once Per Session",
                    subtitle = "Trigger automatic segment bypass only once per watch",
                    checked = config.bypassOncePerRun,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(bypassOncePerRun = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.SkipNext,
                    title = "Auto-Bypass Non-Canon Filler",
                    subtitle = "Skip filler episodes automatically when advancing",
                    checked = config.autoBypassFillerEpisodes,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(autoBypassFillerEpisodes = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSliderTile(
                    icon = Icons.Outlined.Check,
                    title = "Completion Watch Mark",
                    valueLabel = "Mark episode finished at ${config.completionThresholdPercent}%",
                    badgeText = "${config.completionThresholdPercent}",
                    value = config.completionThresholdPercent.toFloat(),
                    range = 50f..100f,
                    accent = accent,
                    onValueChange = { v -> store.updateCinema { it.copy(completionThresholdPercent = v.roundToInt()) } }
                )
            }
        }

        item {
            StudioSectionCaption("HUD CONTROL PLACEMENT")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudDockSlot.entries.forEach { slot ->
                    val count = config.controlPlacements.count { it.slot == slot }
                    val selected = selectedDockTab == slot
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) accent else Color(0xFF231E30))
                            .clickable { selectedDockTab = slot }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            slot.displayName,
                            color = if (selected) onAccent else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) onAccent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                "$count",
                                color = if (selected) onAccent else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        store.updateCinema { it.copy(controlPlacements = CinemaConsoleConfig.defaultControlPlacements()) }
                    }
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Reset placement", tint = accent)
                }
            }

            Spacer(Modifier.height(10.dp))
            val filtered = config.controlPlacements.filter { it.slot == selectedDockTab }
            StudioSurfaceCard {
                if (filtered.isEmpty()) {
                    Text(
                        "No controls assigned to ${selectedDockTab.displayName}",
                        color = Color(0xFFA49BB8),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    filtered.forEachIndexed { localIdx, placement ->
                        var menuOpen by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                placement.action.displayName,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.18f))
                                        .clickable { menuOpen = true }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(placement.slot.displayName, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Outlined.KeyboardArrowDown, null, tint = accent, modifier = Modifier.size(15.dp))
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    HudDockSlot.entries.forEach { targetSlot ->
                                        DropdownMenuItem(
                                            text = { Text(targetSlot.displayName) },
                                            onClick = {
                                                menuOpen = false
                                                store.updateCinema { cur ->
                                                    cur.copy(
                                                        controlPlacements = cur.controlPlacements.map {
                                                            if (it.action == placement.action) it.copy(slot = targetSlot) else it
                                                        }
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = {
                                    if (localIdx > 0) {
                                        val prevAction = filtered[localIdx - 1].action
                                        store.updateCinema { cur ->
                                            val list = cur.controlPlacements.toMutableList()
                                            val iA = list.indexOfFirst { it.action == placement.action }
                                            val iB = list.indexOfFirst { it.action == prevAction }
                                            if (iA >= 0 && iB >= 0) {
                                                val tmp = list[iA]
                                                list[iA] = list[iB]
                                                list[iB] = tmp
                                            }
                                            cur.copy(controlPlacements = list)
                                        }
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Outlined.KeyboardArrowUp, null, tint = Color.White.copy(alpha = 0.7f))
                            }
                        }
                        if (localIdx < filtered.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaCaptionsContent(
    config: CinemaConsoleConfig,
    store: KestrelStudioConfigStore,
    accent: Color,
    onOpenDialog: (CinemaDialogKind) -> Unit
) {
    val prefLangName = CinemaConsoleConfig.CAPTION_LANGUAGES
        .firstOrNull { it.first == config.preferredCaptionLang }?.second ?: "None (Disabled)"
    val targetLangName = CinemaConsoleConfig.CAPTION_LANGUAGES
        .firstOrNull { it.first == config.translateTargetLang }?.second ?: "English"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LiveCaptionPreviewCard(config = config)
        }

        item {
            StudioSectionCaption("LANGUAGE & LOCALIZATION")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.Subtitles,
                    title = "Preferred Caption Track",
                    subtitle = prefLangName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.PREFERRED_CAPTION_LANG) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Translate,
                    title = "Live Caption Localization",
                    subtitle = "Translate soft-captions live on-device via ML Kit",
                    checked = config.liveCaptionTranslate,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(liveCaptionTranslate = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Language,
                    title = "Translate Target Language",
                    subtitle = targetLangName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.TRANSLATE_TARGET_LANG) }
                )
            }
        }

        item {
            StudioSectionCaption("RENDERING & MOTION")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioSwitchTile(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Enhanced Styled Captions",
                    subtitle = "Preserve embedded ASS/SSA typography and styling",
                    checked = config.enhancedStyledCaptions,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(enhancedStyledCaptions = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Gesture,
                    title = "Smooth Caption Dissolve",
                    subtitle = "Crossfade softly between consecutive subtitle cues",
                    checked = config.captionCrossfade,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(captionCrossfade = v) } }
                )
            }
        }

        item {
            StudioSectionCaption("TYPOGRAPHY & EDGE")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.FormatColorText,
                    title = "Caption Typeface",
                    subtitle = config.captionTypeface.displayName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.CAPTION_TYPEFACE) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSliderTile(
                    icon = Icons.Outlined.FormatSize,
                    title = "Caption Font Scale",
                    valueLabel = "${String.format(Locale.US, "%.1f", config.captionSizeSp)} sp",
                    badgeText = String.format(Locale.US, "%.1f", config.captionSizeSp),
                    value = config.captionSizeSp,
                    range = 10f..36f,
                    accent = accent,
                    onValueChange = { v -> store.updateCinema { it.copy(captionSizeSp = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Tune,
                    title = "Caption Edge Style",
                    subtitle = config.captionEdgeStyle.displayName,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.CAPTION_EDGE_STYLE) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSliderTile(
                    icon = Icons.Outlined.LinearScale,
                    title = "Edge Thickness",
                    valueLabel = "Outline stroke weight (${config.captionEdgeWidth.roundToInt()})",
                    badgeText = "${config.captionEdgeWidth.roundToInt()}",
                    value = config.captionEdgeWidth,
                    range = 0f..6f,
                    accent = accent,
                    onValueChange = { v -> store.updateCinema { it.copy(captionEdgeWidth = v) } }
                )
            }
        }

        item {
            StudioSectionCaption("COLORS & PLACEMENT")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.Palette,
                    title = "Caption Text Color",
                    subtitle = String.format("#%06X", (config.captionTextColorHex and 0xFFFFFF)),
                    accent = Color(config.captionTextColorHex),
                    onClick = { onOpenDialog(CinemaDialogKind.CAPTION_TEXT_COLOR) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Palette,
                    title = "Caption Edge Color",
                    subtitle = String.format("#%06X", (config.captionEdgeColorHex and 0xFFFFFF)),
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.CAPTION_EDGE_COLOR) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.FormatColorFill,
                    title = "Caption Backdrop Color",
                    subtitle = String.format("#%06X", (config.captionBackdropColorHex and 0xFFFFFF)),
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.CAPTION_BACKDROP_COLOR) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSliderTile(
                    icon = Icons.Outlined.Tune,
                    title = "Caption Opacity",
                    valueLabel = "${(config.captionOpacity * 100).roundToInt()}% visibility",
                    badgeText = String.format(Locale.US, "%.1f", config.captionOpacity),
                    value = config.captionOpacity,
                    range = 0.1f..1.0f,
                    accent = accent,
                    onValueChange = { v -> store.updateCinema { it.copy(captionOpacity = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSliderTile(
                    icon = Icons.Outlined.AspectRatio,
                    title = "Bottom Safe Margin",
                    valueLabel = "${config.captionBottomOffsetDp} dp above viewport floor",
                    badgeText = "${config.captionBottomOffsetDp}",
                    value = config.captionBottomOffsetDp.toFloat(),
                    range = 0f..64f,
                    accent = accent,
                    onValueChange = { v -> store.updateCinema { it.copy(captionBottomOffsetDp = v.roundToInt()) } }
                )
            }
        }
    }
}

@Composable
private fun LiveCaptionPreviewCard(config: CinemaConsoleConfig) {
    val fontFamily = when (config.captionTypeface) {
        CaptionTypeface.ROUNDED_CLEAN -> FontFamily.SansSerif
        CaptionTypeface.EDITORIAL_SANS -> FontFamily.Default
        CaptionTypeface.CINEMA_SERIF -> FontFamily.Serif
        CaptionTypeface.MONO_TIMECODE -> FontFamily.Monospace
        CaptionTypeface.BOLD_THEATER -> FontFamily.SansSerif
    }
    val weight = if (config.captionTypeface == CaptionTypeface.BOLD_THEATER) FontWeight.ExtraBold else FontWeight.SemiBold
    val shadow = when (config.captionEdgeStyle) {
        CaptionEdgeStyle.NONE -> null
        else -> Shadow(
            color = Color(config.captionEdgeColorHex),
            offset = Offset(config.captionEdgeWidth, config.captionEdgeWidth),
            blurRadius = (config.captionEdgeWidth * 2.5f).coerceAtLeast(1f)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1A1624))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Live Caption Preview", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                "${config.captionTypeface.displayName} · ${config.captionSizeSp.roundToInt()}pt",
                color = Color(0xFFA49BB8),
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF3A5B8C), Color(0xFF6B8FB8), Color(0xFF202A3A))
                    )
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = config.captionBottomOffsetDp.coerceIn(4, 48).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(config.captionBackdropColorHex).copy(alpha = 0.45f * config.captionOpacity))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Beyond the horizon lies freedom.",
                    style = TextStyle(
                        color = Color(config.captionTextColorHex).copy(alpha = config.captionOpacity),
                        fontFamily = fontFamily,
                        fontWeight = weight,
                        fontSize = config.captionSizeSp.sp,
                        shadow = shadow
                    )
                )
            }
        }
    }
}

@Composable
private fun CinemaSuperScaleContent(
    config: CinemaConsoleConfig,
    store: KestrelStudioConfigStore,
    accent: Color,
    onAccent: Color
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionCaption("KESTREL SUPERSCALE ENGINE")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard(modifier = Modifier.padding(0.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (config.superScalePackInstalled) Icons.Outlined.Check else Icons.Outlined.Download,
                                contentDescription = null,
                                tint = accent
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kestrel SuperScale Shaders", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                if (config.superScalePackInstalled) {
                                    "Real-time OpenGL ES 3.0 line reconstruction shaders active"
                                } else {
                                    "Activate built-in GLSL real-time upscaling & edge reconstruction"
                                },
                                color = Color(0xFFA49BB8),
                                fontSize = 12.sp
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val next = !config.superScalePackInstalled
                            store.updateCinema {
                                it.copy(
                                    superScalePackInstalled = next,
                                    shaderPipelineMode = if (next && it.shaderPipelineMode == SuperScalePipelineMode.BYPASS_RAW) {
                                        SuperScalePipelineMode.LINE_CRISP_A
                                    } else {
                                        it.shaderPipelineMode
                                    }
                                )
                            }
                            Toast.makeText(
                                context,
                                if (next) "Kestrel SuperScale shaders activated" else "SuperScale shaders deactivated",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text(
                            if (config.superScalePackInstalled) "Shaders Ready (Tap to Toggle)" else "Activate Shaders Now",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            StudioSectionCaption("HARDWARE GPU TIER")
            Spacer(Modifier.height(6.dp))
            StudioSegmentedPair(
                leftLabel = GpuPerformanceTier.BALANCED_MOBILE.displayName,
                rightLabel = GpuPerformanceTier.FLAGSHIP_GPU.displayName,
                leftSelected = config.gpuTierProfile == GpuPerformanceTier.BALANCED_MOBILE,
                accent = accent,
                onSelectLeft = { store.updateCinema { it.copy(gpuTierProfile = GpuPerformanceTier.BALANCED_MOBILE) } },
                onSelectRight = { store.updateCinema { it.copy(gpuTierProfile = GpuPerformanceTier.FLAGSHIP_GPU) } }
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1D1829))
                    .padding(12.dp)
            ) {
                Text(config.gpuTierProfile.summary, color = Color(0xFFA49BB8), fontSize = 12.sp)
            }
        }

        item {
            StudioSectionCaption("SHADER PIPELINE MODE")
            Spacer(Modifier.height(6.dp))
            val bypass = SuperScalePipelineMode.BYPASS_RAW
            val bypassSelected = config.shaderPipelineMode == bypass
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (bypassSelected) accent.copy(alpha = 0.2f) else Color(0xFF1D1829))
                    .border(
                        width = if (bypassSelected) 1.5.dp else 1.dp,
                        color = if (bypassSelected) accent else Color.White.copy(alpha = 0.07f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable { store.updateCinema { it.copy(shaderPipelineMode = bypass) } }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(bypass.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Text(bypass.summary, color = Color(0xFFA49BB8), fontSize = 12.sp)
                }
                if (bypassSelected) {
                    Icon(Icons.Outlined.Check, null, tint = accent)
                }
            }

            Spacer(Modifier.height(10.dp))
            val modes = SuperScalePipelineMode.entries.filterNot { it == bypass }
            modes.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { mode ->
                        val active = config.shaderPipelineMode == mode
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) accent.copy(alpha = 0.22f) else Color(0xFF1D1829))
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) accent else Color.White.copy(alpha = 0.07f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    store.updateCinema {
                                        it.copy(superScalePackInstalled = true, shaderPipelineMode = mode)
                                    }
                                }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(mode.displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(mode.summary, color = Color(0xFFA49BB8), fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }

        item {
            StudioSectionCaption("TONE GRADING PALETTE")
            Spacer(Modifier.height(6.dp))
            CinemaTonePalette.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { palette ->
                        val active = config.tonePalette == palette
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) accent.copy(alpha = 0.22f) else Color(0xFF1D1829))
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) accent else Color.White.copy(alpha = 0.07f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { store.updateCinema { it.copy(tonePalette = palette) } }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(34.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Color(palette.swatchA)))
                                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Color(palette.swatchB)))
                                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Color(palette.swatchC)))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(palette.displayName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                if (active) {
                                    Icon(Icons.Outlined.Check, null, tint = accent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaPipelineHardwareContent(
    config: CinemaConsoleConfig,
    store: KestrelStudioConfigStore,
    accent: Color,
    onOpenDialog: (CinemaDialogKind) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StudioSectionCaption("HARDWARE & DRIVERS")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.Memory,
                    title = "Decode Strategy",
                    subtitle = "${config.decodeStrategy.displayName} (${config.decodeStrategy.badge})",
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.DECODE_STRATEGY) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.Videocam,
                    title = "Frame Compositor",
                    subtitle = config.frameCompositor.summary,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.FRAME_COMPOSITOR) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.GraphicEq,
                    title = "Sound Output Route",
                    subtitle = config.audioOutputRoute.summary,
                    accent = accent,
                    onClick = { onOpenDialog(CinemaDialogKind.AUDIO_DRIVER) }
                )
            }
        }

        item {
            StudioSectionCaption("SYSTEM & INTEGRATIONS")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioSwitchTile(
                    icon = Icons.Outlined.PhotoCamera,
                    title = "Capture Exit Frame",
                    subtitle = "Save a local snapshot of the last watched video frame",
                    checked = config.captureExitFrame,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(captureExitFrame = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioSwitchTile(
                    icon = Icons.Outlined.Bluetooth,
                    title = "Headset & Lockscreen Link",
                    subtitle = "Publish Media3 session for Bluetooth & lockscreen controls",
                    checked = config.headsetMediaSession,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(headsetMediaSession = v) } }
                )
            }
        }

        item {
            StudioSectionCaption("LAB ENGINE TUNING")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioSwitchTile(
                    icon = Icons.Outlined.Science,
                    title = "Unlock Lab Directives",
                    subtitle = "Enable custom decoder & pipeline key=value parameters",
                    checked = config.labTuningUnlocked,
                    accent = accent,
                    onCheckedChange = { v -> store.updateCinema { it.copy(labTuningUnlocked = v) } }
                )
                if (!config.labTuningUnlocked) {
                    Text(
                        "Lab directives are paused. Enable Unlock Lab Directives to customize pipeline rules.",
                        color = Color(0xFFA49BB8),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Custom Pipeline Directives", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        OutlinedTextField(
                            value = config.customPipelineDirectives,
                            onValueChange = { txt -> store.updateCinema { it.copy(customPipelineDirectives = txt) } },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.5.sp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                            )
                        )
                        Text(
                            "Supported keys: joining-time-ms, async-queueing, float-audio, ffmpeg-prefer",
                            color = Color(0xFFA49BB8),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================================
// CINEMA CONSOLE CUSTOM DIALOGS (With Live Previews)
// =============================================================================================

@Composable
private fun OverlaySkinPreviewDialog(
    current: CinemaOverlaySkin,
    accent: Color,
    onAccent: Color,
    onSelect: (CinemaOverlaySkin) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Overlay Skin",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Live Preview", color = Color(0xFFA49BB8), fontSize = 12.sp)
                    Text(current.displayName, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Live Mini Cinema Player Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF335B8C), Color(0xFF5D89BA), Color(0xFF1E293B)))
                        )
                        .padding(10.dp)
                ) {
                    val skinAccent = Color(current.accentHex)
                    Row(
                        modifier = Modifier.align(Alignment.TopStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("←  Episode 01 · Kestrel", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) { Text("↺", color = Color.White, fontSize = 13.sp) }
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(skinAccent),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Outlined.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(22.dp)) }
                        Box(
                            modifier = Modifier.size(30.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) { Text("↻", color = Color.White, fontSize = 13.sp) }
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (current == CinemaOverlaySkin.CRYSTAL_GLASS) 7.dp else 4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .fillMaxHeight()
                                    .background(skinAccent)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("06:24", color = Color.White, fontSize = 9.sp)
                            Text("24:00", color = Color.White.copy(alpha = 0.8f), fontSize = 9.sp)
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF231E30))
                ) {
                    CinemaOverlaySkin.entries.forEachIndexed { idx, skin ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(skin) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(Color(skin.accentHex)))
                                Text(skin.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                            RadioButton(
                                selected = current == skin,
                                onClick = { onSelect(skin) },
                                colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color(0xFF7E7494))
                            )
                        }
                        if (idx < CinemaOverlaySkin.entries.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SkinBlueprintVaultDialog(
    config: CinemaConsoleConfig,
    store: KestrelStudioConfigStore,
    accent: Color,
    onAccent: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var jsonInput by remember {
        mutableStateOf(
            store.exportSkinBlueprintJson(
                CinemaSkinBlueprint(
                    id = "obsidian_ember",
                    name = "Obsidian Ember",
                    author = "Kestrel Lab",
                    accentHex = 0xFFFF7A59L,
                    panelHex = 0xCC16121EL,
                    cornerRadiusDp = 20,
                    scrimAlpha = 0.55f
                )
            )
        )
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Skin Blueprint Vault", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Import or export JSON overlay skin blueprints.",
                    color = Color(0xFFA49BB8),
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 6,
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            store.importSkinBlueprintJson(jsonInput)
                                .onSuccess { bp ->
                                    Toast.makeText(context, "Activated blueprint: ${bp.name}", Toast.LENGTH_SHORT).show()
                                }
                                .onFailure {
                                    Toast.makeText(context, "Invalid blueprint JSON", Toast.LENGTH_SHORT).show()
                                }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Import & Apply", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(jsonInput))
                            Toast.makeText(context, "Blueprint JSON copied", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B253A), contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy JSON", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                    }
                }
                if (config.importedBlueprints.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        config.importedBlueprints.forEach { bp ->
                            val isActive = config.activeBlueprintId == bp.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) accent.copy(alpha = 0.2f) else Color(0xFF241E33))
                                    .clickable { store.updateCinema { it.copy(activeBlueprintId = bp.id) } }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(Color(bp.accentHex)))
                                    Text(bp.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Text(
                                    "Remove",
                                    color = Color(0xFFF87171),
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        store.updateCinema { cur ->
                                            cur.copy(
                                                importedBlueprints = cur.importedBlueprints.filterNot { it.id == bp.id },
                                                activeBlueprintId = if (cur.activeBlueprintId == bp.id) null else cur.activeBlueprintId
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B253A), contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun GestureMeterPreviewDialog(
    current: GestureMeterSkin,
    accent: Color,
    onAccent: Color,
    onSelect: (GestureMeterSkin) -> Unit,
    onDismiss: () -> Unit
) {
    var previewVolume by remember { mutableStateOf(true) }
    var testLevel by remember { mutableFloatStateOf(0.45f) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Gesture Meter Skin",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(current.displayName, color = Color.White, fontWeight = FontWeight.SemiBold)
                    StudioSegmentedPair(
                        leftLabel = "Audio",
                        rightLabel = "Light",
                        leftSelected = previewVolume,
                        accent = accent,
                        onSelectLeft = { previewVolume = true },
                        onSelectRight = { previewVolume = false },
                        modifier = Modifier.width(136.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF3E6396), Color(0xFF6B8FB8), Color(0xFF1E293B)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = if (previewVolume) Icons.Outlined.VolumeUp else Icons.Outlined.WbSunny
                    when (current) {
                        GestureMeterSkin.KESTREL_CAPSULE -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .clip(CircleShape)
                                    .background(Color(0xCC241C32))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f))
                                ) {
                                    Box(Modifier.fillMaxWidth(testLevel).fillMaxHeight().background(accent))
                                }
                            }
                        }
                        GestureMeterSkin.GLASS_PILL -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(0.70f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.25f))
                                ) {
                                    Box(Modifier.fillMaxWidth(testLevel).fillMaxHeight().background(Color.White))
                                }
                                Text("${(testLevel * 100).roundToInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        GestureMeterSkin.WHISPER_BAR -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(0.65f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.3f))
                                ) {
                                    Box(Modifier.fillMaxWidth(testLevel).fillMaxHeight().background(accent))
                                }
                            }
                        }
                    }
                }

                Slider(
                    value = testLevel,
                    onValueChange = { testLevel = it },
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                )

                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF231E30))
                ) {
                    GestureMeterSkin.entries.forEachIndexed { idx, skin ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(skin) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(skin.displayName, color = Color.White, fontSize = 14.sp)
                            RadioButton(
                                selected = current == skin,
                                onClick = { onSelect(skin) },
                                colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color(0xFF7E7494))
                            )
                        }
                        if (idx < GestureMeterSkin.entries.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TimelineRailStyleDialog(
    current: TimelineRailStyle,
    accent: Color,
    onAccent: Color,
    onSelect: (TimelineRailStyle) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.90f).clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    "Timeline Rail Style",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                TimelineRailStyle.entries.forEach { style ->
                    val selected = current == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) accent.copy(alpha = 0.14f) else Color(0xFF231E30))
                            .clickable { onSelect(style) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(style.displayName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
                                val cy = size.height / 2f
                                val activeW = size.width * 0.48f
                                when (style) {
                                    TimelineRailStyle.PULSE_WAVE -> {
                                        val path = Path()
                                        var x = 0f
                                        path.moveTo(0f, cy)
                                        while (x <= activeW) {
                                            val y = cy + sin((x / 22f) * PI).toFloat() * 4.dp.toPx()
                                            path.lineTo(x, y)
                                            x += 4f
                                        }
                                        drawLine(Color.White.copy(alpha = 0.22f), Offset(activeW, cy), Offset(size.width, cy), 3.dp.toPx(), StrokeCap.Round)
                                        drawPath(path, accent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                                        drawCircle(accent, 5.dp.toPx(), Offset(activeW, cy))
                                    }
                                    TimelineRailStyle.MATERIAL_TRACK -> {
                                        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, cy), Offset(size.width, cy), 5.dp.toPx(), StrokeCap.Round)
                                        drawLine(accent, Offset(0f, cy), Offset(activeW, cy), 5.dp.toPx(), StrokeCap.Round)
                                        drawRoundRect(accent, Offset(activeW - 2.dp.toPx(), cy - 7.dp.toPx()), Size(4.dp.toPx(), 14.dp.toPx()), CornerRadius(2.dp.toPx()))
                                    }
                                    TimelineRailStyle.CAPSULE_RAIL -> {
                                        drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(0f, cy - 4.5.dp.toPx()), Size(size.width, 9.dp.toPx()), CornerRadius(5.dp.toPx()))
                                        drawRoundRect(accent, Offset(0f, cy - 4.5.dp.toPx()), Size(activeW, 9.dp.toPx()), CornerRadius(5.dp.toPx()))
                                    }
                                    TimelineRailStyle.HAIRLINE_GLOW -> {
                                        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, cy), Offset(size.width, cy), 2.dp.toPx(), StrokeCap.Round)
                                        drawLine(Color.White, Offset(0f, cy), Offset(activeW, cy), 2.5.dp.toPx(), StrokeCap.Round)
                                        drawCircle(Color.White, 4.dp.toPx(), Offset(activeW, cy))
                                    }
                                }
                            }
                        }
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(style) },
                            colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color(0xFF7E7494))
                        )
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("DONE", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TouchZonePartitionDialog(
    config: CinemaConsoleConfig,
    accent: Color,
    onAccent: Color,
    onSave: (Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var lum by remember(config) { mutableIntStateOf(config.luminanceZonePercent) }
    var top by remember(config) { mutableIntStateOf(config.topChromeZonePercent) }
    var vol by remember(config) { mutableIntStateOf(config.acousticZonePercent) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Touch Zone Partition",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        "Reset Default",
                        color = accent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            lum = 35
                            top = 30
                            vol = 35
                        }
                    )
                }

                // Live 3-Zone Visual Split Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF283952))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(lum.coerceAtLeast(10).toFloat())
                            .fillMaxHeight()
                            .background(Color(0x55FBBF24)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Luminance\n$lum%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    Box(
                        modifier = Modifier
                            .weight((100 - lum - vol).coerceAtLeast(10).toFloat())
                            .fillMaxHeight()
                            .background(Color(0x558B5CF6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Top Chrome\n$top%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    Box(
                        modifier = Modifier
                            .weight(vol.coerceAtLeast(10).toFloat())
                            .fillMaxHeight()
                            .background(Color(0x5538BDF8)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Acoustic\n$vol%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }

                ZoneSliderLine("Luminance Zone", lum, Color(0xFFFBBF24), 15..45) { lum = it }
                ZoneSliderLine("Top Chrome Zone", top, accent, 10..40) { top = it }
                ZoneSliderLine("Acoustic Zone", vol, Color(0xFF38BDF8), 15..45) { vol = it }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF272234))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) { Text("Cancel", color = Color.White, fontWeight = FontWeight.SemiBold) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent)
                            .clickable { onSave(lum, top, vol) },
                        contentAlignment = Alignment.Center
                    ) { Text("Save", color = onAccent, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun ZoneSliderLine(
    label: String,
    percent: Int,
    tint: Color,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("$percent%", color = tint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = percent.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint)
        )
    }
}

@Composable
private fun CaptionColorSwatchDialog(
    title: String,
    currentHex: Long,
    accent: Color,
    onAccent: Color,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val swatches = listOf(
        "Pure White" to 0xFFFFFFFFL,
        "Warm Yellow" to 0xFFFDE047L,
        "Sky Cyan" to 0xFF38BDF8L,
        "Mint Green" to 0xFF4ADE80L,
        "Soft Lilac" to 0xFFD5B5FFL,
        "Coral Rose" to 0xFFFB7185L,
        "Charcoal" to 0xFF1F2937L,
        "Deep Black" to 0xFF000000L
    )
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.90f).clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                swatches.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (name, hex) ->
                            val selected = hex == currentHex
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) accent.copy(alpha = 0.22f) else Color(0xFF251F34))
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) accent else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelect(hex) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                )
                                Text(name, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
