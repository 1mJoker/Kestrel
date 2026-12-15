// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.LocalKestrelColors
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.kestrelSettingsGlass
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.domain.model.PluginInstallState
import com.kestrel.domain.model.PluginMetadata
import com.kestrel.domain.model.RepoConfig
import com.kestrel.domain.model.RepoType
import java.util.Locale

@Immutable
private data class SourceEcosystemSpec(
    val type: RepoType,
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector,
    val accentColor: Color
)

private val SOURCE_ECOSYSTEM_SPECS: List<SourceEcosystemSpec> = listOf(
    SourceEcosystemSpec(
        type = RepoType.CLOUDSTREAM,
        title = "CloudStream",
        subtitle = "CS3 extensions for movies, anime & series",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.CloudQueue,
        accentColor = Color(0xFF38BDF8)
    ),
    SourceEcosystemSpec(
        type = RepoType.NUVIO,
        title = "Nuvio",
        subtitle = "JavaScript streaming scrapers & direct hosts",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.Bolt,
        accentColor = Color(0xFFA855F7)
    ),
    SourceEcosystemSpec(
        type = RepoType.VEGA,
        title = "Vega",
        subtitle = "Vega manifest providers & multi-host mirrors",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.MovieFilter,
        accentColor = Color(0xFFEC4899)
    ),
    SourceEcosystemSpec(
        type = RepoType.ANYMEX,
        title = "AnymeX · Sora & Mangayomi",
        subtitle = "Sora JS modules, Mangayomi & anime sources",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.Extension,
        accentColor = Color(0xFF2DD4BF)
    ),
    SourceEcosystemSpec(
        type = RepoType.SEANIME,
        title = "Seanime",
        subtitle = "Seanime Go/JS anime & torrent extensions",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.Explore,
        accentColor = Color(0xFF818CF8)
    ),
    SourceEcosystemSpec(
        type = RepoType.SKYSTREAM,
        title = "SkyStream",
        subtitle = "SkyStream native plugin repositories",
        group = "COMPATIBLE SCRIPT ENGINES",
        icon = Icons.Outlined.Terminal,
        accentColor = Color(0xFF60A5FA)
    ),
    SourceEcosystemSpec(
        type = RepoType.ZANGETSU,
        title = "Zangetsu",
        subtitle = "Zangetsu compatible stream bundles",
        group = "COMPATIBLE SCRIPT ENGINES",
        icon = Icons.Outlined.Speed,
        accentColor = Color(0xFFF59E0B)
    ),
    SourceEcosystemSpec(
        type = RepoType.HIKARI,
        title = "Hikari",
        subtitle = "Hikari legacy script repositories",
        group = "COMPATIBLE SCRIPT ENGINES",
        icon = Icons.Outlined.PlayArrow,
        accentColor = Color(0xFFFB7185)
    ),
    SourceEcosystemSpec(
        type = RepoType.ECHO,
        title = "Echo Music & Radio",
        subtitle = "Audio, lyrics & music streaming extensions",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.LibraryMusic,
        accentColor = Color(0xFF34D399)
    ),
    SourceEcosystemSpec(
        type = RepoType.LEGADO,
        title = "Legado",
        subtitle = "Rule-based book & light novel repositories",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.AutoStories,
        accentColor = Color(0xFFFBBF24)
    ),
    SourceEcosystemSpec(
        type = RepoType.HOME_SERVER,
        title = "Home Server",
        subtitle = "Self-hosted Jellyfin, Plex & LAN media endpoints",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.Dns,
        accentColor = Color(0xFF22D3EE)
    ),
    SourceEcosystemSpec(
        type = RepoType.STREMIO,
        title = "Stremio Addons",
        subtitle = "Manifest v3 community streaming addons",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.CloudQueue,
        accentColor = Color(0xFF9333EA)
    )
)

@Composable
internal fun RepoThemeScopeHost(
    content: @Composable (headerTextColor: Color, headerSubtextColor: Color) -> Unit
) {
    val outer = KestrelTheme.colors
    val useWhiteCardsOnDark = outer.useWhiteRepoCards && !outer.isLightTheme
    val scopedColors = outer.forRepoCardScope()
    val backdrop = if (useWhiteCardsOnDark) Color(0xFF07050E) else outer.canvas
    val headerPrimary = if (useWhiteCardsOnDark) Color.White else scopedColors.textPrimary
    val headerSecondary = if (useWhiteCardsOnDark) Color(0xFFC2BDD6) else scopedColors.textSecondary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop)
    ) {
        CompositionLocalProvider(LocalKestrelColors provides scopedColors) {
            content(headerPrimary, headerSecondary)
        }
    }
}

/**
 * 3-Level Categorized Stream Repository Hub:
 * - Level 1: Source Ecosystems Directory (CloudStream, Nuvio, Vega, AnymeX/Sora, Seanime, SkyStream, etc.)
 * - Level 2: Clicking any Source opens ONLY that Source's Repositories with search, copy, refresh, delete & add.
 * - Level 3: Clicking any Repository calls [onOpenRepoDetail] -> opens [RepoDetailPage] showing all providers in that repo.
 */
@Composable
internal fun RepoInstallsPage(
    state: SettingsUiState,
    onBack: () -> Unit,
    onOpenPluginDownload: () -> Unit,
    onOpenRepoDetail: (String) -> Unit,
    onRepoInputChanged: (String) -> Unit,
    onAddRepo: () -> Unit,
    onRefreshAll: () -> Unit,
    onUpdateAll: () -> Unit,
    onUninstallAll: () -> Unit,
    onRefreshRepo: (String) -> Unit,
    onInstallAllInRepo: (String) -> Unit,
    onDeleteRepo: (String) -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onTogglePluginEnabled: (String, Boolean) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit
) = RepoThemeScopeHost { headerTextColor, headerSubtextColor ->
    var selectedEcosystem by remember { mutableStateOf<RepoType?>(null) }
    var showAddRepoDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedEcosystem != null) {
        selectedEcosystem = null
    }

    AnimatedContent(
        targetState = selectedEcosystem,
        label = "kestrel_repo_ecosystem_drilldown"
    ) { activeType ->
        if (activeType == null) {
            // LEVEL 1: SOURCE ECOSYSTEMS DIRECTORY
            SourceEcosystemsHubContent(
                state = state,
                headerTextColor = headerTextColor,
                headerSubtextColor = headerSubtextColor,
                onBack = onBack,
                onSelectEcosystem = { selectedEcosystem = it },
                onOpenAddRepo = { showAddRepoDialog = true },
                onOpenPluginDownload = onOpenPluginDownload,
                onOpenRepoDetail = onOpenRepoDetail,
                onRefreshAll = onRefreshAll,
                onUpdateAll = onUpdateAll,
                onUninstallAll = onUninstallAll,
                onDismissBanner = onDismissBanner
            )
        } else {
            // LEVEL 2: SELECTED SOURCE ECOSYSTEM REPOSITORIES
            val spec = SOURCE_ECOSYSTEM_SPECS.firstOrNull { it.type == activeType }
                ?: SourceEcosystemSpec(
                    type = activeType,
                    title = activeType.ecosystemAppName,
                    subtitle = "Installed ${activeType.ecosystemAppName} repositories",
                    group = "SOURCES",
                    icon = Icons.Outlined.Extension,
                    accentColor = KestrelTheme.colors.accent
                )
            EcosystemRepositoriesContent(
                spec = spec,
                state = state,
                headerTextColor = headerTextColor,
                headerSubtextColor = headerSubtextColor,
                onBack = { selectedEcosystem = null },
                onOpenAddRepo = { showAddRepoDialog = true },
                onOpenRepoDetail = onOpenRepoDetail,
                onRefreshRepo = onRefreshRepo,
                onInstallAllInRepo = onInstallAllInRepo,
                onDeleteRepo = onDeleteRepo,
                onInstallOrUpdatePlugin = onInstallOrUpdatePlugin,
                onUninstallPlugin = onUninstallPlugin,
                onTogglePluginEnabled = onTogglePluginEnabled,
                onOpenPluginSettings = onOpenPluginSettings,
                onDismissBanner = onDismissBanner
            )
        }
    }

    if (showAddRepoDialog) {
        AddRepositoryModal(
            input = state.actions.pluginRepoInput,
            isAdding = state.actions.isAddingPluginRepo,
            ecosystemHint = selectedEcosystem?.ecosystemAppName,
            onInputChanged = onRepoInputChanged,
            onDismiss = { showAddRepoDialog = false },
            onConfirm = {
                onAddRepo()
                showAddRepoDialog = false
            }
        )
    }
}

// ============================================================================
// LEVEL 1: SOURCE ECOSYSTEMS DIRECTORY
// ============================================================================

@Composable
private fun SourceEcosystemsHubContent(
    state: SettingsUiState,
    headerTextColor: Color,
    headerSubtextColor: Color,
    onBack: () -> Unit,
    onSelectEcosystem: (RepoType) -> Unit,
    onOpenAddRepo: () -> Unit,
    onOpenPluginDownload: () -> Unit,
    onOpenRepoDetail: (String) -> Unit,
    onRefreshAll: () -> Unit,
    onUpdateAll: () -> Unit,
    onUninstallAll: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    var showOverflowMenu by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    val allRepos = remember(state.pluginRepos, state.stremioRepos) {
        (state.pluginRepos + state.stremioRepos).distinctBy { it.id }
    }
    val allPlugins = remember(state.allNonStremioPlugins, state.stremioAddons) {
        (state.allNonStremioPlugins + state.stremioAddons).distinctBy { it.id }
    }

    val reposByType = remember(allRepos) { allRepos.groupBy { it.type } }
    val pluginsByType = remember(allPlugins) { allPlugins.groupBy { it.repoType } }
    val q = searchQuery.trim().lowercase(Locale.US)

    val matchingRepos = remember(allRepos, q) {
        if (q.isEmpty()) emptyList()
        else allRepos.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.url.lowercase(Locale.US).contains(q) ||
                it.type.ecosystemAppName.lowercase(Locale.US).contains(q)
        }
    }

    val groupedSpecs = remember(q, reposByType) {
        SOURCE_ECOSYSTEM_SPECS
            .filter { spec ->
                q.isEmpty() ||
                    spec.title.lowercase(Locale.US).contains(q) ||
                    spec.subtitle.lowercase(Locale.US).contains(q)
            }
            .groupBy { it.group }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        // Header
        item(key = "hub_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RepoOrbButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Stream Sources",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = headerTextColor,
                        maxLines = 1
                    )
                    Text(
                        text = "${allRepos.size} repos · ${state.installedPluginsCount} installed providers",
                        fontSize = 12.sp,
                        color = headerSubtextColor,
                        maxLines = 1
                    )
                }
                RepoOrbButton(
                    icon = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                    contentDescription = "Search sources",
                    onClick = {
                        showSearch = !showSearch
                        if (!showSearch) searchQuery = ""
                    }
                )
                RepoOrbButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Add repository",
                    highlight = true,
                    onClick = onOpenAddRepo
                )
                Box {
                    RepoOrbButton(
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = "More actions",
                        onClick = { showOverflowMenu = true }
                    )
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Explore All Plugins") },
                            leadingIcon = { Icon(Icons.Outlined.Explore, null) },
                            onClick = {
                                showOverflowMenu = false
                                onOpenPluginDownload()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Refresh All Repos") },
                            leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                            onClick = {
                                showOverflowMenu = false
                                onRefreshAll()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Update All Installed") },
                            leadingIcon = { Icon(Icons.Outlined.SystemUpdate, null) },
                            onClick = {
                                showOverflowMenu = false
                                onUpdateAll()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Uninstall All Plugins") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                            onClick = {
                                showOverflowMenu = false
                                onUninstallAll()
                            }
                        )
                    }
                }
            }
        }

        // Banner feedback
        if (!state.bannerMessage.isNullOrBlank()) {
            item(key = "hub_banner") {
                RepoBannerCard(
                    message = state.bannerMessage.orEmpty(),
                    isError = state.actions.bannerIsError,
                    onDismiss = onDismissBanner
                )
            }
        }

        // Search input
        if (showSearch) {
            item(key = "hub_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search source ecosystems or repositories...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.textMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = repoTextFieldColors()
                )
            }
        }

        // Quick action strip
        item(key = "hub_quick_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .kestrelSettingsGlass(liquid, cornerRadius = 16.dp)
                        .clickable(onClick = onOpenPluginDownload)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Explore, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Explore Plugins", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Browse every provider", color = colors.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .kestrelSettingsGlass(liquid, cornerRadius = 16.dp)
                        .clickable(enabled = !state.actions.isRefreshingAllRepos, onClick = onRefreshAll)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.actions.isRefreshingAllRepos) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accent)
                        } else {
                            Icon(Icons.Outlined.Refresh, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text("Sync All", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Check repo updates", color = colors.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Direct repo search hits when typing
        if (q.isNotEmpty() && matchingRepos.isNotEmpty()) {
            item(key = "hub_search_hits_title") {
                Text(
                    text = "MATCHING REPOSITORIES (${matchingRepos.size})",
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }
            items(matchingRepos, key = { "search_repo_${it.id}" }) { repo ->
                val count = state.pluginCountByRepo[repo.id] ?: allPlugins.count { it.repoId == repo.id }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kestrelSettingsGlass(liquid, cornerRadius = 16.dp)
                        .clickable { onOpenRepoDetail(repo.id) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RepoAvatarBadge(name = repo.name, iconUrl = repo.iconUrl, tint = colors.accent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(repo.name, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${repo.type.ecosystemAppName} · $count providers", color = colors.textSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                }
            }
        }

        // Categorized Source Ecosystem Cards
        groupedSpecs.forEach { (groupTitle, specs) ->
            item(key = "group_$groupTitle") {
                Text(
                    text = groupTitle,
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            items(specs, key = { "eco_${it.type.name}" }) { spec ->
                val ecoRepos = reposByType[spec.type].orEmpty()
                val ecoPlugins = pluginsByType[spec.type].orEmpty()
                val installedCount = ecoPlugins.count {
                    it.installState == PluginInstallState.INSTALLED || it.installState == PluginInstallState.UPDATE_AVAILABLE
                }
                val statusLabel = when {
                    ecoRepos.isEmpty() && installedCount == 0 -> "Not set up"
                    installedCount > 0 -> "${ecoRepos.size} ${if (ecoRepos.size == 1) "repo" else "repos"} · $installedCount installed"
                    else -> "${ecoRepos.size} ${if (ecoRepos.size == 1) "repo" else "repos"} · ${ecoPlugins.size} available"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                        .clickable { onSelectEcosystem(spec.type) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(spec.accentColor.copy(alpha = 0.16f))
                            .border(1.dp, spec.accentColor.copy(alpha = 0.34f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            tint = spec.accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = spec.title,
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ecoRepos.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(spec.accentColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${ecoRepos.size}",
                                        color = spec.accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = statusLabel,
                            color = if (ecoRepos.isNotEmpty()) spec.accentColor else colors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = spec.subtitle,
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Open ${spec.title}",
                        tint = colors.textMuted
                    )
                }
            }
        }
    }
}

// ============================================================================
// LEVEL 2: SELECTED ECOSYSTEM REPOSITORIES SCREEN
// ============================================================================

@Composable
private fun EcosystemRepositoriesContent(
    spec: SourceEcosystemSpec,
    state: SettingsUiState,
    headerTextColor: Color,
    headerSubtextColor: Color,
    onBack: () -> Unit,
    onOpenAddRepo: () -> Unit,
    onOpenRepoDetail: (String) -> Unit,
    onRefreshRepo: (String) -> Unit,
    onInstallAllInRepo: (String) -> Unit,
    onDeleteRepo: (String) -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onTogglePluginEnabled: (String, Boolean) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }

    val ecoRepos = remember(state.pluginRepos, state.stremioRepos, spec.type) {
        (state.pluginRepos + state.stremioRepos)
            .distinctBy { it.id }
            .filter { it.type == spec.type }
    }
    val ecoPlugins = remember(state.allNonStremioPlugins, state.stremioAddons, spec.type) {
        (state.allNonStremioPlugins + state.stremioAddons)
            .distinctBy { it.id }
            .filter { it.repoType == spec.type }
    }
    val installedEcoPlugins = remember(ecoPlugins) {
        ecoPlugins.filter {
            it.installState == PluginInstallState.INSTALLED || it.installState == PluginInstallState.UPDATE_AVAILABLE
        }
    }

    val q = searchQuery.trim().lowercase(Locale.US)
    val visibleRepos = remember(ecoRepos, q, filterMode) {
        ecoRepos.filter { repo ->
            val matchesQuery = q.isEmpty() ||
                repo.name.lowercase(Locale.US).contains(q) ||
                repo.url.lowercase(Locale.US).contains(q) ||
                repo.description.lowercase(Locale.US).contains(q)
            val matchesFilter = when (filterMode) {
                "Healthy" -> repo.isHealthy && repo.lastError.isNullOrBlank()
                "Issues" -> !repo.isHealthy || !repo.lastError.isNullOrBlank()
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        // Level 2 Header
        item(key = "eco_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RepoOrbButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back to Sources",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.title,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = headerTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ecoRepos.size} ${if (ecoRepos.size == 1) "repository" else "repositories"} · ${installedEcoPlugins.size} installed",
                        fontSize = 12.sp,
                        color = headerSubtextColor
                    )
                }
                RepoOrbButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Add ${spec.title} repo",
                    highlight = true,
                    onClick = onOpenAddRepo
                )
            }
        }

        if (!state.bannerMessage.isNullOrBlank()) {
            item(key = "eco_banner") {
                RepoBannerCard(
                    message = state.bannerMessage.orEmpty(),
                    isError = state.actions.bannerIsError,
                    onDismiss = onDismissBanner
                )
            }
        }

        // Search & Filter Bar
        item(key = "eco_search_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${spec.title} repositories...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.textMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = repoTextFieldColors()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Healthy", "Issues").forEach { mode ->
                        val selected = filterMode == mode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) spec.accentColor else colors.surface)
                                .border(
                                    1.dp,
                                    if (selected) spec.accentColor else colors.borderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { filterMode = mode }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = mode,
                                color = if (selected) Color.Black else colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Repositories Section Label
        item(key = "eco_repos_label") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REPOSITORIES (${visibleRepos.size})",
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "Tap any repo to browse providers",
                    color = colors.textMuted,
                    fontSize = 11.sp
                )
            }
        }

        if (visibleRepos.isEmpty()) {
            item(key = "eco_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(spec.icon, null, tint = spec.accentColor, modifier = Modifier.size(34.dp))
                    Text(
                        text = "No ${spec.title} repositories yet",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Add a repository URL or shortcode to load all providers from ${spec.title}.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = onOpenAddRepo,
                        colors = ButtonDefaults.buttonColors(containerColor = spec.accentColor, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add ${spec.title} Repo", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            items(visibleRepos, key = { "eco_repo_${it.id}" }) { repo ->
                val pluginCount = state.pluginCountByRepo[repo.id]
                    ?: ecoPlugins.count { it.repoId == repo.id }
                val isRefreshing = repo.id in state.actions.refreshingRepoIds
                val isInstallingAll = repo.id in state.actions.installingRepoIds
                val hasError = !repo.isHealthy || !repo.lastError.isNullOrBlank()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                        .clickable { onOpenRepoDetail(repo.id) }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RepoAvatarBadge(name = repo.name, iconUrl = repo.iconUrl, tint = spec.accentColor)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = repo.name.ifBlank { repo.url },
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(spec.accentColor.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = spec.type.ecosystemAppName,
                                        color = spec.accentColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (hasError) {
                                Text(
                                    text = repo.lastError?.take(72) ?: "Load failed — tap refresh to retry",
                                    color = colors.statusError,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "$pluginCount ${if (pluginCount == 1) "provider" else "providers"} available",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                    }

                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, repo.name, repo.url)
                                    Toast.makeText(context, "Repository URL copied", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Outlined.ContentCopy, "Copy URL", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onRefreshRepo(repo.id) },
                                enabled = !isRefreshing
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = spec.accentColor)
                                } else {
                                    Icon(Icons.Outlined.Refresh, "Refresh repo", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = { onDeleteRepo(repo.id) }
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, "Remove repo", tint = colors.statusError, modifier = Modifier.size(18.dp))
                            }
                        }

                        OutlinedButton(
                            onClick = { onInstallAllInRepo(repo.id) },
                            enabled = !isInstallingAll && pluginCount > 0,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            if (isInstallingAll) {
                                CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = spec.accentColor)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("Install All", fontSize = 12.sp, color = colors.textPrimary)
                        }
                    }
                }
            }

            item(key = "eco_add_more_btn") {
                OutlinedButton(
                    onClick = onOpenAddRepo,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Add, null, tint = spec.accentColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add ${spec.title} Repository", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Installed Providers section inside this Ecosystem
        if (installedEcoPlugins.isNotEmpty()) {
            item(key = "eco_installed_header") {
                Text(
                    text = "INSTALLED ${spec.title.uppercase(Locale.US)} PROVIDERS (${installedEcoPlugins.size})",
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                )
            }
            items(installedEcoPlugins, key = { "inst_${it.id}" }) { plugin ->
                ProviderPluginCard(
                    plugin = plugin,
                    repoName = state.repoNameById[plugin.repoId] ?: spec.title,
                    isBusy = plugin.id in state.actions.busyPluginIds,
                    isConfigurable = plugin.id in state.configurablePluginIds,
                    showEnableToggle = true,
                    onInstallOrUpdate = { onInstallOrUpdatePlugin(plugin) },
                    onUninstall = { onUninstallPlugin(plugin.id) },
                    onToggleEnabled = { onTogglePluginEnabled(plugin.id, it) },
                    onOpenSettings = { onOpenPluginSettings(plugin) }
                )
            }
        }
    }
}

// ============================================================================
// LEVEL 3: REPOSITORY DETAIL (ALL PROVIDERS INSIDE SELECTED REPOSITORY)
// ============================================================================

@Composable
internal fun RepoDetailPage(
    state: SettingsUiState,
    repo: RepoConfig,
    onBack: () -> Unit,
    onRefreshRepo: () -> Unit,
    onInstallAll: () -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit,
    onTestPlugin: (PluginMetadata) -> Unit = {}
) = RepoThemeScopeHost { headerTextColor, headerSubtextColor ->
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val repoPlugins = remember(state.allNonStremioPlugins, state.stremioAddons, repo.id) {
        (state.allNonStremioPlugins + state.stremioAddons)
            .distinctBy { it.id }
            .filter { it.repoId == repo.id }
    }

    val categories = remember(repoPlugins) {
        val dynamic = repoPlugins.flatMap { it.tvTypes }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        listOf("All", "Installed") + dynamic.take(6)
    }

    val q = searchQuery.trim().lowercase(Locale.US)
    val filteredPlugins = remember(repoPlugins, q, selectedCategory) {
        repoPlugins.filter { plugin ->
            val matchesQuery = q.isEmpty() ||
                plugin.displayName.lowercase(Locale.US).contains(q) ||
                plugin.description.lowercase(Locale.US).contains(q) ||
                plugin.language.lowercase(Locale.US).contains(q)
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Installed" -> plugin.installState == PluginInstallState.INSTALLED ||
                    plugin.installState == PluginInstallState.UPDATE_AVAILABLE
                else -> plugin.tvTypes.any { it.equals(selectedCategory, ignoreCase = true) }
            }
            matchesQuery && matchesCat
        }
    }

    val isRefreshing = repo.id in state.actions.refreshingRepoIds
    val isInstallingAll = repo.id in state.actions.installingRepoIds

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item(key = "rd_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RepoOrbButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = repo.name.ifBlank { repo.type.ecosystemAppName },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = headerTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${repo.type.ecosystemAppName} · ${repoPlugins.size} providers",
                        fontSize = 12.sp,
                        color = headerSubtextColor
                    )
                }
                RepoOrbButton(
                    icon = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy repo URL",
                    onClick = {
                        copyToClipboard(context, repo.name, repo.url)
                        Toast.makeText(context, "Repository URL copied", Toast.LENGTH_SHORT).show()
                    }
                )
                RepoOrbButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Refresh repository",
                    onClick = onRefreshRepo
                )
            }
        }

        if (!state.bannerMessage.isNullOrBlank()) {
            item(key = "rd_banner") {
                RepoBannerCard(
                    message = state.bannerMessage.orEmpty(),
                    isError = state.actions.bannerIsError,
                    onDismiss = onDismissBanner
                )
            }
        }

        // Repo summary & Install All button
        item(key = "rd_summary") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 18.dp)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RepoAvatarBadge(name = repo.name, iconUrl = repo.iconUrl, tint = colors.accent)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = repo.description.ifBlank { repo.url },
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onInstallAll,
                    enabled = !isInstallingAll && !isRefreshing && repoPlugins.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (isInstallingAll) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.onAccent)
                    } else {
                        Text("Install All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Search + Category Filter Chips
        item(key = "rd_search") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search providers in ${repo.name}...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.textMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = repoTextFieldColors()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.accent else colors.surface)
                                .border(
                                    1.dp,
                                    if (selected) colors.accent else colors.borderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cat,
                                color = if (selected) colors.onAccent else colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (filteredPlugins.isEmpty()) {
            item(key = "rd_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .kestrelSettingsGlass(liquid, cornerRadius = 18.dp)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isRefreshing) "Refreshing repository..." else "No matching providers found",
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(filteredPlugins, key = { "rd_plugin_${it.id}" }) { plugin ->
                ProviderPluginCard(
                    plugin = plugin,
                    repoName = repo.name,
                    isBusy = plugin.id in state.actions.busyPluginIds,
                    isConfigurable = plugin.id in state.configurablePluginIds,
                    showEnableToggle = false,
                    onInstallOrUpdate = { onInstallOrUpdatePlugin(plugin) },
                    onUninstall = { onUninstallPlugin(plugin.id) },
                    onToggleEnabled = {},
                    onOpenSettings = { onOpenPluginSettings(plugin) },
                    onTest = { onTestPlugin(plugin) }
                )
            }
        }
    }
}

// ============================================================================
// GLOBAL PLUGIN EXPLORE PAGE (PRESERVED PUBLIC SIGNATURE)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PluginDownloadPage(
    state: SettingsUiState,
    onBack: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectLanguage: (String?) -> Unit,
    onSelectRepoFilter: (String?) -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit,
    onTestPlugin: (PluginMetadata) -> Unit = {}
) = RepoThemeScopeHost { headerTextColor, _ ->
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    var showFilterSheet by remember { mutableStateOf(false) }

    val categories = remember { listOf("All", "Anime", "Movie", "Series", "Music") }
    val selectedCategory = state.actions.pluginDownloadCategory
    val selectedLanguage = state.actions.pluginDownloadLanguage
    val rows = state.pluginDownloadRows
    val listState = rememberLazyListState()
    var visibleLimit by remember(
        state.actions.pluginSearchQuery,
        selectedCategory,
        selectedLanguage,
        state.actions.selectedPluginRepoId
    ) { mutableIntStateOf(30) }

    val visibleRows = remember(rows, visibleLimit) {
        if (rows.size <= visibleLimit) rows else rows.take(visibleLimit)
    }
    val shouldLoadMore by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= (visibleLimit - 8)
        }
    }
    LaunchedEffect(shouldLoadMore, rows.size) {
        if (shouldLoadMore && visibleLimit < rows.size) {
            visibleLimit += 30
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item(key = "pd_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RepoOrbButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Text(
                    text = "Explore Providers",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = headerTextColor,
                    modifier = Modifier.weight(1f)
                )
                RepoOrbButton(
                    icon = Icons.Outlined.FilterList,
                    contentDescription = "Filter providers",
                    onClick = { showFilterSheet = true }
                )
            }
        }

        if (!state.bannerMessage.isNullOrBlank()) {
            item(key = "pd_banner") {
                RepoBannerCard(
                    message = state.bannerMessage.orEmpty(),
                    isError = state.actions.bannerIsError,
                    onDismiss = onDismissBanner
                )
            }
        }

        item(key = "pd_search") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.actions.pluginSearchQuery,
                    onValueChange = onSearchChanged,
                    placeholder = { Text("Search across all ecosystems & repos...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = colors.textMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = repoTextFieldColors()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.accent else colors.surface)
                                .border(1.dp, if (selected) colors.accent else colors.borderSubtle, RoundedCornerShape(12.dp))
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = cat,
                                color = if (selected) colors.onAccent else colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        items(visibleRows, key = { "pd_${it.plugin.id}" }) { row ->
            ProviderPluginCard(
                plugin = row.plugin,
                repoName = row.repoName,
                isBusy = row.plugin.id in state.actions.busyPluginIds,
                isConfigurable = row.plugin.id in state.configurablePluginIds,
                showEnableToggle = false,
                onInstallOrUpdate = { onInstallOrUpdatePlugin(row.plugin) },
                onUninstall = { onUninstallPlugin(row.plugin.id) },
                onToggleEnabled = {},
                onOpenSettings = { onOpenPluginSettings(row.plugin) },
                onTest = { onTestPlugin(row.plugin) }
            )
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = colors.surfaceLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Filter by Language", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allLangs = listOf<String?>(null) + state.availablePluginLanguages
                    allLangs.forEach { lang ->
                        val selected = selectedLanguage == lang
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.accent else colors.surface)
                                .clickable { onSelectLanguage(lang) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = lang?.uppercase(Locale.US) ?: "All Languages",
                                color = if (selected) colors.onAccent else colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Text("Filter by Repository", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = state.actions.selectedPluginRepoId == null
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (allSelected) colors.accent else colors.surface)
                            .clickable { onSelectRepoFilter(null) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "All Repos",
                            color = if (allSelected) colors.onAccent else colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    state.pluginRepos.forEach { repo ->
                        val selected = state.actions.selectedPluginRepoId == repo.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.accent else colors.surface)
                                .clickable { onSelectRepoFilter(repo.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = repo.name,
                                color = if (selected) colors.onAccent else colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// ============================================================================
// SHARED REPO UI COMPONENTS (KESTREL NATIVE FROSTED THEME)
// ============================================================================

@Composable
private fun ProviderPluginCard(
    plugin: PluginMetadata,
    repoName: String,
    isBusy: Boolean,
    isConfigurable: Boolean,
    showEnableToggle: Boolean,
    onInstallOrUpdate: () -> Unit,
    onUninstall: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onTest: (() -> Unit)? = null
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val isInstalled = plugin.installState == PluginInstallState.INSTALLED
    val hasUpdate = plugin.installState == PluginInstallState.UPDATE_AVAILABLE

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kestrelSettingsGlass(liquid, cornerRadius = 18.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RepoAvatarBadge(name = plugin.displayName, iconUrl = plugin.iconUrl, tint = colors.accent)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = plugin.displayName,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isInstalled || hasUpdate) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (hasUpdate) colors.statusWarning.copy(alpha = 0.18f)
                                else colors.statusSuccess.copy(alpha = 0.16f)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (hasUpdate) "Update" else "Installed",
                            color = if (hasUpdate) colors.statusWarning else colors.statusSuccess,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            val meta = buildList {
                add(plugin.language.uppercase(Locale.US).ifBlank { "EN" })
                if (plugin.tvTypes.isNotEmpty()) add(plugin.tvTypes.take(2).joinToString(" · "))
                add("v${plugin.version}")
            }.joinToString(" • ")
            Text(
                text = meta,
                color = colors.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (plugin.description.isNotBlank()) {
                Text(
                    text = plugin.description,
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isConfigurable && (isInstalled || hasUpdate)) {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, "Plugin settings", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
            if (onTest != null && (isInstalled || hasUpdate)) {
                IconButton(onClick = onTest) {
                    Icon(Icons.Outlined.PlayArrow, "Test provider", tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            }
            if (showEnableToggle && (isInstalled || hasUpdate)) {
                Switch(
                    checked = plugin.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent
                    )
                )
            }
            when {
                isBusy -> {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.accent
                    )
                }
                isInstalled -> {
                    IconButton(onClick = onUninstall) {
                        Icon(Icons.Outlined.DeleteOutline, "Uninstall", tint = colors.statusError, modifier = Modifier.size(20.dp))
                    }
                }
                else -> {
                    IconButton(onClick = onInstallOrUpdate) {
                        Icon(
                            imageVector = if (hasUpdate) Icons.Outlined.SystemUpdate else Icons.Outlined.Download,
                            contentDescription = if (hasUpdate) "Update" else "Install",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoAvatarBadge(
    name: String,
    iconUrl: String?,
    tint: Color
) {
    val colors = KestrelTheme.colors
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K"
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    listOf(tint.copy(alpha = 0.24f), colors.surfaceHigh)
                )
            )
            .border(1.dp, tint.copy(alpha = 0.34f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = iconUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = tint,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun RepoOrbButton(
    icon: ImageVector,
    contentDescription: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (highlight) colors.accent else colors.surface)
            .border(
                width = 1.dp,
                color = if (highlight) colors.accent else colors.borderSubtle,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (highlight) colors.onAccent else colors.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RepoBannerCard(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val colors = KestrelTheme.colors
    val tone = if (isError) colors.statusError else colors.statusSuccess
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tone.copy(alpha = 0.14f))
            .border(1.dp, tone.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = tone,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            color = colors.textPrimary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Outlined.Close, "Dismiss", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun AddRepositoryModal(
    input: String,
    isAdding: Boolean,
    ecosystemHint: String?,
    onInputChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = KestrelTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceLow,
        title = {
            Text(
                text = if (ecosystemHint != null) "Add $ecosystemHint Repository" else "Add Stream Repository",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a repository JSON URL, manifest URL, or supported shortcode. Kestrel automatically detects its source ecosystem.",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChanged,
                    label = { Text("Repository URL or Shortcode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = repoTextFieldColors()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = input.isNotBlank() && !isAdding,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isAdding) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = colors.onAccent)
                    Spacer(Modifier.width(6.dp))
                }
                Text("Add Repo", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun repoTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = KestrelTheme.colors.accent,
    unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
    focusedTextColor = KestrelTheme.colors.textPrimary,
    unfocusedTextColor = KestrelTheme.colors.textPrimary,
    focusedLabelColor = KestrelTheme.colors.accent,
    unfocusedLabelColor = KestrelTheme.colors.textSecondary,
    cursorColor = KestrelTheme.colors.accent
)

private fun copyToClipboard(context: Context, label: String, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
