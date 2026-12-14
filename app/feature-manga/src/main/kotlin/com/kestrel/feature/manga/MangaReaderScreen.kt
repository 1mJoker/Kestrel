// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import kotlin.math.min
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.kestrel.feature.manga.translate.TranslationOverlayView
import com.kestrel.feature.manga.translate.TranslateHttp
import com.kestrel.feature.manga.translate.MangaTranslateSheet
import com.kestrel.feature.manga.translate.MangaTranslateSettings
import com.kestrel.feature.manga.translate.MangaTranslateRuntime
import com.kestrel.feature.manga.translate.MangaTranslatePrefs
import com.kestrel.feature.manga.translate.LocalGgufRuntime
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.outlined.Translate
import android.graphics.PointF
import android.graphics.BitmapFactory
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.kestrel.core.designsystem.EmptyStateView
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.rememberKestrelOriginalImageRequest
import com.kestrel.domain.model.MangaPage
import com.kestrel.domain.model.MangaReaderBackground
import com.kestrel.domain.model.MangaReadingLayout
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MangaReaderScreen(
    onBack: () -> Unit,
    viewModel: MangaReaderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.readerSettings
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var controlsVisible by remember { mutableStateOf(true) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showTranslateSheet by remember { mutableStateOf(false) }
    var translateNonce by remember { mutableIntStateOf(0) }
    val seriesTranslateKey = remember(state.mangaTitle, state.currentChapter?.id) {
        state.mangaTitle.ifBlank { state.currentChapter?.id ?: "global_manga" }
    }
    var translateSettings by remember(seriesTranslateKey) {
        mutableStateOf(
            MangaTranslatePrefs.loadForSeries(context, seriesTranslateKey)
        )
    }

    LaunchedEffect(Unit) {
        MangaTranslatePrefs.configure(context)
        MangaTranslateRuntime.configure(context)
        LocalGgufRuntime.configure(context)
    }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var autoScrolling by remember { mutableStateOf(settings.autoScroll) }

    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(pageCount = { maxOf(1, state.pages.size) })

    LaunchedEffect(settings.autoScroll) {
        autoScrolling = settings.autoScroll
    }

    val currentPageIndex = if (settings.layout == MangaReadingLayout.CONTINUOUS) {
        listState.firstVisibleItemIndex
    } else {
        pagerState.currentPage
    }

    LaunchedEffect(currentPageIndex, state.pages.size, state.currentChapter?.id) {
        if (state.pages.isNotEmpty() && state.currentChapter != null) {
            viewModel.onPageChanged(currentPageIndex)
        }
    }

    // Background prefetch next 2 pages when translation is active (Hikari streaming pattern)
    LaunchedEffect(currentPageIndex, state.pages, translateSettings, translateNonce) {
        if (!translateSettings.enabled || state.pages.isEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            for (offset in 1..2) {
                val nextIdx = currentPageIndex + offset
                val nextPage = state.pages.getOrNull(nextIdx) ?: continue
                val cachedFile = TranslateHttp.fetchPageFile(context, nextPage.imageUrl, nextPage.headers)
                    ?: continue
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(cachedFile.absolutePath, bounds)
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    val pageKey = "${state.currentChapter?.id ?: "ch"}_${nextIdx}_${nextPage.imageUrl}"
                    MangaTranslateRuntime.translatePage(
                        pageKey = pageKey,
                        file = cachedFile,
                        imgW = bounds.outWidth,
                        imgH = bounds.outHeight,
                        st = translateSettings
                    )
                }
            }
        }
    }

    LaunchedEffect(autoScrolling, settings.layout, settings.autoScrollSpeed) {
        val speed = settings.autoScrollSpeed.coerceIn(0.4f, 3.0f)
        while (autoScrolling) {
            if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                delay(28L)
                listState.dispatchRawDelta(5f * speed)
            } else {
                val intervalMs = (2400f / speed).toLong().coerceAtLeast(650L)
                delay(intervalMs)
                if (pagerState.currentPage + 1 < state.pages.size) {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                } else {
                    autoScrolling = false
                    viewModel.updateReaderSettings { it.copy(autoScroll = false) }
                }
            }
        }
    }

    val canvasColor = when (settings.background) {
        MangaReaderBackground.BLACK -> Color.Black
        MangaReaderBackground.DARK_GRAY -> Color(0xFF1D1E24)
        MangaReaderBackground.WHITE -> Color.White
        MangaReaderBackground.SEPIA -> Color(0xFF2B2219)
    }

    val colorFilter = remember(
        settings.grayscale,
        settings.invertColors,
        settings.enhanceColors,
        settings.customBrightness,
        settings.brightnessLevel
    ) {
        val matrix = ColorMatrix()
        if (settings.grayscale) {
            matrix.setToSaturation(0f)
        } else if (settings.enhanceColors) {
            matrix.setToSaturation(1.22f)
        }
        if (settings.invertColors) {
            matrix.timesAssign(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        ColorFilter.colorMatrix(matrix)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasColor)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { controlsVisible = !controlsVisible })
            }
    ) {
        when {
            state.isLoadingPages -> {
                CircularProgressIndicator(
                    color = rememberMangaThemeColors().accent,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            state.pagesError != null || state.pages.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Outlined.ErrorOutline,
                    title = "Failed to load pages",
                    description = state.pagesError ?: "No manga pages were returned by this source.",
                    actionLabel = "Retry",
                    onAction = viewModel::reloadCurrentChapter
                )
            }
            settings.layout == MangaReadingLayout.CONTINUOUS -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                        },
                    verticalArrangement = Arrangement.spacedBy(if (settings.spacedPages) 14.dp else 0.dp)
                ) {
                    itemsIndexed(state.pages, key = { idx, _ -> "${state.currentChapter?.id}_$idx" }) { idx, page ->
                        MangaReaderPageItem(
                            page = page,
                            pageIndex = idx,
                            chapterId = state.currentChapter?.id.orEmpty(),
                            isContinuous = true,
                            fitToWidth = settings.fitToScreenWidth,
                            canvasColor = canvasColor,
                            colorFilter = colorFilter,
                            translateSettings = translateSettings,
                            translateNonce = translateNonce
                        )
                    }
                }
            }
            else -> {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                        }
                ) { pageIdx ->
                    val page = state.pages.getOrNull(pageIdx)
                    if (page != null) {
                        MangaReaderPageItem(
                            page = page,
                            pageIndex = pageIdx,
                            chapterId = state.currentChapter?.id.orEmpty(),
                            isContinuous = false,
                            fitToWidth = settings.fitToScreenWidth,
                            canvasColor = canvasColor,
                            colorFilter = colorFilter,
                            translateSettings = translateSettings,
                            translateNonce = translateNonce
                        )
                    }
                }
            }
        }

        // Top Floating Controls: Back | Chapter Pill | Settings Gear
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(rememberMangaThemeColors().surfaceLow.copy(alpha = 0.92f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    val progressFraction = if (state.pages.isNotEmpty()) {
                        (currentPageIndex + 1).toFloat() / state.pages.size.toFloat()
                    } else 0f

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(rememberMangaThemeColors().surfaceLow.copy(alpha = 0.92f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                            .clickable { showChaptersSheet = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val ringColor = rememberMangaThemeColors().accent
                        Canvas(modifier = Modifier.size(22.dp)) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.18f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                                useCenter = false,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.currentChapter?.name ?: state.mangaTitle.ifBlank { "Chapter" },
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Chapter ${state.currentChapterIndex + 1} of ${maxOf(1, state.chapters.size)}",
                                color = rememberMangaThemeColors().textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Select chapter",
                            tint = rememberMangaThemeColors().textSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (translateSettings.enabled) rememberMangaThemeColors().accent.copy(alpha = 0.22f)
                                else rememberMangaThemeColors().surfaceLow.copy(alpha = 0.92f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (translateSettings.enabled) rememberMangaThemeColors().accent
                                else Color.White.copy(alpha = 0.12f),
                                shape = CircleShape
                            )
                            .clickable { showTranslateSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = "Translate manga",
                            tint = if (translateSettings.enabled) rememberMangaThemeColors().accent else Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (autoScrolling) rememberMangaThemeColors().accent.copy(alpha = 0.22f)
                                else rememberMangaThemeColors().surfaceLow.copy(alpha = 0.92f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (autoScrolling) rememberMangaThemeColors().accent
                                else Color.White.copy(alpha = 0.12f),
                                shape = CircleShape
                            )
                            .clickable { showSettingsSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Reader settings",
                            tint = if (autoScrolling) rememberMangaThemeColors().accent else Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(rememberMangaThemeColors().surfaceLow.copy(alpha = 0.9f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    val pageIndicatorText = buildString {
                        append("Page ${minOf(currentPageIndex + 1, maxOf(1, state.pages.size))} of ${maxOf(1, state.pages.size)}")
                        if (autoScrolling) append("  •  Auto-Scrolling")
                    }
                    Text(
                        text = pageIndicatorText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bottom Floating Scrubber + Chapter Navigation Capsule
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(rememberMangaThemeColors().surfaceLow.copy(alpha = 0.95f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = viewModel::previousChapter,
                    enabled = state.currentChapterIndex > 0
                ) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous chapter", tint = Color.White)
                }

                val maxIdx = maxOf(1, state.pages.size - 1)
                Slider(
                    value = currentPageIndex.toFloat().coerceIn(0f, maxIdx.toFloat()),
                    onValueChange = { target ->
                        val pageIdx = target.toInt().coerceIn(0, maxIdx)
                        scope.launch {
                            if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                                listState.scrollToItem(pageIdx)
                            } else {
                                pagerState.scrollToPage(pageIdx)
                            }
                        }
                    },
                    valueRange = 0f..maxIdx.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = rememberMangaThemeColors().accent,
                        activeTrackColor = rememberMangaThemeColors().accent,
                        inactiveTrackColor = rememberMangaThemeColors().surfaceHigh
                    ),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = viewModel::nextChapter,
                    enabled = state.currentChapterIndex + 1 < state.chapters.size
                ) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next chapter", tint = Color.White)
                }
            }
        }
    }

    if (showChaptersSheet) {
        MangaChaptersBottomSheet(
            chapters = state.chapters,
            currentChapterIndex = state.currentChapterIndex,
            onSelectChapter = { idx ->
                viewModel.selectChapter(idx)
                showChaptersSheet = false
            },
            onDismiss = { showChaptersSheet = false }
        )
    }

    if (showSettingsSheet) {
        MangaReaderSettingsSheet(
            settings = settings,
            pages = state.pages,
            isAutoScrolling = autoScrolling,
            zoomScale = zoomScale,
            translateEnabled = translateSettings.enabled,
            translateSummary = if (translateSettings.enabled) {
                "${translateSettings.orig.label} -> ${translateSettings.target.label} · ${translateSettings.engine.title}"
            } else {
                "Off · Tap to translate pages"
            },
            onOpenTranslate = {
                showSettingsSheet = false
                showTranslateSheet = true
            },
            onToggleAutoScroll = { next ->
                autoScrolling = next
                viewModel.updateReaderSettings { it.copy(autoScroll = next) }
            },
            onZoomScaleChange = { scale ->
                zoomScale = scale.coerceIn(0.75f, 2.2f)
            },
            onUpdateSettings = viewModel::updateReaderSettings,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showTranslateSheet) {
        MangaTranslateSheet(
            settings = translateSettings,
            isNovel = false,
            onUpdateSettings = { updated ->
                translateSettings = updated
                MangaTranslatePrefs.saveForSeries(context, seriesTranslateKey, updated)
                translateNonce++
            },
            onClearCache = {
                MangaTranslateRuntime.clearCache()
                translateNonce++
            },
            onDismiss = { showTranslateSheet = false }
        )
    }
}

@Composable
private fun MangaReaderPageItem(
    page: MangaPage,
    pageIndex: Int,
    chapterId: String,
    isContinuous: Boolean,
    fitToWidth: Boolean,
    canvasColor: Color,
    colorFilter: ColorFilter,
    translateSettings: MangaTranslateSettings,
    translateNonce: Int
) {
    val context = LocalContext.current
    val themeColors = rememberMangaThemeColors()
    var retryNonce by remember(page.imageUrl) { mutableIntStateOf(0) }
    val imageRequest = rememberKestrelOriginalImageRequest(page.imageUrl, page.headers, retryNonce)

    var translatedPage by remember(page.imageUrl, translateSettings, translateNonce) {
        mutableStateOf<MangaTranslateRuntime.TLPage?>(null)
    }
    var pageDims by remember(page.imageUrl) { mutableStateOf(0 to 0) }
    var isTranslating by remember(page.imageUrl, translateSettings, translateNonce) {
        mutableStateOf(false)
    }

    LaunchedEffect(page.imageUrl, translateSettings, translateNonce) {
        if (!translateSettings.enabled) {
            translatedPage = null
            isTranslating = false
            return@LaunchedEffect
        }
        isTranslating = true
        val outcome = withContext(Dispatchers.IO) {
            val file = TranslateHttp.fetchPageFile(context, page.imageUrl, page.headers)
                ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            val pageKey = "${chapterId}_${pageIndex}_${page.imageUrl}"
            val tl = MangaTranslateRuntime.translatePage(
                pageKey = pageKey,
                file = file,
                imgW = bounds.outWidth,
                imgH = bounds.outHeight,
                st = translateSettings
            )
            Triple(bounds.outWidth, bounds.outHeight, tl)
        }
        if (outcome != null) {
            pageDims = outcome.first to outcome.second
            translatedPage = outcome.third
        }
        isTranslating = false
    }

    SubcomposeAsyncImage(
        model = imageRequest,
        contentDescription = "Page ${pageIndex + 1}",
        contentScale = if (isContinuous && fitToWidth) {
            ContentScale.FillWidth
        } else {
            ContentScale.Fit
        },
        colorFilter = colorFilter,
        modifier = if (isContinuous) {
            Modifier.fillMaxWidth()
        } else {
            Modifier.fillMaxSize()
        },
        loading = {
            Box(
                modifier = if (isContinuous) {
                    Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .background(canvasColor)
                } else {
                    Modifier.fillMaxSize().background(canvasColor)
                },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = themeColors.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Loading page ${pageIndex + 1}...",
                        color = themeColors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        },
        error = {
            Box(
                modifier = (if (isContinuous) {
                    Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                } else {
                    Modifier.fillMaxSize()
                })
                    .background(themeColors.surfaceLow)
                    .clickable { retryNonce++ },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Retry page",
                        tint = themeColors.accent,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Page ${pageIndex + 1} failed to load · Tap to retry",
                        color = themeColors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        success = {
            val imageScope = this
            Box(
                modifier = if (isContinuous) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
            ) {
                imageScope.SubcomposeAsyncImageContent(
                    modifier = if (isContinuous) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
                )

                val tl = translatedPage
                val (imgW, imgH) = pageDims
                if (translateSettings.enabled && tl != null && tl.boxes.isNotEmpty() && imgW > 0 && imgH > 0) {
                    AndroidView(
                        factory = { ctx -> TranslationOverlayView(ctx) },
                        update = { overlay ->
                            val fillWidth = isContinuous && fitToWidth
                            overlay.setContent(
                                w = imgW.toFloat(),
                                h = imgH.toFloat(),
                                list = tl.boxes,
                                loc = { ix, iy ->
                                    val vw = overlay.width.toFloat()
                                    val vh = overlay.height.toFloat()
                                    if (vw <= 0f || vh <= 0f) {
                                        null
                                    } else if (fillWidth) {
                                        PointF(ix * vw / imgW.toFloat(), iy * vh / imgH.toFloat())
                                    } else {
                                        val scale = min(vw / imgW.toFloat(), vh / imgH.toFloat())
                                        val dx = (vw - imgW * scale) * 0.5f
                                        val dy = (vh - imgH * scale) * 0.5f
                                        PointF(dx + ix * scale, dy + iy * scale)
                                    }
                                }
                            )
                        },
                        modifier = Modifier.matchParentSize()
                    )
                }

                if (translateSettings.enabled && isTranslating) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(themeColors.surfaceLow.copy(alpha = 0.88f))
                            .border(1.dp, themeColors.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(
                                color = themeColors.accent,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Translating...",
                                color = themeColors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    )
}
