// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlin.math.sin

private enum class GuildHallSection(val label: String) {
    COSMETICS("Profile Atelier"),
    LEADERBOARD("Guild Rankings")
}

private enum class CosmeticSlot(val label: String) {
    FRAMES("Frames"),
    NAMEPLATES("Nameplates"),
    BANNERS("Banners"),
    EFFECTS("Effects")
}

private data class CosmeticItem(
    val id: String,
    val title: String,
    val collection: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val useSkyDrawable: Boolean = false
)

private data class GuildMemberEntry(
    val id: String,
    val handle: String,
    val title: String,
    val points: Int,
    val animeCount: Int,
    val episodesWatched: Int,
    val minutesWatched: Int,
    val meanAnimeScore: Float,
    val mangaCount: Int,
    val chaptersRead: Int,
    val volumesRead: Int,
    val meanMangaScore: Float,
    val accentHex: Color,
    val recentActivity: List<String>
)

private val AvatarFramesCatalog = listOf(
    CosmeticItem("leafy_halo", "Emerald Canopy", "Kestrel Exclusives", Color(0xFF8EE596), Color(0xFF1F7A4D)),
    CosmeticItem("sky_crescent", "Crescent Horizon", "Sky & Sea", Color(0xFF38BDF8), Color(0xFF1D4ED8)),
    CosmeticItem("amber_forager", "Amber Lantern", "Autumn Lore", Color(0xFFF59E0B), Color(0xFF92400E)),
    CosmeticItem("frost_prism", "Crystal Prism", "Sky & Sea", Color(0xFFE0F2FE), Color(0xFF64748B)),
    CosmeticItem("crimson_crest", "Scarlet Crest", "Kestrel Exclusives", Color(0xFFF43F5E), Color(0xFF881337))
)

private val NameplatesCatalog = listOf(
    CosmeticItem("emerald_drift", "Emerald Drift", "Kestrel Exclusives", Color(0xFF1E3A2F), Color(0xFF8EE596)),
    CosmeticItem("azure_horizon", "Azure Horizon", "Sky & Sea", Color(0xFF122B4A), Color(0xFF7DD3FC)),
    CosmeticItem("golden_dusk", "Golden Dusk", "Autumn Lore", Color(0xFF3B2314), Color(0xFFFBBF24)),
    CosmeticItem("obsidian_gold", "Obsidian Gold", "Kestrel Exclusives", Color(0xFF18181B), Color(0xFFFDE047))
)

private val BannersCatalog = listOf(
    CosmeticItem("sky_observatory", "Sky Observatory", "Sky & Sea", Color(0xFF0284C7), Color(0xFF0C4A6E), useSkyDrawable = true),
    CosmeticItem("midnight_fjord", "Midnight Fjord", "Sky & Sea", Color(0xFF0F172A), Color(0xFF1E3A8A)),
    CosmeticItem("autumn_grove", "Autumn Grove", "Autumn Lore", Color(0xFF451A03), Color(0xFFD97706)),
    CosmeticItem("emerald_canopy", "Emerald Mist", "Kestrel Exclusives", Color(0xFF064E3B), Color(0xFF10B981)),
    CosmeticItem("velvet_dusk", "Velvet Dusk", "Autumn Lore", Color(0xFF31102F), Color(0xFFEC4899))
)

private val EffectsCatalog = listOf(
    CosmeticItem("autumn_drift", "Drifting Embers", "Autumn Lore", Color(0xFFFBBF24), Color(0xFFF97316)),
    CosmeticItem("sky_glint", "Skyline Glint", "Sky & Sea", Color(0xFF7DD3FC), Color(0xFFFFFFFF)),
    CosmeticItem("emerald_spores", "Forest Spores", "Kestrel Exclusives", Color(0xFF8EE596), Color(0xFF34D399)),
    CosmeticItem("starlight_rain", "Starlight Mist", "Sky & Sea", Color(0xFFE2E8F0), Color(0xFF94A3B8))
)

private val InitialGuildMembers = listOf(
    GuildMemberEntry(
        id = "m1",
        handle = "SoraKestrel",
        title = "Archivist · Top 1%",
        points = 18420,
        animeCount = 312,
        episodesWatched = 4820,
        minutesWatched = 115680,
        meanAnimeScore = 8.4f,
        mangaCount = 128,
        chaptersRead = 6490,
        volumesRead = 418,
        meanMangaScore = 8.6f,
        accentHex = Color(0xFF8EE596),
        recentActivity = listOf("Completed Frieren Episode 28", "Rated Vinland Saga 9.5/10", "Read Sakamoto Days Ch. 192")
    ),
    GuildMemberEntry(
        id = "m2",
        handle = "RenjiHorizon",
        title = "Night Owl Curator",
        points = 15210,
        animeCount = 248,
        episodesWatched = 3710,
        minutesWatched = 89040,
        meanAnimeScore = 8.1f,
        mangaCount = 94,
        chaptersRead = 4120,
        volumesRead = 264,
        meanMangaScore = 8.3f,
        accentHex = Color(0xFF38BDF8),
        recentActivity = listOf("Watched Dandadan Episode 12", "Added Blue Box to Watching", "Completed Dungeon Meshi")
    ),
    GuildMemberEntry(
        id = "m3",
        handle = "MikaelDrift",
        title = "Frame Collector",
        points = 12890,
        animeCount = 195,
        episodesWatched = 2940,
        minutesWatched = 70560,
        meanAnimeScore = 7.9f,
        mangaCount = 160,
        chaptersRead = 8210,
        volumesRead = 510,
        meanMangaScore = 8.8f,
        accentHex = Color(0xFFF59E0B),
        recentActivity = listOf("Read Kagurabachi Ch. 61", "Watched Apothecary Diaries Ep. 24", "Equipped Amber Lantern")
    ),
    GuildMemberEntry(
        id = "m4",
        handle = "YukiAether",
        title = "IPTV & OST Enthusiast",
        points = 10940,
        animeCount = 162,
        episodesWatched = 2310,
        minutesWatched = 55440,
        meanAnimeScore = 8.5f,
        mangaCount = 72,
        chaptersRead = 2940,
        volumesRead = 190,
        meanMangaScore = 8.2f,
        accentHex = Color(0xFF34D399),
        recentActivity = listOf("Synced 4K OST Playlist", "Completed Violet Evergarden", "Rated Mushishi 9.6/10")
    )
)

@Composable
fun GuildHallAtelierPage(
    settings: AnisuUiRedesignSettings,
    profileDisplayName: String = "Kestrel Pilot",
    profileAvatarUrl: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val guild = atelier.guildProfile
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    var activeSection by remember { mutableStateOf(GuildHallSection.COSMETICS) }
    var activeSlot by remember { mutableStateOf(CosmeticSlot.BANNERS) }
    var bannerCategory by remember { mutableStateOf("All") }
    var customBannerInput by remember(guild.customBannerUrl) { mutableStateOf(guild.customBannerUrl) }
    var customUrlError by remember { mutableStateOf<String?>(null) }

    var draftFrameId by remember(guild.equippedDecorationId) { mutableStateOf(guild.equippedDecorationId) }
    var draftNameplateId by remember(guild.equippedNameplateId) { mutableStateOf(guild.equippedNameplateId) }
    var draftBannerId by remember(guild.equippedBannerId) { mutableStateOf(guild.equippedBannerId) }
    var draftCustomBanner by remember(guild.customBannerUrl) { mutableStateOf(guild.customBannerUrl) }
    var draftEffectId by remember(guild.equippedEffectId) { mutableStateOf(guild.equippedEffectId) }
    var savedFeedback by remember { mutableStateOf(false) }

    var refreshEpoch by remember { mutableIntStateOf(0) }
    var selectedMember by remember { mutableStateOf<GuildMemberEntry?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Guild Hall",
            subtitle = "Profile cosmetics, leaderboard & member dossiers",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AtelierSegmentedBar(
                        options = GuildHallSection.entries.map { it to it.label },
                        selected = activeSection,
                        accent = accent,
                        onSelect = { activeSection = it }
                    )
                }

                if (activeSection == GuildHallSection.COSMETICS) {
                    // Live Equipped Profile Card Preview
                    item {
                        GuildProfileLivePreviewCard(
                            displayName = profileDisplayName,
                            avatarUrl = profileAvatarUrl,
                            points = guild.points,
                            frame = AvatarFramesCatalog.find { it.id == draftFrameId },
                            nameplate = NameplatesCatalog.find { it.id == draftNameplateId },
                            banner = BannersCatalog.find { it.id == draftBannerId },
                            customBannerUrl = draftCustomBanner,
                            effect = EffectsCatalog.find { it.id == draftEffectId },
                            accent = accent
                        )
                    }

                    // 4 Cosmetic Category Tabs
                    item {
                        AtelierSegmentedBar(
                            options = CosmeticSlot.entries.map { it to it.label },
                            selected = activeSlot,
                            accent = accent,
                            onSelect = {
                                activeSlot = it
                                savedFeedback = false
                            }
                        )
                    }

                    if (activeSlot == CosmeticSlot.BANNERS) {
                        item {
                            val categories = listOf("All", "Sky & Sea", "Autumn Lore", "Kestrel Exclusives")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { cat ->
                                    val selected = cat == bannerCategory
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                            .clickable { bannerCategory = cat }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = cat,
                                            color = if (selected) onAccent else Color.White.copy(alpha = 0.80f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        // Custom Banner URL Input
                        item {
                            AtelierCardGroup {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Custom Banner Image URL",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = customBannerInput,
                                            onValueChange = {
                                                customBannerInput = it
                                                customUrlError = null
                                            },
                                            placeholder = { Text("https://images.../banner.jpg", fontSize = 12.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = accent,
                                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White
                                            )
                                        )
                                        Button(
                                            onClick = {
                                                val trimmed = customBannerInput.trim()
                                                if (trimmed.isBlank()) {
                                                    draftCustomBanner = ""
                                                    customUrlError = null
                                                } else if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
                                                    customUrlError = "URL must begin with https:// or http://"
                                                } else {
                                                    draftCustomBanner = trimmed
                                                    customUrlError = null
                                                    savedFeedback = false
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                        ) {
                                            Text("Apply", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (customUrlError != null) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(customUrlError!!, color = Color(0xFFFF7A7A), fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Active Slot Catalog Items
                    item {
                        val items = when (activeSlot) {
                            CosmeticSlot.FRAMES -> AvatarFramesCatalog
                            CosmeticSlot.NAMEPLATES -> NameplatesCatalog
                            CosmeticSlot.BANNERS -> BannersCatalog.filter {
                                bannerCategory == "All" || it.collection == bannerCategory
                            }
                            CosmeticSlot.EFFECTS -> EffectsCatalog
                        }
                        val equippedId = when (activeSlot) {
                            CosmeticSlot.FRAMES -> draftFrameId
                            CosmeticSlot.NAMEPLATES -> draftNameplateId
                            CosmeticSlot.BANNERS -> if (draftCustomBanner.isBlank()) draftBannerId else null
                            CosmeticSlot.EFFECTS -> draftEffectId
                        }

                        AtelierCardGroup {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items.forEach { item ->
                                    val selected = item.id == equippedId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
                                            .border(
                                                1.dp,
                                                if (selected) accent else Color.White.copy(alpha = 0.08f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                savedFeedback = false
                                                when (activeSlot) {
                                                    CosmeticSlot.FRAMES -> draftFrameId = item.id
                                                    CosmeticSlot.NAMEPLATES -> draftNameplateId = item.id
                                                    CosmeticSlot.BANNERS -> {
                                                        draftBannerId = item.id
                                                        draftCustomBanner = ""
                                                        customBannerInput = ""
                                                    }
                                                    CosmeticSlot.EFFECTS -> draftEffectId = item.id
                                                }
                                            }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Brush.linearGradient(listOf(item.primaryColor, item.secondaryColor)))
                                        ) {
                                            if (item.useSkyDrawable) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                            Text(item.collection, color = Color.White.copy(alpha = 0.56f), fontSize = 11.5.sp)
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            savedFeedback = false
                                            when (activeSlot) {
                                                CosmeticSlot.FRAMES -> draftFrameId = null
                                                CosmeticSlot.NAMEPLATES -> draftNameplateId = null
                                                CosmeticSlot.BANNERS -> {
                                                    draftBannerId = null
                                                    draftCustomBanner = ""
                                                    customBannerInput = ""
                                                }
                                                CosmeticSlot.EFFECTS -> draftEffectId = null
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Remove", color = Color.White)
                                    }
                                    Button(
                                        onClick = {
                                            KestrelAtelierStore.updateGuildProfile {
                                                it.copy(
                                                    equippedDecorationId = draftFrameId,
                                                    equippedNameplateId = draftNameplateId,
                                                    equippedBannerId = draftBannerId,
                                                    customBannerUrl = draftCustomBanner,
                                                    equippedEffectId = draftEffectId
                                                )
                                            }
                                            savedFeedback = true
                                        },
                                        modifier = Modifier.weight(1.3f).height(44.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                    ) {
                                        Text(
                                            text = if (savedFeedback) "Equipped" else "Save & Equip",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Guild Rankings / Leaderboard
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AtelierSectionHeader("Season Standings")
                            IconButton(onClick = { refreshEpoch++ }) {
                                Icon(Icons.Rounded.Refresh, "Refresh leaderboard", tint = accent)
                            }
                        }
                    }

                    item {
                        val members = remember(refreshEpoch, guild.points) {
                            val selfEntry = GuildMemberEntry(
                                id = "self",
                                handle = profileDisplayName,
                                title = "You · Guild Member",
                                points = guild.points + (refreshEpoch * 15),
                                animeCount = 148,
                                episodesWatched = 2140,
                                minutesWatched = 51360,
                                meanAnimeScore = 8.3f,
                                mangaCount = 64,
                                chaptersRead = 2890,
                                volumesRead = 182,
                                meanMangaScore = 8.4f,
                                accentHex = accent,
                                recentActivity = listOf("Customized Kestrel Atelier", "Synced Snapshot Archive")
                            )
                            (InitialGuildMembers + selfEntry).sortedByDescending { it.points }
                        }

                        AtelierCardGroup {
                            members.forEachIndexed { idx, member ->
                                if (idx > 0) AtelierRowDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedMember = member }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (idx) {
                                                    0 -> Color(0xFFFACC15).copy(alpha = 0.22f)
                                                    1 -> Color(0xFFE2E8F0).copy(alpha = 0.18f)
                                                    2 -> Color(0xFFFB923C).copy(alpha = 0.20f)
                                                    else -> Color.White.copy(alpha = 0.08f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#${idx + 1}",
                                            color = when (idx) {
                                                0 -> Color(0xFFFACC15)
                                                1 -> Color(0xFFE2E8F0)
                                                2 -> Color(0xFFFB923C)
                                                else -> Color.White.copy(alpha = 0.72f)
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(member.accentHex.copy(alpha = 0.20f))
                                            .border(2.dp, member.accentHex, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = member.handle.take(1).uppercase(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.handle, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(member.title, color = Color.White.copy(alpha = 0.56f), fontSize = 11.5.sp)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.EmojiEvents, null, tint = member.accentHex, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${member.points}",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMember?.let { member ->
        val isFollowing = member.id in guild.followedMemberIds
        MemberDossierDialog(
            member = member,
            isSelf = member.id == "self",
            isFollowing = isFollowing,
            accent = accent,
            onToggleFollow = {
                KestrelAtelierStore.updateGuildProfile { profile ->
                    val next = if (member.id in profile.followedMemberIds) {
                        profile.followedMemberIds - member.id
                    } else {
                        profile.followedMemberIds + member.id
                    }
                    profile.copy(followedMemberIds = next)
                }
            },
            onDismiss = { selectedMember = null }
        )
    }
}

@Composable
private fun GuildProfileLivePreviewCard(
    displayName: String,
    avatarUrl: String?,
    points: Int,
    frame: CosmeticItem?,
    nameplate: CosmeticItem?,
    banner: CosmeticItem?,
    customBannerUrl: String,
    effect: CosmeticItem?,
    accent: Color
) {
    val transition = rememberInfiniteTransition(label = "guild_effect")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "effect_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
    ) {
        when {
            customBannerUrl.isNotBlank() -> {
                AsyncImage(
                    model = customBannerUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            banner?.useSkyDrawable == true -> {
                Image(
                    painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            banner != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(banner.primaryColor, banner.secondaryColor)))
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF121620))
                )
            }
        }

        // Scrim for legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.78f))
                    )
                )
        )

        // Live animated profile effect overlay
        if (effect != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 0 until 18) {
                    val xNorm = ((i * 0.173f) + phase * 0.25f) % 1f
                    val yNorm = ((i * 0.291f) + phase * (0.4f + (i % 3) * 0.15f)) % 1f
                    val pulse = 0.4f + 0.5f * sin((phase * 6.28f) + i)
                    drawCircle(
                        color = (if (i % 2 == 0) effect.primaryColor else effect.secondaryColor)
                            .copy(alpha = (0.25f + 0.45f * pulse).coerceIn(0f, 0.8f)),
                        radius = 3.5f + (i % 4) * 1.5f,
                        center = Offset(xNorm * size.width, yNorm * size.height)
                    )
                }
            }
        }

        // Points badge top-right
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Stars, null, tint = Color(0xFFFACC15), modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("$points pts", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }

        // Equipped Avatar + Frame + Nameplate
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .then(
                        if (frame != null) {
                            Modifier.border(
                                width = 3.dp,
                                brush = Brush.sweepGradient(listOf(frame.primaryColor, frame.secondaryColor, frame.primaryColor)),
                                shape = CircleShape
                            )
                        } else {
                            Modifier.border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        }
                    )
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1D2433)),
                contentAlignment = Alignment.Center
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = displayName.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                if (nameplate != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(nameplate.primaryColor, nameplate.secondaryColor.copy(alpha = 0.45f))))
                            .border(1.dp, nameplate.secondaryColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = nameplate.secondaryColor, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = nameplate.title,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text("No nameplate equipped", color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp)
                }
            }
        }
    }
}

@Composable
private fun MemberDossierDialog(
    member: GuildMemberEntry,
    isSelf: Boolean,
    isFollowing: Boolean,
    accent: Color,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf("Stats") }
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(member.accentHex.copy(alpha = 0.22f))
                        .border(2.dp, member.accentHex, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(member.handle.take(1).uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.handle, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${member.title} · ${member.points} pts", color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)
                }
                if (!isSelf) {
                    Button(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) Color.White.copy(alpha = 0.14f) else accent,
                            contentColor = if (isFollowing) Color.White else onAccent
                        )
                    ) {
                        Icon(
                            imageVector = if (isFollowing) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(if (isFollowing) "Following" else "Follow", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            AtelierSegmentedBar(
                options = listOf("Stats" to "Stats", "Overview" to "Overview", "Activity" to "Activity"),
                selected = tab,
                accent = accent,
                onSelect = { tab = it }
            )
            Spacer(Modifier.height(14.dp))

            when (tab) {
                "Stats" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DossierStatPair("Anime Completed", "${member.animeCount}", "Episodes Watched", "${member.episodesWatched}")
                        DossierStatPair("Watch Time", "${member.minutesWatched / 60} hrs", "Mean Anime Score", "${member.meanAnimeScore}")
                        DossierStatPair("Manga Read", "${member.mangaCount}", "Chapters Read", "${member.chaptersRead}")
                        DossierStatPair("Volumes Read", "${member.volumesRead}", "Mean Manga Score", "${member.meanMangaScore}")
                    }
                }
                "Overview" -> {
                    Text(
                        text = "${member.handle} has logged ${member.episodesWatched} anime episodes and ${member.chaptersRead} manga chapters across Kestrel sync trackers with an overall mean rating of ${(member.meanAnimeScore + member.meanMangaScore) / 2f}.",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        member.recentActivity.forEach { entry ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(entry, color = Color.White.copy(alpha = 0.88f), fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DossierStatPair(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(12.dp)
        ) {
            Text(leftLabel, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Text(leftValue, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(12.dp)
        ) {
            Text(rightLabel, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Text(rightValue, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
