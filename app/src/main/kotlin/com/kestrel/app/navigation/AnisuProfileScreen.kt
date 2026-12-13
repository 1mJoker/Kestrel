// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.LibraryEntry
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.UserProfile
import com.kestrel.domain.model.WatchlistBucket
import com.kestrel.feature.home.AnisuPosterCard

private enum class ProfileLibraryOverlay {
    MY_LIST,
    CONTINUE,
    COLLECTION
}

private val ProfileAvatarColorOptions = listOf(
    0xFF1976D2L,
    0xFF7C3AEDL,
    0xFF0D9488L,
    0xFFDB2777L,
    0xFFEA580CL,
    0xFF2563EBL
)

/**
 * Clean Aura Glass Profile Hub:
 * - Top-right Settings button
 * - Avatar + Profile Name + "Local account" + Edit Pencil (rename / color / Integrations Connect)
 * - 5-item Quick Action Strip: Downloads, My List, Continue, Collection, Music
 * - Single Rounded Menu Card: Remote, Settings, Help center, Discord, Report a bug, Update
 * - Centered version footer
 */
@Composable
fun AnisuProfileScreen(
    profileName: String,
    activeProfile: UserProfile,
    connectedProviderLabel: String?,
    appVersionName: String,
    favorites: List<LibraryEntry>,
    watching: List<LibraryEntry>,
    planning: List<LibraryEntry>,
    completed: List<LibraryEntry>,
    dropped: List<LibraryEntry>,
    settings: AnisuUiRedesignSettings,
    onOpenIntegrationsConnect: () -> Unit,
    onUpdateProfile: (id: String, name: String, avatarColorHex: Long, avatarUrl: String?) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenRemote: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReportBug: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenEntry: (LibraryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = settings.colorSwatch.primaryColor()
    val onAccent = settings.colorSwatch.onPrimaryColor()

    var libraryOverlay by rememberSaveable { mutableStateOf<ProfileLibraryOverlay?>(null) }
    var selectedBucket by rememberSaveable { mutableStateOf(WatchlistBucket.FAVOURITES) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showDiscordDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = libraryOverlay != null) {
        libraryOverlay = null
    }

    val openBrowser: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnisuAmbientCirclesBackground(settings = settings)

        AnimatedContent(
            targetState = libraryOverlay,
            label = "profile_overlay_transition"
        ) { activeOverlay ->
            if (activeOverlay != null) {
                val (overlayTitle, entries) = when (activeOverlay) {
                    ProfileLibraryOverlay.MY_LIST -> {
                        val bucketEntries = when (selectedBucket) {
                            WatchlistBucket.FAVOURITES -> favorites
                            WatchlistBucket.WATCHING -> watching
                            WatchlistBucket.PLANNING -> planning
                            WatchlistBucket.COMPLETED -> completed
                            WatchlistBucket.DROPPED -> dropped
                        }
                        "My List" to bucketEntries
                    }
                    ProfileLibraryOverlay.CONTINUE -> "Continue" to watching
                    ProfileLibraryOverlay.COLLECTION -> {
                        val all = (completed + watching + favorites + planning).distinctBy { it.mediaId }
                        "Collection" to all
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable { libraryOverlay = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = overlayTitle,
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (activeOverlay == ProfileLibraryOverlay.MY_LIST) {
                        Spacer(Modifier.height(14.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WatchlistBucket.entries) { bucket ->
                                val active = bucket == selectedBucket
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) accent else Color(0xFF171A21))
                                        .clickable { selectedBucket = bucket }
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = bucket.displayName,
                                        color = if (active) onAccent else Color.White.copy(alpha = 0.82f),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nothing in $overlayTitle yet. Open any movie or show and tap + or Watch to see it here.",
                                color = Color.White.copy(alpha = 0.56f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(bottom = 112.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(entries, key = { it.mediaId }) { entry ->
                                AnisuPosterCard(
                                    item = MediaSummary(
                                        id = entry.mediaId,
                                        providerId = entry.providerId,
                                        providerName = entry.providerName,
                                        title = entry.title,
                                        url = entry.url,
                                        type = entry.type,
                                        posterUrl = entry.posterUrl
                                    ),
                                    onClick = { onOpenEntry(entry) }
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                ) {
                    Spacer(Modifier.height(8.dp))

                    // Top-Right Settings Icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }

                    // User Identity Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Color(activeProfile.avatarColorHex))
                                .border(1.5.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable { showEditProfileDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!activeProfile.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = rememberKestrelImageRequest(
                                        activeProfile.avatarUrl,
                                        width = 200,
                                        height = 200
                                    ),
                                    contentDescription = profileName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = profileName.firstOrNull()?.uppercase() ?: "G",
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profileName.ifBlank { "Guest" },
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = connectedProviderLabel ?: activeProfile.subtitle.ifBlank { "Local account" },
                                color = Color.White.copy(alpha = 0.56f),
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit profile",
                                tint = Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    // 5-Item Quick Actions Strip: Downloads | My List | Continue | Collection | Music
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.Download,
                            label = "Downloads",
                            onClick = onOpenDownloads,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.StarOutline,
                            label = "My List",
                            onClick = {
                                selectedBucket = WatchlistBucket.FAVOURITES
                                libraryOverlay = ProfileLibraryOverlay.MY_LIST
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.PlayCircleOutline,
                            label = "Continue",
                            onClick = { libraryOverlay = ProfileLibraryOverlay.CONTINUE },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.CollectionsBookmark,
                            label = "Collection",
                            onClick = { libraryOverlay = ProfileLibraryOverlay.COLLECTION },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Rounded.MusicNote,
                            label = "Music",
                            onClick = onOpenMusic,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(26.dp))

                    // Single Dark Rounded Menu Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF0E1015))
                            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
                    ) {
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.Tv,
                            title = "Remote",
                            onClick = onOpenRemote
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.Settings,
                            title = "Settings",
                            onClick = onOpenSettings
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.HelpOutline,
                            title = "Help center",
                            onClick = { showHelpDialog = true }
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.Forum,
                            title = "Discord",
                            onClick = { showDiscordDialog = true }
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.BugReport,
                            title = "Report a bug",
                            onClick = onOpenReportBug
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Rounded.Sync,
                            title = "Update",
                            subtitle = "v$appVersionName",
                            onClick = onOpenUpdates
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    Text(
                        text = "Kestrel · v$appVersionName · Aura Glass",
                        color = Color.White.copy(alpha = 0.42f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(114.dp))
                }
            }
        }
    }

    if (showEditProfileDialog) {
        var draftName by remember(activeProfile.id) { mutableStateOf(activeProfile.name) }
        var draftColor by remember(activeProfile.id) { mutableLongStateOf(activeProfile.avatarColorHex) }
        var draftAvatarUrl by remember(activeProfile.id) { mutableStateOf(activeProfile.avatarUrl.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = Color(0xFF12151D),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.88f),
            title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftAvatarUrl,
                        onValueChange = { draftAvatarUrl = it },
                        label = { Text("Avatar Image URL (optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        ProfileAvatarColorOptions.forEach { hex ->
                            val selected = draftColor == hex
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (selected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { draftColor = hex }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable {
                                showEditProfileDialog = false
                                onOpenIntegrationsConnect()
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = if (connectedProviderLabel != null) {
                                "Manage Trackers ($connectedProviderLabel)"
                            } else {
                                "Connect AniList / Simkl / Trakt Account"
                            },
                            color = accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfile(
                        activeProfile.id,
                        draftName,
                        draftColor,
                        draftAvatarUrl.trim().ifBlank { null }
                    )
                    showEditProfileDialog = false
                }) {
                    Text("Save", color = accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = Color(0xFF12151D),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f),
            title = { Text("Help Center", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "• Extensions & Sources: Open Settings -> Extensions & Sources to install CloudStream plugins, Stremio add-ons, or Manga & Novel repos.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        "• Notifications: Tap the bell on Home or Notify on any title to enable release alerts when new episodes arrive.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        "• Aura Music: Open Music from your Profile quick strip for Listen Now, New Releases, Library, and Search.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showHelpDialog = false
                    openBrowser("https://github.com/error-898-15/Kestrel#readme")
                }) {
                    Text("Open Docs", color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close", color = Color.White.copy(alpha = 0.7f))
                }
            }
        )
    }

    if (showDiscordDialog) {
        AlertDialog(
            onDismissRequest = { showDiscordDialog = false },
            containerColor = Color(0xFF12151D),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f),
            title = { Text("Kestrel Community", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Join community discussions, request extensions, and follow upcoming Aura Glass updates on GitHub.",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscordDialog = false
                    openBrowser("https://github.com/error-898-15/Kestrel/discussions")
                }) {
                    Text("Open Community", color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscordDialog = false }) {
                    Text("Close", color = Color.White.copy(alpha = 0.7f))
                }
            }
        )
    }
}

@Composable
private fun ProfileQuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(23.dp)
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileMenuCardRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.56f),
                    fontSize = 13.sp
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp)
        )
    }
}
