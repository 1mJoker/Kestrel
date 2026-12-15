// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CropLandscape
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.AtelierPosterPreset
import com.kestrel.core.preferences.AtelierPosterRatio
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.MediaSummary
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Reusable Kestrel Poster Card honoring every setting from Poster Showcase Tuner
 * and Card Roundness so Home rows, Category Grids, and Live Previews render identically.
 */
@Composable
fun AtelierCustomizedPosterCard(
    item: MediaSummary,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val cfg = atelier.posterShowcase
    val roundness = (14f * atelier.canvasDock.cardRoundness).coerceIn(4f, 28f).dp
    val scale = (cfg.cardScalePercent / 100f).coerceIn(0.75f, 1.40f)
    val cardWidth = ((if (cfg.landscapeCards) 190f else 126f) * scale).dp
    val ratio = if (cfg.landscapeCards) 16f / 9f else cfg.aspectRatio.value
    val onAccent = computeOnAccent(accent)

    val imageUrl = if (cfg.landscapeCards) {
        item.backdropUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl
    } else {
        item.posterUrl
    }
    val req = rememberKestrelImageRequest(
        url = imageUrl,
        headers = item.posterHeaders,
        width = 480,
        height = 680
    )
    val ratingText = item.rating?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.1f", it) }

    Column(
        modifier = modifier
            .width(cardWidth)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(roundness))
                .background(Color(0xFF171A22))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(roundness))
        ) {
            AsyncImage(
                model = req,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            when (cfg.preset) {
                AtelierPosterPreset.MODERN -> {
                    if (ratingText != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent)
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text("★ $ratingText", color = onAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AtelierPosterPreset.SAIKOU -> {
                    if (ratingText != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent)
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text("★ $ratingText", color = onAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AtelierPosterPreset.EXOTIC -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                                )
                            )
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = cfg.titleMaxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ratingText != null) {
                            Text("★ $ratingText", color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                AtelierPosterPreset.MINIMAL_EXOTIC -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                )
                            )
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = cfg.titleMaxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                AtelierPosterPreset.DEFAULT -> {
                    if (ratingText != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("★ $ratingText", color = Color(0xFFFACC15), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (cfg.preset == AtelierPosterPreset.MINIMAL_EXOTIC && ratingText != null) {
            Spacer(Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent)
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("★ $ratingText", color = onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (cfg.preset != AtelierPosterPreset.EXOTIC && cfg.preset != AtelierPosterPreset.MINIMAL_EXOTIC) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.title,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = cfg.titleMaxLines,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
        }
    }
}

/**
 * Poster Showcase Tuner:
 * Live preview automatically pulls the ACTIVE PROVIDER's FIRST 3 ANIME POSTERS
 * directly from [catalogRows] so the user tunes card geometry against real provider artwork.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosterShowcaseTunerPage(
    settings: AnisuUiRedesignSettings,
    activeProviderName: String?,
    catalogRows: List<CatalogRow>,
    onBack: () -> Unit
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val cfg = atelier.posterShowcase
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    // Extract the active provider's first 3 anime posters
    val providerFirstThreePosters = remember(catalogRows) {
        val primaryItems = catalogRows
            .flatMap { it.items }
            .filter { !it.posterUrl.isNullOrBlank() }
            .distinctBy { it.id }
            .take(3)
        primaryItems
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Provider 3-Poster Preview
                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Live Provider Preview",
                                        color = Color.White,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "First 3 anime posters from ${activeProviderName?.ifBlank { "Active Provider" } ?: "Active Provider"}",
                                        color = Color.White.copy(alpha = 0.60f),
                                        fontSize = 11.5.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(cfg.preset.label, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            if (providerFirstThreePosters.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black.copy(alpha = 0.30f))
                                        .padding(20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Load an anime provider on Home to preview its first 3 posters here.",
                                        color = Color.White.copy(alpha = 0.62f),
                                        fontSize = 12.5.sp
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    providerFirstThreePosters.forEach { anime ->
                                        AtelierCustomizedPosterCard(
                                            item = anime,
                                            accent = accent,
                                            onClick = {}
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Preset Style Chips
                item {
                    AtelierSectionHeader("Card Style")
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AtelierPrefixIcon(Icons.Outlined.GridView, accent)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Preset Style", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Choose from 5 built-in poster layouts", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AtelierPosterPreset.entries.forEach { preset ->
                                    val selected = cfg.preset == preset
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent else Color.White.copy(alpha = 0.06f))
                                            .clickable {
                                                KestrelAtelierStore.updatePosterShowcase {
                                                    it.copy(preset = preset)
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = preset.label,
                                            color = if (selected) onAccent else Color.White.copy(alpha = 0.82f),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sizing & Geometry
                item {
                    AtelierSectionHeader("Sizing & Geometry")
                    AtelierCardGroup {
                        AtelierSliderRow(
                            icon = Icons.Outlined.PhotoSizeSelectLarge,
                            title = "Card Size",
                            subtitle = "Scale poster cards proportionally without distortion",
                            value = cfg.cardScalePercent.toFloat(),
                            valueRange = 75f..140f,
                            displayValue = "${cfg.cardScalePercent}%",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase {
                                    it.copy(cardScalePercent = v.roundToInt())
                                }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Outlined.CropLandscape,
                            title = "Landscape Cards",
                            subtitle = "Format cards in 16:9 widescreen orientation",
                            checked = cfg.landscapeCards,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase { it.copy(landscapeCards = v) }
                            }
                        )
                        if (!cfg.landscapeCards) {
                            AtelierRowDivider()
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AtelierPrefixIcon(Icons.Outlined.AspectRatio, accent)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("Aspect Ratio", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Select poster frame proportions", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                AtelierSegmentedBar(
                                    options = AtelierPosterRatio.entries.map { it to it.label },
                                    selected = cfg.aspectRatio,
                                    accent = accent,
                                    onSelect = { ratio ->
                                        KestrelAtelierStore.updatePosterShowcase {
                                            it.copy(aspectRatio = ratio)
                                        }
                                    }
                                )
                            }
                        }
                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AtelierPrefixIcon(Icons.Outlined.FormatSize, accent)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Title Lines", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Maximum title lines displayed on cards", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = listOf(1 to "1 Line", 2 to "2 Lines", 3 to "3 Lines"),
                                selected = cfg.titleMaxLines,
                                accent = accent,
                                onSelect = { lines ->
                                    KestrelAtelierStore.updatePosterShowcase { it.copy(titleMaxLines = lines) }
                                }
                            )
                        }
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Poster Showcase",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )
    }
}
