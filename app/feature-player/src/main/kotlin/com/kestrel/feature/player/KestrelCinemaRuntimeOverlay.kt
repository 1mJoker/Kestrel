// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.kestrel.core.preferences.CaptionEdgeStyle
import com.kestrel.core.preferences.CaptionTypeface
import com.kestrel.core.preferences.CinemaConsoleConfig
import com.kestrel.core.preferences.CinemaFrameFit
import com.kestrel.core.preferences.CinemaOrientationLock
import com.kestrel.core.preferences.CinemaTonePalette
import com.kestrel.core.preferences.HudControlAction
import com.kestrel.core.preferences.HudDockSlot
import com.kestrel.core.preferences.KestrelStudioConfigStore
import com.kestrel.core.preferences.rememberCinemaConsoleConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Drop-in runtime wrapper around [PlayerScreen] executing all Cinema Console features live:
 *  - External App Handoff
 *  - 5-mode Screen Orientation Lock
 *  - Frame Fit Mode (Contain/Cover/Fill/FitWidth/FitHeight)
 *  - Caption Typography, Edge Style, Colors, Opacity, Safe Margin, Styled Captions & ML Kit Live Translation + Crossfade
 *  - Smart Segment Auto-Skip (OP / ED / Recap / Once Per Session + Undo)
 *  - Press-Hold 2.0x Turbo, Double-Tap Quick Hop, Horizontal Scrub Swipe + Live Scrub Preview, Burst Jump
 *  - SuperScale Tone Grading ColorMatrix RenderEffect (API 31+)
 *  - Media3 MediaSession (Bluetooth headset & lockscreen controls)
 *  - Capture Exit Frame snapshot on player dispose
 */
@OptIn(UnstableApi::class)
@Composable
fun KestrelStudioPlayerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val activity = remember(context) { context.findHostingActivity() }
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val config = rememberCinemaConsoleConfig()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    // 1. External Player Handoff
    var handedOffExternal by remember { mutableStateOf(false) }
    LaunchedEffect(config.handoffExternalApp, uiState.session?.selectedSource?.url) {
        val session = uiState.session ?: return@LaunchedEffect
        if (config.handoffExternalApp && !handedOffExternal) {
            handedOffExternal = true
            val title = session.selectedEpisode?.let { "${session.details.title} - ${it.name}" }
                ?: session.details.title
            KestrelDecoderCompat.openExternalPlayer(context, session.selectedSource, title)
            onBack()
        }
    }
    if (handedOffExternal) return

    // 2. Full 5-Mode Orientation Lock
    DisposableEffect(activity, config.screenLockMode) {
        if (activity != null) {
            activity.requestedOrientation = when (config.screenLockMode) {
                CinemaOrientationLock.SMART_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                CinemaOrientationLock.FULL_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                CinemaOrientationLock.LANDSCAPE_PRIMARY -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                CinemaOrientationLock.LANDSCAPE_FLIPPED -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                CinemaOrientationLock.VERTICAL_LOCK -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Active runtime state discovered from the live PlayerView / ExoPlayer
    var attachedPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var attachedPlayer by remember { mutableStateOf<Player?>(null) }
    var activeTranslatedCue by remember { mutableStateOf("") }
    var turboHeld by remember { mutableStateOf(false) }
    var scrubBannerText by remember { mutableStateOf<String?>(null) }
    var hopBannerText by remember { mutableStateOf<String?>(null) }
    var undoSkipTargetMs by remember { mutableLongStateOf(-1L) }
    var undoSkipLabel by remember { mutableStateOf<String?>(null) }
    val skippedSegmentIds = remember(uiState.session?.selectedEpisode?.id) { mutableSetOf<String>() }

    // Discover active PlayerView once PlayerScreen inflates it
    LaunchedEffect(rootView, uiState.session?.selectedSource?.id) {
        while (true) {
            val pv = findPlayerViewInTree(rootView)
            if (pv != null) {
                attachedPlayerView = pv
                if (pv.player != null) {
                    attachedPlayer = pv.player
                }
            }
            delay(500L)
        }
    }

    // 3. Apply Frame Fit Mode, Tone Grading RenderEffect, and Caption Styling directly onto PlayerView
    LaunchedEffect(
        attachedPlayerView,
        config.frameFitStyle,
        config.tonePalette,
        config.captionTypeface,
        config.captionSizeSp,
        config.captionEdgeStyle,
        config.captionEdgeWidth,
        config.captionTextColorHex,
        config.captionEdgeColorHex,
        config.captionBackdropColorHex,
        config.captionOpacity,
        config.captionBottomOffsetDp,
        config.enhancedStyledCaptions,
        config.liveCaptionTranslate
    ) {
        val pv = attachedPlayerView ?: return@LaunchedEffect
        pv.resizeMode = when (config.frameFitStyle) {
            CinemaFrameFit.LETTERBOX_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            CinemaFrameFit.CINEMA_CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            CinemaFrameFit.STRETCH_FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            CinemaFrameFit.MATCH_WIDTH -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
            CinemaFrameFit.MATCH_HEIGHT -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
        }
        applyTonePaletteRenderEffect(pv, config.tonePalette)
        applyCaptionAppearance(pv, config)
    }

    // 4. Preferred Caption Track Language
    LaunchedEffect(attachedPlayer, config.preferredCaptionLang) {
        val player = attachedPlayer ?: return@LaunchedEffect
        val params = player.trackSelectionParameters.buildUpon()
        if (config.preferredCaptionLang == "none") {
            params.setPreferredTextLanguages()
        } else {
            params.setPreferredTextLanguages(config.preferredCaptionLang)
        }
        player.trackSelectionParameters = params.build()
    }

    // 5. Media3 MediaSession for Bluetooth headsets & lockscreen transport controls
    DisposableEffect(attachedPlayer, config.headsetMediaSession) {
        var session: MediaSession? = null
        val player = attachedPlayer
        if (config.headsetMediaSession && player != null) {
            session = runCatching {
                MediaSession.Builder(context, player)
                    .setId("kestrel_cinema_session_${System.identityHashCode(player)}")
                    .build()
            }.getOrNull()
        }
        onDispose {
            runCatching { session?.release() }
        }
    }

    // 6. Live Caption Localization (ML Kit on-device translation)
    DisposableEffect(attachedPlayer, config.liveCaptionTranslate, config.translateTargetLang) {
        val player = attachedPlayer
        if (!config.liveCaptionTranslate || player == null) {
            activeTranslatedCue = ""
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onCues(cueGroup: CueGroup) {
                    val raw = cueGroup.cues
                        .mapNotNull { it.text?.toString()?.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString("\n")
                    if (raw.isEmpty()) {
                        activeTranslatedCue = ""
                    } else {
                        scope.launch {
                            val translated = translateCaptionLine(raw, config.translateTargetLang)
                            activeTranslatedCue = translated
                        }
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                activeTranslatedCue = ""
            }
        }
    }

    // 7. Smart Segment Auto-Skip (OP / ED / Recap / Bypass Once Per Session)
    LaunchedEffect(
        attachedPlayer,
        uiState.skipSegments,
        config.smartBypassEnabled,
        config.autoBypassOpening,
        config.autoBypassEnding,
        config.autoBypassRecap,
        config.bypassOncePerRun
    ) {
        val player = attachedPlayer ?: return@LaunchedEffect
        if (!config.smartBypassEnabled) return@LaunchedEffect
        while (true) {
            delay(500L)
            val pos = player.currentPosition
            val hit = uiState.skipSegments.firstOrNull { seg ->
                pos in seg.startMs until (seg.endMs - 800L)
            }
            if (hit != null) {
                val shouldAutoSkip = when (hit.type) {
                    SkipSegmentType.INTRO -> config.autoBypassOpening
                    SkipSegmentType.OUTRO, SkipSegmentType.CREDITS -> config.autoBypassEnding
                    SkipSegmentType.RECAP -> config.autoBypassRecap
                }
                val segKey = "${hit.type.name}_${hit.startMs}"
                val alreadySkipped = segKey in skippedSegmentIds
                if (shouldAutoSkip && (!config.bypassOncePerRun || !alreadySkipped)) {
                    skippedSegmentIds.add(segKey)
                    undoSkipTargetMs = pos
                    undoSkipLabel = "Bypassed ${hit.type.defaultLabel}"
                    player.seekTo(hit.endMs)
                    delay(4_000L)
                    undoSkipLabel = null
                }
            }
        }
    }

    // 8. Capture Exit Frame on Dispose
    DisposableEffect(config.captureExitFrame, uiState.session?.details?.id) {
        onDispose {
            if (config.captureExitFrame) {
                val pv = attachedPlayerView
                val mediaId = uiState.session?.details?.id?.ifBlank { "last" } ?: "last"
                if (pv != null) {
                    captureLastFrameSnapshot(context, pv, mediaId)
                }
            }
        }
    }

    val skinAccent = Color(config.resolvedAccentHex())

    Box(modifier = modifier.fillMaxSize()) {
        // Underlying Kestrel Video Player
        PlayerScreen(
            onBack = onBack,
            viewModel = viewModel
        )

        // Subtle Non-Destructive Advanced Gesture Layer (Press-Hold Turbo, Quick Hop Double-Tap, Horizontal Scrub)
        if (config.pressHoldTurbo || config.horizontalScrubSwipe) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 48.dp, vertical = 68.dp)
                    .pointerInput(
                        attachedPlayer,
                        config.pressHoldTurbo,
                        config.quickHopSeconds,
                        config.baseTempo
                    ) {
                        detectTapGestures(
                            onDoubleTap = { offset ->
                                val player = attachedPlayer ?: return@detectTapGestures
                                val deltaMs = config.quickHopSeconds * 1000L
                                val isLeft = offset.x < size.width / 2f
                                val target = if (isLeft) {
                                    (player.currentPosition - deltaMs).coerceAtLeast(0L)
                                } else {
                                    (player.currentPosition + deltaMs).coerceAtMost(player.duration.coerceAtLeast(0L))
                                }
                                player.seekTo(target)
                                hopBannerText = if (isLeft) "-${config.quickHopSeconds}s" else "+${config.quickHopSeconds}s"
                                scope.launch {
                                    delay(900L)
                                    hopBannerText = null
                                }
                            },
                            onPress = {
                                val player = attachedPlayer
                                if (config.pressHoldTurbo && player != null) {
                                    val job = scope.launch {
                                        delay(320L)
                                        turboHeld = true
                                        player.setPlaybackSpeed(2.0f)
                                    }
                                    tryAwaitRelease()
                                    job.cancel()
                                    if (turboHeld) {
                                        turboHeld = false
                                        player.setPlaybackSpeed(uiState.playbackSpeed)
                                    }
                                } else {
                                    tryAwaitRelease()
                                }
                            }
                        )
                    }
                    .pointerInput(attachedPlayer, config.horizontalScrubSwipe, config.liveFrameScrubPreview) {
                        if (!config.horizontalScrubSwipe) return@pointerInput
                        var startPosMs = 0L
                        var accumulatedPx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startPosMs = attachedPlayer?.currentPosition ?: 0L
                                accumulatedPx = 0f
                            },
                            onDragEnd = {
                                val player = attachedPlayer
                                if (player != null && abs(accumulatedPx) > 24f) {
                                    val deltaSec = (accumulatedPx / 18f).toLong()
                                    val target = (startPosMs + deltaSec * 1000L)
                                        .coerceIn(0L, player.duration.coerceAtLeast(0L))
                                    player.seekTo(target)
                                }
                                scrubBannerText = null
                            },
                            onDragCancel = { scrubBannerText = null },
                            onHorizontalDrag = { _, dragAmount ->
                                accumulatedPx += dragAmount
                                if (config.liveFrameScrubPreview && abs(accumulatedPx) > 16f) {
                                    val deltaSec = (accumulatedPx / 18f).toLong()
                                    val sign = if (deltaSec >= 0) "+" else ""
                                    val previewMs = (startPosMs + deltaSec * 1000L).coerceAtLeast(0L)
                                    scrubBannerText = "$sign${deltaSec}s  (${formatTimestampMs(previewMs)})"
                                }
                            }
                        )
                    }
            )
        }

        // Floating HUD Control Strip honoring HUD Control Placement (Burst Jump, Frame Fit, SuperScale, PiP)
        val topExtras = config.controlPlacements.filter {
            it.slot == HudDockSlot.TOP_DOCK &&
                (it.action == HudControlAction.BURST_JUMP ||
                    it.action == HudControlAction.FRAME_FIT ||
                    it.action == HudControlAction.SUPERSCALE_FX ||
                    it.action == HudControlAction.FLOATING_WINDOW)
        }
        val bottomEndExtras = config.controlPlacements.filter {
            it.slot == HudDockSlot.BOTTOM_END &&
                (it.action == HudControlAction.BURST_JUMP ||
                    it.action == HudControlAction.SUPERSCALE_FX)
        }

        if (topExtras.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                topExtras.forEach { item ->
                    CinemaQuickActionPill(
                        action = item.action,
                        config = config,
                        accent = skinAccent,
                        onTrigger = {
                            handleQuickAction(
                                action = item.action,
                                config = config,
                                store = store,
                                player = attachedPlayer,
                                activity = activity,
                                context = context
                            )
                        }
                    )
                }
            }
        }

        if (bottomEndExtras.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 78.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bottomEndExtras.forEach { item ->
                    CinemaQuickActionPill(
                        action = item.action,
                        config = config,
                        accent = skinAccent,
                        onTrigger = {
                            handleQuickAction(
                                action = item.action,
                                config = config,
                                store = store,
                                player = attachedPlayer,
                                activity = activity,
                                context = context
                            )
                        }
                    )
                }
            }
        }

        // Turbo 2.0x Hold Badge
        AnimatedVisibility(
            visible = turboHeld,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xDD171324))
                    .border(1.dp, skinAccent, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.FastForward, null, tint = skinAccent, modifier = Modifier.size(16.dp))
                Text("2.0x Turbo", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        }

        // Live Scrub / Quick Hop Preview Pill
        val activeToast = scrubBannerText ?: hopBannerText
        AnimatedVisibility(
            visible = activeToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xDD151120))
                    .border(1.dp, skinAccent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(activeToast.orEmpty(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }

        // Auto-Bypass Undo Pill
        AnimatedVisibility(
            visible = undoSkipLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 84.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xDD171324))
                    .border(1.dp, skinAccent, CircleShape)
                    .clickable {
                        if (undoSkipTargetMs >= 0L) {
                            attachedPlayer?.seekTo(undoSkipTargetMs)
                        }
                        undoSkipLabel = null
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(undoSkipLabel.orEmpty(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("Undo", color = skinAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Live ML Kit Translated Caption Renderer (honors Caption Crossfade + all typography & color tokens)
        if (config.liveCaptionTranslate && activeTranslatedCue.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = config.captionBottomOffsetDp.coerceIn(8, 64).dp)
            ) {
                if (config.captionCrossfade) {
                    AnimatedContent(
                        targetState = activeTranslatedCue,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "kestrel_live_caption_dissolve"
                    ) { cueText ->
                        StyledTranslatedCaptionBox(cueText, config)
                    }
                } else {
                    StyledTranslatedCaptionBox(activeTranslatedCue, config)
                }
            }
        }
    }
}

@Composable
private fun StyledTranslatedCaptionBox(text: String, config: CinemaConsoleConfig) {
    val family = when (config.captionTypeface) {
        CaptionTypeface.ROUNDED_CLEAN -> FontFamily.SansSerif
        CaptionTypeface.EDITORIAL_SANS -> FontFamily.Default
        CaptionTypeface.CINEMA_SERIF -> FontFamily.Serif
        CaptionTypeface.MONO_TIMECODE -> FontFamily.Monospace
        CaptionTypeface.BOLD_THEATER -> FontFamily.SansSerif
    }
    val shadow = if (config.captionEdgeStyle == CaptionEdgeStyle.NONE) {
        null
    } else {
        Shadow(
            color = Color(config.captionEdgeColorHex),
            offset = Offset(config.captionEdgeWidth, config.captionEdgeWidth),
            blurRadius = (config.captionEdgeWidth * 2.2f).coerceAtLeast(1f)
        )
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(config.captionBackdropColorHex).copy(alpha = 0.55f * config.captionOpacity))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = TextStyle(
                color = Color(config.captionTextColorHex).copy(alpha = config.captionOpacity),
                fontFamily = family,
                fontSize = config.captionSizeSp.sp,
                fontWeight = if (config.captionTypeface == CaptionTypeface.BOLD_THEATER) FontWeight.ExtraBold else FontWeight.SemiBold,
                shadow = shadow
            )
        )
    }
}

@Composable
private fun CinemaQuickActionPill(
    action: HudControlAction,
    config: CinemaConsoleConfig,
    accent: Color,
    onTrigger: () -> Unit
) {
    val (icon, label) = when (action) {
        HudControlAction.BURST_JUMP -> Icons.Outlined.SkipNext to "+${config.burstJumpSeconds}s"
        HudControlAction.FRAME_FIT -> Icons.Outlined.AspectRatio to config.frameFitStyle.displayName.substringBefore(" ")
        HudControlAction.SUPERSCALE_FX -> Icons.Outlined.AutoAwesome to if (config.superScalePackInstalled) "FX On" else "FX"
        HudControlAction.FLOATING_WINDOW -> Icons.Outlined.PictureInPictureAlt to "PiP"
        else -> return
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x99161221))
            .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onTrigger)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun handleQuickAction(
    action: HudControlAction,
    config: CinemaConsoleConfig,
    store: KestrelStudioConfigStore,
    player: Player?,
    activity: Activity?,
    context: Context
) {
    when (action) {
        HudControlAction.BURST_JUMP -> {
            if (player != null) {
                val target = (player.currentPosition + config.burstJumpSeconds * 1000L)
                    .coerceAtMost(player.duration.coerceAtLeast(0L))
                player.seekTo(target)
            }
        }
        HudControlAction.FRAME_FIT -> {
            val all = CinemaFrameFit.entries
            val next = all[(all.indexOf(config.frameFitStyle) + 1) % all.size]
            store.updateCinema { it.copy(frameFitStyle = next) }
            Toast.makeText(context, "Frame Fit: ${next.displayName}", Toast.LENGTH_SHORT).show()
        }
        HudControlAction.SUPERSCALE_FX -> {
            val next = !config.superScalePackInstalled
            store.updateCinema { it.copy(superScalePackInstalled = next) }
            Toast.makeText(context, if (next) "SuperScale FX enabled" else "SuperScale FX bypassed", Toast.LENGTH_SHORT).show()
        }
        HudControlAction.FLOATING_WINDOW -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                runCatching {
                    activity.enterPictureInPictureMode(PictureInPictureParams.Builder().build())
                }
            }
        }
        else -> Unit
    }
}

@OptIn(UnstableApi::class)
private fun applyCaptionAppearance(pv: PlayerView, config: CinemaConsoleConfig) {
    val subView = pv.subtitleView ?: return
    subView.visibility = if (config.liveCaptionTranslate) View.INVISIBLE else View.VISIBLE
    subView.setApplyEmbeddedStyles(config.enhancedStyledCaptions)
    subView.setApplyEmbeddedFontSizes(config.enhancedStyledCaptions)
    subView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, config.captionSizeSp)
    subView.setBottomPaddingFraction((config.captionBottomOffsetDp / 240f).coerceIn(0.02f, 0.30f))

    val alphaByte = (config.captionOpacity * 255f).toInt().coerceIn(25, 255)
    val fgColor = (alphaByte shl 24) or (config.captionTextColorHex.toInt() and 0x00FFFFFF)
    val bgAlpha = (alphaByte * 0.55f).toInt().coerceIn(0, 255)
    val bgColor = (bgAlpha shl 24) or (config.captionBackdropColorHex.toInt() and 0x00FFFFFF)
    val edgeColor = (alphaByte shl 24) or (config.captionEdgeColorHex.toInt() and 0x00FFFFFF)
    val edgeType = when (config.captionEdgeStyle) {
        CaptionEdgeStyle.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
        CaptionEdgeStyle.STROKE_OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        CaptionEdgeStyle.DROP_SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        CaptionEdgeStyle.RAISED_BEVEL -> CaptionStyleCompat.EDGE_TYPE_RAISED
        CaptionEdgeStyle.DEPRESSED_BEVEL -> CaptionStyleCompat.EDGE_TYPE_DEPRESSED
    }
    val typeface = when (config.captionTypeface) {
        CaptionTypeface.ROUNDED_CLEAN -> Typeface.SANS_SERIF
        CaptionTypeface.EDITORIAL_SANS -> Typeface.DEFAULT
        CaptionTypeface.CINEMA_SERIF -> Typeface.SERIF
        CaptionTypeface.MONO_TIMECODE -> Typeface.MONOSPACE
        CaptionTypeface.BOLD_THEATER -> Typeface.DEFAULT_BOLD
    }
    subView.setStyle(
        CaptionStyleCompat(
            fgColor,
            bgColor,
            android.graphics.Color.TRANSPARENT,
            edgeType,
            edgeColor,
            typeface
        )
    )
}

@OptIn(UnstableApi::class)
private fun applyTonePaletteRenderEffect(pv: PlayerView, palette: CinemaTonePalette) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val surface = pv.videoSurfaceView ?: return
    if (palette == CinemaTonePalette.TRUE_NEUTRAL) {
        surface.setRenderEffect(null)
        return
    }
    val satMatrix = ColorMatrix().apply { setSaturation(palette.saturation) }
    val c = palette.contrast
    val b = palette.brightness.toFloat() * 1.4f
    val t = (-0.5f * c + 0.5f) * 255f + b
    val toneMatrix = ColorMatrix(
        floatArrayOf(
            c * palette.redGain, 0f, 0f, 0f, t,
            0f, c * palette.greenGain, 0f, 0f, t,
            0f, 0f, c * palette.blueGain, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    )
    toneMatrix.preConcat(satMatrix)
    surface.setRenderEffect(RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(toneMatrix)))
}

@OptIn(UnstableApi::class)
private fun captureLastFrameSnapshot(context: Context, pv: PlayerView, mediaId: String) {
    val dir = File(context.filesDir, "kestrel_last_frames").apply { mkdirs() }
    val outFile = File(dir, "${mediaId.hashCode()}.jpg")
    val surface = pv.videoSurfaceView ?: return
    when {
        surface is TextureView -> {
            val bmp = surface.bitmap ?: return
            runCatching {
                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            }
        }
        surface is SurfaceView && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N -> {
            val w = surface.width.coerceAtLeast(1)
            val h = surface.height.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            runCatching {
                PixelCopy.request(
                    surface,
                    bmp,
                    { code ->
                        if (code == PixelCopy.SUCCESS) {
                            runCatching {
                                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                            }
                        }
                        bmp.recycle()
                    },
                    Handler(Looper.getMainLooper())
                )
            }
        }
    }
}

private suspend fun translateCaptionLine(text: String, targetCode: String): String = withContext(Dispatchers.IO) {
    val targetLang = mapIsoToMlKit(targetCode) ?: return@withContext text
    val detectedTag = suspendCancellableCoroutine<String?> { cont ->
        LanguageIdentification.getClient()
            .identifyLanguage(text)
            .addOnSuccessListener { tag -> cont.resume(tag) }
            .addOnFailureListener { cont.resume(null) }
    }
    val sourceLang = mapIsoToMlKit(detectedTag ?: "en") ?: TranslateLanguage.ENGLISH
    if (sourceLang == targetLang) return@withContext text
    val opts = TranslatorOptions.Builder()
        .setSourceLanguage(sourceLang)
        .setTargetLanguage(targetLang)
        .build()
    val client = Translation.getClient(opts)
    try {
        val downloaded = suspendCancellableCoroutine<Boolean> { cont ->
            client.downloadModelIfNeeded()
                .addOnSuccessListener { cont.resume(true) }
                .addOnFailureListener { cont.resume(false) }
        }
        if (!downloaded) return@withContext text
        suspendCancellableCoroutine { cont ->
            client.translate(text)
                .addOnSuccessListener { out -> cont.resume(out.ifBlank { text }) }
                .addOnFailureListener { cont.resume(text) }
        }
    } finally {
        runCatching { client.close() }
    }
}

private fun mapIsoToMlKit(code: String): String? = when (code.lowercase(Locale.US).take(2)) {
    "en" -> TranslateLanguage.ENGLISH
    "bn" -> TranslateLanguage.BENGALI
    "hi" -> TranslateLanguage.HINDI
    "ja" -> TranslateLanguage.JAPANESE
    "ko" -> TranslateLanguage.KOREAN
    "es" -> TranslateLanguage.SPANISH
    "fr" -> TranslateLanguage.FRENCH
    "de" -> TranslateLanguage.GERMAN
    "ar" -> TranslateLanguage.ARABIC
    "pt" -> TranslateLanguage.PORTUGUESE
    "id" -> TranslateLanguage.INDONESIAN
    else -> TranslateLanguage.fromLanguageTag(code)
}

@OptIn(UnstableApi::class)
private fun findPlayerViewInTree(view: View): PlayerView? {
    if (view is PlayerView) return view
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            val found = findPlayerViewInTree(view.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

private fun Context.findHostingActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun formatTimestampMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}
