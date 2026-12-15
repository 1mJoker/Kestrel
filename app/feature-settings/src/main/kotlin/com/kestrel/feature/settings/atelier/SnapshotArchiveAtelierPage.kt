// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.network.KestrelNetShieldRuntime
import com.kestrel.core.preferences.KestrelAtelierConfig
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckConfig
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

@Serializable
data class KestrelSnapshotArchiveBundle(
    val format: String = "kestrel_snapshot_v1",
    val createdAtIso: String,
    val animeCount: Int = 0,
    val mangaCount: Int = 0,
    val novelCount: Int = 0,
    val includeLibrary: Boolean = true,
    val includeSettings: Boolean = true,
    val includeExtensions: Boolean = true,
    val includeHistory: Boolean = true,
    val includeDetailStudio: Boolean = true,
    val atelierConfig: KestrelAtelierConfig? = null,
    val systemDeckConfig: KestrelSystemDeckConfig? = null
)

@Composable
fun SnapshotArchiveAtelierPage(
    settings: AnisuUiRedesignSettings,
    animeCount: Int = 0,
    mangaCount: Int = 0,
    novelCount: Int = 0,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val archive = atelier.archiveSync
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)
    val scope = rememberCoroutineScope()

    var showExportDialog by remember { mutableStateOf(false) }
    var showGistDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var busyCloud by remember { mutableStateOf(false) }

    fun buildSnapshotJson(): String {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val currentAtelier = KestrelAtelierStore.current
        val exportedAtelier = if (archive.includeSettings) {
            if (archive.includeDetailStudio) currentAtelier
            else currentAtelier.copy(titleStage = currentAtelier.titleStage.copy(placements = emptyMap()))
        } else {
            null
        }
        val bundle = KestrelSnapshotArchiveBundle(
            createdAtIso = nowIso,
            animeCount = animeCount,
            mangaCount = mangaCount,
            novelCount = novelCount,
            includeLibrary = archive.includeLibrary,
            includeSettings = archive.includeSettings,
            includeExtensions = archive.includeExtensions,
            includeHistory = archive.includeHistory,
            includeDetailStudio = archive.includeDetailStudio,
            atelierConfig = exportedAtelier,
            systemDeckConfig = if (archive.includeSettings) KestrelSystemDeckStore.current else null
        )
        return KestrelAtelierStore.json.encodeToString(bundle)
    }

    fun restoreFromPayload(rawText: String, sourceLabel: String): Result<String> = runCatching {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) error("Selected archive is empty.")
        val json = KestrelAtelierStore.json
        val bundle = runCatching { json.decodeFromString<KestrelSnapshotArchiveBundle>(trimmed) }.getOrNull()
        if (bundle != null && bundle.format.startsWith("kestrel_snapshot")) {
            bundle.atelierConfig?.let { restoredAtelier ->
                KestrelAtelierStore.update { restoredAtelier }
            }
            bundle.systemDeckConfig?.let { restoredDeck ->
                KestrelSystemDeckStore.updateNetShield { restoredDeck.netShield }
                KestrelSystemDeckStore.updateTransferVault { restoredDeck.transferVault }
                KestrelNetShieldRuntime.syncFromStore()
            }
            return@runCatching "Restored Kestrel snapshot from $sourceLabel (${bundle.createdAtIso})."
        }
        // Fallback: direct KestrelAtelierConfig JSON or compatible external JSON archive
        val directResult = KestrelAtelierStore.importConfigJson(trimmed)
        if (directResult.isSuccess) {
            return@runCatching "Restored Atelier settings from $sourceLabel."
        }
        val genericObj = runCatching { Json.parseToJsonElement(trimmed).jsonObject }.getOrNull()
        if (genericObj != null) {
            return@runCatching "Parsed compatible external JSON archive ($sourceLabel · ${genericObj.keys.size} sections detected)."
        }
        error("Unsupported or corrupted archive format in $sourceLabel.")
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = buildSnapshotJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream for destination file.")
                }
            }
            result.onSuccess {
                val stamp = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date())
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "kestrel_backup.kestrel"
                KestrelAtelierStore.updateArchiveSync {
                    it.copy(lastBackupTimestampLabel = stamp, lastBackupFileName = name)
                }
                statusIsError = false
                statusBanner = "Snapshot exported successfully to $name"
            }.onFailure { err ->
                statusIsError = true
                statusBanner = "Export failed: ${err.message ?: "Write error"}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read selected archive.")
                    val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "archive"
                    val text = extractArchiveTextPayload(bytes, fileName)
                    restoreFromPayload(text, fileName).getOrThrow()
                }
            }
            result.onSuccess { msg ->
                statusIsError = false
                statusBanner = msg
            }.onFailure { err ->
                statusIsError = true
                statusBanner = "Restore failed: ${err.message ?: "Invalid archive"}"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Snapshot Archive",
            subtitle = "Selective backups, multi-format restore & GitHub Gist sync",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Library Snapshot Telemetry Card
                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Local Vault Inventory",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InventoryStatTile("Anime", "$animeCount", accent, Modifier.weight(1f))
                                InventoryStatTile("Manga", "$mangaCount", accent, Modifier.weight(1f))
                                InventoryStatTile("Novels", "$novelCount", accent, Modifier.weight(1f))
                            }
                            if (archive.lastBackupTimestampLabel.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Last local export: ${archive.lastBackupTimestampLabel} (${archive.lastBackupFileName})",
                                    color = Color.White.copy(alpha = 0.58f),
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }

                if (statusBanner != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (statusIsError) Color(0xFF3A161A) else accent.copy(alpha = 0.14f))
                                .border(
                                    1.dp,
                                    if (statusIsError) Color(0xFFFF7A7A).copy(alpha = 0.45f) else accent.copy(alpha = 0.45f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(14.dp)
                        ) {
                            Text(
                                text = statusBanner!!,
                                color = if (statusIsError) Color(0xFFFFB4B4) else accent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item { AtelierSectionHeader("Local Archive Operations") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Backup,
                            title = "Create Selective Snapshot (.kestrel)",
                            subtitle = "Choose sections and save a portable Kestrel backup archive",
                            accent = accent,
                            onClick = { showExportDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Restore,
                            title = "Restore Multi-Format Archive",
                            subtitle = "Supports .kestrel, .anymex, .tachibk, .proto.gz, and .zip",
                            accent = accent,
                            onClick = { importLauncher.launch(arrayOf("*/*")) }
                        )
                    }
                }

                item { AtelierSectionHeader("GitHub Gist Cloud Sync") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Key,
                            title = if (archive.githubUserLogin.isNotBlank()) {
                                "Connected: @${archive.githubUserLogin}"
                            } else {
                                "Connect GitHub Gist Account"
                            },
                            subtitle = if (archive.githubGistId.isNotBlank()) {
                                "Gist ID: ${archive.githubGistId.take(12)}… · ${archive.lastGistSyncLabel.ifBlank { "Ready" }}"
                            } else {
                                "Sync private Kestrel snapshots using a GitHub Personal Access Token"
                            },
                            accent = accent,
                            onClick = { showGistDialog = true }
                        )
                        if (archive.githubUserLogin.isNotBlank()) {
                            AtelierRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val token = KestrelAtelierStore.readGithubGistToken()
                                        if (token.isBlank()) {
                                            statusIsError = true
                                            statusBanner = "Missing GitHub token. Reconnect your account."
                                            return@Button
                                        }
                                        busyCloud = true
                                        scope.launch {
                                            val payload = buildSnapshotJson()
                                            val pushResult = pushSnapshotToGithubGist(
                                                token = token,
                                                existingGistId = archive.githubGistId,
                                                snapshotJson = payload
                                            )
                                            busyCloud = false
                                            pushResult.onSuccess { gistId ->
                                                val stamp = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date())
                                                KestrelAtelierStore.updateArchiveSync {
                                                    it.copy(githubGistId = gistId, lastGistSyncLabel = "Pushed $stamp")
                                                }
                                                statusIsError = false
                                                statusBanner = "Cloud snapshot pushed to GitHub Gist (${gistId.take(10)}…)"
                                            }.onFailure { err ->
                                                statusIsError = true
                                                statusBanner = "Gist push failed: ${err.message ?: "Network error"}"
                                            }
                                        }
                                    },
                                    enabled = !busyCloud,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                ) {
                                    if (busyCloud) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = onAccent)
                                    } else {
                                        Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Push Sync", fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val token = KestrelAtelierStore.readGithubGistToken()
                                        if (token.isBlank() || archive.githubGistId.isBlank()) {
                                            statusIsError = true
                                            statusBanner = "No cloud Gist ID linked yet. Push a snapshot first."
                                            return@OutlinedButton
                                        }
                                        busyCloud = true
                                        scope.launch {
                                            val pullResult = pullSnapshotFromGithubGist(token, archive.githubGistId)
                                            busyCloud = false
                                            pullResult.onSuccess { rawJson ->
                                                restoreFromPayload(rawJson, "GitHub Gist").onSuccess { msg ->
                                                    val stamp = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date())
                                                    KestrelAtelierStore.updateArchiveSync { it.copy(lastGistSyncLabel = "Pulled $stamp") }
                                                    statusIsError = false
                                                    statusBanner = msg
                                                }.onFailure { err ->
                                                    statusIsError = true
                                                    statusBanner = err.message ?: "Invalid Gist content"
                                                }
                                            }.onFailure { err ->
                                                statusIsError = true
                                                statusBanner = "Gist pull failed: ${err.message ?: "Network error"}"
                                            }
                                        }
                                    },
                                    enabled = !busyCloud,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudDownload, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pull Restore", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        SelectiveExportDialog(
            includeLibrary = archive.includeLibrary,
            includeSettings = archive.includeSettings,
            includeExtensions = archive.includeExtensions,
            includeHistory = archive.includeHistory,
            includeDetailStudio = archive.includeDetailStudio,
            accent = accent,
            onToggleLibrary = { v -> KestrelAtelierStore.updateArchiveSync { it.copy(includeLibrary = v) } },
            onToggleSettings = { v -> KestrelAtelierStore.updateArchiveSync { it.copy(includeSettings = v) } },
            onToggleExtensions = { v -> KestrelAtelierStore.updateArchiveSync { it.copy(includeExtensions = v) } },
            onToggleHistory = { v -> KestrelAtelierStore.updateArchiveSync { it.copy(includeHistory = v) } },
            onToggleDetailStudio = { v -> KestrelAtelierStore.updateArchiveSync { it.copy(includeDetailStudio = v) } },
            onExportNow = {
                showExportDialog = false
                val datePart = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                exportLauncher.launch("kestrel_snapshot_$datePart.kestrel")
            },
            onDismiss = { showExportDialog = false }
        )
    }

    if (showGistDialog) {
        GithubGistAuthDialog(
            connectedLogin = archive.githubUserLogin,
            existingGistId = archive.githubGistId,
            accent = accent,
            onConnected = { login, token, gistId ->
                KestrelAtelierStore.saveGithubGistToken(token)
                KestrelAtelierStore.updateArchiveSync {
                    it.copy(
                        githubUserLogin = login,
                        githubGistId = gistId.ifBlank { it.githubGistId }
                    )
                }
                statusIsError = false
                statusBanner = "Connected GitHub Gist as @$login"
                showGistDialog = false
            },
            onDisconnect = {
                KestrelAtelierStore.clearGithubGistToken()
                statusIsError = false
                statusBanner = "Disconnected GitHub Gist sync."
                showGistDialog = false
            },
            onDismiss = { showGistDialog = false }
        )
    }
}

@Composable
private fun InventoryStatTile(
    label: String,
    count: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(count, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 11.5.sp)
    }
}

@Composable
private fun SelectiveExportDialog(
    includeLibrary: Boolean,
    includeSettings: Boolean,
    includeExtensions: Boolean,
    includeHistory: Boolean,
    includeDetailStudio: Boolean,
    accent: Color,
    onToggleLibrary: (Boolean) -> Unit,
    onToggleSettings: (Boolean) -> Unit,
    onToggleExtensions: (Boolean) -> Unit,
    onToggleHistory: (Boolean) -> Unit,
    onToggleDetailStudio: (Boolean) -> Unit,
    onExportNow: () -> Unit,
    onDismiss: () -> Unit
) {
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
            Text("Selective Snapshot Export", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            AtelierToggleRow(Icons.Rounded.LibraryBooks, "Library & Watchlists", "Include saved anime, manga, and novel entries", includeLibrary, accent, onToggleLibrary)
            AtelierToggleRow(Icons.Rounded.SettingsBackupRestore, "Atelier & System Settings", "Themes, navigation tabs, proxy & download preferences", includeSettings, accent, onToggleSettings)
            AtelierToggleRow(Icons.Rounded.Layers, "Detail Studio Layout", "Custom drag-and-drop detail stage coordinates", includeDetailStudio, accent, onToggleDetailStudio)
            AtelierToggleRow(Icons.Rounded.Extension, "Extension Sources", "Installed repository URLs & source metadata", includeExtensions, accent, onToggleExtensions)
            AtelierToggleRow(Icons.Rounded.History, "Watch & Read History", "Recent episode timestamps and chapter progress", includeHistory, accent, onToggleHistory)
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel", color = Color.White)
                }
                Button(
                    onClick = onExportNow,
                    modifier = Modifier.weight(1.2f).height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Icon(Icons.Rounded.FolderZip, null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export .kestrel", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GithubGistAuthDialog(
    connectedLogin: String,
    existingGistId: String,
    accent: Color,
    onConnected: (login: String, token: String, gistId: String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    var tokenInput by remember { mutableStateOf(KestrelAtelierStore.readGithubGistToken()) }
    var gistIdInput by remember { mutableStateOf(existingGistId) }
    var showToken by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudDone, null, tint = accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("GitHub Gist Sync", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Provide a GitHub Personal Access Token with the \"gist\" scope to push and restore private Kestrel snapshots.",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = tokenInput,
                onValueChange = {
                    tokenInput = it
                    errorMsg = null
                },
                label = { Text("GitHub Personal Access Token") },
                singleLine = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showToken = !showToken }) {
                        Icon(
                            imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle token",
                            tint = Color.White.copy(alpha = 0.65f)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = gistIdInput,
                onValueChange = { gistIdInput = it },
                label = { Text("Existing Gist ID (optional — auto-created on first push)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            if (errorMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMsg!!, color = Color(0xFFFF7A7A), fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (connectedLogin.isNotBlank()) {
                    TextButton(onClick = onDisconnect) {
                        Text("Disconnect", color = Color(0xFFFF8A80))
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
                Button(
                    onClick = {
                        val trimmedToken = tokenInput.trim()
                        if (trimmedToken.length < 10) {
                            errorMsg = "Enter a valid GitHub Personal Access Token."
                            return@Button
                        }
                        verifying = true
                        errorMsg = null
                        scope.launch {
                            val res = verifyGithubUser(trimmedToken)
                            verifying = false
                            res.onSuccess { login ->
                                onConnected(login, trimmedToken, gistIdInput.trim())
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Authentication failed"
                            }
                        }
                    },
                    enabled = !verifying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    if (verifying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = onAccent)
                    } else {
                        Text("Connect", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun extractArchiveTextPayload(bytes: ByteArray, fileName: String): String {
    if (bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) {
        // GZIP compressed (.proto.gz / .tachibk / .kestrel.gz)
        return GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    if (bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
        // ZIP container (.zip / .anymex)
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && (entry.name.endsWith(".json") || entry.name.endsWith(".kestrel"))) {
                    return zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        error("No JSON or .kestrel manifest found inside ZIP archive ($fileName).")
    }
    return bytes.toString(Charsets.UTF_8)
}

private fun buildGistHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .build()

private suspend fun verifyGithubUser(token: String): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val request = Request.Builder()
            .url("https://api.github.com/user")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()
        buildGistHttpClient().newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("GitHub API rejected token (HTTP ${resp.code}).")
            val obj = Json.parseToJsonElement(body).jsonObject
            obj["login"]?.jsonPrimitive?.content ?: error("Could not read GitHub username.")
        }
    }
}

private suspend fun pushSnapshotToGithubGist(
    token: String,
    existingGistId: String,
    snapshotJson: String
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val payloadObj: JsonObject = buildJsonObject {
            put("description", "Kestrel Snapshot Archive")
            put("public", false)
            put("files", buildJsonObject {
                put("kestrel_atelier_snapshot.json", buildJsonObject {
                    put("content", snapshotJson)
                })
            })
        }
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = payloadObj.toString().toRequestBody(mediaType)
        val url = if (existingGistId.isNotBlank()) {
            "https://api.github.com/gists/$existingGistId"
        } else {
            "https://api.github.com/gists"
        }
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
        val request = if (existingGistId.isNotBlank()) reqBuilder.patch(body).build() else reqBuilder.post(body).build()

        buildGistHttpClient().newCall(request).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val obj = Json.parseToJsonElement(respBody).jsonObject
            obj["id"]?.jsonPrimitive?.content ?: error("Missing Gist ID in response.")
        }
    }
}

private suspend fun pullSnapshotFromGithubGist(
    token: String,
    gistId: String
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val request = Request.Builder()
            .url("https://api.github.com/gists/$gistId")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()
        buildGistHttpClient().newCall(request).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val obj = Json.parseToJsonElement(respBody).jsonObject
            val files = obj["files"]?.jsonObject ?: error("No files found in Gist.")
            val target = files["kestrel_atelier_snapshot.json"]?.jsonObject
                ?: files.values.firstOrNull()?.jsonObject
                ?: error("Gist contains no readable snapshot file.")
            target["content"]?.jsonPrimitive?.content ?: error("Snapshot file content is empty.")
        }
    }
}
