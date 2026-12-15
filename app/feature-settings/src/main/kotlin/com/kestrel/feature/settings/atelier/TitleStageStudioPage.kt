// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierDetailBackdropSource
import com.kestrel.core.preferences.AtelierDetailBlurMechanism
import com.kestrel.core.preferences.AtelierDetailBlurScope
import com.kestrel.core.preferences.AtelierDetailBlurStyle
import com.kestrel.core.preferences.AtelierDetailBlurTint
import com.kestrel.core.preferences.DetailStudioElementId
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.MediaSummary
import kotlin.math.roundToInt

/**
 * Title Stage & Detail Page Edit Studio:
 * - Interactive drag-and-drop canvas allowing users to move Play, Watchlist, Download,
 *   Trailer, Score Badge, Title & Synopsis, Specs Grid, Utility Actions, and Episodes Row
 *   to ANY position on the Details page with persistent coordinates.
 * - Complete Backdrop Blur Style, Blur Mechanism, Poster Blur Scope, Backdrop Source,
 *   Blur Color Tint, Use Poster Color, and OLED Mode controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitleStageStudioPage(
    settings: AnisuUiRedesignSettings,
    previewMedia: MediaSummary?,
    onBack: () -> Unit
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val stage = atelier.titleStage
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    var selectedElement by remember { mutableStateOf(DetailStudioElementId.PLAY_BUTTON) }
    val selectedPlacement = stage.placements[selectedElement]
    val density = LocalDensity.current

    fun updatePlacement(
        id: DetailStudioElementId,
        transform: (com.kestrel.core.preferences.DetailStudioPlacement) -> com.kestrel.core.preferences.DetailStudioPlacement
    ) {
        KestrelAtelierStore.updateTitleStage { current ->
            val target = current.placements[id] ?: return@updateTitleStage current
            current.copy(placements = current.placements + (id to transform(target)))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Detail Page Edit Studio Interactive Canvas
                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Detail Page Edit Studio",
                                        color = Color.White,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Drag Play, Watchlist, Download & blocks anywhere you want",
                                        color = Color.White.copy(alpha = 0.62f),
                                        fontSize = 11.5.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable { KestrelAtelierStore.resetDetailStudioPlacements() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.RestartAlt, null, tint = accent, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Interactive 2D Drag Stage
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(430.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (stage.oledDetails) Color.Black else Color(0xFF0B0D12))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                            ) {
                                val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                                val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                                val bgUrl = if (stage.backdropSource == AtelierDetailBackdropSource.POSTER) {
                                    previewMedia?.posterUrl
                                } else {
                                    previewMedia?.backdropUrl ?: previewMedia?.posterUrl
                                }
                                val blurRadius = if (stage.blurStyle == AtelierDetailBlurStyle.FLUID_MESH) 24.dp else 12.dp
                                val imageHeightFraction = if (stage.blurScope == AtelierDetailBlurScope.HEADER_ONLY) 0.45f else 1f

                                if (!bgUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = bgUrl,
                                        contentDescription = "Details backdrop preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(maxHeight * imageHeightFraction)
                                            .blur(blurRadius)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Black.copy(alpha = 0.25f),
                                                    if (stage.blurTint == AtelierDetailBlurTint.TINTED) {
                                                        accent.copy(alpha = 0.16f)
                                                    } else {
                                                        Color.Black.copy(alpha = 0.50f)
                                                    },
                                                    if (stage.oledDetails) Color.Black else Color(0xFF0A0C10)
                                                )
                                            )
                                        )
                                )

                                // Optional snap grid lines
                                if (stage.snapToGrid) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stepX = size.width / 10f
                                        val stepY = size.height / 10f
                                        val lineColor = Color.White.copy(alpha = 0.07f)
                                        for (i in 1..9) {
                                            drawLine(lineColor, Offset(stepX * i, 0f), Offset(stepX * i, size.height))
                                            drawLine(lineColor, Offset(0f, stepY * i), Offset(size.width, stepY * i))
                                        }
                                    }
                                }

                                // Draggable Detail Controls
                                DetailStudioElementId.entries.forEach { elemId ->
                                    val p = stage.placements[elemId] ?: return@forEach
                                    if (!p.visible) return@forEach
                                    val isSelected = selectedElement == elemId
                                    val widthDp = maxWidth * p.widthFraction
                                    val offsetX = (p.xFraction * canvasWidthPx).roundToInt()
                                    val offsetY = (p.yFraction * canvasHeightPx).roundToInt()

                                    Box(
                                        modifier = Modifier
                                            .offset { IntOffset(offsetX, offsetY) }
                                            .width(widthDp)
                                            .graphicsLayer {
                                                scaleX = p.scale
                                                scaleY = p.scale
                                            }
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) accent else Color.White.copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .pointerInput(elemId, stage.snapToGrid, p.widthFraction) {
                                                detectDragGestures(
                                                    onDragStart = { selectedElement = elemId },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        updatePlacement(elemId) { cur ->
                                                            val rawX = (cur.xFraction + dragAmount.x / canvasWidthPx)
                                                                .coerceIn(0f, (1f - cur.widthFraction).coerceAtLeast(0f))
                                                            val rawY = (cur.yFraction + dragAmount.y / canvasHeightPx)
                                                                .coerceIn(0.02f, 0.88f)
                                                            val snappedX = if (stage.snapToGrid) (rawX * 50f).roundToInt() / 50f else rawX
                                                            val snappedY = if (stage.snapToGrid) (rawY * 50f).roundToInt() / 50f else rawY
                                                            cur.copy(xFraction = snappedX, yFraction = snappedY)
                                                        }
                                                    }
                                                )
                                            }
                                            .clickable { selectedElement = elemId }
                                    ) {
                                        StudioPreviewBlockChip(
                                            id = elemId,
                                            title = previewMedia?.title ?: "Attack on Titan",
                                            accent = accent,
                                            onAccent = onAccent
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Element Selector & Visibility Toggles
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DetailStudioElementId.entries.forEach { elemId ->
                                    val p = stage.placements[elemId] ?: return@forEach
                                    val active = selectedElement == elemId
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                                            .border(
                                                1.dp,
                                                if (active) accent else Color.White.copy(alpha = 0.10f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedElement = elemId }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = elemId.label,
                                            color = if (active) accent else Color.White.copy(alpha = 0.82f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Icon(
                                            imageVector = if (p.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                            contentDescription = "Toggle visibility",
                                            tint = if (p.visible) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.3f),
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable {
                                                    updatePlacement(elemId) { it.copy(visible = !it.visible) }
                                                }
                                        )
                                    }
                                }
                            }

                            // Width & Scale fine-tuning for selected control
                            if (selectedPlacement != null) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "${selectedElement.label} Width (${(selectedPlacement.widthFraction * 100).roundToInt()}%) · Scale (${String.format("%.2fx", selectedPlacement.scale)})",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.5.sp
                                )
                                Slider(
                                    value = selectedPlacement.widthFraction,
                                    onValueChange = { w ->
                                        updatePlacement(selectedElement) { cur ->
                                            cur.copy(
                                                widthFraction = w,
                                                xFraction = cur.xFraction.coerceAtMost((1f - w).coerceAtLeast(0f))
                                            )
                                        }
                                    },
                                    valueRange = 0.18f..0.96f,
                                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                                )
                                Slider(
                                    value = selectedPlacement.scale,
                                    onValueChange = { s ->
                                        updatePlacement(selectedElement) { it.copy(scale = s) }
                                    },
                                    valueRange = 0.80f..1.25f,
                                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                                )
                            }
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.GridOn,
                            title = "Enable Custom Studio Layout",
                            subtitle = "Apply your dragged Detail Page positions live across all titles",
                            checked = stage.customStudioEnabled,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(customStudioEnabled = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.GridOn,
                            title = "Snap Controls to Grid",
                            subtitle = "Align dragged elements cleanly to 2% intervals",
                            checked = stage.snapToGrid,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(snapToGrid = v) }
                            }
                        )
                    }
                }

                // Backdrop & Blur Scope Controls
                item {
                    AtelierSectionHeader("Backdrop & Scope")
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Blur Style", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Standard smooth frosted blur or organic fluid mesh", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurStyle.entries.map { it to it.label },
                                selected = stage.blurStyle,
                                accent = accent,
                                onSelect = { s -> KestrelAtelierStore.updateTitleStage { it.copy(blurStyle = s) } }
                            )
                        }
                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Blur Mechanism", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Smooth off-thread baked blur with zero scroll stutter", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurMechanism.entries.map { it to it.label },
                                selected = stage.blurMechanism,
                                accent = accent,
                                onSelect = { m -> KestrelAtelierStore.updateTitleStage { it.copy(blurMechanism = m) } }
                            )
                        }
                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Poster Blur Scope", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Blurs top banner and seamlessly dissolves into artwork color below", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurScope.entries.map { it to it.label },
                                selected = stage.blurScope,
                                accent = accent,
                                onSelect = { sc -> KestrelAtelierStore.updateTitleStage { it.copy(blurScope = sc) } }
                            )
                        }
                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Backdrop Source", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Choose between widescreen cover banner or portrait poster", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBackdropSource.entries.map { it to it.label },
                                selected = stage.backdropSource,
                                accent = accent,
                                onSelect = { src -> KestrelAtelierStore.updateTitleStage { it.copy(backdropSource = src) } }
                            )
                        }
                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Blur Color Tint", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("Blends your active theme accent color into the blur", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurTint.entries.map { it to it.label },
                                selected = stage.blurTint,
                                accent = accent,
                                onSelect = { t -> KestrelAtelierStore.updateTitleStage { it.copy(blurTint = t) } }
                            )
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.Palette,
                            title = "Use Poster Color",
                            subtitle = "Apply anime/manga poster color scheme on the Details page",
                            checked = stage.usePosterColor,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(usePosterColor = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.DarkMode,
                            title = "OLED Details Mode",
                            subtitle = "Fade Details page surface into pure #000000 black",
                            checked = stage.oledDetails,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(oledDetails = v) }
                            }
                        )
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Title Stage Studio",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )
    }
}

@Composable
private fun StudioPreviewBlockChip(
    id: DetailStudioElementId,
    title: String,
    accent: Color,
    onAccent: Color
) {
    when (id) {
        DetailStudioElementId.PLAY_BUTTON -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = onAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Play S1 E1", color = onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        DetailStudioElementId.WATCHLIST_BUTTON -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.BookmarkBorder, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(3.dp))
                Text("List", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        DetailStudioElementId.DOWNLOAD_BUTTON -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Download, null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(3.dp))
                Text("Save", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        DetailStudioElementId.TRAILER_BUTTON -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Movie, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Trailer", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        DetailStudioElementId.SCORE_BADGE -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Star, null, tint = accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("8.5", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        DetailStudioElementId.TITLE_SYNOPSIS -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("Synopsis & genre overview block", color = Color.White.copy(alpha = 0.72f), fontSize = 10.5.sp, maxLines = 1)
            }
        }
        DetailStudioElementId.SPECS_GRID -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("24m", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("TV", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("25 Eps", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("Finished", color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        DetailStudioElementId.UTILITY_BAR -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.54f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Notify · Share · Web · Rate", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
        DetailStudioElementId.EPISODES_SECTION -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.54f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("EP 1", "EP 2", "EP 3", "EP 4").forEach { ep ->
                    Text(ep, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
