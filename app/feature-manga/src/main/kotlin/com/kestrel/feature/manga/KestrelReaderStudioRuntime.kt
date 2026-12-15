// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.BatteryManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.preferences.CanvasFlowMode
import com.kestrel.core.preferences.ImageResampleMode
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
import com.kestrel.domain.model.MangaControlTheme
import com.kestrel.domain.model.MangaDualPageMode
import com.kestrel.domain.model.MangaImageQuality
import com.kestrel.domain.model.MangaReadingDirection
import com.kestrel.domain.model.MangaReadingLayout
import com.kestrel.domain.model.NovelFontFamily
import com.kestrel.domain.model.NovelReaderTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// =============================================================================================
// 1. ENHANCED COMIC / MANGA READER RUNTIME WRAPPER
// =============================================================================================

@Composable
fun KestrelStudioMangaReaderScreen(
    onBack: () -> Unit,
    viewModel: MangaReaderViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findReaderActivity() }
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val config = rememberReadingStudioConfig()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val store = remember(context) { KestrelStudioConfigStore.get(context) }

    var showToolkitDialog by remember { mutableStateOf(false) }
    var showChromeHint by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    // Synchronize ReadingStudioConfig live into MangaReaderViewModel's MangaReaderSettings
    LaunchedEffect(config, screenWidthDp) {
        viewModel.updateReaderSettings { cur ->
            val mappedDual = when (config.spreadPairing) {
                SpreadPairingMode.SINGLE_FOLIO -> MangaDualPageMode.SINGLE
                SpreadPairingMode.SMART_TABLET_SPREAD -> if (screenWidthDp >= 600) MangaDualPageMode.DUAL else MangaDualPageMode.SINGLE
                SpreadPairingMode.ALWAYS_SPREAD -> MangaDualPageMode.DUAL
            }
            val mappedDirection = when (config.readingAxis) {
                ReadingAxisDirection.BOTTOM_TO_TOP -> MangaReadingDirection.UP
                ReadingAxisDirection.TOP_TO_BOTTOM -> MangaReadingDirection.DOWN
                ReadingAxisDirection.RIGHT_TO_LEFT -> MangaReadingDirection.LEFT
                ReadingAxisDirection.LEFT_TO_RIGHT -> MangaReadingDirection.RIGHT
            }
            val mappedLayout = when (config.canvasFlow) {
                CanvasFlowMode.ENDLESS_ROLL -> MangaReadingLayout.CONTINUOUS
                CanvasFlowMode.FLIP_SHEET -> MangaReadingLayout.PAGED
            }
            val mappedQuality = when (config.resampleMode) {
                ImageResampleMode.PIXEL_CRISP, ImageResampleMode.SMOOTH_FAST -> MangaImageQuality.LOW
                ImageResampleMode.BALANCED_CORE -> MangaImageQuality.MEDIUM
                ImageResampleMode.STUDIO_SHARP -> MangaImageQuality.HIGH
                ImageResampleMode.ULTRA_PRESCALE -> MangaImageQuality.ORIGINAL
            }
            cur.copy(
                layout = mappedLayout,
                direction = mappedDirection,
                dualPageMode = mappedDual,
                autoWebtoonMode = config.smartStripDetection,
                imageFilterQuality = mappedQuality,
                superResolution = config.resampleMode == ImageResampleMode.ULTRA_PRESCALE,
                fitToScreenWidth = config.fillViewportWidth,
                cropBorders = config.trimOuterMargins,
                spacedPages = config.sheetGapSpacing,
                persistentPageIndicator = config.alwaysShowPageCounter,
                alwaysShowChapterTransition = config.seamlessIssueDivider,
                keepScreenOn = config.comicKeepAwake,
                overscroll = config.edgePullIssueSwitch,
                longPressForPageActions = config.longPressSheetMenu,
                autoScroll = config.comicHandsFreeCruise,
                autoScrollSpeed = config.comicCruiseSpeed,
                volumeKeysNavigation = config.comicRockerPageTurn,
                invertVolumeKeys = config.comicReverseRocker,
                controlTheme = if (config.chromeSkin == ReadingChromeSkin.FROST_GLASS) {
                    MangaControlTheme.LAVENDER
                } else {
                    MangaControlTheme.DEFAULT
                }
            )
        }
    }

    // Keep Display Awake flag
    DisposableEffect(activity, config.comicKeepAwake) {
        if (config.comicKeepAwake) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .onPreviewKeyEvent { keyEvent ->
                if (!config.comicRockerPageTurn || keyEvent.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                when (keyEvent.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_VOLUME_UP -> {
                        if (config.comicReverseRocker) viewModel.nextChapter() else viewModel.previousChapter()
                        true
                    }
                    KeyEvent.KEYCODE_VOLUME_DOWN -> {
                        if (config.comicReverseRocker) viewModel.previousChapter() else viewModel.nextChapter()
                        true
                    }
                    else -> false
                }
            }
    ) {
        MangaReaderScreen(onBack = onBack, viewModel = viewModel)

        // Touch Grid Mapper & Long-Press Sheet Toolkit edge hook
        if (config.touchGridEnabled || config.longPressSheetMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(config) {
                        detectTapGestures(
                            onLongPress = {
                                if (config.longPressSheetMenu) {
                                    showToolkitDialog = true
                                }
                            },
                            onDoubleTap = { pos ->
                                if (!config.touchGridEnabled) return@detectTapGestures
                                val mode = if (config.canvasFlow == CanvasFlowMode.ENDLESS_ROLL) {
                                    TouchGridMode.SCROLL_STRIP
                                } else {
                                    TouchGridMode.FLIP_SHEET
                                }
                                val zones = config.zonesFor(mode, config.activeGridAxis)
                                val frac = if (config.activeGridAxis == TouchGridAxis.HORIZONTAL_SPLIT) {
                                    (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                } else {
                                    (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                }
                                val idx = when {
                                    frac < 0.33f -> 0
                                    frac < 0.67f -> 1
                                    else -> 2
                                }
                                when (zones[idx]) {
                                    TouchZoneCommand.NEXT_ISSUE -> viewModel.nextChapter()
                                    TouchZoneCommand.PREV_ISSUE -> viewModel.previousChapter()
                                    TouchZoneCommand.TOGGLE_CHROME -> showChromeHint = !showChromeHint
                                    else -> Unit
                                }
                            }
                        )
                    }
            )
        }

        // Frost Glass Floating Top Pill + Persistent Page Counter
        if (config.chromeSkin == ReadingChromeSkin.FROST_GLASS && showChromeHint) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(CircleShape)
                    .background(Color(0xBB191426))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    uiState.currentChapter?.name ?: uiState.mangaTitle,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (config.alwaysShowPageCounter && uiState.pages.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(
                        if (config.chromeSkin == ReadingChromeSkin.FROST_GLASS) Color(0xAA251E38)
                        else Color(0xBB0D0B14)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${uiState.pages.size} folios · Ch ${uiState.currentChapterIndex + 1}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Long-Press Sheet Toolkit Dialog
        if (showToolkitDialog) {
            Dialog(onDismissRequest = { showToolkitDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A1624)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Sheet Quick Toolkit", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        ToolkitActionRow("Next Issue") {
                            viewModel.nextChapter()
                            showToolkitDialog = false
                        }
                        ToolkitActionRow("Previous Issue") {
                            viewModel.previousChapter()
                            showToolkitDialog = false
                        }
                        ToolkitActionRow(
                            if (config.comicHandsFreeCruise) "Pause Hands-Free Cruise" else "Start Hands-Free Cruise"
                        ) {
                            store.updateReading { it.copy(comicHandsFreeCruise = !it.comicHandsFreeCruise) }
                            showToolkitDialog = false
                        }
                        ToolkitActionRow("Reload Issue Folios") {
                            viewModel.reloadCurrentChapter()
                            showToolkitDialog = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolkitActionRow(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF262036))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

// =============================================================================================
// 2. ENHANCED PROSE / NOVEL READER RUNTIME (100% Workable Typography, Pagination, TTS, Clock/Battery, Gestures)
// =============================================================================================

@Composable
fun KestrelStudioNovelReaderScreen(
    onBack: () -> Unit,
    viewModel: NovelReaderViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findReaderActivity() }
    val config = rememberReadingStudioConfig()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // Sync core fields into NovelReaderViewModel too
    LaunchedEffect(config) {
        viewModel.updateSettings { cur ->
            val mappedTheme = when (config.prosePalette) {
                ProseThemePalette.PARCHMENT_WARM -> NovelReaderTheme.WARM_SEPIA
                ProseThemePalette.OBSIDIAN_NIGHT -> NovelReaderTheme.MIDNIGHT_PURPLE
                else -> NovelReaderTheme.CHARCOAL
            }
            val mappedFont = when (config.proseTypeface) {
                ProseTypeface.EDITORIAL_SERIF -> NovelFontFamily.SERIF
                ProseTypeface.STUDIO_MONO -> NovelFontFamily.MONO
                else -> NovelFontFamily.SANS
            }
            cur.copy(
                fontSizeSp = config.proseTypeScalePt.roundToInt(),
                lineHeightMultiplier = config.proseLineLeading,
                paragraphSpacingDp = config.proseBlockGapPx.roundToInt(),
                theme = mappedTheme,
                fontFamily = mappedFont,
                keepScreenOn = config.proseKeepAwake
            )
        }
    }

    // Keep Display Awake
    DisposableEffect(activity, config.proseKeepAwake) {
        if (config.proseKeepAwake) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val isDark = isSystemInDarkTheme()
    val paletteBg = when (config.prosePalette) {
        ProseThemePalette.FOLLOW_SYSTEM -> if (isDark) Color(0xFF0E0D14) else Color(0xFFF7F5F0)
        else -> Color(config.prosePalette.bgHex)
    }
    val paletteText = when (config.prosePalette) {
        ProseThemePalette.FOLLOW_SYSTEM -> if (isDark) Color(0xFFF3F1FA) else Color(0xFF1A1B20)
        else -> Color(config.prosePalette.textHex)
    }
    val panelColor = when (config.prosePalette) {
        ProseThemePalette.FOLLOW_SYSTEM -> if (isDark) Color(0xFF1A1724) else Color(0xFFE7E2D8)
        else -> Color(config.prosePalette.panelHex)
    }
    val accent = Color(0xFFD5B5FF)
    val fontFamily = when (config.proseTypeface) {
        ProseTypeface.DEVICE_DEFAULT -> FontFamily.Default
        ProseTypeface.EDITORIAL_SERIF -> FontFamily.Serif
        ProseTypeface.CLEAN_SANS -> FontFamily.SansSerif
        ProseTypeface.STUDIO_MONO -> FontFamily.Monospace
        ProseTypeface.INK_SCRIPT -> FontFamily.Cursive
    }

    val rawParagraphs = state.chapterContent?.paragraphs.orEmpty()
    val wordSpacer = " ".repeat(1 + (config.proseWordSeparation / 2.5f).roundToInt().coerceIn(0, 3))
    val formattedParagraphs = remember(rawParagraphs, wordSpacer) {
        if (wordSpacer == " ") rawParagraphs else rawParagraphs.map { it.replace(" ", wordSpacer) }
    }

    // Paginated chunks for Paginated Folio Mode (6 paragraphs per folio page)
    val folioPages = remember(formattedParagraphs, config.proseTypeScalePt) {
        val perPage = when {
            config.proseTypeScalePt >= 24f -> 3
            config.proseTypeScalePt >= 19f -> 5
            else -> 7
        }
        if (formattedParagraphs.isEmpty()) listOf(emptyList()) else formattedParagraphs.chunked(perPage)
    }

    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(pageCount = { folioPages.size.coerceAtLeast(1) })
    var chromeVisible by remember { mutableStateOf(true) }

    // Live Clock & Battery %
    var clockStr by remember { mutableStateOf(currentReaderClock()) }
    var batteryPct by remember { mutableIntStateOf(readDeviceBatteryPercent(context)) }
    LaunchedEffect(config.showClockAndBattery) {
        while (config.showClockAndBattery) {
            clockStr = currentReaderClock()
            batteryPct = readDeviceBatteryPercent(context)
            delay(20_000L)
        }
    }

    // Reading Completion Percentage
    val progressPercent by remember(config.paginatedFolioMode, formattedParagraphs.size, folioPages.size) {
        derivedStateOf {
            if (config.paginatedFolioMode) {
                ((pagerState.currentPage + 1).toFloat() / folioPages.size.coerceAtLeast(1).toFloat() * 100f)
                    .roundToInt().coerceIn(0, 100)
            } else {
                val total = formattedParagraphs.size.coerceAtLeast(1)
                val first = listState.firstVisibleItemIndex + 1
                ((first.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
            }
        }
    }

    // Hands-Free Prose Auto-Glide
    LaunchedEffect(config.proseHandsFreeGlide, config.paginatedFolioMode, state.currentChapter?.id) {
        if (!config.proseHandsFreeGlide) return@LaunchedEffect
        while (config.proseHandsFreeGlide) {
            delay((2200L / config.proseGlideSpeed.coerceIn(0.4f, 3f)).toLong())
            if (config.paginatedFolioMode) {
                if (pagerState.currentPage + 1 < folioPages.size) {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
            } else {
                val nextIdx = (listState.firstVisibleItemIndex + 1).coerceAtMost((formattedParagraphs.size - 1).coerceAtLeast(0))
                listState.animateScrollToItem(nextIdx)
            }
        }
    }

    // Real Android TextToSpeech Voice Narration Engine
    var ttsSpeaking by remember { mutableStateOf(false) }
    var ttsParagraphIndex by remember(state.currentChapter?.id) { mutableIntStateOf(0) }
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

    fun speakParagraphAt(index: Int) {
        if (!ttsReady || rawParagraphs.isEmpty()) return
        val safeIdx = index.coerceIn(0, rawParagraphs.lastIndex)
        ttsParagraphIndex = safeIdx
        tts.setSpeechRate(config.voiceNarrationPace.coerceIn(0.5f, 2.0f))
        tts.setPitch(config.voiceNarrationPitch.coerceIn(0.6f, 1.5f))
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onError(utteranceId: String?) {
                ttsSpeaking = false
            }
            override fun onDone(utteranceId: String?) {
                if (ttsSpeaking && safeIdx + 1 < rawParagraphs.size) {
                    scope.launch {
                        speakParagraphAt(safeIdx + 1)
                        if (!config.paginatedFolioMode) {
                            listState.animateScrollToItem(safeIdx + 1)
                        }
                    }
                } else {
                    ttsSpeaking = false
                }
            }
        })
        tts.speak(rawParagraphs[safeIdx], TextToSpeech.QUEUE_FLUSH, null, "kestrel_para_$safeIdx")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .background(paletteBg.copy(alpha = config.canvasBackdropOpacity.coerceIn(0.2f, 1f)))
            .onPreviewKeyEvent { ev ->
                if (!config.proseRockerScroll || ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_VOLUME_DOWN -> {
                        scope.launch {
                            if (config.paginatedFolioMode) {
                                pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(folioPages.lastIndex))
                            } else {
                                listState.animateScrollToItem((listState.firstVisibleItemIndex + 2).coerceAtMost(formattedParagraphs.lastIndex.coerceAtLeast(0)))
                            }
                        }
                        true
                    }
                    KeyEvent.KEYCODE_VOLUME_UP -> {
                        scope.launch {
                            if (config.paginatedFolioMode) {
                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                            } else {
                                listState.animateScrollToItem((listState.firstVisibleItemIndex - 2).coerceAtLeast(0))
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
            .pointerInput(config.horizontalIssueSwipe, config.paginatedFolioMode) {
                if (!config.horizontalIssueSwipe || config.paginatedFolioMode) return@pointerInput
                var totalDx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDx = 0f },
                    onDragEnd = {
                        if (abs(totalDx) > 120f) {
                            if (totalDx < 0f) viewModel.nextChapter() else viewModel.previousChapter()
                        }
                    },
                    onHorizontalDrag = { _, dragAmount -> totalDx += dragAmount }
                )
            }
            .pointerInput(config.edgeTapScroll, config.paginatedFolioMode, folioPages.size, formattedParagraphs.size) {
                detectTapGestures { offset ->
                    val yFrac = offset.y / size.height.coerceAtLeast(1)
                    if (config.edgeTapScroll && yFrac < 0.28f) {
                        scope.launch {
                            if (config.paginatedFolioMode) {
                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                            } else {
                                listState.animateScrollToItem((listState.firstVisibleItemIndex - 3).coerceAtLeast(0))
                            }
                        }
                    } else if (config.edgeTapScroll && yFrac > 0.72f) {
                        scope.launch {
                            if (config.paginatedFolioMode) {
                                pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(folioPages.lastIndex))
                            } else {
                                listState.animateScrollToItem((listState.firstVisibleItemIndex + 3).coerceAtMost(formattedParagraphs.lastIndex.coerceAtLeast(0)))
                            }
                        }
                    } else {
                        chromeVisible = !chromeVisible
                    }
                }
            }
    ) {
        when {
            state.isLoading -> {
                CircularProgressIndicator(color = accent, modifier = Modifier.align(Alignment.Center))
            }
            state.error != null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(state.error.orEmpty(), color = paletteText, fontSize = 14.sp)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent)
                            .clickable { viewModel.reload() }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Refresh, null, tint = Color(0xFF1C102B), modifier = Modifier.size(16.dp))
                        Text("Retry", color = Color(0xFF1C102B), fontWeight = FontWeight.Bold)
                    }
                }
            }
            config.paginatedFolioMode -> {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                ) { pageIdx ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 22.dp, vertical = 56.dp),
                        verticalArrangement = Arrangement.spacedBy(config.proseBlockGapPx.dp.coerceIn(4.dp, 40.dp))
                    ) {
                        if (pageIdx == 0) {
                            Text(
                                text = state.chapterContent?.chapterTitle ?: state.currentChapter?.name.orEmpty(),
                                color = paletteText,
                                fontFamily = fontFamily,
                                fontSize = (config.proseTypeScalePt + 4f).sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        folioPages[pageIdx].forEach { para ->
                            Text(
                                text = para,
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
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 84.dp, bottom = 96.dp, start = 22.dp, end = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(config.proseBlockGapPx.dp.coerceIn(4.dp, 40.dp))
                ) {
                    item {
                        Text(
                            text = state.chapterContent?.chapterTitle ?: state.currentChapter?.name.orEmpty(),
                            color = paletteText,
                            fontFamily = fontFamily,
                            fontSize = (config.proseTypeScalePt + 5f).sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    itemsIndexed(formattedParagraphs) { idx, para ->
                        val isSpoken = ttsSpeaking && idx == ttsParagraphIndex
                        Text(
                            text = para,
                            color = paletteText,
                            fontFamily = fontFamily,
                            fontSize = config.proseTypeScalePt.sp,
                            lineHeight = (config.proseTypeScalePt * config.proseLineLeading).sp,
                            letterSpacing = config.proseCharTracking.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSpoken) accent.copy(alpha = 0.22f) else Color.Transparent)
                                .padding(if (isSpoken) 6.dp else 0.dp)
                        )
                    }
                }
            }
        }

        // Top Chrome Header
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(panelColor.copy(alpha = 0.94f))
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = paletteText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        state.novelTitle.ifBlank { "Prose Studio" },
                        color = paletteText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        state.currentChapter?.name ?: "",
                        color = paletteText.copy(alpha = 0.7f),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { viewModel.previousChapter() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Prev Chapter", tint = paletteText)
                }
                IconButton(onClick = { viewModel.nextChapter() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next Chapter", tint = paletteText)
                }
            }
        }

        // Voice Narration Floating Transport Bar (when TTS enabled)
        if (config.voiceNarrationEnabled) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 42.dp)
                    .clip(CircleShape)
                    .background(Color(0xEE1A1526))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.RecordVoiceOver, null, tint = accent, modifier = Modifier.size(18.dp))
                IconButton(
                    onClick = {
                        if (ttsSpeaking) {
                            speakParagraphAt((ttsParagraphIndex - 1).coerceAtLeast(0))
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Filled.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = {
                        if (!ttsReady) {
                            Toast.makeText(context, "Voice engine initializing…", Toast.LENGTH_SHORT).show()
                        } else if (ttsSpeaking) {
                            ttsSpeaking = false
                            tts.stop()
                        } else {
                            ttsSpeaking = true
                            speakParagraphAt(ttsParagraphIndex)
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent)
                ) {
                    Icon(
                        imageVector = if (ttsSpeaking) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Toggle Narration",
                        tint = Color(0xFF1C102B),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (ttsSpeaking) {
                            speakParagraphAt(ttsParagraphIndex + 1)
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Filled.SkipNext, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Bottom Reader Status Strip (Completion Percentage + Clock & Battery)
        if (config.showCompletionMeter || config.showClockAndBattery) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(panelColor.copy(alpha = 0.88f))
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (config.showCompletionMeter) {
                    Text(
                        text = if (config.paginatedFolioMode) {
                            "Folio ${pagerState.currentPage + 1}/${folioPages.size} · $progressPercent%"
                        } else {
                            "Progress $progressPercent%"
                        },
                        color = paletteText.copy(alpha = 0.78f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Spacer(Modifier.size(1.dp))
                }
                if (config.showClockAndBattery) {
                    Text(
                        text = "$clockStr  ·  $batteryPct%",
                        color = paletteText.copy(alpha = 0.78f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun Context.findReaderActivity(): Activity? {
    var cur: Context? = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}

private fun currentReaderClock(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun readDeviceBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    return bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
}
