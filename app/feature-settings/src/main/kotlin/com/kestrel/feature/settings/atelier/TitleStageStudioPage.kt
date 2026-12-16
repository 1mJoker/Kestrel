// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.atelierIconShapeFor
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.AtelierDetailBackdropSource
import com.kestrel.core.preferences.AtelierDetailBlurPipeline
import com.kestrel.core.preferences.AtelierDetailBlurScope
import com.kestrel.core.preferences.AtelierDetailBlurStyle
import com.kestrel.core.preferences.AtelierDetailBlurTint
import com.kestrel.core.preferences.AtelierIconShape
import com.kestrel.core.preferences.DetailStudioElementId
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.defaultDetailStudioPlacements
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.MediaSummary
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Detail Stage Designer:
 * - Live preview showing real titles & posters from the active Provider (with title switcher!)
 * - Drag-and-drop canvas to reposition Details screen elements + per-element width & visibility
 * - Move / Reorder Details tabs (Episodes, Overview, Comments)
 * - Customize Action Icon Size (16..28 dp) and Action Icon Shape (14 shapes)
 * - Backdrop Blur Style, Pipeline, Scope, Source, Tint, Poster Color, OLED, Blur px & Brightness %
 */
@Composable
fun TitleStageStudioPage(
    settings: AnisuUiRedesignSettings,
    providerMedia: List<MediaSummary>,
    activeProviderName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val stage = atelier.titleStage
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    var previewIndex by remember(providerMedia.size) { mutableIntStateOf(0) }
    val activePreview = providerMedia.getOrNull(previewIndex.coerceIn(0, (providerMedia.size - 1).coerceAtLeast(0)))
    var selectedElement by remember { mutableStateOf(DetailStudioElementId.PLAY_BUTTON) }

    val previewArtUrl = when (stage.backdropSource) {
        AtelierDetailBackdropSource.COVER -> activePreview?.backdropUrl?.takeIf { it.isNotBlank() } ?: activePreview?.posterUrl
        AtelierDetailBackdropSource.POSTER -> activePreview?.posterUrl?.takeIf { it.isNotBlank() } ?: activePreview?.backdropUrl
    }
    val previewTitle = activePreview?.title ?: "Horizon Sample Title"
    val previewRating = activePreview?.rating?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.1f", it) } ?: "8.8"

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Detail Stage Designer",
            subtitle = "Live $activeProviderName studio · Layout, tabs, icons & blur",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (providerMedia.size > 1) {
                    item {
                        AtelierSectionHeader("Switch Live Preview Title ($activeProviderName)")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            providerMedia.take(8).forEachIndexed { idx, media ->
                                val selected = idx == previewIndex
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                        .clickable { previewIndex = idx }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = media.title.take(20),
                                        color = if (selected) onAccent else Color.White.copy(alpha = 0.84f),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Interactive Drag-and-Drop Details Preview Canvas
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtelierSectionHeader("Live Details Stage (Drag Elements)")
                        TextButton(
                            onClick = {
                                KestrelAtelierStore.updateTitleStage {
                                    it.copy(
                                        placements = defaultDetailStudioPlacements(),
                                        tabOrder = listOf("EPISODES", "OVERVIEW", "COMMENTS"),
                                        actionIconSizeDp = 22,
                                        actionIconShape = AtelierIconShape.CIRCLE
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset Stage", color = accent, fontSize = 12.sp)
                        }
                    }
                }

                item {
                    val blurDp = (stage.blurAmountPx * 0.55f).coerceIn(0f, 26f).dp
                    val darkOverlayAlpha = (1f - (stage.backdropBrightnessPercent.coerceIn(20, 100) / 100f)).coerceIn(0.05f, 0.85f)
                    val iconShape = atelierIconShapeFor(stage.actionIconShape)
                    val iconSize = stage.actionIconSizeDp.coerceIn(16, 28).dp

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(370.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (stage.oledDetails) Color.Black else Color(0xFF0B0E15))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
                    ) {
                        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                        val density = LocalDensity.current

                        val imgMod = when (stage.blurScope) {
                            AtelierDetailBlurScope.HEADER_ONLY -> Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .blur(blurDp)
                            else -> Modifier
                                .fillMaxSize()
                                .blur(blurDp)
                        }

                        if (!previewArtUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = rememberKestrelImageRequest(
                                    url = previewArtUrl,
                                    headers = activePreview?.posterHeaders.orEmpty(),
                                    width = 720,
                                    height = 720
                                ),
                                contentDescription = previewTitle,
                                contentScale = ContentScale.Crop,
                                modifier = imgMod
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = imgMod
                            )
                        }

                        // Tint / Brightness glaze
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            (if (stage.blurTint == AtelierDetailBlurTint.TINTED) accent else Color.Black)
                                                .copy(alpha = darkOverlayAlpha * 0.65f),
                                            (if (stage.oledDetails) Color.Black else Color(0xFF0A0D14))
                                                .copy(alpha = (darkOverlayAlpha + 0.35f).coerceAtMost(0.96f))
                                        )
                                    )
                                )
                        )

                        // Draggable stage blocks
                        stage.placements.values.filter { it.visible }.forEach { placement ->
                            val isSelected = placement.id == selectedElement
                            val xPx = (placement.xFraction.coerceIn(0f, 0.85f) * stageW).roundToInt()
                            val yPx = (placement.yFraction.coerceIn(0f, 0.86f) * stageH).roundToInt()
                            val wDp = with(density) { (placement.widthFraction.coerceIn(0.16f, 0.94f) * stageW).toDp() }

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(xPx, yPx) }
                                    .width(wDp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.50f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) accent else Color.White.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .pointerInput(placement.id) {
                                        detectDragGestures(
                                            onDragStart = { selectedElement = placement.id },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                KestrelAtelierStore.updateTitleStage { cfg ->
                                                    val current = cfg.placements[placement.id.name] ?: placement
                                                    val nx = (current.xFraction + dragAmount.x / stageW).coerceIn(0.02f, 0.84f)
                                                    val ny = (current.yFraction + dragAmount.y / stageH).coerceIn(0.02f, 0.84f)
                                                    val updated = cfg.placements.toMutableMap().apply {
                                                        put(placement.id.name, current.copy(xFraction = nx, yFraction = ny))
                                                    }
                                                    cfg.copy(customStageActive = true, placements = updated)
                                                }
                                            }
                                        )
                                    }
                                    .clickable { selectedElement = placement.id }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                when (placement.id) {
                                    DetailStudioElementId.SCORE_BADGE -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(previewRating, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    DetailStudioElementId.TITLE_SYNOPSIS -> Text(
                                        text = previewTitle,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    DetailStudioElementId.PLAY_BUTTON -> Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = accent, modifier = Modifier.size(iconSize * 0.85f))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Play", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    DetailStudioElementId.WATCHLIST_BUTTON -> Box(
                                        modifier = Modifier
                                            .size(iconSize + 10.dp)
                                            .clip(iconShape)
                                            .background(accent.copy(alpha = 0.25f))
                                            .align(Alignment.Center),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, null, tint = Color.White, modifier = Modifier.size(iconSize * 0.72f))
                                    }
                                    DetailStudioElementId.DOWNLOAD_BUTTON -> Box(
                                        modifier = Modifier
                                            .size(iconSize + 10.dp)
                                            .clip(iconShape)
                                            .background(Color.White.copy(alpha = 0.16f))
                                            .align(Alignment.Center),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Download, null, tint = Color.White, modifier = Modifier.size(iconSize * 0.72f))
                                    }
                                    DetailStudioElementId.EPISODES_SECTION -> Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        stage.tabOrder.forEachIndexed { idx, tabKey ->
                                            val label = tabKey.lowercase().replaceFirstChar { it.uppercase() }
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (idx == 0) accent else Color.White.copy(alpha = 0.12f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (idx == 0) onAccent else Color.White,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.DragIndicator, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = placement.id.displayLabel,
                                            color = Color.White.copy(alpha = 0.90f),
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Mode & Selected Block Fine-Tuning
                item {
                    val activePlacement = stage.placements[selectedElement.name]
                        ?: defaultDetailStudioPlacements()[selectedElement.name]!!
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.Layers,
                            title = "Use Custom Dragged Stage",
                            subtitle = "Render dragged coordinates on Details screen (off keeps classic Aura flow with your tab order, icon size & blur)",
                            checked = stage.customStageActive,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateTitleStage { it.copy(customStageActive = v) } }
                        )
                        AtelierRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Selected: ${selectedElement.displayLabel}",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Toggle visibility or drag directly on preview above",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 11.5.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    KestrelAtelierStore.updateTitleStage { cfg ->
                                        val updated = cfg.placements.toMutableMap().apply {
                                            put(selectedElement.name, activePlacement.copy(visible = !activePlacement.visible))
                                        }
                                        cfg.copy(placements = updated)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (activePlacement.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = "Toggle visibility",
                                    tint = if (activePlacement.visible) accent else Color.White.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }

                // Move / Reorder Detail Tabs + Action Icon Size & Shape
                item { AtelierSectionHeader("Detail Tabs Order, Icon Size & Icon Shape") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Reorder Detail Section Tabs", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                stage.tabOrder.forEachIndexed { idx, tabKey ->
                                    val label = tabKey.lowercase().replaceFirstChar { it.uppercase() }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowBack,
                                            contentDescription = "Move left",
                                            tint = if (idx > 0) accent else Color.White.copy(alpha = 0.2f),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable(enabled = idx > 0) {
                                                    KestrelAtelierStore.updateTitleStage { cfg ->
                                                        val list = cfg.tabOrder.toMutableList()
                                                        val item = list.removeAt(idx)
                                                        list.add(idx - 1, item)
                                                        cfg.copy(tabOrder = list)
                                                    }
                                                }
                                        )
                                        Text(
                                            text = label,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowForward,
                                            contentDescription = "Move right",
                                            tint = if (idx < stage.tabOrder.lastIndex) accent else Color.White.copy(alpha = 0.2f),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable(enabled = idx < stage.tabOrder.lastIndex) {
                                                    KestrelAtelierStore.updateTitleStage { cfg ->
                                                        val list = cfg.tabOrder.toMutableList()
                                                        val item = list.removeAt(idx)
                                                        list.add(idx + 1, item)
                                                        cfg.copy(tabOrder = list)
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                        }

                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.FormatSize,
                            title = "Action Icon Size",
                            subtitle = "Resize Save, Download & Utility icons on Details page",
                            value = stage.actionIconSizeDp.toFloat(),
                            valueRange = 16f..28f,
                            displayValue = "${stage.actionIconSizeDp} dp",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(actionIconSizeDp = v.roundToInt()) }
                            }
                        )

                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Action Icon Container Shape", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AtelierIconShape.entries.forEach { shapeOpt ->
                                    val selected = shapeOpt == stage.actionIconShape
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                                            .border(
                                                1.dp,
                                                if (selected) accent else Color.White.copy(alpha = 0.08f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                KestrelAtelierStore.updateTitleStage { it.copy(actionIconShape = shapeOpt) }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(atelierIconShapeFor(shapeOpt))
                                                .background(if (selected) accent else Color.White.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Download,
                                                null,
                                                tint = if (selected) onAccent else Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(shapeOpt.displayLabel, color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Backdrop Blur, Brightness, Scope & Tint
                item { AtelierSectionHeader("Backdrop Blur & Atmospheric Glaze") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Blur Style", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurStyle.entries.map { it to it.displayLabel },
                                selected = stage.blurStyle,
                                accent = accent,
                                onSelect = { s -> KestrelAtelierStore.updateTitleStage { it.copy(blurStyle = s) } }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Blur Render Pipeline", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurPipeline.entries.map { it to it.displayLabel },
                                selected = stage.blurPipeline,
                                accent = accent,
                                onSelect = { p -> KestrelAtelierStore.updateTitleStage { it.copy(blurPipeline = p) } }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Blur Coverage Scope", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurScope.entries.map { it to it.displayLabel },
                                selected = stage.blurScope,
                                accent = accent,
                                onSelect = { sc -> KestrelAtelierStore.updateTitleStage { it.copy(blurScope = sc) } }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Artwork Source", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBackdropSource.entries.map { it to it.displayLabel },
                                selected = stage.backdropSource,
                                accent = accent,
                                onSelect = { src -> KestrelAtelierStore.updateTitleStage { it.copy(backdropSource = src) } }
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Glaze Tint", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierDetailBlurTint.entries.map { it to it.displayLabel },
                                selected = stage.blurTint,
                                accent = accent,
                                onSelect = { t -> KestrelAtelierStore.updateTitleStage { it.copy(blurTint = t) } }
                            )
                        }
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.BlurOn,
                            title = "Backdrop Blur Amount",
                            subtitle = "Radius applied to hero artwork on Details screen",
                            value = stage.blurAmountPx.toFloat(),
                            valueRange = 0f..40f,
                            displayValue = "${stage.blurAmountPx} px",
                            accent = accent,
                            onValueChange = { v -> KestrelAtelierStore.updateTitleStage { it.copy(blurAmountPx = v.roundToInt()) } }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.Brightness6,
                            title = "Backdrop Brightness",
                            subtitle = "Control artwork luminance behind hero details",
                            value = stage.backdropBrightnessPercent.toFloat(),
                            valueRange = 20f..100f,
                            displayValue = "${stage.backdropBrightnessPercent}%",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(backdropBrightnessPercent = v.roundToInt()) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.ColorLens,
                            title = "Extract Poster Accent Color",
                            subtitle = "Tint Details backdrop dynamically from opened title art",
                            checked = stage.usePosterColor,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateTitleStage { it.copy(usePosterColor = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Brightness2,
                            title = "OLED Black Details Surface",
                            subtitle = "Pure black fade below Details hero header",
                            checked = stage.oledDetails,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateTitleStage { it.copy(oledDetails = v) } }
                        )
                    }
                }
            }
        }
    }
}
