// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext as FilledSkipNext
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.TvModalFocusScope
import com.kestrel.core.designsystem.rememberKestrelTvImageRequest
import com.kestrel.core.designsystem.tvFocusable
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.StreamSource
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * TV Movie & Anime Cinema Player HUD:
 * - Top-left bold Title + S01 E01 • Episode Name subtitle; Top-right crisp 12h clock (e.g. 8:22 PM)
 * - Floating scrub preview thumbnail card with timestamp above scrubber thumb when seeking/focused
 * - Inline floating horizontal episode thumbnail strip right above scrubber when Episodes icon is toggled
 * - Bottom dock in TWO selectable styles via Settings -> App Customize -> "Show Glass Bar in TV Player":
 *   1) Glass Bar (Default, showGlassBar = true): sleek translucent frosted glass container behind scrubber & controls
 *   2) Borderless Minimal (showGlassBar = false): controls float directly over clean bottom vignette
 * - Left circular buttons: Prev, Glowing Play/Pause, Next, Replay 10s
 * - Right circular buttons: CC (Subtitles), Volume/Audio, HD (Quality), Servers, Episodes (or Display/Speed)
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun TvCinemaPlayerHudOverlay(
    visible: Boolean,
    title: String,
    subtitleLabel: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    currentSource: StreamSource,
    allSources: List<StreamSource>,
    playbackSpeed: Float,
    resizeMode: Int,
    audioGainDb: Int,
    hasPrevEpisode: Boolean,
    nextEpisode: Episode?,
    episodes: List<Episode> = emptyList(),
    currentEpisodeId: String? = null,
    fallbackBackdropUrl: String? = null,
    posterHeaders: Map<String, String> = emptyMap(),
    showGlassBar: Boolean = true,
    audioTracks: List<TrackOption>,
    subtitleTracks: List<TrackOption>,
    disableSubtitles: Boolean,
    hasCustomAudioOverride: Boolean,
    activePopup: TvPlayerPopup,
    onChangePopup: (TvPlayerPopup) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onReplay10s: () -> Unit = { onSeekTo((positionMs - 10_000L).coerceAtLeast(0L)) },
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onSelectEpisode: (Episode) -> Unit = {},
    onSelectSource: (StreamSource) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectResizeMode: (Int) -> Unit,
    onChangeAudioGainDb: (Int) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onResetAudioDefault: () -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    formatTimeFn: (Long) -> String,
    videoTracks: List<TrackOption> = emptyList(),
    hasCustomVideoOverride: Boolean = false,
    videoMaxHeightCap: Int = 0,
    onSelectVideoQuality: (TrackOption) -> Unit = {},
    onResetVideoAuto: () -> Unit = {},
    onChangeVideoQualityCap: (Int) -> Unit = {},
    uiScale: Float = 1.0f,
    showOsdClock: Boolean = true,
    showSizeBadges: Boolean = true,
    showAddonLogos: Boolean = true,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = uiScale.coerceIn(0.85f, 1.35f)
    val playPauseFocus = remember { FocusRequester() }
    val episodesFocus = remember { FocusRequester() }
    val episodeStripFirstFocus = remember { FocusRequester() }
    val overlayInitialFocus = remember { FocusRequester() }

    val showInlineEpisodes = activePopup == TvPlayerPopup.EPISODES && episodes.isNotEmpty()
    val isModalPopupOpen = activePopup != TvPlayerPopup.NONE && activePopup != TvPlayerPopup.EPISODES

    var previousPopup by remember { mutableStateOf(TvPlayerPopup.NONE) }
    var seekFocused by remember { mutableStateOf(false) }

    LaunchedEffect(visible, activePopup) {
        if (visible && activePopup == TvPlayerPopup.NONE) {
            delay(60)
            val targetFocus = if (previousPopup == TvPlayerPopup.EPISODES && episodes.isNotEmpty()) {
                episodesFocus
            } else {
                playPauseFocus
            }
            runCatching { targetFocus.requestFocus() }
        } else if (showInlineEpisodes) {
            delay(80)
            runCatching { episodeStripFirstFocus.requestFocus() }
        }
        previousPopup = activePopup
    }

    // Live 12-hour clock (e.g. "8:22 PM") refreshed every 15s while HUD is visible
    var clockNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(visible || showInlineEpisodes) {
        if (visible || showInlineEpisodes) {
            clockNowMs = System.currentTimeMillis()
            while (true) {
                delay(15_000L)
                clockNowMs = System.currentTimeMillis()
            }
        }
    }
    val clockFormat = remember { SimpleDateFormat("h:mm a", Locale.US) }
    val clockText = remember(clockNowMs) { clockFormat.format(Date(clockNowMs)) }

    val textShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.72f),
            offset = Offset(0f, 2f),
            blurRadius = 10f
        )
    }

    val currentEpisode = remember(episodes, currentEpisodeId) {
        episodes.firstOrNull { it.id == currentEpisodeId }
    }
    val previewArtUrl = currentEpisode?.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackBackdropUrl

    Box(modifier = modifier.fillMaxSize()) {
        // Main TV HUD (shown when visible or while inline episode strip is open, hidden behind full modals)
        AnimatedVisibility(
            visible = (visible || showInlineEpisodes) && !isModalPopupOpen,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Soft top vignette for crisp Title & Clock legibility
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                )

                // Soft bottom vignette
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(if (showInlineEpisodes) 320.dp else 240.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                            )
                        )
                )

                // Subtle center buffering spinner
                if (isBuffering) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // TOP BAR: Left Title + S01 E01 • Episode Title | Right Clock (e.g. 8:22 PM)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp, vertical = 26.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = TextStyle(
                                fontSize = (28f * scale.coerceAtMost(1.15f)).sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                shadow = textShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitleLabel.isNullOrBlank()) {
                            Text(
                                text = subtitleLabel,
                                style = TextStyle(
                                    fontSize = (14f * scale.coerceAtMost(1.15f)).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.86f),
                                    shadow = textShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (showOsdClock) {
                        Text(
                            text = clockText,
                            style = TextStyle(
                                fontSize = (18f * scale.coerceAtMost(1.15f)).sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.92f),
                                shadow = textShadow
                            ),
                            modifier = Modifier.padding(start = 24.dp, top = 4.dp)
                        )
                    }
                }

                // BOTTOM STACK: (1) Floating Preview & Inline Episode Strip  +  (2) Glass or Borderless Dock
                val progress = if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            start = if (showGlassBar) 28.dp else 36.dp,
                            end = if (showGlassBar) 28.dp else 36.dp,
                            bottom = if (showGlassBar) 22.dp else 26.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Floating row above scrubber: Scrub Preview Card (left/thumb-aligned) & Inline Episode Strip (right)
                    if (seekFocused || showInlineEpisodes) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            val totalWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                            val previewWidthDp = 188.dp
                            val previewWidthPx = with(LocalDensity.current) { previewWidthDp.toPx() }

                            // Scrub Preview Bubble (shown when scrubber is focused)
                            if (seekFocused) {
                                val targetX = ((totalWidthPx * progress) - (previewWidthPx / 2f))
                                    .coerceIn(0f, (totalWidthPx - previewWidthPx).coerceAtLeast(0f))
                                TvScrubPreviewBubble(
                                    imageUrl = previewArtUrl,
                                    headers = posterHeaders,
                                    timestamp = formatTimeFn(positionMs),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .offset { IntOffset(targetX.roundToInt(), 0) }
                                        .width(previewWidthDp)
                                )
                            }

                            // Inline Floating Episode Thumbnail Strip (shown when Episodes icon is toggled)
                            TvInlineEpisodeStripVisibility(
                                visible = showInlineEpisodes,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .fillMaxWidth(if (seekFocused) 0.56f else 0.58f)
                            ) {
                                TvInlineEpisodeStrip(
                                    episodes = episodes,
                                    currentEpisodeId = currentEpisodeId,
                                    fallbackBackdropUrl = fallbackBackdropUrl,
                                    posterHeaders = posterHeaders,
                                    firstItemFocus = episodeStripFirstFocus,
                                    onSelectEpisode = onSelectEpisode,
                                    onDismiss = {
                                        onChangePopup(TvPlayerPopup.NONE)
                                        onUserInteraction()
                                    },
                                    onUserInteraction = onUserInteraction
                                )
                            }
                        }
                    }

                    // Bottom Scrubber & Circular Icon Controls — Glass Bar (Default) vs Borderless Minimal
                    val dockModifier = if (showGlassBar) {
                        val barShape = RoundedCornerShape(22.dp)
                        Modifier
                            .fillMaxWidth()
                            .clip(barShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xA6222833),
                                        Color(0xCC12161E)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.24f), barShape)
                            .padding(horizontal = 22.dp, vertical = 16.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    }

                    Column(
                        modifier = dockModifier,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // ROW 1: Elapsed Time  —  Scrubber Track + Glowing Thumb  —  Total Duration
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = formatTimeFn(positionMs),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.94f)
                            )

                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .onFocusChanged {
                                        seekFocused = it.isFocused || it.hasFocus
                                        if (seekFocused) onUserInteraction()
                                    }
                                    .tvFocusable(
                                        shape = CircleShape,
                                        focusedScale = 1f,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        onClick = onTogglePlayPause
                                    )
                                    .onPreviewKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown && durationMs > 0L) {
                                            when (ev.key) {
                                                Key.DirectionLeft -> {
                                                    onSeekTo((positionMs - 10_000L).coerceAtLeast(0L))
                                                    onUserInteraction()
                                                    true
                                                }
                                                Key.DirectionRight -> {
                                                    onSeekTo((positionMs + 10_000L).coerceAtMost(durationMs))
                                                    onUserInteraction()
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else {
                                            false
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                val trackHeight = if (seekFocused) 7.dp else 5.dp
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(trackHeight)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.26f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progress)
                                            .height(trackHeight)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }

                                val thumbSize = if (seekFocused) 18.dp else 14.dp
                                val maxOffsetPx = (
                                    constraints.maxWidth - with(LocalDensity.current) { thumbSize.toPx() }
                                ).coerceAtLeast(0f)
                                Box(
                                    modifier = Modifier
                                        .offset { IntOffset((maxOffsetPx * progress).roundToInt(), 0) }
                                        .size(thumbSize)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(
                                            width = if (seekFocused) 2.5.dp else 1.dp,
                                            color = Color.White.copy(alpha = if (seekFocused) 0.95f else 0.55f),
                                            shape = CircleShape
                                        )
                                )
                            }

                            Text(
                                text = formatTimeFn(durationMs),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }

                        // ROW 2: Left Transport Controls  |  Right Utility & Episode Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // LEFT GROUP: Prev | Hero Play/Pause | Next | Replay 10s
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TvCinemaDockIconButton(
                                    icon = Icons.Outlined.SkipPrevious,
                                    contentDescription = "Previous Episode",
                                    scale = scale,
                                    enabled = hasPrevEpisode,
                                    onFocused = onUserInteraction,
                                    onClick = {
                                        if (hasPrevEpisode) {
                                            onPreviousEpisode()
                                            onUserInteraction()
                                        }
                                    }
                                )

                                TvCinemaHeroPlayPauseButton(
                                    isPlaying = isPlaying,
                                    scale = scale,
                                    focusRequester = playPauseFocus,
                                    onFocused = onUserInteraction,
                                    onClick = {
                                        onTogglePlayPause()
                                        onUserInteraction()
                                    }
                                )

                                TvCinemaDockIconButton(
                                    icon = Icons.Outlined.SkipNext,
                                    contentDescription = "Next Episode",
                                    scale = scale,
                                    enabled = nextEpisode != null,
                                    onFocused = onUserInteraction,
                                    onClick = {
                                        if (nextEpisode != null) {
                                            onNextEpisode()
                                            onUserInteraction()
                                        }
                                    }
                                )

                                TvCinemaDockIconButton(
                                    icon = Icons.Outlined.Replay10,
                                    contentDescription = "Replay 10s",
                                    scale = scale,
                                    onFocused = onUserInteraction,
                                    onClick = {
                                        onReplay10s()
                                        onUserInteraction()
                                    }
                                )
                            }

                            // RIGHT GROUP: CC | Audio/Volume | HD Quality | Servers | Episodes (or Display/Speed)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TvCinemaDockIconButton(
                                    icon = Icons.Outlined.ClosedCaption,
                                    contentDescription = "Subtitles",
                                    scale = scale,
                                    active = !disableSubtitles && subtitleTracks.isNotEmpty(),
                                    onFocused = onUserInteraction,
                                    onClick = { onChangePopup(TvPlayerPopup.SUBTITLES) }
                                )

                                TvCinemaDockIconButton(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Audio & Speed",
                                    scale = scale,
                                    onFocused = onUserInteraction,
                                    onClick = { onChangePopup(TvPlayerPopup.AUDIO) }
                                )

                                TvCinemaDockIconButton(
                                    icon = Icons.Outlined.HighQuality,
                                    contentDescription = "Video Quality",
                                    scale = scale,
                                    onFocused = onUserInteraction,
                                    onClick = { onChangePopup(TvPlayerPopup.VIDEO_QUALITY) }
                                )

                                TvCinemaDockIconButton(
                                    icon = Icons.Outlined.Dns,
                                    contentDescription = "Servers",
                                    scale = scale,
                                    onFocused = onUserInteraction,
                                    onClick = { onChangePopup(TvPlayerPopup.QUALITY) }
                                )

                                if (episodes.isNotEmpty()) {
                                    TvCinemaDockIconButton(
                                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                        contentDescription = "Episodes",
                                        scale = scale,
                                        active = showInlineEpisodes,
                                        focusRequester = episodesFocus,
                                        onFocused = onUserInteraction,
                                        onClick = {
                                            onChangePopup(
                                                if (showInlineEpisodes) TvPlayerPopup.NONE else TvPlayerPopup.EPISODES
                                            )
                                        }
                                    )
                                } else {
                                    TvCinemaDockIconButton(
                                        icon = Icons.Outlined.DisplaySettings,
                                        contentDescription = "Display & Speed",
                                        scale = scale,
                                        onFocused = onUserInteraction,
                                        onClick = { onChangePopup(TvPlayerPopup.SPEED) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Dark Frosted Modal Overlays (Audio, Subtitles, Quality, Servers, Display/Speed)
        AnimatedVisibility(
            visible = isModalPopupOpen,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            TvModalFocusScope(
                modifier = Modifier.fillMaxSize(),
                initialFocus = overlayInitialFocus,
                onDismissRequest = { onChangePopup(TvPlayerPopup.NONE) },
                useDialogWindow = false
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xE80A0C12))
                ) {
                    when (activePopup) {
                        TvPlayerPopup.AUDIO -> {
                            TvCinemaAudioOverlay(
                                audioTracks = audioTracks,
                                hasCustomAudioOverride = hasCustomAudioOverride,
                                audioGainDb = audioGainDb,
                                playbackSpeed = playbackSpeed,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onChangeAudioGainDb = {
                                    onChangeAudioGainDb(it)
                                    onUserInteraction()
                                },
                                onSelectSpeed = {
                                    onSelectSpeed(it)
                                    onUserInteraction()
                                },
                                onSelectAudio = {
                                    onSelectAudio(it)
                                    onUserInteraction()
                                },
                                onResetAudioDefault = {
                                    onResetAudioDefault()
                                    onUserInteraction()
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.SUBTITLES -> {
                            TvCinemaSubtitlesOverlay(
                                subtitleTracks = subtitleTracks,
                                disableSubtitles = disableSubtitles,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onDisableSubtitles = {
                                    onDisableSubtitles()
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onSelectSubtitle = {
                                    onSelectSubtitle(it)
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.VIDEO_QUALITY -> {
                            TvCinemaQualityOverlay(
                                videoTracks = videoTracks,
                                hasCustomVideoOverride = hasCustomVideoOverride,
                                maxHeightCap = videoMaxHeightCap,
                                currentSource = currentSource,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onSelectVideoQuality = {
                                    onSelectVideoQuality(it)
                                    onUserInteraction()
                                },
                                onResetVideoAuto = {
                                    onResetVideoAuto()
                                    onUserInteraction()
                                },
                                onChangeCap = {
                                    onChangeVideoQualityCap(it)
                                    onUserInteraction()
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.QUALITY -> {
                            TvCinemaSourcesOverlay(
                                currentSource = currentSource,
                                allSources = allSources,
                                scale = scale,
                                showSizeBadges = showSizeBadges,
                                showAddonLogos = showAddonLogos,
                                initialFocus = overlayInitialFocus,
                                onSelectSource = {
                                    onSelectSource(it)
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.RESIZE, TvPlayerPopup.SPEED, TvPlayerPopup.LANGUAGE -> {
                            TvCinemaDisplayAndSpeedOverlay(
                                resizeMode = resizeMode,
                                playbackSpeed = playbackSpeed,
                                hasPrevEpisode = hasPrevEpisode,
                                nextEpisode = nextEpisode,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onSelectResizeMode = {
                                    onSelectResizeMode(it)
                                    onUserInteraction()
                                },
                                onSelectSpeed = {
                                    onSelectSpeed(it)
                                    onUserInteraction()
                                },
                                onPreviousEpisode = {
                                    onPreviousEpisode()
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onNextEpisode = {
                                    onNextEpisode()
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.NONE, TvPlayerPopup.EPISODES -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun TvScrubPreviewBubble(
    imageUrl: String?,
    headers: Map<String, String>,
    timestamp: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xC2171D26))
            .border(1.dp, Color.White.copy(alpha = 0.30f), shape)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0E1117)),
            contentAlignment = Alignment.Center
        ) {
            val req = rememberKestrelTvImageRequest(
                url = imageUrl,
                headers = headers,
                width = 360,
                height = 202,
                fastScroll = false
            )
            if (req != null) {
                AsyncImage(
                    model = req,
                    contentDescription = "Scrub preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Text(
            text = timestamp,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun TvInlineEpisodeStrip(
    episodes: List<Episode>,
    currentEpisodeId: String?,
    fallbackBackdropUrl: String?,
    posterHeaders: Map<String, String>,
    firstItemFocus: FocusRequester,
    onSelectEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit,
    onUserInteraction: () -> Unit
) {
    val listState = rememberLazyListState()
    val activeIdx = remember(episodes, currentEpisodeId) {
        episodes.indexOfFirst { it.id == currentEpisodeId }.coerceAtLeast(0)
    }
    LaunchedEffect(activeIdx) {
        if (activeIdx > 0) {
            listState.scrollToItem(activeIdx)
        }
    }

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.Back || ev.key == Key.Escape)
                ) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
    ) {
        itemsIndexed(episodes, key = { idx, ep -> "${ep.id}_$idx" }) { idx, ep ->
            val isCurrent = ep.id == currentEpisodeId
            var focused by remember { mutableStateOf(false) }
            val epCode = if (ep.season != null && ep.episodeNumber != null) {
                String.format(Locale.US, "S%02d E%02d", ep.season, ep.episodeNumber)
            } else if (ep.episodeNumber != null) {
                String.format(Locale.US, "E%02d", ep.episodeNumber)
            } else {
                "EP ${idx + 1}"
            }
            val thumbUrl = ep.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackBackdropUrl
            val cardShape = RoundedCornerShape(14.dp)

            Box(
                modifier = Modifier
                    .width(196.dp)
                    .height(108.dp)
                    .onFocusChanged {
                        focused = it.isFocused || it.hasFocus
                        if (focused) onUserInteraction()
                    }
                    .tvFocusable(
                        shape = cardShape,
                        focusedScale = 1.04f,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = if (isCurrent) {
                            Color.White.copy(alpha = 0.72f)
                        } else {
                            Color.White.copy(alpha = 0.22f)
                        },
                        focusedBorderWidth = 2.dp,
                        unfocusedBorderWidth = if (isCurrent) 1.5.dp else 1.dp,
                        focusedBackground = Color(0xFF141922),
                        unfocusedBackground = Color(0xFF10141C),
                        focusRequester = if (idx == activeIdx) firstItemFocus else null,
                        onClick = { onSelectEpisode(ep) }
                    )
            ) {
                val req = rememberKestrelTvImageRequest(
                    url = thumbUrl,
                    headers = posterHeaders,
                    width = 384,
                    height = 216,
                    fastScroll = false
                )
                if (req != null) {
                    AsyncImage(
                        model = req,
                        contentDescription = ep.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom legibility gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.42f to Color.Black.copy(alpha = 0.16f),
                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = epCode,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                        Text(
                            text = ep.name.ifBlank { epCode },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Active playing mini equalizer bars
                    if (isCurrent) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(9.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(13.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvCinemaHeroPlayPauseButton(
    isPlaying: Boolean,
    scale: Float = 1.0f,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val size = (48f * scale.coerceAtMost(1.12f)).dp
    Box(
        modifier = Modifier
            .size(size)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.10f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.72f),
                focusedBorderWidth = 2.dp,
                unfocusedBorderWidth = 1.4.dp,
                focusedBackground = Color.White,
                unfocusedBackground = Color.White.copy(alpha = 0.24f),
                focusRequester = focusRequester,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size((24f * scale.coerceAtMost(1.12f)).dp)
        )
    }
}

@Composable
private fun TvCinemaDockIconButton(
    icon: ImageVector,
    contentDescription: String,
    scale: Float = 1.0f,
    enabled: Boolean = true,
    active: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val btnSize = (42f * scale.coerceAtMost(1.12f)).dp
    Box(
        modifier = Modifier
            .size(btnSize)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.10f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = when {
                    active -> Color.White.copy(alpha = 0.80f)
                    enabled -> Color.White.copy(alpha = 0.34f)
                    else -> Color.White.copy(alpha = 0.14f)
                },
                focusedBorderWidth = 2.dp,
                unfocusedBorderWidth = 1.dp,
                focusedBackground = Color.White,
                unfocusedBackground = when {
                    active -> Color.White.copy(alpha = 0.24f)
                    enabled -> Color.White.copy(alpha = 0.14f)
                    else -> Color.White.copy(alpha = 0.06f)
                },
                focusRequester = focusRequester,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                focused -> Color.Black
                enabled -> Color.White
                else -> Color.White.copy(alpha = 0.38f)
            },
            modifier = Modifier.size((20f * scale.coerceAtMost(1.12f)).dp)
        )
    }
}

@Composable
private fun TvCinemaAudioOverlay(
    audioTracks: List<TrackOption>,
    hasCustomAudioOverride: Boolean,
    audioGainDb: Int,
    playbackSpeed: Float,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onChangeAudioGainDb: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onResetAudioDefault: () -> Unit,
    onClose: () -> Unit
) {
    val speedSteps = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Audio",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(36.dp * scale.coerceAtMost(1.25f))
        ) {
            // Left Column: Audio Tracks list
            LazyColumn(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale),
                contentPadding = PaddingValues(bottom = 16.dp * scale)
            ) {
                item(key = "cinema_audio_default") {
                    TvCinemaTrackCard(
                        title = "Auto (Original Audio)",
                        subtitle = "Default stream audio track",
                        selected = !hasCustomAudioOverride,
                        scale = scale,
                        focusRequester = initialFocus,
                        onClick = onResetAudioDefault
                    )
                }
                itemsIndexed(audioTracks, key = { idx, t -> "aud_${t.id}_$idx" }) { _, track ->
                    val meta = listOfNotNull(
                        track.subLabel?.takeIf { it.isNotBlank() },
                        track.channelTag?.takeIf { it.isNotBlank() }
                    ).joinToString(" | ")
                    TvCinemaTrackCard(
                        title = track.label,
                        subtitle = meta.ifBlank { "Audio Stream" },
                        selected = hasCustomAudioOverride && track.isSelected,
                        scale = scale,
                        onClick = { onSelectAudio(track) }
                    )
                }
            }

            // Right Column: Amplification (PCM), Playback Speed, Reset
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp * scale)
            ) {
                TvCinemaStepperBlock(
                    label = "Amplification (PCM)",
                    valueText = "$audioGainDb dB",
                    helperText = "Range: 0 dB to 10 dB",
                    scale = scale,
                    onDecrement = { onChangeAudioGainDb((audioGainDb - 1).coerceIn(0, 10)) },
                    onIncrement = { onChangeAudioGainDb((audioGainDb + 1).coerceIn(0, 10)) }
                )

                val currentIdx = speedSteps.indexOfFirst { kotlin.math.abs(it - playbackSpeed) < 0.05f }
                    .let { if (it < 0) 2 else it }
                TvCinemaStepperBlock(
                    label = "Playback Speed",
                    valueText = String.format(Locale.US, "%.2fx", playbackSpeed),
                    helperText = "Range: 0.50x to 2.00x",
                    scale = scale,
                    onDecrement = {
                        val prev = speedSteps[(currentIdx - 1).coerceAtLeast(0)]
                        onSelectSpeed(prev)
                    },
                    onIncrement = {
                        val next = speedSteps[(currentIdx + 1).coerceAtMost(speedSteps.lastIndex)]
                        onSelectSpeed(next)
                    }
                )

                var resetFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .onFocusChanged { resetFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(12.dp * scale),
                            focusedScale = 1.03f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedBackground = Color.White,
                            unfocusedBackground = Color.White.copy(alpha = 0.08f),
                            onClick = onResetAudioDefault
                        )
                        .padding(horizontal = 18.dp * scale, vertical = 12.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale)
                ) {
                    Text(
                        text = "Reset Audio Defaults",
                        fontSize = (13f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (resetFocused) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCinemaQualityOverlay(
    videoTracks: List<TrackOption>,
    hasCustomVideoOverride: Boolean,
    maxHeightCap: Int,
    currentSource: StreamSource,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onSelectVideoQuality: (TrackOption) -> Unit,
    onResetVideoAuto: () -> Unit,
    onChangeCap: (Int) -> Unit,
    onClose: () -> Unit
) {
    val capSteps = remember { listOf(0, 360, 480, 720, 1080, 1440, 2160) }
    val capIdx = capSteps.indexOf(maxHeightCap).let { idx ->
        if (idx >= 0) {
            idx
        } else {
            capSteps.indexOfFirst { it >= maxHeightCap }.let { near -> if (near < 0) capSteps.lastIndex else near }
        }
    }
    val capLabel = if (capSteps[capIdx] == 0) "Auto" else "${capSteps[capIdx]}p"
    val playingTrack = videoTracks.firstOrNull { it.isSelected }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quality",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(36.dp * scale.coerceAtMost(1.25f))
        ) {
            // Left Column: Auto + every video resolution exposed by the stream
            LazyColumn(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale),
                contentPadding = PaddingValues(bottom = 16.dp * scale)
            ) {
                item(key = "cinema_quality_auto") {
                    TvCinemaTrackCard(
                        title = "Auto (Adaptive)",
                        subtitle = if (maxHeightCap > 0) "Best quality up to ${maxHeightCap}p" else "Best quality for your connection",
                        selected = !hasCustomVideoOverride,
                        scale = scale,
                        focusRequester = if (!hasCustomVideoOverride || videoTracks.none { it.isSelected }) initialFocus else null,
                        onClick = onResetVideoAuto
                    )
                }
                itemsIndexed(videoTracks, key = { idx, t -> "vid_${t.id}_$idx" }) { _, track ->
                    val selectedManually = hasCustomVideoOverride && track.isSelected
                    TvCinemaTrackCard(
                        title = track.label,
                        subtitle = track.subLabel ?: "Video Stream",
                        selected = selectedManually,
                        scale = scale,
                        focusRequester = if (selectedManually) initialFocus else null,
                        onClick = { onSelectVideoQuality(track) }
                    )
                }
                if (videoTracks.size <= 1) {
                    item(key = "cinema_quality_hint") {
                        Text(
                            text = "This stream offers a single quality. Use Servers to pick another source.",
                            fontSize = (12f * scale).sp,
                            color = Color.White.copy(alpha = 0.56f),
                            modifier = Modifier.padding(horizontal = 18.dp * scale, vertical = 6.dp * scale)
                        )
                    }
                }
            }

            // Right Column: Max Quality cap, Now Playing info, Reset
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp * scale)
            ) {
                TvCinemaStepperBlock(
                    label = "Max Quality",
                    valueText = capLabel,
                    helperText = "Limits adaptive streaming (Auto to 2160p)",
                    scale = scale,
                    onDecrement = { onChangeCap(capSteps[(capIdx - 1).coerceAtLeast(0)]) },
                    onIncrement = { onChangeCap(capSteps[(capIdx + 1).coerceAtMost(capSteps.lastIndex)]) }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp * scale)) {
                    Text(
                        text = "Now Playing",
                        fontSize = (14f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                    Text(
                        text = playingTrack?.label ?: currentSource.qualityLabel.ifBlank { "Unknown" },
                        fontSize = (16f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    val nowMeta = playingTrack?.subLabel
                        ?: currentSource.extractorName.ifBlank { currentSource.providerName }
                    if (nowMeta.isNotBlank()) {
                        Text(
                            text = nowMeta,
                            fontSize = (11f * scale).sp,
                            color = Color.White.copy(alpha = 0.56f)
                        )
                    }
                }

                var resetFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .onFocusChanged { resetFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(12.dp * scale),
                            focusedScale = 1.03f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedBackground = Color.White,
                            unfocusedBackground = Color.White.copy(alpha = 0.08f),
                            onClick = onResetVideoAuto
                        )
                        .padding(horizontal = 18.dp * scale, vertical = 12.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale)
                ) {
                    Text(
                        text = "Reset Quality to Auto",
                        fontSize = (13f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (resetFocused) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCinemaStepperBlock(
    label: String,
    valueText: String,
    helperText: String,
    scale: Float = 1.0f,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp * scale)) {
        Text(
            text = label,
            fontSize = (14f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.90f)
        )
        Text(
            text = valueText,
            fontSize = (16f * scale).sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvCinemaCircleStepButton(
                icon = Icons.Outlined.Remove,
                contentDescription = "Decrease",
                scale = scale,
                onClick = onDecrement
            )
            TvCinemaCircleStepButton(
                icon = Icons.Outlined.Add,
                contentDescription = "Increase",
                scale = scale,
                onClick = onIncrement
            )
        }
        Text(
            text = helperText,
            fontSize = (11f * scale).sp,
            color = Color.White.copy(alpha = 0.56f)
        )
    }
}

@Composable
private fun TvCinemaCircleStepButton(
    icon: ImageVector,
    contentDescription: String,
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .width(46.dp * scale)
            .height(32.dp * scale)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.08f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                focusedBackground = Color.White,
                unfocusedBackground = Color.White.copy(alpha = 0.14f),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size(16.dp * scale)
        )
    }
}

@Composable
private fun TvCinemaTrackCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    scale: Float = 1.0f,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = RoundedCornerShape(14.dp * scale),
                focusedScale = 1.015f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (selected) Color.White.copy(alpha = 0.35f) else Color.Transparent,
                focusedBackground = Color.White,
                unfocusedBackground = if (selected) Color.White.copy(alpha = 0.10f) else Color.Transparent,
                focusRequester = focusRequester,
                onClick = onClick
            )
            .padding(horizontal = 18.dp * scale, vertical = 14.dp * scale),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp * scale)
        ) {
            Text(
                text = title,
                fontSize = (15f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = if (focused) Color.Black else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = (12f * scale).sp,
                    color = if (focused) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = if (focused) Color.Black else Color.White,
                modifier = Modifier.size(18.dp * scale)
            )
        }
    }
}

@Composable
private fun TvCinemaSubtitlesOverlay(
    subtitleTracks: List<TrackOption>,
    disableSubtitles: Boolean,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Subtitles", fontSize = (24f * scale).sp, fontWeight = FontWeight.Bold, color = Color.White)
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth(if (scale > 1.2f) 0.78f else 0.62f)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp * scale),
            contentPadding = PaddingValues(bottom = 16.dp * scale)
        ) {
            item(key = "cinema_sub_off") {
                TvCinemaTrackCard(
                    title = "Off",
                    subtitle = "Hide subtitles",
                    selected = disableSubtitles,
                    scale = scale,
                    focusRequester = initialFocus,
                    onClick = onDisableSubtitles
                )
            }
            itemsIndexed(subtitleTracks, key = { idx, t -> "sub_${t.id}_$idx" }) { _, track ->
                TvCinemaTrackCard(
                    title = track.label,
                    subtitle = track.subLabel ?: "Subtitle Track",
                    selected = !disableSubtitles && track.isSelected,
                    scale = scale,
                    onClick = { onSelectSubtitle(track) }
                )
            }
        }
    }
}

@Composable
private fun TvCinemaSourcesOverlay(
    currentSource: StreamSource,
    allSources: List<StreamSource>,
    scale: Float = 1.0f,
    showSizeBadges: Boolean = true,
    showAddonLogos: Boolean = true,
    initialFocus: FocusRequester,
    onSelectSource: (StreamSource) -> Unit,
    onClose: () -> Unit
) {
    val sourcesList = allSources.ifEmpty { listOf(currentSource) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Servers (${sourcesList.size})",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth(if (scale > 1.2f) 0.86f else 0.72f)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp * scale),
            contentPadding = PaddingValues(bottom = 16.dp * scale)
        ) {
            itemsIndexed(sourcesList, key = { idx, src -> "${src.id}_$idx" }) { idx, src ->
                val selected = src.id == currentSource.id
                val targetFirst = selected || (idx == 0 && sourcesList.none { it.id == currentSource.id })
                val srcTitle = buildList {
                    if (showSizeBadges && src.qualityLabel.isNotBlank()) add(src.qualityLabel)
                    add(src.extractorName.ifBlank { src.providerName })
                }.joinToString(" • ")
                val srcSubtitle = buildList {
                    if (showAddonLogos && src.providerName.isNotBlank()) add(src.providerName)
                    add(src.format.name)
                }.joinToString(" • ")
                TvCinemaTrackCard(
                    title = srcTitle,
                    subtitle = srcSubtitle,
                    selected = selected,
                    scale = scale,
                    focusRequester = if (targetFirst) initialFocus else null,
                    onClick = { onSelectSource(src) }
                )
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun TvCinemaDisplayAndSpeedOverlay(
    resizeMode: Int,
    playbackSpeed: Float,
    hasPrevEpisode: Boolean,
    nextEpisode: Episode?,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onSelectResizeMode: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onClose: () -> Unit
) {
    val modes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit (Original Aspect)",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Fill Screen",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom / Crop"
    )
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Display & Playback",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(32.dp * scale.coerceAtMost(1.25f))
        ) {
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale)
            ) {
                Text(
                    text = "Aspect Ratio",
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.76f)
                )
                modes.forEachIndexed { idx, (mode, label) ->
                    val selected = resizeMode == mode
                    TvCinemaTrackCard(
                        title = label,
                        subtitle = null,
                        selected = selected,
                        scale = scale,
                        focusRequester = if (idx == 0) initialFocus else null,
                        onClick = { onSelectResizeMode(mode) }
                    )
                }

                if (hasPrevEpisode || nextEpisode != null) {
                    Spacer(modifier = Modifier.height(10.dp * scale))
                    Text(
                        text = "Episodes",
                        fontSize = (14f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.76f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp * scale)) {
                        if (hasPrevEpisode) {
                            TvCinemaActionChip(
                                icon = Icons.Outlined.SkipPrevious,
                                label = "Previous",
                                scale = scale,
                                onClick = onPreviousEpisode
                            )
                        }
                        if (nextEpisode != null) {
                            TvCinemaActionChip(
                                icon = Icons.Outlined.SkipNext,
                                label = "Next Episode",
                                scale = scale,
                                onClick = onNextEpisode
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale)
            ) {
                Text(
                    text = "Playback Speed",
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.76f)
                )
                speeds.forEach { spd ->
                    val selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f
                    TvCinemaTrackCard(
                        title = "${spd}x",
                        subtitle = null,
                        selected = selected,
                        scale = scale,
                        onClick = { onSelectSpeed(spd) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCinemaActionChip(
    icon: ImageVector,
    label: String,
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = RoundedCornerShape(12.dp * scale),
                focusedScale = 1.04f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                focusedBackground = Color.White,
                unfocusedBackground = Color.White.copy(alpha = 0.10f),
                onClick = onClick
            )
            .padding(horizontal = 16.dp * scale, vertical = 10.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp * scale)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size(18.dp * scale)
        )
        Text(
            text = label,
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) Color.Black else Color.White
        )
    }
}

@Composable
private fun TvCinemaBackPill(
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.05f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                focusedBackground = Color.White,
                unfocusedBackground = Color.White.copy(alpha = 0.10f),
                onClick = onClick
            )
            .padding(horizontal = 16.dp * scale, vertical = 8.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp * scale)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size(16.dp * scale)
        )
        Text(
            text = "Close",
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) Color.Black else Color.White
        )
    }
}

@Composable
private fun TvCinemaDockEpisodesButton(
    scale: Float = 1.0f,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .height(42.dp * scale)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.08f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                focusedBackground = Color.White,
                unfocusedBackground = Color.White.copy(alpha = 0.12f),
                focusRequester = focusRequester,
                onClick = onClick
            )
            .padding(horizontal = 14.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp * scale)
    ) {
        Icon(
            imageVector = Icons.Outlined.ViewList,
            contentDescription = "Episodes",
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size(18.dp * scale)
        )
        Text(
            text = "Episodes",
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = if (focused) Color.Black else Color.White,
            maxLines = 1
        )
    }
}

/**
 * Top-level wrapper so [AnimatedVisibility] resolves to the scope-less overload
 * (calling it directly inside a Box nested in a Column hits the ColumnScope DslMarker error).
 */
@Composable
private fun TvInlineEpisodeStripVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)) + slideInVertically(tween(160)) { it / 3 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 3 },
        modifier = modifier
    ) {
        content()
    }
}
