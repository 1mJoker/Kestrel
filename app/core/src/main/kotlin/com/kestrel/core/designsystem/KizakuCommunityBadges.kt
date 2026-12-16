// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Shared Kizaku Circle User Role & Achievement Sigil Badge model.
 * Rendered across Profile Header, Circle Standings, Member Dossiers, Circle Picks, and Title Comments.
 */
data class KizakuUserBadge(
    val id: String,
    val codeLabel: String,
    val title: String,
    val tierLabel: String,
    val description: String,
    val unlockHint: String,
    val tint: Color,
    val secondaryTint: Color,
    val icon: ImageVector,
    val isRoleBadge: Boolean = false,
    val priority: Int = 50
)

object KizakuBadgeCatalog {
    val roleBadges: List<KizakuUserBadge> = listOf(
        KizakuUserBadge(
            id = "founder",
            codeLabel = "FOUNDER",
            title = "Circle Founder",
            tierLabel = "Founder Role",
            description = "Creator and founding steward of the Kizaku Circle ecosystem, guiding platform vision and community standards.",
            unlockHint = "Reserved for Kizaku Circle founders",
            tint = Color(0xFFFACC15),
            secondaryTint = Color(0xFFD97706),
            icon = Icons.Rounded.WorkspacePremium,
            isRoleBadge = true,
            priority = 100
        ),
        KizakuUserBadge(
            id = "architect",
            codeLabel = "ARCHITECT",
            title = "Kizaku Architect",
            tierLabel = "Core Maintainer",
            description = "Core contributor building streaming engines, Aura Glass layouts, and extension tooling for the Kizaku community.",
            unlockHint = "Awarded to core engineers & plugin authors",
            tint = Color(0xFFF59E0B),
            secondaryTint = Color(0xFFB45309),
            icon = Icons.Rounded.Code,
            isRoleBadge = true,
            priority = 95
        ),
        KizakuUserBadge(
            id = "lead_steward",
            codeLabel = "LEAD_STEWARD",
            title = "Lead Steward",
            tierLabel = "Senior Steward",
            description = "Senior Circle administrator overseeing curated shelves, community events, and member support.",
            unlockHint = "Appointed senior community steward",
            tint = Color(0xFF38BDF8),
            secondaryTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.AdminPanelSettings,
            isRoleBadge = true,
            priority = 90
        ),
        KizakuUserBadge(
            id = "warden",
            codeLabel = "WARDEN",
            title = "Circle Warden",
            tierLabel = "Discussion Moderator",
            description = "Trusted moderator who keeps episode discussions spoiler-safe, welcoming, and constructive.",
            unlockHint = "Appointed Circle discussion moderator",
            tint = Color(0xFFFB7185),
            secondaryTint = Color(0xFFBE123C),
            icon = Icons.Rounded.Shield,
            isRoleBadge = true,
            priority = 85
        ),
        KizakuUserBadge(
            id = "curator",
            codeLabel = "CURATOR",
            title = "Verified Curator",
            tierLabel = "Curator Role",
            description = "Recognized Circle member whose curated recommendations and reviews consistently guide fellow viewers.",
            unlockHint = "Active contributor in Circle Picks",
            tint = Color(0xFF34D399),
            secondaryTint = Color(0xFF047857),
            icon = Icons.Rounded.Verified,
            isRoleBadge = true,
            priority = 80
        )
    )

    val achievementBadges: List<KizakuUserBadge> = listOf(
        KizakuUserBadge(
            id = "pioneer",
            codeLabel = "PIONEER",
            title = "Early Pioneer",
            tierLabel = "Achievement Sigil",
            description = "Early adopter who joined Kizaku Craft & Engine and helped shape Aura Glass customization from the beginning.",
            unlockHint = "Joined during the Kizaku Aura Glass era",
            tint = Color(0xFFA78BFA),
            secondaryTint = Color(0xFF6D28D9),
            icon = Icons.Rounded.RocketLaunch,
            isRoleBadge = false,
            priority = 70
        ),
        KizakuUserBadge(
            id = "top_rank",
            codeLabel = "TOP_1_PERCENT",
            title = "Season Top 1%",
            tierLabel = "Standing Sigil",
            description = "Ranked among the highest-scoring watchers and readers on the seasonal Kizaku Circle Standings board.",
            unlockHint = "Reach Top 1% in Circle Standings",
            tint = Color(0xFFFDE047),
            secondaryTint = Color(0xFFCA8A04),
            icon = Icons.Rounded.EmojiEvents,
            isRoleBadge = false,
            priority = 75
        ),
        KizakuUserBadge(
            id = "archivist",
            codeLabel = "ARCHIVIST",
            title = "Vault Archivist",
            tierLabel = "Collection Sigil",
            description = "Dedicated collector maintaining a rich synced library across anime, manga, shows, and cloud snapshots.",
            unlockHint = "Curate 100+ titles or create a Vault Snapshot",
            tint = Color(0xFF2DD4BF),
            secondaryTint = Color(0xFF0F766E),
            icon = Icons.Rounded.CollectionsBookmark,
            isRoleBadge = false,
            priority = 65
        ),
        KizakuUserBadge(
            id = "linguist",
            codeLabel = "LINGUIST",
            title = "Subtitle Linguist",
            tierLabel = "Community Sigil",
            description = "Multilingual fan recognized for crafting clean translations, timing notes, and spoiler-free episode guides.",
            unlockHint = "Share multilingual notes or subtitle picks",
            tint = Color(0xFFF472B6),
            secondaryTint = Color(0xFFBE185D),
            icon = Icons.Rounded.Translate,
            isRoleBadge = false,
            priority = 60
        )
    )

    val threadAuthorBadge = KizakuUserBadge(
        id = "op",
        codeLabel = "OP",
        title = "Thread Author",
        tierLabel = "Discussion Marker",
        description = "Marks your own comment or recommendation entry inside this title's Circle discussion thread.",
        unlockHint = "Automatically displayed on your own posts",
        tint = Color(0xFF60A5FA),
        secondaryTint = Color(0xFF1D4ED8),
        icon = Icons.Rounded.AutoAwesome,
        isRoleBadge = false,
        priority = 110
    )

    val allEquippableSigils: List<KizakuUserBadge> = achievementBadges + roleBadges

    fun findById(id: String?): KizakuUserBadge? {
        if (id.isNullOrBlank()) return null
        if (id.equals("op", ignoreCase = true)) return threadAuthorBadge
        return (roleBadges + achievementBadges).firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    fun resolveForMember(
        roleId: String?,
        equippedBadgeIds: List<String>,
        isOp: Boolean = false
    ): List<KizakuUserBadge> {
        val result = linkedMapOf<String, KizakuUserBadge>()
        if (isOp) result[threadAuthorBadge.id] = threadAuthorBadge
        findById(roleId)?.let { result[it.id] = it }
        equippedBadgeIds.forEach { badgeId ->
            findById(badgeId)?.let { result[it.id] = it }
        }
        return result.values.sortedByDescending { it.priority }
    }
}

/**
 * Compact row of glowing Kizaku User Role & Achievement Sigil medallions.
 * Tapping any medallion opens the Aura Glass [KizakuBadgeDetailDialog].
 */
@Composable
fun KizakuUserBadgesRow(
    roleId: String?,
    equippedBadgeIds: List<String>,
    modifier: Modifier = Modifier,
    isOp: Boolean = false,
    badgeSize: Dp = 22.dp,
    spacing: Dp = 5.dp,
    interactive: Boolean = true,
    showRolePill: Boolean = false
) {
    val badges = remember(roleId, equippedBadgeIds, isOp) {
        KizakuBadgeCatalog.resolveForMember(
            roleId = roleId,
            equippedBadgeIds = equippedBadgeIds,
            isOp = isOp
        )
    }
    if (badges.isEmpty()) return

    var inspectedBadge by remember { mutableStateOf<KizakuUserBadge?>(null) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        badges.forEach { badge ->
            if (showRolePill && badge.isRoleBadge) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badge.tint.copy(alpha = 0.16f))
                        .border(1.dp, badge.tint.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                        .then(
                            if (interactive) Modifier.clickable { inspectedBadge = badge } else Modifier
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = badge.title,
                        tint = badge.tint,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = badge.title,
                        color = badge.tint,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                KizakuSigilMedallion(
                    badge = badge,
                    size = badgeSize,
                    onClick = if (interactive) {
                        { inspectedBadge = badge }
                    } else null
                )
            }
        }
    }

    inspectedBadge?.let { active ->
        KizakuBadgeDetailDialog(
            badge = active,
            onDismiss = { inspectedBadge = null }
        )
    }
}

@Composable
fun KizakuSigilMedallion(
    badge: KizakuUserBadge,
    size: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        badge.tint.copy(alpha = 0.28f),
                        badge.secondaryTint.copy(alpha = 0.18f)
                    )
                )
            )
            .border(1.dp, badge.tint.copy(alpha = 0.62f), CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = badge.icon,
            contentDescription = badge.title,
            tint = badge.tint,
            modifier = Modifier.size(size * 0.60f)
        )
    }
}

/**
 * Frosted Aura Glass modal inspecting a tapped Kizaku Sigil Badge (emblem, title, uppercase ID pill,
 * unlock hint, and full description).
 */
@Composable
fun KizakuBadgeDetailDialog(
    badge: KizakuUserBadge,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF510141C))
                .border(1.dp, badge.tint.copy(alpha = 0.34f), RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                badge.tint.copy(alpha = 0.30f),
                                badge.secondaryTint.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .border(2.dp, badge.tint.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badge.icon,
                    contentDescription = badge.title,
                    tint = badge.tint,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = badge.title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badge.tint.copy(alpha = 0.16f))
                        .border(1.dp, badge.tint.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge.codeLabel,
                        color = badge.tint,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge.tierLabel,
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = badge.description,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge.unlockHint,
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = badge.tint,
                    contentColor = Color(0xFF0A0D12)
                )
            ) {
                Text("Got it", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

private data class LinkedTrackerBadgeEntry(
    val shortCode: String,
    val serviceName: String,
    val handle: String,
    val profileUrl: String,
    val accent: Color
)

/**
 * Compact bordered Linked Tracker Chips (AL / MAL / SIMKL / TRK).
 * Tapping any chip launches the member's external tracker profile in the browser.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KizakuLinkedTrackersRow(
    anilistHandle: String = "",
    malHandle: String = "",
    simklHandle: String = "",
    traktHandle: String = "",
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val entries = remember(anilistHandle, malHandle, simklHandle, traktHandle) {
        buildList {
            val al = anilistHandle.trim().removePrefix("@")
            if (al.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("AL", "AniList", al, "https://anilist.co/user/$al", Color(0xFF02A9FF)))
            }
            val mal = malHandle.trim().removePrefix("@")
            if (mal.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("MAL", "MyAnimeList", mal, "https://myanimelist.net/profile/$mal", Color(0xFF4C75D6)))
            }
            val simkl = simklHandle.trim().removePrefix("@")
            if (simkl.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("SIMKL", "Simkl", simkl, "https://simkl.com/$simkl", Color(0xFFFFAE19)))
            }
            val trk = traktHandle.trim().removePrefix("@")
            if (trk.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("TRK", "Trakt", trk, "https://trakt.tv/users/$trk", Color(0xFFED1C24)))
            }
        }
    }
    if (entries.isEmpty()) return

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        entries.forEach { entry ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(entry.accent.copy(alpha = 0.14f))
                    .border(1.dp, entry.accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .then(
                        if (interactive) {
                            Modifier.clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(entry.profileUrl))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "Could not open ${entry.serviceName}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else Modifier
                    )
                    .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 2.5.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.shortCode,
                    color = entry.accent,
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                )
                if (!compact) {
                    Text(
                        text = entry.handle,
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = "Open ${entry.serviceName}",
                        tint = entry.accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}
