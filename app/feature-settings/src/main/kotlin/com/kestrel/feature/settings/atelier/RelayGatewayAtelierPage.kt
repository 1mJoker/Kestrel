// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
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
import com.kestrel.core.preferences.BrowserAgentProfile
import com.kestrel.core.preferences.DohUpstreamProvider
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.core.preferences.NetShieldConfig
import com.kestrel.core.preferences.TunnelProtocol
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Real Network & Proxy Configuration page directly wired to Kestrel's
 * KestrelSystemDeckStore.netShield, KestrelNetShieldRuntime (OkHttp client +
 * SOCKS5 authenticator + TCP socket latency probe), and KestrelDohDns.
 */
@Composable
fun RelayGatewayAtelierPage(
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val systemDeck by KestrelSystemDeckStore.state.collectAsStateWithLifecycle()
    val net = systemDeck.netShield
    val accent = rememberAtelierAccentColor(settings)
    val scope = rememberCoroutineScope()

    var showUserAgentDialog by remember { mutableStateOf(false) }
    var showDohDialog by remember { mutableStateOf(false) }
    var showProxyDialog by remember { mutableStateOf(false) }

    var testingDoh by remember { mutableStateOf(false) }
    var dohProbeStatus by remember { mutableStateOf<String?>(null) }
    var dohProbeError by remember { mutableStateOf(false) }

    fun applyNetShield(transform: (NetShieldConfig) -> NetShieldConfig) {
        KestrelSystemDeckStore.updateNetShield(transform)
        KestrelNetShieldRuntime.syncFromStore()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Relay Gateway",
            subtitle = "User-Agent, TLS guard, encrypted DoH & proxy tunnel",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Gateway Summary Card
                item {
                    val proxySummary = if (net.tunnelEnabled && net.tunnelHost.isNotBlank()) {
                        "${net.tunnelProtocol.name}://${net.tunnelHost}:${net.tunnelPort}"
                    } else {
                        "Direct Route"
                    }
                    AtelierCardGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Public, null, tint = accent, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Active Route: $proxySummary",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = buildString {
                                        append(if (net.encryptedDnsEnabled) "DoH: ${net.dohProvider.label}" else "System DNS")
                                        append(" · ")
                                        append(if (net.strictTlsGuard) "TLS Strict" else "TLS Relaxed")
                                    },
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                item { AtelierSectionHeader("Client Identity & Transport Security") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Http,
                            title = "Client User-Agent",
                            subtitle = if (net.agentProfile == BrowserAgentProfile.CUSTOM && net.customAgentString.isNotBlank()) {
                                net.customAgentString
                            } else {
                                net.agentProfile.label
                            },
                            accent = accent,
                            onClick = { showUserAgentDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Security,
                            title = "Verify TLS Certificates",
                            subtitle = if (net.strictTlsGuard) {
                                "Enforce strict HTTPS certificate chain validation"
                            } else {
                                "Warning: self-signed or mismatched host certificates accepted"
                            },
                            checked = net.strictTlsGuard,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                applyNetShield { it.copy(strictTlsGuard = enabled) }
                            }
                        )
                    }
                }

                item { AtelierSectionHeader("Encrypted DNS-over-HTTPS (DoH)") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.Dns,
                            title = "DNS over HTTPS",
                            subtitle = "Route provider hostname lookups through KestrelDohDns",
                            checked = net.encryptedDnsEnabled,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                applyNetShield { it.copy(encryptedDnsEnabled = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Public,
                            title = "DoH Upstream Resolver",
                            subtitle = if (net.dohProvider == DohUpstreamProvider.CUSTOM) {
                                net.customDohEndpoint.ifBlank { "Custom HTTPS endpoint not configured" }
                            } else {
                                "${net.dohProvider.label} (${net.dohProvider.endpointUrl})"
                            },
                            accent = accent,
                            onClick = { showDohDialog = true }
                        )
                        AtelierRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !testingDoh) {
                                    val endpoint = net.effectiveDohUrl()
                                    if (endpoint.isBlank() || !endpoint.startsWith("https://")) {
                                        dohProbeError = true
                                        dohProbeStatus = "Invalid DoH URL — must begin with https://"
                                        return@clickable
                                    }
                                    testingDoh = true
                                    dohProbeError = false
                                    dohProbeStatus = "Probing $endpoint..."
                                    scope.launch {
                                        val result = probeDohEndpoint(endpoint)
                                        testingDoh = false
                                        result.onSuccess { ms ->
                                            dohProbeError = false
                                            dohProbeStatus = "Reachable · ${ms} ms round-trip"
                                        }.onFailure { err ->
                                            dohProbeError = true
                                            dohProbeStatus = "Connection failed: ${err.message ?: "Unreachable host"}"
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AtelierPrefixIcon(icon = Icons.Rounded.NetworkCheck, accent = accent)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Verify DoH Resolver Latency",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = dohProbeStatus ?: "Send live DNS-JSON query to test active resolver",
                                    color = if (dohProbeError) Color(0xFFFF7A7A) else Color.White.copy(alpha = 0.60f),
                                    fontSize = 12.sp
                                )
                            }
                            if (testingDoh) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = accent
                                )
                            }
                        }
                    }
                }

                item { AtelierSectionHeader("Proxy Tunnel Configuration") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.VpnKey,
                            title = "Proxy Server & Authentication",
                            subtitle = if (net.tunnelEnabled && net.tunnelHost.isNotBlank()) {
                                "${net.tunnelProtocol.name} · ${net.tunnelHost}:${net.tunnelPort}" +
                                    if (net.tunnelUsername.isNotBlank()) " (Authenticated)" else ""
                            } else {
                                "Disabled · Tap to configure HTTP or SOCKS5 proxy"
                            },
                            accent = accent,
                            onClick = { showProxyDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showUserAgentDialog) {
        UserAgentPickerDialog(
            currentProfile = net.agentProfile,
            currentCustom = net.customAgentString,
            accent = accent,
            onSave = { profile, custom ->
                applyNetShield {
                    it.copy(agentProfile = profile, customAgentString = custom.trim())
                }
                showUserAgentDialog = false
            },
            onDismiss = { showUserAgentDialog = false }
        )
    }

    if (showDohDialog) {
        DohProviderDialog(
            currentProvider = net.dohProvider,
            currentCustomUrl = net.customDohEndpoint,
            accent = accent,
            onSave = { provider, customUrl ->
                applyNetShield {
                    it.copy(dohProvider = provider, customDohEndpoint = customUrl.trim())
                }
                dohProbeStatus = null
                showDohDialog = false
            },
            onDismiss = { showDohDialog = false }
        )
    }

    if (showProxyDialog) {
        ProxyTunnelConfigDialog(
            initialConfig = net,
            accent = accent,
            onSave = { updated ->
                applyNetShield { updated }
                showProxyDialog = false
            },
            onClear = {
                applyNetShield {
                    it.copy(
                        tunnelEnabled = false,
                        tunnelHost = "",
                        tunnelPort = 8080,
                        tunnelUsername = "",
                        tunnelPassword = ""
                    )
                }
                showProxyDialog = false
            },
            onDismiss = { showProxyDialog = false }
        )
    }
}

private suspend fun probeDohEndpoint(endpointUrl: String): Result<Long> = withContext(Dispatchers.IO) {
    runCatching {
        val client = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()
        val separator = if ('?' in endpointUrl) '&' else '?'
        val url = "${endpointUrl}${separator}name=example.com&type=A"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/dns-json")
            .get()
            .build()
        val startNs = System.nanoTime()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
        }
        ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
    }
}

@Composable
private fun UserAgentPickerDialog(
    currentProfile: BrowserAgentProfile,
    currentCustom: String,
    accent: Color,
    onSave: (BrowserAgentProfile, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(currentProfile) }
    var customText by remember { mutableStateOf(currentCustom) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Text("Client User-Agent", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BrowserAgentProfile.entries.forEach { profile ->
                    val isSelected = profile == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
                            .clickable {
                                selected = profile
                                validationError = null
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.label,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) accent else Color.White.copy(alpha = 0.4f)
                        )
                    }
                }
            }
            if (selected == BrowserAgentProfile.CUSTOM) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customText,
                    onValueChange = {
                        customText = it
                        validationError = null
                    },
                    label = { Text("Custom User-Agent header") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }
            if (validationError != null) {
                Spacer(Modifier.height(8.dp))
                Text(validationError!!, color = Color(0xFFFF7A7A), fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel", color = Color.White)
                }
                Button(
                    onClick = {
                        if (selected == BrowserAgentProfile.CUSTOM && customText.isBlank()) {
                            validationError = "Enter a valid custom User-Agent string."
                            return@Button
                        }
                        onSave(selected, customText)
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DohProviderDialog(
    currentProvider: DohUpstreamProvider,
    currentCustomUrl: String,
    accent: Color,
    onSave: (DohUpstreamProvider, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(currentProvider) }
    var customUrl by remember { mutableStateOf(currentCustomUrl) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Text("DoH Upstream Resolver", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DohUpstreamProvider.entries.forEach { provider ->
                    val isSelected = provider == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
                            .clickable {
                                selected = provider
                                errorMsg = null
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            if (provider.endpointUrl.isNotBlank()) {
                                Text(provider.endpointUrl, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                            }
                        }
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) accent else Color.White.copy(alpha = 0.4f)
                        )
                    }
                }
            }
            if (selected == DohUpstreamProvider.CUSTOM) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = {
                        customUrl = it
                        errorMsg = null
                    },
                    label = { Text("Custom HTTPS DoH URL") },
                    placeholder = { Text("https://dns.example.com/dns-query") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }
            if (errorMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMsg!!, color = Color(0xFFFF7A7A), fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel", color = Color.White)
                }
                Button(
                    onClick = {
                        if (selected == DohUpstreamProvider.CUSTOM) {
                            val trimmed = customUrl.trim()
                            if (!trimmed.startsWith("https://") || trimmed.length < 12) {
                                errorMsg = "Enter a valid https:// DoH resolver URL."
                                return@Button
                            }
                        }
                        onSave(selected, customUrl)
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProxyTunnelConfigDialog(
    initialConfig: NetShieldConfig,
    accent: Color,
    onSave: (NetShieldConfig) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var enabled by remember { mutableStateOf(initialConfig.tunnelEnabled) }
    var protocol by remember { mutableStateOf(initialConfig.tunnelProtocol) }
    var host by remember { mutableStateOf(initialConfig.tunnelHost) }
    var portText by remember { mutableStateOf(initialConfig.tunnelPort.toString()) }
    var username by remember { mutableStateOf(initialConfig.tunnelUsername) }
    var password by remember { mutableStateOf(initialConfig.tunnelPassword) }
    var showPassword by remember { mutableStateOf(false) }

    var errorText by remember { mutableStateOf<String?>(null) }
    var probeMessage by remember { mutableStateOf<String?>(null) }
    var probeFailed by remember { mutableStateOf(false) }
    var probing by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val onAccent = computeOnAccent(accent)

    fun validateInputs(): Pair<String, Int>? {
        val cleanHost = host.trim()
        if (cleanHost.isBlank() || cleanHost.contains(" ") || cleanHost.contains("://")) {
            errorText = "Enter a valid proxy hostname or IP address without scheme (e.g. 127.0.0.1)."
            return null
        }
        val parsedPort = portText.trim().toIntOrNull()
        if (parsedPort == null || parsedPort !in 1..65535) {
            errorText = "Port must be a number between 1 and 65535."
            return null
        }
        errorText = null
        return cleanHost to parsedPort
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Text("Proxy Tunnel Gateway", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))

            AtelierToggleRow(
                icon = Icons.Rounded.Lock,
                title = "Enable Proxy Tunnel",
                subtitle = "Route Kestrel OkHttp traffic through this gateway",
                checked = enabled,
                accent = accent,
                onCheckedChange = { enabled = it }
            )

            Spacer(Modifier.height(8.dp))
            AtelierSegmentedBar(
                options = listOf(TunnelProtocol.HTTP to "HTTP", TunnelProtocol.SOCKS5 to "SOCKS5"),
                selected = protocol,
                accent = accent,
                onSelect = { protocol = it }
            )

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = {
                        host = it
                        errorText = null
                    },
                    label = { Text("Host / IP") },
                    placeholder = { Text("127.0.0.1") },
                    singleLine = true,
                    modifier = Modifier.weight(1.8f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = {
                        portText = it.filter { ch -> ch.isDigit() }.take(5)
                        errorText = null
                    },
                    label = { Text("Port") },
                    placeholder = { Text("8080") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username (optional)") },
                singleLine = true,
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
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (optional)") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle password visibility",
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

            if (errorText != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF3A161A))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = Color(0xFFFF7A7A), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(errorText!!, color = Color(0xFFFFB4B4), fontSize = 12.sp)
                }
            }

            if (probeMessage != null) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (probeFailed) Color(0xFF3A161A) else accent.copy(alpha = 0.14f))
                        .padding(10.dp)
                ) {
                    Text(
                        text = probeMessage!!,
                        color = if (probeFailed) Color(0xFFFFB4B4) else accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
                    val valid = validateInputs() ?: return@OutlinedButton
                    probing = true
                    probeFailed = false
                    probeMessage = "Connecting to ${valid.first}:${valid.second}..."
                    scope.launch {
                        val result = KestrelNetShieldRuntime.probeProxyLatency(
                            host = valid.first,
                            port = valid.second,
                            timeoutMs = 3500
                        )
                        probing = false
                        result.onSuccess { latencyMs ->
                            probeFailed = false
                            probeMessage = "TCP Handshake succeeded in ${latencyMs} ms"
                        }.onFailure { err ->
                            probeFailed = true
                            probeMessage = "Proxy unreachable: ${err.message ?: "Timed out"}"
                        }
                    }
                },
                enabled = !probing,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (probing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Test Proxy Latency", color = Color.White, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClear) {
                    Text("Clear", color = Color(0xFFFF8A80))
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
                Button(
                    onClick = {
                        if (enabled) {
                            val valid = validateInputs() ?: return@Button
                            onSave(
                                initialConfig.copy(
                                    tunnelEnabled = true,
                                    tunnelProtocol = protocol,
                                    tunnelHost = valid.first,
                                    tunnelPort = valid.second,
                                    tunnelUsername = username.trim(),
                                    tunnelPassword = password
                                )
                            )
                        } else {
                            onSave(
                                initialConfig.copy(
                                    tunnelEnabled = false,
                                    tunnelProtocol = protocol,
                                    tunnelHost = host.trim(),
                                    tunnelPort = portText.trim().toIntOrNull()?.coerceIn(1, 65535) ?: 8080,
                                    tunnelUsername = username.trim(),
                                    tunnelPassword = password
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Save & Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
