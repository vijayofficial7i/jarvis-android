package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.core.domain.model.SystemShortcut
import com.jarvis.assistant.ui.components.HudPanelCard
import com.jarvis.assistant.ui.components.StatusBadgeChip
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.viewmodel.JarvisUiState

@Composable
fun DeviceControlScreen(
    state: JarvisUiState,
    onLaunchApp: (String) -> Unit,
    onOpenShortcut: (SystemShortcut) -> Unit,
    onOpenCamera: () -> Unit,
    onRefreshApps: () -> Unit
) {
    var appFilter by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("DEVICE ACTION ENGINE", style = MaterialTheme.typography.headlineSmall, color = JarvisColors.CyanGlow)
            TextButton(onClick = onRefreshApps) { Text("Refresh") }
        }

        // System Settings Shortcuts
        HudPanelCard(highlightBorder = true) {
            Text("ANDROID SETTINGS SHORTCUTS", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            SystemShortcut.entries.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { shortcut ->
                        OutlinedButton(
                            onClick = { onOpenShortcut(shortcut) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(shortcut.displayName, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(onClick = onOpenCamera, modifier = Modifier.fillMaxWidth()) {
                Text("Launch Camera App (Intent)")
            }
        }

        // Installed App Launcher
        HudPanelCard {
            Text("INSTALLED APPS (${state.installedApps.size})", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = appFilter,
                onValueChange = { appFilter = it },
                label = { Text("Search installed apps") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            val matchedApps = state.installedApps.filter {
                appFilter.isBlank() ||
                    it.label.contains(appFilter, ignoreCase = true) ||
                    it.packageName.contains(appFilter, ignoreCase = true)
            }.take(20)

            matchedApps.forEach { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextMuted)
                    }
                    OutlinedButton(onClick = { onLaunchApp(app.packageName) }) {
                        Text("Open")
                    }
                }
            }
        }

        // Tool Execution Audit Log
        HudPanelCard {
            Text("TOOL EXECUTION AUDIT LOG", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            if (state.auditLogs.isEmpty()) {
                Text("No tool actions logged yet.", style = MaterialTheme.typography.bodySmall, color = JarvisColors.TextMuted)
            } else {
                state.auditLogs.take(15).forEach { log ->
                    Column(modifier = Modifier.padding(vertical = 5.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadgeChip(log.toolName, JarvisColors.CyanGlow)
                            StatusBadgeChip(log.status.name, JarvisColors.SkyAccent)
                        }
                        Text(log.summary, style = MaterialTheme.typography.bodySmall, color = JarvisColors.TextMuted)
                    }
                    HorizontalDivider(color = JarvisColors.BorderCyan.copy(alpha = 0.4f))
                }
            }
        }
    }
}
