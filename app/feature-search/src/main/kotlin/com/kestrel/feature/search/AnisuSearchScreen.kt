// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.SearchContentCategory
import com.kestrel.feature.home.AnisuPosterCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnisuSearchScreen(
    uiState: SearchUiState,
    settings: AnisuUiRedesignSettings,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (SearchContentCategory) -> Unit,
    onSearchSubmit: () -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    var filtersExpanded by remember { mutableStateOf(false) }
    var selectedGenre by remember { mutableStateOf("All") }
    var selectedYear by remember { mutableStateOf("Any Year") }
    var selectedSort by remember { mutableStateOf("Trending") }
    var selectedStatus by remember { mutableStateOf("Any") }

    val genres = listOf("All", "Action", "Adventure", "Fantasy", "Comedy", "Sci-Fi", "Mystery", "Drama", "Romance")
    val years = listOf("Any Year", "2026", "2025", "2024", "2023", "Classic")
    val sorts = listOf("Trending", "Top Rated", "Most Popular", "Newest")
    val statuses = listOf("Any", "Airing", "Finished", "Upcoming")

    val accent = settings.colorSwatch.primaryColor()
    val onAccent = settings.colorSwatch.onPrimaryColor()

    val rawItems = remember(uiState.groups, uiState.discoveryItems, uiState.phoneSuggestions, uiState.query) {
        when {
            uiState.groups.isNotEmpty() -> uiState.groups.flatMap { it.items }
            uiState.phoneSuggestions.isNotEmpty() -> uiState.phoneSuggestions
            else -> uiState.discoveryItems
        }
    }

    val filteredItems = remember(rawItems, selectedGenre, selectedYear, selectedSort) {
        rawItems
            .filter { item ->
                (selectedGenre == "All" || item.genres.any { it.equals(selectedGenre, ignoreCase = true) }) &&
                    (selectedYear == "Any Year" ||
                        (selectedYear == "Classic" && (item.year ?: 9999) < 2020) ||
                        item.year?.toString() == selectedYear)
            }
            .let { list ->
                when (selectedSort) {
                    "Top Rated" -> list.sortedByDescending { it.rating ?: 0.0 }
                    "Newest" -> list.sortedByDescending { it.year ?: 0 }
                    else -> list
                }
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnisuAmbientCirclesBackground(settings = settings)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            // Frosted Glass Search Input Bar + Filter Trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnisuFrostedCard(
                    blurSettings = settings.frostedBlur,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                        BasicTextField(
                            value = uiState.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (uiState.query.isEmpty()) {
                                    Text(
                                        text = "Search anime, movies, series...",
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 15.sp
                                    )
                                }
                                inner()
                            }
                        )
                        if (uiState.query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onQueryChange("") }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(if (filtersExpanded) accent else Color(0xFF1A1E26).copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { filtersExpanded = !filtersExpanded },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Filters",
                        tint = if (filtersExpanded) onAccent else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Media Category Segmented Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SearchContentCategory.entries) { cat ->
                    val active = cat == uiState.selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                            .clickable { onSelectCategory(cat) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat.displayName,
                            color = if (active) onAccent else Color.White.copy(alpha = 0.82f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Expandable Anisu Search Filter Panel
            AnimatedVisibility(visible = filtersExpanded) {
                AnisuFrostedCard(
                    blurSettings = settings.frostedBlur,
                    isMenuSurface = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChipGroup("Genre", genres, selectedGenre, accent, onAccent) { selectedGenre = it }
                        FilterChipGroup("Year", years, selectedYear, accent, onAccent) { selectedYear = it }
                        FilterChipGroup("Status", statuses, selectedStatus, accent, onAccent) { selectedStatus = it }
                        FilterChipGroup("Sort", sorts, selectedSort, accent, onAccent) { selectedSort = it }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredItems, key = { "${it.providerId}_${it.id}" }) { item ->
                    AnisuPosterCard(item = item, onClick = { onOpenDetails(item) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterChipGroup(
    label: String,
    options: List<String>,
    selected: String,
    accent: Color,
    onAccent: Color,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.62f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                val active = option == selected
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                        .clickable { onSelect(option) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = option,
                        color = if (active) onAccent else Color.White.copy(alpha = 0.84f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
