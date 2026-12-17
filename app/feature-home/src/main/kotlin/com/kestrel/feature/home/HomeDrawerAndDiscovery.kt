// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.home

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.KestrelThemeIconTile
import com.kestrel.core.designsystem.rememberAuraResolvedStyle

enum class DiscoverCategory(val label: String) {
    MOVIES("Movies"),
    TV_SHOWS("TV shows"),
    ANIME("Anime"),
    FOR_YOU("For you")
}

/**
 * Swipe-in / Hamburger Home Navigation Drawer with TMDB Genre Discovery (plus clear
 * "Connect TMDB API" notice when unconnected) and direct 1-tap Music & IPTV destinations.
 */
@Composable
fun KestrelHomeDrawerContent(
    tmdbConnected: Boolean,
    selectedCategory: DiscoverCategory,
    selectedGenre: String?,
    availableGenres: List<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (DiscoverCategory) -> Unit,
    onSelectGenre: (String?) -> Unit,
    onOpenMusic: () -> Unit,
    onOpenIptv: () -> Unit,
    onOpenConnectApi: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onSubmitSearch: () -> Unit = {}
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(310.dp)
            .background(Color(0xF2121318))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Kizaku", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = accent) },
            placeholder = { Text("Search movies, shows, anime...", fontSize = 13.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = accent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                focusedPlaceholderColor = Color.White.copy(alpha = 0.60f),
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.60f),
                cursorColor = accent
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (!tmdbConnected) {
            AnisuFrostedCard(
                blurSettings = style.blurSettings,
                modifier = Modifier.fillMaxWidth().clickable { onOpenConnectApi() }
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Connect TMDB / Integration API", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = accent)
                    Text(
                        "Connect your TMDB API key in Settings -> Integrations to browse genres, posters & live search.",
                        fontSize = 12.sp,
                        color = style.textSecondary
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item { DrawerNavItem(Icons.Outlined.VideoLibrary, "Library", false, accent, onAccent, onOpenLibrary) }
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("DISCOVER & GENRES", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = style.textSecondary)
            }
            item {
                DrawerNavItem(Icons.Outlined.Movie, "Movies", selectedCategory == DiscoverCategory.MOVIES, accent, onAccent) {
                    onSelectCategory(DiscoverCategory.MOVIES)
                }
            }
            item {
                DrawerNavItem(Icons.Outlined.Tv, "TV shows", selectedCategory == DiscoverCategory.TV_SHOWS, accent, onAccent) {
                    onSelectCategory(DiscoverCategory.TV_SHOWS)
                }
            }
            item {
                DrawerNavItem(Icons.Outlined.Explore, "Anime", selectedCategory == DiscoverCategory.ANIME, accent, onAccent) {
                    onSelectCategory(DiscoverCategory.ANIME)
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    items(availableGenres) { genre ->
                        val active = selectedGenre == genre
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) accent else Color.White.copy(alpha = 0.08f))
                                .clickable { onSelectGenre(if (active) null else genre) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(genre, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) onAccent else Color.White)
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("MEDIA DESTINATIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = style.textSecondary)
            }
            item { DrawerNavItem(Icons.Outlined.MusicNote, "Music", false, accent, onAccent, onOpenMusic) }
            item { DrawerNavItem(Icons.Outlined.LiveTv, "IPTV", false, accent, onAccent, onOpenIptv) }
            item {
                Spacer(modifier = Modifier.height(6.dp))
                DrawerNavItem(Icons.Outlined.PersonOutline, "Profile", false, accent, onAccent, onOpenProfile)
            }
            item { DrawerNavItem(Icons.Outlined.Settings, "Settings", false, accent, onAccent, onOpenSettings) }
        }
    }
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else Color.Transparent)
            .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selected) {
            Icon(icon, null, tint = onAccent, modifier = Modifier.size(20.dp))
        } else {
            KestrelThemeIconTile(icon = icon, size = 32.dp)
        }
        Text(
            label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) onAccent else Color.White
        )
    }
}
