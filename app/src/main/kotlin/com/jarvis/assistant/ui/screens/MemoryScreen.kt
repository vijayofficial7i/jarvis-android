package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.core.domain.model.MemoryCategory
import com.jarvis.assistant.ui.components.HudPanelCard
import com.jarvis.assistant.ui.components.StatusBadgeChip
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.viewmodel.JarvisUiState

@Composable
fun MemoryScreen(
    state: JarvisUiState,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onAddMemory: (MemoryCategory, String, String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onExportJson: ((String) -> Unit) -> Unit,
    onImportJson: (String) -> Unit,
    onShareExport: (String, String) -> Unit,
    onWipeAllData: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MemoryCategory?>(null) }
    var addCategory by remember { mutableStateOf(MemoryCategory.USER_PREFERENCE) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var sensitive by remember { mutableStateOf(false) }

    var exportText by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var showWipeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("PERSONAL AI MEMORY", style = MaterialTheme.typography.headlineSmall, color = JarvisColors.CyanGlow)

        HudPanelCard(highlightBorder = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Memory Context Injection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (state.memoryEnabled) "Approved local memories are included when needed."
                        else "Memory paused globally — nothing is shared with AI prompts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisColors.TextMuted
                    )
                }
                Switch(checked = state.memoryEnabled, onCheckedChange = onToggleMemoryEnabled)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onExportJson { json -> exportText = json } },
                    modifier = Modifier.weight(1f)
                ) { Text("Export JSON") }
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f)
                ) { Text("Import JSON") }
            }
            TextButton(onClick = { showWipeDialog = true }) {
                Text("Clear All Local Memory & History", color = JarvisColors.RoseAlert)
            }
        }

        // Add Memory Card
        HudPanelCard {
            Text("STORE APPROVED MEMORY", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MemoryCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = addCategory == cat,
                        onClick = { addCategory = cat },
                        label = { Text(cat.displayName, maxLines = 1) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Memory Detail") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = sensitive, onCheckedChange = { sensitive = it })
                Text("Mark as sensitive", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    onAddMemory(addCategory, title, content, sensitive)
                    title = ""
                    content = ""
                    sensitive = false
                },
                enabled = title.isNotBlank() && content.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Memory Locally") }
        }

        // Search & Filter
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search memory entries") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All (${state.memories.size})") }
            )
            MemoryCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.displayName) }
                )
            }
        }

        val visible = state.memories.filter { m ->
            (selectedCategory == null || m.category == selectedCategory) &&
                (search.isBlank() || m.title.contains(search, true) || m.content.contains(search, true))
        }

        if (visible.isEmpty()) {
            HudPanelCard {
                Text("No personal memory entries stored in this filter.", color = JarvisColors.TextMuted)
            }
        } else {
            visible.forEach { m ->
                HudPanelCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusBadgeChip(m.category.displayName, JarvisColors.SkyAccent)
                            Text(m.title, style = MaterialTheme.typography.titleMedium)
                            Text(m.content, style = MaterialTheme.typography.bodyMedium, color = JarvisColors.TextMuted)
                        }
                        IconButton(onClick = { onDeleteMemory(m.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete memory", tint = JarvisColors.RoseAlert)
                        }
                    }
                }
            }
        }
    }

    exportText?.let { json ->
        AlertDialog(
            onDismissRequest = { exportText = null },
            title = { Text("Exported Memory JSON") },
            text = {
                OutlinedTextField(
                    value = json,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onShareExport("J.A.R.V.I.S. Memory Backup", json)
                    exportText = null
                }) { Text("Share") }
            },
            dismissButton = {
                TextButton(onClick = { exportText = null }) { Text("Close") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Memory JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste exported JSON array") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportJson(importText)
                    importText = ""
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Erase All Local Data?") },
            text = { Text("This deletes all conversations, personal memories, notes, reminders, tool logs, and stored encrypted API keys.") },
            confirmButton = {
                Button(
                    onClick = {
                        onWipeAllData()
                        showWipeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisColors.RoseAlert)
                ) { Text("Erase Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("Cancel") }
            }
        )
    }
}
