// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatLineSpacing
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.CanvasFlowMode
import com.kestrel.core.preferences.ImageResampleMode
import com.kestrel.core.preferences.IssueRowDensity
import com.kestrel.core.preferences.KestrelStudioConfigStore
import com.kestrel.core.preferences.ProseThemePalette
import com.kestrel.core.preferences.ProseTypeface
import com.kestrel.core.preferences.ReadingAxisDirection
import com.kestrel.core.preferences.ReadingChromeSkin
import com.kestrel.core.preferences.ReadingStudioConfig
import com.kestrel.core.preferences.SpreadPairingMode
import com.kestrel.core.preferences.TouchGridAxis
import com.kestrel.core.preferences.TouchGridMode
import com.kestrel.core.preferences.TouchZoneCommand
import com.kestrel.core.preferences.rememberReadingStudioConfig
import java.util.Locale
import kotlin.math.roundToInt

private enum class ReadingPickerDialog {
    NONE,
    CHROME_SKIN,
    TOUCH_GRID,
    CANVAS_FLOW,
    READING_AXIS,
    SPREAD_PAIRING,
    RESAMPLE_ENGINE,
    ISSUE_ROW_DENSITY,
    PROSE_PALETTE,
    PROSE_TYPEFACE
}

@Composable
fun KestrelReadingStudioPage(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val config = rememberReadingStudioConfig()
    val colors = KestrelTheme.colors
    val accent = Color(0xFFD5B5FF)
    val onAccent = Color(0xFF1C102B)

    var activeDialog by remember { mutableStateOf(ReadingPickerDialog.NONE) }

    // Collapsible sections (Comic Studio & Prose Studio)
    var expandFlowAxis by remember { mutableStateOf(true) }
    var expandOpticsCanvas by remember { mutableStateOf(false) }
    var expandChromeSession by remember { mutableStateOf(false) }
    var expandComicGestures by remember { mutableStateOf(false) }
    var expandProseTypography by remember { mutableStateOf(true) }
    var expandProseDisplay by remember { mutableStateOf(false) }
    var expandProseGestures by remember { mutableStateOf(false) }
    var expandVoiceNarration by remember { mutableStateOf(false) }

    // Real Android TextToSpeech preview engine for Voice Narration test
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. CHROME & TOUCH GRID
        item {
            StudioSectionCaption("CHROME & TOUCH GRID")
            Spacer(Modifier.height(6.dp))
            StudioSurfaceCard {
                StudioNavTile(
                    icon = Icons.Outlined.Palette,
                    title = "Chrome Aesthetic",
                    subtitle = config.chromeSkin.displayName,
                    accent = accent,
                    onClick = { activeDialog = ReadingPickerDialog.CHROME_SKIN }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                StudioNavTile(
                    icon = Icons.Outlined.TouchApp,
                    title = "Touch Grid Mapper",
                    subtitle = if (config.touchGridEnabled) {
                        "Map flip-sheet & scroll-strip touch regions"
                    } else {
                        "Touch grid disabled"
                    },
                    accent = accent,
                    onClick = { activeDialog = ReadingPickerDialog.TOUCH_GRID }
                )
            }
        }

        // 2. COMIC STUDIO (Manga Reader)
        item {
            StudioSectionCaption("COMIC STUDIO")
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioAccordionCard(
                    icon = Icons.Outlined.ViewAgenda,
                    title = "Flow & Axis",
                    subtitle = "${config.canvasFlow.displayName} · ${config.readingAxis.displayName}",
                    expanded = expandFlowAxis,
                    accent = accent,
                    onToggle = { expandFlowAxis = !expandFlowAxis }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.GridView,
                        title = "Canvas Flow",
                        subtitle = config.canvasFlow.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.CANVAS_FLOW }
                    )
                    StudioNavTile(
                        icon = Icons.Outlined.PlayArrow,
                        title = "Reading Axis",
                        subtitle = config.readingAxis.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.READING_AXIS }
                    )
                    StudioNavTile(
                        icon = Icons.Outlined.MenuBook,
                        title = "Spread Pairing",
                        subtitle = config.spreadPairing.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.SPREAD_PAIRING }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.AutoStories,
                        title = "Smart Strip Detection",
                        subtitle = "Automatically switch to vertical flow for long strips",
                        checked = config.smartStripDetection,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(smartStripDetection = v) } }
                    )
                }

                StudioAccordionCard(
                    icon = Icons.Outlined.Image,
                    title = "Optics & Canvas",
                    subtitle = "${config.resampleMode.displayName} · Fit, margins & gaps",
                    expanded = expandOpticsCanvas,
                    accent = accent,
                    onToggle = { expandOpticsCanvas = !expandOpticsCanvas }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.Tune,
                        title = "Resampling Engine",
                        subtitle = config.resampleMode.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.RESAMPLE_ENGINE }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.FitScreen,
                        title = "Fill Viewport Width",
                        subtitle = "Scale sheets edge-to-edge across the viewport",
                        checked = config.fillViewportWidth,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(fillViewportWidth = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.Crop,
                        title = "Trim Outer Margins",
                        subtitle = "Remove white or dark borders around pages",
                        checked = config.trimOuterMargins,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(trimOuterMargins = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.FormatLineSpacing,
                        title = "Sheet Gap Spacing",
                        subtitle = "Endless Roll mode only",
                        checked = config.sheetGapSpacing,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(sheetGapSpacing = v) } }
                    )
                }

                StudioAccordionCard(
                    icon = Icons.Outlined.Visibility,
                    title = "Chrome & Session",
                    subtitle = "Issue density, folio counter & display wake lock",
                    expanded = expandChromeSession,
                    accent = accent,
                    onToggle = { expandChromeSession = !expandChromeSession }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.ViewAgenda,
                        title = "Issue Row Density",
                        subtitle = config.issueRowDensity.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.ISSUE_ROW_DENSITY }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.Visibility,
                        title = "Always Show Page Counter",
                        subtitle = "Keep a compact folio badge visible while reading",
                        checked = config.alwaysShowPageCounter,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(alwaysShowPageCounter = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.MenuBook,
                        title = "Seamless Issue Divider",
                        subtitle = "Display chapter transition card even without page gaps",
                        checked = config.seamlessIssueDivider,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(seamlessIssueDivider = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.Lock,
                        title = "Keep Display Awake",
                        subtitle = "Prevent device screen timeout during reading",
                        checked = config.comicKeepAwake,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicKeepAwake = v) } }
                    )
                }

                StudioAccordionCard(
                    icon = Icons.Outlined.Gesture,
                    title = "Touch & Hardware Keys",
                    subtitle = "Edge pull switch, sheet menu, cruise & volume rocker",
                    expanded = expandComicGestures,
                    accent = accent,
                    onToggle = { expandComicGestures = !expandComicGestures }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.Swipe,
                        title = "Edge Pull Issue Switch",
                        subtitle = "Pull past first or final folio to change chapter",
                        checked = config.edgePullIssueSwitch,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(edgePullIssueSwitch = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.TouchApp,
                        title = "Long-Press Sheet Toolkit",
                        subtitle = "Hold any sheet to reveal quick reader actions",
                        checked = config.longPressSheetMenu,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(longPressSheetMenu = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.PlayArrow,
                        title = "Hands-Free Cruise",
                        subtitle = "Continuously advance folios automatically",
                        checked = config.comicHandsFreeCruise,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicHandsFreeCruise = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.VolumeUp,
                        title = "Volume Rocker Page Turn",
                        subtitle = "Step through folios using hardware volume keys",
                        checked = config.comicRockerPageTurn,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicRockerPageTurn = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.Refresh,
                        title = "Reverse Rocker Direction",
                        subtitle = "Swap volume up and volume down navigation",
                        checked = config.comicReverseRocker,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicReverseRocker = v) } }
                    )
                }
            }
        }

        // 3. PROSE STUDIO (Novel Reader)
        item {
            StudioSectionCaption("PROSE STUDIO")
            Spacer(Modifier.height(6.dp))
            LiveProseCanvasPreview(config = config)
            Spacer(Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioAccordionCard(
                    icon = Icons.Outlined.Palette,
                    title = "Palette & Typography",
                    subtitle = "${config.prosePalette.displayName} · ${config.proseTypeface.displayName} · ${config.proseTypeScalePt.roundToInt()}pt",
                    expanded = expandProseTypography,
                    accent = accent,
                    onToggle = { expandProseTypography = !expandProseTypography }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.Palette,
                        title = "Prose Palette",
                        subtitle = config.prosePalette.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.PROSE_PALETTE }
                    )
                    StudioSliderTile(
                        icon = Icons.Outlined.Opacity,
                        title = "Canvas Backdrop Opacity",
                        valueLabel = "${(config.canvasBackdropOpacity * 100).roundToInt()}%",
                        badgeText = String.format(Locale.US, "%.1f", config.canvasBackdropOpacity),
                        value = config.canvasBackdropOpacity,
                        range = 0.2f..1.0f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(canvasBackdropOpacity = v) } }
                    )
                    StudioNavTile(
                        icon = Icons.Outlined.FontDownload,
                        title = "Prose Typeface",
                        subtitle = config.proseTypeface.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.PROSE_TYPEFACE }
                    )
                    StudioSliderTile(
                        icon = Icons.Outlined.FormatSize,
                        title = "Type Scale",
                        valueLabel = "${config.proseTypeScalePt.roundToInt()} pt",
                        badgeText = "${config.proseTypeScalePt.roundToInt()}",
                        value = config.proseTypeScalePt,
                        range = 12f..32f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseTypeScalePt = v) } }
                    )
                    StudioSliderTile(
                        icon = Icons.Outlined.FormatLineSpacing,
                        title = "Line Leading",
                        valueLabel = String.format(Locale.US, "%.1f", config.proseLineLeading),
                        badgeText = String.format(Locale.US, "%.1f", config.proseLineLeading),
                        value = config.proseLineLeading,
                        range = 1.1f..2.4f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseLineLeading = v) } }
                    )
                    StudioSliderTile(
                        icon = Icons.Outlined.SpaceBar,
                        title = "Character Tracking",
                        valueLabel = String.format(Locale.US, "%.1f", config.proseCharTracking),
                        badgeText = String.format(Locale.US, "%.1f", config.proseCharTracking),
                        value = config.proseCharTracking,
                        range = -1.0f..4.0f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseCharTracking = v) } }
                    )
                    StudioSliderTile(
                        icon = Icons.Outlined.SpaceBar,
                        title = "Word Separation",
                        valueLabel = String.format(Locale.US, "%.1f", config.proseWordSeparation),
                        badgeText = "${config.proseWordSeparation.roundToInt()}",
                        value = config.proseWordSeparation,
                        range = 0f..8f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseWordSeparation = v) } }
                    )
                    StudioSliderTile(
                        icon = Icons.Outlined.FormatLineSpacing,
                        title = "Block Gap Spacing",
                        valueLabel = "${config.proseBlockGapPx.roundToInt()} px",
                        badgeText = "${config.proseBlockGapPx.roundToInt()}",
                        value = config.proseBlockGapPx,
                        range = 0f..40f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseBlockGapPx = v) } }
                    )
                }

                StudioAccordionCard(
                    icon = Icons.Outlined.Book,
                    title = "Reading Mode & Bar",
                    subtitle = "Folio pagination, completion bar & clock strip",
                    expanded = expandProseDisplay,
                    accent = accent,
                    onToggle = { expandProseDisplay = !expandProseDisplay }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.MenuBook,
                        title = "Paginated Folio Mode",
                        subtitle = "Flip book pages horizontally instead of continuous scroll",
                        checked = config.paginatedFolioMode,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(paginatedFolioMode = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.Lock,
                        title = "Keep Display Awake",
                        subtitle = "Prevent screen sleep while reading prose",
                        checked = config.proseKeepAwake,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(proseKeepAwake = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.CenterFocusWeak,
                        title = "Completion Percentage Meter",
                        subtitle = "Show chapter progress percentage in footer bar",
                        checked = config.showCompletionMeter,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(showCompletionMeter = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.BatteryStd,
                        title = "Clock & Battery Strip",
                        subtitle = "Display live battery level and system clock in reader bar",
                        checked = config.showClockAndBattery,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(showClockAndBattery = v) } }
                    )
                }

                StudioAccordionCard(
                    icon = Icons.Outlined.Gesture,
                    title = "Touch & Navigation",
                    subtitle = "Edge tap advance, chapter swipe, rocker & auto-glide",
                    expanded = expandProseGestures,
                    accent = accent,
                    onToggle = { expandProseGestures = !expandProseGestures }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.TouchApp,
                        title = "Edge Tap Advance",
                        subtitle = "Tap top or bottom edges to advance reading position",
                        checked = config.edgeTapScroll,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(edgeTapScroll = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.Swipe,
                        title = "Horizontal Chapter Swipe",
                        subtitle = "Swipe across the viewport to jump chapters",
                        checked = config.horizontalIssueSwipe,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(horizontalIssueSwipe = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.VolumeUp,
                        title = "Volume Rocker Scroll",
                        subtitle = "Scroll paragraphs or flip folios via volume keys",
                        checked = config.proseRockerScroll,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(proseRockerScroll = v) } }
                    )
                    StudioSwitchTile(
                        icon = Icons.Outlined.PlayArrow,
                        title = "Hands-Free Prose Glide",
                        subtitle = "Smoothly advance prose automatically",
                        checked = config.proseHandsFreeGlide,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(proseHandsFreeGlide = v) } }
                    )
                }

                StudioAccordionCard(
                    icon = Icons.Outlined.RecordVoiceOver,
                    title = "Voice Narration (TTS)",
                    subtitle = if (config.voiceNarrationEnabled) "Enabled · ${String.format(Locale.US, "%.1fx", config.voiceNarrationPace)}" else "Disabled",
                    expanded = expandVoiceNarration,
                    accent = accent,
                    onToggle = { expandVoiceNarration = !expandVoiceNarration }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.RecordVoiceOver,
                        title = "Enable Voice Narration",
                        subtitle = "Read prose chapters aloud paragraph-by-paragraph",
                        checked = config.voiceNarrationEnabled,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(voiceNarrationEnabled = v) } }
                    )
                    if (config.voiceNarrationEnabled) {
                        StudioSliderTile(
                            icon = Icons.Outlined.Tune,
                            title = "Narration Pace",
                            valueLabel = String.format(Locale.US, "%.2fx", config.voiceNarrationPace),
                            badgeText = String.format(Locale.US, "%.1fx", config.voiceNarrationPace),
                            value = config.voiceNarrationPace,
                            range = 0.5f..2.0f,
                            accent = accent,
                            onValueChange = { v -> store.updateReading { it.copy(voiceNarrationPace = v) } }
                        )
                        StudioSliderTile(
                            icon = Icons.Outlined.Tune,
                            title = "Voice Pitch",
                            valueLabel = String.format(Locale.US, "%.2f", config.voiceNarrationPitch),
                            badgeText = String.format(Locale.US, "%.1f", config.voiceNarrationPitch),
                            value = config.voiceNarrationPitch,
                            range = 0.6f..1.5f,
                            accent = accent,
                            onValueChange = { v -> store.updateReading { it.copy(voiceNarrationPitch = v) } }
                        )
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Button(
                                onClick = {
                                    if (ttsReady) {
                                        tts.setSpeechRate(config.voiceNarrationPace)
                                        tts.setPitch(config.voiceNarrationPitch)
                                        tts.speak(
                                            "The evening breeze drifted through the lantern courtyard as Kestrel Voice Narration began.",
                                            TextToSpeech.QUEUE_FLUSH,
                                            null,
                                            "kestrel_tts_preview"
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Preview Voice Narration", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Restore Prose Defaults
                StudioSurfaceCard {
                    StudioNavTile(
                        icon = Icons.Outlined.Refresh,
                        title = "Restore Prose Defaults",
                        subtitle = "Reset all Prose Studio styling and gestures",
                        accent = accent,
                        onClick = { store.updateReading { it.resetProseDefaults() } }
                    )
                }
            }
        }
    }

    // =========================================================================
    // DIALOGS
    // =========================================================================

    when (activeDialog) {
        ReadingPickerDialog.CHROME_SKIN -> {
            ChromeAestheticDialog(
                current = config.chromeSkin,
                accent = accent,
                onAccent = onAccent,
                onSelect = { skin -> store.updateReading { it.copy(chromeSkin = skin) } },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.TOUCH_GRID -> {
            TouchGridMapperDialog(
                config = config,
                accent = accent,
                onAccent = onAccent,
                onSave = { updated ->
                    store.updateReading { updated }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.CANVAS_FLOW -> {
            StudioRadioPickerDialog(
                title = "Canvas Flow",
                options = CanvasFlowMode.entries,
                selected = config.canvasFlow,
                labelOf = { it.displayName },
                accent = accent,
                onAccent = onAccent,
                onSelect = { v ->
                    store.updateReading { it.copy(canvasFlow = v) }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.READING_AXIS -> {
            StudioRadioPickerDialog(
                title = "Reading Axis",
                options = ReadingAxisDirection.entries,
                selected = config.readingAxis,
                labelOf = { it.displayName },
                accent = accent,
                onAccent = onAccent,
                onSelect = { v ->
                    store.updateReading { it.copy(readingAxis = v) }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.SPREAD_PAIRING -> {
            StudioRadioPickerDialog(
                title = "Spread Pairing",
                options = SpreadPairingMode.entries,
                selected = config.spreadPairing,
                labelOf = { it.displayName },
                accent = accent,
                onAccent = onAccent,
                onSelect = { v ->
                    store.updateReading { it.copy(spreadPairing = v) }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.RESAMPLE_ENGINE -> {
            StudioRadioPickerDialog(
                title = "Resampling Engine",
                options = ImageResampleMode.entries,
                selected = config.resampleMode,
                labelOf = { it.displayName },
                accent = accent,
                onAccent = onAccent,
                onSelect = { v ->
                    store.updateReading { it.copy(resampleMode = v) }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.ISSUE_ROW_DENSITY -> {
            StudioRadioPickerDialog(
                title = "Issue Row Density",
                options = IssueRowDensity.entries,
                selected = config.issueRowDensity,
                labelOf = { it.displayName },
                accent = accent,
                onAccent = onAccent,
                onSelect = { v ->
                    store.updateReading { it.copy(issueRowDensity = v) }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.PROSE_PALETTE -> {
            StudioRadioPickerDialog(
                title = "Prose Palette",
                options = ProseThemePalette.entries,
                selected = config.prosePalette,
                labelOf = { it.displayName },
                accent = accent,
                onAccent = onAccent,
                onSelect = { v ->
                    store.updateReading { it.copy(prosePalette = v) }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.PROSE_TYPEFACE -> {
            StudioRadioPickerDialog(
                title = "Prose Typeface",
                options = ProseTypeface.entries,
                selected = config.proseTypeface,
                labelOf = { it.displayName },
                accent = accent,
                onAccent = onAccent,
                onSelect = { v ->
                    store.updateReading { it.copy(proseTypeface = v) }
                    activeDialog = ReadingPickerDialog.NONE
                },
                onDismiss = { activeDialog = ReadingPickerDialog.NONE }
            )
        }
        ReadingPickerDialog.NONE -> Unit
    }
}

@Composable
private fun LiveProseCanvasPreview(config: ReadingStudioConfig) {
    val isDark = isSystemInDarkTheme()
    val paletteBg = when (config.prosePalette) {
        ProseThemePalette.FOLLOW_SYSTEM -> if (isDark) Color(0xFF0E0D14) else Color(0xFFF7F5F0)
        else -> Color(config.prosePalette.bgHex)
    }
    val paletteText = when (config.prosePalette) {
        ProseThemePalette.FOLLOW_SYSTEM -> if (isDark) Color(0xFFF3F1FA) else Color(0xFF1A1B20)
        else -> Color(config.prosePalette.textHex)
    }
    val fontFamily = when (config.proseTypeface) {
        ProseTypeface.DEVICE_DEFAULT -> FontFamily.Default
        ProseTypeface.EDITORIAL_SERIF -> FontFamily.Serif
        ProseTypeface.CLEAN_SANS -> FontFamily.SansSerif
        ProseTypeface.STUDIO_MONO -> FontFamily.Monospace
        ProseTypeface.INK_SCRIPT -> FontFamily.Cursive
    }
    val wordPad = " ".repeat(1 + (config.proseWordSeparation / 2.5f).roundToInt().coerceIn(0, 3))
    val p1 = "The wind swept quietly across the lantern-lit courtyard as the final bell echoed through the valley."
        .replace(" ", wordPad)
    val p2 = "He adjusted his coat and stepped forward into the mist."
        .replace(" ", wordPad)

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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Live Prose Canvas", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                "${config.proseTypeface.displayName} · ${config.proseTypeScalePt.roundToInt()}pt",
                color = Color(0xFFA7A0B8),
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black)
                .background(paletteBg.copy(alpha = config.canvasBackdropOpacity.coerceIn(0.2f, 1f)))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(config.proseBlockGapPx.dp.coerceIn(2.dp, 36.dp))) {
                Text(
                    text = p1,
                    color = paletteText,
                    fontFamily = fontFamily,
                    fontSize = config.proseTypeScalePt.sp,
                    lineHeight = (config.proseTypeScalePt * config.proseLineLeading).sp,
                    letterSpacing = config.proseCharTracking.sp
                )
                Text(
                    text = p2,
                    color = paletteText,
                    fontFamily = fontFamily,
                    fontSize = config.proseTypeScalePt.sp,
                    lineHeight = (config.proseTypeScalePt * config.proseLineLeading).sp,
                    letterSpacing = config.proseCharTracking.sp
                )
            }
        }
    }
}

@Composable
private fun ChromeAestheticDialog(
    current: ReadingChromeSkin,
    accent: Color,
    onAccent: Color,
    onSelect: (ReadingChromeSkin) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Reading Chrome Aesthetic",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Live Preview", color = Color(0xFFA7A0B8), fontSize = 12.sp)
                    Text(current.displayName, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Live Comic Chrome Preview Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0A0910))
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
                        .padding(10.dp)
                ) {
                    // Mock comic folio sheet in center
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(120.dp)
                            .fillMaxHeight(0.86f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFE8EAF0))
                            .padding(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.55f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1E263B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("COMIC FOLIO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Top chrome bar styled by selected skin
                    if (current == ReadingChromeSkin.FROST_GLASS) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("←  Kestrel Issue · Ch. 139", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Outlined.Settings, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text("6 / 24", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Folio 6", color = Color.White, fontSize = 9.sp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.32f)
                                        .fillMaxHeight()
                                        .background(Color.White)
                                )
                            }
                            Text("24 folios", color = Color.White.copy(alpha = 0.7f), fontSize = 9.sp)
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("←  Kestrel Issue · Ch. 139", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Outlined.Settings, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1F1B2B))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.15f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.35f)
                                        .fillMaxHeight()
                                        .background(accent)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF231E30))
                ) {
                    ReadingChromeSkin.entries.forEachIndexed { idx, skin ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(skin) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skin.displayName, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(skin.summary, color = Color(0xFFA7A0B8), fontSize = 11.sp)
                            }
                            RadioButton(
                                selected = current == skin,
                                onClick = { onSelect(skin) },
                                colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color(0xFF7E7494))
                            )
                        }
                        if (idx < ReadingChromeSkin.entries.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TouchGridMapperDialog(
    config: ReadingStudioConfig,
    accent: Color,
    onAccent: Color,
    onSave: (ReadingStudioConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(config) { mutableStateOf(config) }
    var selectedRegion by remember { mutableIntStateOf(0) }
    val zones = draft.zonesFor(draft.activeGridMode, draft.activeGridAxis)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Touch Grid Mapper",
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
                    Text("Enable Touch Grid", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Switch(
                        checked = draft.touchGridEnabled,
                        onCheckedChange = { draft = draft.copy(touchGridEnabled = it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = onAccent, checkedTrackColor = accent)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioSegmentedPair(
                        leftLabel = TouchGridMode.FLIP_SHEET.displayName,
                        rightLabel = TouchGridMode.SCROLL_STRIP.displayName,
                        leftSelected = draft.activeGridMode == TouchGridMode.FLIP_SHEET,
                        accent = accent,
                        onSelectLeft = { draft = draft.copy(activeGridMode = TouchGridMode.FLIP_SHEET) },
                        onSelectRight = { draft = draft.copy(activeGridMode = TouchGridMode.SCROLL_STRIP) },
                        modifier = Modifier.weight(1f)
                    )
                    StudioSegmentedPair(
                        leftLabel = "Horiz",
                        rightLabel = "Vert",
                        leftSelected = draft.activeGridAxis == TouchGridAxis.HORIZONTAL_SPLIT,
                        accent = accent,
                        onSelectLeft = { draft = draft.copy(activeGridAxis = TouchGridAxis.HORIZONTAL_SPLIT) },
                        onSelectRight = { draft = draft.copy(activeGridAxis = TouchGridAxis.VERTICAL_SPLIT) },
                        modifier = Modifier.weight(0.85f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tap a region to select and assign", color = Color(0xFFA7A0B8), fontSize = 12.sp)
                    Text(
                        "Reset",
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            draft = draft.resetZonesFor(draft.activeGridMode, draft.activeGridAxis)
                        }
                    )
                }

                // Interactive 3-region grid (Horizontal or Vertical split)
                if (draft.activeGridAxis == TouchGridAxis.HORIZONTAL_SPLIT) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        zones.forEachIndexed { idx, cmd ->
                            val isSelected = selectedRegion == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.22f)
                                        else Color(0xFF282336)
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) accent else Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedRegion = idx }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    cmd.displayName,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        zones.forEachIndexed { idx, cmd ->
                            val isSelected = selectedRegion == idx
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.22f)
                                        else Color(0xFF282336)
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) accent else Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedRegion = idx }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    cmd.displayName,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Text(
                    "Region Command (${zones[selectedRegion].displayName})",
                    color = Color(0xFFA7A0B8),
                    fontSize = 12.sp
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TouchZoneCommand.entries.forEach { cmd ->
                        val active = zones[selectedRegion] == cmd
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) accent else Color(0xFF2A2438))
                                .clickable {
                                    draft = draft.withZoneAction(
                                        draft.activeGridMode,
                                        draft.activeGridAxis,
                                        selectedRegion,
                                        cmd
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                cmd.displayName,
                                color = if (active) onAccent else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF272234))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Cancel", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent)
                            .clickable { onSave(draft) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Save", color = onAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// =============================================================================================
// SHARED STUDIO DESIGN SYSTEM COMPONENTS (Used across Reading Studio & Cinema Console)
// =============================================================================================

@Composable
internal fun StudioSectionCaption(text: String) {
    Text(
        text = text,
        color = Color(0xFFA49BB8),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
internal fun StudioSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1D1829))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(20.dp))
    ) {
        content()
    }
}

@Composable
internal fun StudioAccordionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    StudioSurfaceCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = Color(0xFFA49BB8), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                content()
            }
        }
    }
}

@Composable
internal fun StudioNavTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
            Text(subtitle, color = Color(0xFFA49BB8), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF7D7494),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun StudioSwitchTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
            Text(subtitle, color = Color(0xFFA49BB8), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1C102B),
                checkedTrackColor = accent,
                uncheckedThumbColor = Color(0xFFB7AECB),
                uncheckedTrackColor = Color(0xFF332C44)
            )
        )
    }
}

@Composable
internal fun StudioSliderTile(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    badgeText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(valueLabel, color = Color(0xFFA49BB8), fontSize = 12.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(badgeText, color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color(0xFF352E47)
            )
        )
    }
}

@Composable
internal fun StudioSegmentedPair(
    leftLabel: String,
    rightLabel: String,
    leftSelected: Boolean,
    accent: Color,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF272136))
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .background(if (leftSelected) accent else Color.Transparent)
                .clickable(onClick = onSelectLeft)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                leftLabel,
                color = if (leftSelected) Color(0xFF1C102B) else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .background(if (!leftSelected) accent else Color.Transparent)
                .clickable(onClick = onSelectRight)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                rightLabel,
                color = if (!leftSelected) Color(0xFF1C102B) else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun <T> StudioRadioPickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    accent: Color,
    onAccent: Color,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(28.dp)),
            color = Color(0xFF1A1624)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF231E30))
                ) {
                    options.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                labelOf(item),
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            RadioButton(
                                selected = item == selected,
                                onClick = { onSelect(item) },
                                colors = RadioButtonDefaults.colors(selectedColor = accent, unselectedColor = Color(0xFF7E7494))
                            )
                        }
                        if (idx < options.lastIndex) {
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
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
