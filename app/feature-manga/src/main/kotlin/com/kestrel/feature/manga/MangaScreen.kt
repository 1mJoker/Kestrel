// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.EmptyStateView
import com.kestrel.core.designsystem.GlassSearchField
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.LocalGlassState
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.posterReveal
import com.kestrel.core.designsystem.rememberGlassState
import com.kestrel.core.designsystem.rememberIsTvLayout
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.AppDeviceMode
import com.kestrel.domain.model.MangaBrowseMode
import com.kestrel.domain.model.MangaSourceDescriptor
import com.kestrel.domain.model.MangaSummary
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

private val PlumBgTop: Color @Composable get() = KestrelTheme.colors.canvas
private val PlumBgBottom: Color @Composable get() = KestrelTheme.colors.canvas
private val PlumSurface: Color @Composable get() = KestrelTheme.colors.surfaceLow
private val PlumSurfaceElevated: Color @Composable get() = KestrelTheme.colors.surface
private val LavenderAccent: Color @Composable get() = KestrelTheme.colors.accent
private val LavenderBright: Color @Composable get() = KestrelTheme.colors.textPrimary
private val TextMutedPlum: Color @Composable get() = KestrelTheme.colors.textSecondary

@Composable
fun MangaScreen(
    onOpenMangaSourceSettings: () -> Unit,
    onOpenManga: (MangaSummary) -> Unit,
    appDeviceMode: AppDeviceMode = AppDeviceMode.AUTO,
    tvPosterScale: Float = 1.0f,
    includeStatusBarPadding: Boolean = true,
    showTopHeader: Boolean = true,
    providerPickerNonce: Int = 0,
    modifier: Modifier = Modifier,
    viewModel: MangaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (rememberIsTvLayout(appDeviceMode)) {
        TvMangaScreen(
            state = state,
            onSelectSource = viewModel::selectSource,
            onSelectBrowseMode = viewModel::selectBrowseMode,
            onOpenMangaSourceSettings = onOpenMangaSourceSettings,
            onOpenManga = onOpenManga,
            posterScale = tvPosterScale,
            modifier = modifier
        )
        return
    }
    val navClearance = kestrelNavClearance()
    val mangaGlass = rememberGlassState()
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showProviderSheet by remember { mutableStateOf(false) }

    LaunchedEffect(providerPickerNonce) {
        if (providerPickerNonce > 0) {
            showProviderSheet = true
        }
    }

    val sources = remember(state.installedExtensions) {
        state.installedExtensions
            .flatMap { ext ->
                if (ext.sources.isNotEmpty()) {
                    ext.sources.filter { !it.isVideo }
                } else {
                    listOf(MangaSourceDescriptor(ext.id, ext.name, ext.lang))
                }
            }
            .distinctBy { it.id }
    }
    val duplicateSourceNames = remember(sources) { sources.groupingBy { it.name }.eachCount() }
    val activeSourceName = remember(sources, state.selectedSourceId) {
        sources.firstOrNull { it.id == state.selectedSourceId }?.name
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PlumBgTop, PlumBgBottom)
                )
            )
    ) {
        CompositionLocalProvider(LocalGlassState provides mangaGlass) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (includeStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            ) {
                val themeColors = KestrelTheme.colors
                if (showTopHeader) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Manga",
                            color = themeColors.textPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlumCircleAction(
                                onClick = {
                                    if (searchExpanded && state.query.isNotBlank()) {
                                        viewModel.onQueryChanged("")
                                        viewModel.loadCatalog()
                                    }
                                    searchExpanded = !searchExpanded
                                }
                            ) {
                                Icon(
                                    imageVector = if (searchExpanded) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = "Search manga",
                                    tint = if (searchExpanded) LavenderAccent else themeColors.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            PlumCircleAction(onClick = { showProviderSheet = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.VideoLibrary,
                                    contentDescription = "Select Manga Provider",
                                    tint = if (state.selectedSourceId != null) LavenderAccent else themeColors.textPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    AnimatedVisibility(visible = searchExpanded || state.query.isNotBlank()) {
                        GlassSearchField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChanged,
                            placeholder = "Search manga, manhwa, webtoons...",
                            onSearch = viewModel::loadCatalog,
                            onClear = {
                                viewModel.onQueryChanged("")
                                viewModel.loadCatalog()
                            },
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (state.query.isBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlumModePill(
                                    label = "Popular",
                                    selected = state.browseMode == MangaBrowseMode.POPULAR,
                                    onClick = { viewModel.selectBrowseMode(MangaBrowseMode.POPULAR) }
                                )
                                PlumModePill(
                                    label = "Latest",
                                    selected = state.browseMode == MangaBrowseMode.LATEST,
                                    onClick = { viewModel.selectBrowseMode(MangaBrowseMode.LATEST) }
                                )
                            }
                        } else {
                            Text(
                                text = "Search Results",
                                color = themeColors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PlumSurfaceElevated)
                                .border(
                                    width = 1.dp,
                                    color = if (state.selectedSourceId != null) LavenderAccent.copy(alpha = 0.45f)
                                    else themeColors.borderSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { showProviderSheet = true }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = activeSourceName ?: "All Sources",
                                color = if (state.selectedSourceId != null) LavenderAccent else TextMutedPlum,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    GlassSearchField(
                        value = state.query,
                        onValueChange = viewModel::onQueryChanged,
                        placeholder = if (activeSourceName != null) {
                            "Search $activeSourceName..."
                        } else {
                            "Search manga..."
                        },
                        onSearch = viewModel::loadCatalog,
                        onClear = {
                            viewModel.onQueryChanged("")
                            viewModel.loadCatalog()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when {
                        state.isLoading -> {
                            CircularProgressIndicator(
                                color = LavenderAccent,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }

                        state.error != null && state.items.isEmpty() -> {
                            EmptyStateView(
                                icon = Icons.Outlined.ErrorOutline,
                                title = "Source error",
                                description = state.error.orEmpty(),
                                actionLabel = "Retry",
                                onAction = viewModel::loadCatalog
                            )
                        }

                        state.installedExtensions.isEmpty() -> {
                            EmptyStateView(
                                icon = Icons.Outlined.AutoStories,
                                title = "No manga sources installed",
                                description = "Install an Aniyomi manga extension in Settings -> Manga Source to browse and read chapters.",
                                actionLabel = "Open Manga Source",
                                onAction = onOpenMangaSourceSettings
                            )
                        }

                        state.items.isEmpty() -> {
                            EmptyStateView(
                                icon = Icons.Outlined.AutoStories,
                                title = "No results from this source",
                                description = "Try another search query, switch provider, or toggle Popular / Latest.",
                                actionLabel = "Retry",
                                onAction = viewModel::loadCatalog
                            )
                        }

                        else -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (showTopHeader && state.query.isBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = activeSourceName ?: "All Sources",
                                            color = KestrelTheme.colors.textPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            PlumModePill(
                                                label = "Popular",
                                                selected = state.browseMode == MangaBrowseMode.POPULAR,
                                                onClick = { viewModel.selectBrowseMode(MangaBrowseMode.POPULAR) }
                                            )
                                            PlumModePill(
                                                label = "Latest",
                                                selected = state.browseMode == MangaBrowseMode.LATEST,
                                                onClick = { viewModel.selectBrowseMode(MangaBrowseMode.LATEST) }
                                            )
                                        }
                                    }
                                }
                                MangaPaginatedGrid(
                                    items = state.items,
                                    hasNextPage = state.hasNextPage,
                                    isLoadingMore = state.isLoadingMore,
                                    bottomPadding = navClearance + 22.dp,
                                    onLoadMore = viewModel::loadNextPage,
                                    onOpenManga = onOpenManga
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showProviderSheet) {
            MangaProviderSelectorSheet(
                sources = sources,
                duplicateSourceNames = duplicateSourceNames,
                selectedSourceId = state.selectedSourceId,
                onSelectSource = { id ->
                    viewModel.selectSource(id)
                    showProviderSheet = false
                },
                onManageSources = {
                    showProviderSheet = false
                    onOpenMangaSourceSettings()
                },
                onDismiss = { showProviderSheet = false }
            )
        }
    }
}

@Composable
private fun MangaPaginatedGrid(
    items: List<MangaSummary>,
    hasNextPage: Boolean,
    isLoadingMore: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onLoadMore: () -> Unit,
    onOpenManga: (MangaSummary) -> Unit
) {
    val gridState = rememberLazyGridState()
    val distinctItems = remember(items) { items.distinctBy { it.id } }

    LaunchedEffect(gridState, distinctItems.size, hasNextPage, isLoadingMore) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, total) ->
                if (total > 0 && lastVisible >= total - 6 && hasNextPage && !isLoadingMore) {
                    onLoadMore()
                }
            }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(3),
        flingBehavior = rememberKestrelFling(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 6.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(distinctItems, key = { it.id }) { manga ->
            MangaPosterTile(
                manga = manga,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenManga(manga) }
            )
        }

        if (isLoadingMore || (!hasNextPage && distinctItems.isNotEmpty())) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "grid_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoadingMore) {
                        CircularProgressIndicator(
                            color = LavenderAccent,
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = "That's everything",
                            color = TextMutedPlum,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MangaPosterTile(
    manga: MangaSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .posterReveal()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(PlumSurface)
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
        ) {
            MangaCoverImage(
                url = manga.coverUrl,
                headers = manga.coverHeaders,
                contentDescription = manga.title,
                width = 300,
                height = 450,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, KestrelTheme.colors.canvas.copy(alpha = 0.55f)),
                            startY = 180f
                        )
                    )
            )
            if (manga.rating != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f", manga.rating),
                        color = Color(0xFFF5C518),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(KestrelTheme.colors.surfaceLow.copy(alpha = 0.86f))
                        .border(1.dp, LavenderAccent.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = manga.sourceName.uppercase(Locale.US),
                        color = LavenderBright,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = manga.title,
            color = KestrelTheme.colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp
        )
        manga.author?.takeIf { it.isNotBlank() }?.let { author ->
            Text(
                text = author,
                color = TextMutedPlum,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlumCircleAction(
    size: androidx.compose.ui.unit.Dp = 40.dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(PlumSurfaceElevated)
            .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun PlumModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) LavenderAccent else PlumSurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) KestrelTheme.colors.onAccent else TextMutedPlum,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MangaCoverImage(
    url: String?,
    headers: Map<String, String>,
    contentDescription: String,
    width: Int,
    height: Int,
    modifier: Modifier = Modifier
) {
    val request = rememberKestrelImageRequest(url = url, headers = headers, width = width, height = height)
    if (request != null) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(PlumSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoStories,
                contentDescription = null,
                tint = TextMutedPlum.copy(alpha = 0.5f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun MangaProviderSelectorSheet(
    sources: List<MangaSourceDescriptor>,
    duplicateSourceNames: Map<String, Int>,
    selectedSourceId: String?,
    onSelectSource: (String?) -> Unit,
    onManageSources: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KestrelTheme.colors
    var filterQuery by remember { mutableStateOf("") }
    val filteredSources = remember(sources, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) sources
        else sources.filter {
            it.name.lowercase(Locale.US).contains(q) || it.lang.lowercase(Locale.US).contains(q)
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manga Providers",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${sources.size} installed source${if (sources.size == 1) "" else "s"}",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                PlumCircleAction(size = 34.dp, onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (sources.size > 5) {
                GlassSearchField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = "Filter manga providers...",
                    onSearch = {},
                    onClear = { filterQuery = "" }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "manga_src_all") {
                    val isSelected = selectedSourceId == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colors.accent.copy(alpha = 0.16f)
                                else colors.surfaceLow
                            )
                            .border(
                                1.dp,
                                if (isSelected) colors.accent.copy(alpha = 0.55f) else colors.borderSubtle,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectSource(null) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "All Sources",
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                items(filteredSources, key = { it.id }) { src ->
                    val isSelected = selectedSourceId == src.id
                    val label = if ((duplicateSourceNames[src.name] ?: 0) > 1) {
                        "${src.name} (${src.lang.uppercase(Locale.US)})"
                    } else {
                        src.name
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colors.accent.copy(alpha = 0.16f)
                                else colors.surfaceLow
                            )
                            .border(
                                1.dp,
                                if (isSelected) colors.accent.copy(alpha = 0.55f) else colors.borderSubtle,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectSource(src.id) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (src.lang.isNotBlank()) {
                                Text(
                                    text = src.lang.uppercase(Locale.US),
                                    color = colors.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accent.copy(alpha = 0.14f))
                    .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onManageSources)
                    .padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Manage Manga Sources",
                    color = colors.accent,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
