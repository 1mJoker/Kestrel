// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.MediaType
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Aura Glass full-bleed Home Screen with:
 * - Full-bleed hero pager with top-right Provider Selector Pill + Notification Bell button
 * - Official transparent Title Logo (or centered drop-shadow title), Genre pills, animated Rating & Year
 * - Dynamic Home rows driven by Settings -> Home Layout order and visibility toggles
 * - Tap any row header ">" to open the 3-column frosted-header category grid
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
    modifier: Modifier = Modifier,
    heroDetails: Map<String, MediaDetails> = emptyMap(),
    onRequestHeroDetails: (MediaSummary) -> Unit = {},
    activeProviderName: String? = null,
    onOpenProviderPicker: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    isLoading: Boolean = false,
    providerErrors: List<String> = emptyList(),
    onRetryCatalog: () -> Unit = {},
    onPlayMedia: (MediaSummary) -> Unit = onOpenDetails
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

        // Prioritize configured Home Layout rows, then preserve all other rows returned by the provider
        val orderedRows = remember(catalogRows, settings.homeRows) {
            val disabledIds = settings.homeRows.filterNot { it.enabled }.map { it.id.lowercase() }.toSet()
            val disabledTitles = settings.homeRows.filterNot { it.enabled }.map { it.title.lowercase() }.toSet()
            val enabledConfigs = settings.homeRows.filter { it.enabled }
            val remaining = catalogRows.toMutableList()
            val prioritized = mutableListOf<CatalogRow>()
            for (cfg in enabledConfigs) {
                val cfgId = cfg.id.lowercase()
                val cfgTitle = cfg.title.lowercase()
                val idx = remaining.indexOfFirst {
                    it.id.lowercase() == cfgId || it.title.lowercase() == cfgTitle
                }
                if (idx >= 0) {
                    prioritized += remaining.removeAt(idx)
                }
            }
            val extraRows = remaining.filterNot { row ->
                row.id.lowercase() in disabledIds || row.title.lowercase() in disabledTitles
            }
            prioritized + extraRows
        }

        val accent = settings.colorSwatch.primaryColor()
        val onAccent = settings.colorSwatch.onPrimaryColor()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            item(key = "aura_hero_banner") {
                AnisuHeroCarouselBanner(
                    items = heroItems.take(8),
                    heroDetails = heroDetails,
                    favoriteIds = favoriteIds,
                    settings = settings,
                    activeProviderName = activeProviderName,
                    unreadNotificationCount = unreadNotificationCount,
                    onRequestHeroDetails = onRequestHeroDetails,
                    onOpenDetails = onOpenDetails,
                    onPlayMedia = onPlayMedia,
                    onToggleFavorite = onToggleFavorite,
                    onOpenNotifications = onOpenNotifications,
                    onOpenProviderPicker = onOpenProviderPicker
                )
            }

            if (orderedRows.isEmpty()) {
                item(key = "aura_home_empty_state") {
                    AnisuFrostedCard(
                        blurSettings = settings.frostedBlur,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = accent,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = if (!activeProviderName.isNullOrBlank()) {
                                        "Loading $activeProviderName catalog..."
                                    } else {
                                        "Loading provider catalogs..."
                                    },
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = if (!activeProviderName.isNullOrBlank()) {
                                        "$activeProviderName returned no catalog rows"
                                    } else {
                                        "No catalog rows available"
                                    },
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                if (providerErrors.isNotEmpty()) {
                                    Text(
                                        text = providerErrors.first(),
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(accent)
                                            .clickable(onClick = onRetryCatalog)
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = onAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Retry",
                                            color = onAccent,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.1f))
                                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                            .clickable(onClick = onOpenProviderPicker)
                                            .padding(horizontal = 16.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "Switch Provider",
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    orderedRows,
                    key = { idx, row -> "${row.providerId}_${row.id}_$idx" }
                ) { _, row ->
                    AnisuHomePosterRow(
                        row = row,
                        onSeeAll = { expandedCategoryRow = row },
                        onOpenDetails = onOpenDetails
                    )
                }
            }
        }
    }
}

@Composable
private fun AnisuHeroCarouselBanner(
    items: List<MediaSummary>,
    heroDetails: Map<String, MediaDetails>,
    favoriteIds: Set<String>,
    settings: AnisuUiRedesignSettings,
    activeProviderName: String?,
    unreadNotificationCount: Int,
    onRequestHeroDetails: (MediaSummary) -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    onPlayMedia: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProviderPicker: () -> Unit
) {
    val ctaBg = settings.colorSwatch.primaryColor()

    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            HeroTopRightControls(
                activeProviderName = activeProviderName,
                unreadNotificationCount = unreadNotificationCount,
                accentColor = ctaBg,
                onOpenProviderPicker = onOpenProviderPicker,
                onOpenNotifications = onOpenNotifications,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 16.dp)
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(pagerState.currentPage, items) {
        val cur = items.getOrNull(pagerState.currentPage)
        if (cur != null) onRequestHeroDetails(cur)
        if (items.size > 1) {
            val next = items[(pagerState.currentPage + 1) % items.size]
            onRequestHeroDetails(next)
        }
    }

    LaunchedEffect(items.size) {
        while (items.size > 1) {
            delay(6500L)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    val currentItem = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val enriched = heroDetails[heroKey(currentItem)]
    val isFav = currentItem.id in favoriteIds

    val resolvedLogoUrl = enriched?.logoUrl?.takeIf { it.isNotBlank() }
        ?: currentItem.logoUrl?.takeIf { it.isNotBlank() }
    val resolvedGenres = remember(enriched, currentItem) {
        val raw = enriched?.tags?.takeIf { it.isNotEmpty() } ?: currentItem.genres
        raw.filter { it.isNotBlank() }.distinct().take(2)
    }
    val resolvedYear = enriched?.year ?: currentItem.year
    val resolvedRating = enriched?.rating?.takeIf { it > 0.0 } ?: currentItem.rating?.takeIf { it > 0.0 }
    val resolvedOverview = enriched?.plot?.takeIf { it.isNotBlank() }
    val typeLabel = when (enriched?.type ?: currentItem.type) {
        MediaType.TV_SERIES -> "Series"
        MediaType.ANIME -> "Anime"
        MediaType.MOVIE -> "Movie"
        else -> currentItem.type.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
    }
    val qualityText = currentItem.qualityLabel?.takeIf { it.isNotBlank() } ?: "HD"
    val statusBadgeLabel = when {
        enriched?.showStatus?.contains("air", ignoreCase = true) == true ||
            enriched?.showStatus?.contains("ongoing", ignoreCase = true) == true -> "ONGOING SERIES"
        resolvedYear != null && resolvedYear >= 2025 -> "NOW STREAMING"
        else -> "FEATURED"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(565.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val media = items[page]
            val slideDetails = heroDetails[heroKey(media)]
            val imageModel = slideDetails?.backdropUrl?.takeIf { it.isNotBlank() }
                ?: media.backdropUrl?.takeIf { it.isNotBlank() }
                ?: media.posterUrl
            AsyncImage(
                model = imageModel,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Deep atmospheric AMOLED gradient fade
        val bottomCanvas = if (settings.amoledBlack) Color.Black else Color(0xFF0A0C0F)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.44f),
                            0.22f to Color.Transparent,
                            0.46f to bottomCanvas.copy(alpha = 0.34f),
                            0.74f to bottomCanvas.copy(alpha = 0.88f),
                            1.0f to bottomCanvas
                        )
                    )
                )
        )

        // Top-right controls: Provider Picker + Notification Bell
        HeroTopRightControls(
            activeProviderName = activeProviderName,
            unreadNotificationCount = unreadNotificationCount,
            accentColor = ctaBg,
            onOpenProviderPicker = onOpenProviderPicker,
            onOpenNotifications = onOpenNotifications,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
        )

        // Bottom Centered Editorial Overlay (Status Pill -> Logo -> Metadata -> 2-line Plot -> Play/+ /i -> Indicator)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered Status Badge Pill
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = statusBadgeLabel,
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            // Title Logo or Clean Drop-Shadowed Display Title
            AnimatedContent(
                targetState = currentItem.id to resolvedLogoUrl,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240))) togetherWith
                        fadeOut(tween(170))
                },
                label = "hero_logo_or_title"
            ) { (_, logoUrl) ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = logoUrl,
                            contentDescription = currentItem.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(80.dp)
                        )
                    } else {
                        Text(
                            text = currentItem.title,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 32.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 12f
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Compact Metadata Line: [HD] Type • Genre1 • Genre2 • Year (• ★ Rating)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = qualityText,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.width(7.dp))
                val metaParts = buildList {
                    add(typeLabel)
                    resolvedGenres.forEach { add(it) }
                    resolvedYear?.let { add(it.toString()) }
                    if (resolvedRating != null) {
                        add("★ ${String.format(Locale.US, "%.1f", resolvedRating)}")
                    }
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!resolvedOverview.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = resolvedOverview,
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(0.94f)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Action Row: [ ▶ Play ] [ + ] [ ⓘ ]
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable { onPlayMedia(currentItem) }
                        .padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = "Play",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { onToggleFavorite(currentItem) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = if (isFav) "Saved in My List" else "Add to My List",
                        tint = if (isFav) ctaBg else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { onOpenDetails(currentItem) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Details",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Pager Dots inside Dark Translucent Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.indices.forEach { idx ->
                    val active = idx == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 18.dp else 5.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                        label = "pager_dot_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White else Color.White.copy(alpha = 0.4f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTopRightControls(
    activeProviderName: String?,
    unreadNotificationCount: Int,
    accentColor: Color,
    onOpenProviderPicker: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Provider Selector Pill right next to Notification Bell
        Row(
            modifier = Modifier
                .height(42.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .clickable(onClick = onOpenProviderPicker)
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = "Select Provider",
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = activeProviderName?.takeIf { it.isNotBlank() } ?: "Providers",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 128.dp)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )
        }

        // Notification Bell Circle
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .clickable(onClick = onOpenNotifications),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            if (unreadNotificationCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 9.dp, end = 9.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun HeroMetaChip(label: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.11f))
            .border(0.75.dp, Color.White.copy(alpha = 0.15f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
            itemsIndexed(row.items, key = { idx, item -> "${row.providerId}_${row.id}_${item.id}_$idx" }) { _, item ->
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
    var revealed by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) { revealed = true }
    val ratingAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(260),
        label = "card_rating_fade"
    )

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
            val badge = item.qualityLabel?.takeIf { it.isNotBlank() }
                ?: item.rating?.takeIf { it > 0.0 }?.let { "★ ${String.format(Locale.US, "%.1f", it)}" }
                ?: "HD"
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
                    .graphicsLayer { alpha = ratingAlpha }
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = if (badge.startsWith("★")) Color(0xFFFACC15) else Color.White,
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
 * Full 3-column Category Grid Screen with frosted glass blurred header overlay.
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
            gridItemsIndexed(row.items, key = { idx, item -> "${row.providerId}_${row.id}_${item.id}_$idx" }) { _, item ->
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
