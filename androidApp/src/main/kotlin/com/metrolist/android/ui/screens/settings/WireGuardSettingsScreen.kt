package com.metrolist.android.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.metrolist.android.wireguard.WireGuardRuntime
import kotlinx.coroutines.launch

private const val PREFS = "metrolist_wireguard"
private const val CONFIG_KEY = "encrypted_config"
private const val ENABLED_KEY = "enabled_after_restart"

@Composable
fun WireGuardSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var hasConfig by remember { mutableStateOf(!prefs.getString(CONFIG_KEY, null).isNullOrBlank()) }
    var enabled by remember { mutableStateOf(prefs.getBoolean(ENABLED_KEY, false)) }
    var busy by remember { mutableStateOf(false) }
    var showRemove by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val config = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read selected file")
                require(config.contains("[Interface]") && config.contains("[Peer]")) { "Invalid WireGuard .conf profile" }
                prefs.edit().putString(CONFIG_KEY, WireGuardRuntime.encryptConfig(config)).apply()
                hasConfig = true
                errorMessage = null
                if (enabled) {
                    busy = true
                    scope.launch {
                        runCatching { WireGuardRuntime.setEnabled(context, true) }
                            .onFailure { errorMessage = it.message ?: "WireGuard restart failed"; enabled = false }
                        busy = false
                    }
                }
            } catch (t: Throwable) { errorMessage = t.message ?: "Configuration import failed" }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("WireGuard VPN", style = MaterialTheme.typography.titleLarge)
                Text("Routes MetroList HTTP(S) requests through its local WireGuard proxy. This does not VPN other apps on the device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Enable VPN", style = MaterialTheme.typography.titleMedium)
                        Text(if (busy) "Connecting…" else if (enabled) "Enabled for MetroList network requests" else "Disabled", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = enabled, enabled = !busy && (hasConfig || enabled), onCheckedChange = { value ->
                        busy = true
                        errorMessage = null
                        scope.launch {
                            runCatching { WireGuardRuntime.setEnabled(context, value) }
                                .onSuccess { enabled = value }
                                .onFailure { errorMessage = it.message ?: "WireGuard operation failed"; enabled = false }
                            busy = false
                        }
                    })
                }
                OutlinedButton(onClick = { picker.launch(arrayOf("text/*", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                    Text(if (hasConfig) "Replace WireGuard configuration" else "Import WireGuard .conf")
                }
                Text(if (hasConfig) "Profile encrypted with Android Keystore." else "No configuration imported.", style = MaterialTheme.typography.bodySmall)
                if (hasConfig) TextButton(onClick = { showRemove = true }, enabled = !busy) { Text("Remove configuration") }
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        Text("Connection uses the app-local HTTP proxy implementation. UDP-based or independently configured network stacks may not use this route. Verify the tunnel and public IP on your device before relying on it for privacy.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onBack) { Text("Back") }
    }
    if (showRemove) AlertDialog(
        onDismissRequest = { showRemove = false },
        title = { Text("Remove WireGuard profile?") },
        text = { Text("The profile will be removed and the local tunnel stopped.") },
        confirmButton = { TextButton(onClick = {
            showRemove = false; busy = true
            scope.launch {
                runCatching { WireGuardRuntime.setEnabled(context, false) }
                prefs.edit().remove(CONFIG_KEY).putBoolean(ENABLED_KEY, false).apply()
                hasConfig = false; enabled = false; busy = false
            }
        }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { showRemove = false }) { Text("Cancel") } },
    )
}
