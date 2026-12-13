// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.MediaSummary
import kotlinx.coroutines.delay

/**
 * Anisu-inspired full-bleed Home Screen with:
 * - Full-bleed hero pager with top-right Notification Bell button
 * - Centered Logo/Title, Genre · Year metadata, "View Details" pill + Heart button & pagination dots
 * - Dynamic Home rows driven by Settings -> Home Layout order and visibility toggles
 * - Tap any row header ">" to open the 3-column frosted-header category grid ("<- Trending Now")
 */
@Composable
fun AnisuHomeScreen(
    heroItems: List<MediaSummary>,
    catalogRows: List<CatalogRow>,
    favoriteIds: Set<String>,
    settings: AnisuUiRedesignSettings,
    onOpenDetails: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedCategoryRow by remember { mutableStateOf<CatalogRow?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        AnisuAmbientCirclesBackground(settings = settings)

        if (expandedCategoryRow != null) {
            AnisuCategoryGridScreen(
                row = expandedCategoryRow!!,
                settings = settings,
                onBack = { expandedCategoryRow = null },
                onOpenDetails = onOpenDetails
            )
            return@Box
        }

        // Order and filter rows according to Settings -> Home Layout
        val orderedRows = remember(catalogRows, settings.homeRows) {
            val enabledIds = settings.homeRows.filter { it.enabled }
            val byId = catalogRows.associateBy { it.id.lowercase() }
            val byTitle = catalogRows.associateBy { it.title.lowercase() }
            val matched = enabledIds.mapNotNull { cfg ->
                byId[cfg.id.lowercase()] ?: byTitle[cfg.title.lowercase()]
            }
            if (matched.isNotEmpty()) matched else catalogRows
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            item(key = "anisu_hero_banner") {
                AnisuHeroCarouselBanner(
                    items = heroItems.take(8),
                    favoriteIds = favoriteIds,
                    settings = settings,
                    onOpenDetails = onOpenDetails,
                    onToggleFavorite = onToggleFavorite,
                    onOpenNotifications = onOpenNotifications
                )
            }

            items(orderedRows, key = { it.id }) { row ->
                AnisuHomePosterRow(
                    row = row,
                    onSeeAll = { expandedCategoryRow = row },
                    onOpenDetails = onOpenDetails
                )
            }
        }
    }
}

@Composable
private fun AnisuHeroCarouselBanner(
    items: List<MediaSummary>,
    favoriteIds: Set<String>,
    settings: AnisuUiRedesignSettings,
    onOpenDetails: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(items.size) {
        while (items.size > 1) {
            delay(6500L)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    val currentItem = items[pagerState.currentPage]
    val isFav = currentItem.id in favoriteIds
    val ctaBg = settings.colorSwatch.primaryColor()
    val ctaFg = settings.colorSwatch.onPrimaryColor()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(540.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val media = items[page]
            AsyncImage(
                model = media.backdropUrl ?: media.posterUrl,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom atmospheric fade to dark canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.45f to Color.Transparent,
                            0.74f to Color(0xFF0A0C0F).copy(alpha = 0.85f),
                            1.0f to if (settings.amoledBlack) Color.Black else Color(0xFF0A0C0F)
                        )
                    )
                )
        )

        // Top-right frosted circular notification bell button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.36f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .clickable(onClick = onOpenNotifications),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(21.dp)
            )
        }

        // Bottom centered hero metadata + View Details CTA + Heart + Pager dots
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = currentItem.title,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(6.dp))

            val subtitleLine = buildList {
                addAll(currentItem.genres.take(3))
                currentItem.year?.let { add(it.toString()) }
            }.joinToString("  •  ")

            if (subtitleLine.isNotBlank()) {
                Text(
                    text = subtitleLine,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(ctaBg)
                        .clickable { onOpenDetails(currentItem) }
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "View Details",
                        color = ctaFg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1D24).copy(alpha = 0.84f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { onToggleFavorite(currentItem) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (isFav) Color(0xFFFF4D6D) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Pagination capsule dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.indices.forEach { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White else Color.White.copy(alpha = 0.34f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun AnisuHomePosterRow(
    row: CatalogRow,
    onSeeAll: () -> Unit,
    onOpenDetails: (MediaSummary) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = row.title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "See all ${row.title}",
                tint = Color.White.copy(alpha = 0.72f)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(row.items, key = { "${row.id}_${it.id}" }) { item ->
                AnisuPosterCard(
                    item = item,
                    modifier = Modifier.width(122.dp),
                    onClick = { onOpenDetails(item) }
                )
            }
        }
    }
}

@Composable
fun AnisuPosterCard(
    item: MediaSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF181B22))
        ) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val badge = item.qualityLabel?.takeIf { it.isNotBlank() } ?: "PG-13"
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp
        )
    }
}

/**
 * Full 3-column Category Grid Screen matching the "<- Trending Now" screenshot
 * with frosted glass blurred header overlay.
 */
@Composable
fun AnisuCategoryGridScreen(
    row: CatalogRow,
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    onOpenDetails: (MediaSummary) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(
                top = 96.dp,
                start = 14.dp,
                end = 14.dp,
                bottom = 112.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(row.items, key = { it.id }) { item ->
                AnisuPosterCard(
                    item = item,
                    onClick = { onOpenDetails(item) }
                )
            }
        }

        AnisuFrostedTopBar(
            title = row.title,
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )
    }
}
