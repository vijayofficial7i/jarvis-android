package com.jarvis.assistant.ui.screens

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
import com.jarvis.assistant.ui.components.HudPanelCard
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.viewmodel.JarvisUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TasksScreen(
    state: JarvisUiState,
    onAddReminder: (title: String, minutesFromNow: Long, repeatDaily: Boolean) -> Unit,
    onToggleReminder: (id: String, completed: Boolean) -> Unit,
    onDeleteReminder: (id: String) -> Unit,
    onAddNote: (title: String, content: String) -> Unit,
    onDeleteNote: (id: String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var reminderTitle by remember { mutableStateOf("") }
    var minutesStr by remember { mutableStateOf("15") }
    var repeatDaily by remember { mutableStateOf(false) }

    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf("") }
    var noteSearch by remember { mutableStateOf("") }

    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("OFFLINE REMINDERS & NOTES", style = MaterialTheme.typography.headlineSmall, color = JarvisColors.CyanGlow)

        PrimaryTabRow(selectedTabIndex = tab, containerColor = JarvisColors.SurfaceNavy) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Reminders (${state.reminders.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Notes (${state.notes.size})") })
        }

        if (tab == 0) {
            HudPanelCard(highlightBorder = true) {
                Text("CREATE OFFLINE REMINDER", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = reminderTitle,
                    onValueChange = { reminderTitle = it },
                    label = { Text("Reminder Title (e.g. Study / Medicine)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = minutesStr,
                    onValueChange = { minutesStr = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Notify after (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = repeatDaily, onCheckedChange = { repeatDaily = it })
                    Text("Mark as daily routine", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val mins = minutesStr.toLongOrNull() ?: 15L
                        onAddReminder(reminderTitle, mins, repeatDaily)
                        reminderTitle = ""
                    },
                    enabled = reminderTitle.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Schedule Local Reminder") }
            }

            if (state.reminders.isEmpty()) {
                HudPanelCard {
                    Text("No reminders saved yet. Works 100% offline and survives reboot.", color = JarvisColors.TextMuted)
                }
            } else {
                state.reminders.forEach { r ->
                    HudPanelCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Checkbox(
                                    checked = r.completed,
                                    onCheckedChange = { onToggleReminder(r.id, it) }
                                )
                                Column {
                                    Text(r.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${dateFmt.format(Date(r.triggerAtMillis))} • ${r.timezoneId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JarvisColors.TextMuted
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteReminder(r.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete reminder", tint = JarvisColors.RoseAlert)
                            }
                        }
                    }
                }
            }
        } else {
            HudPanelCard(highlightBorder = true) {
                Text("CREATE OFFLINE NOTE", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteContent,
                    onValueChange = { noteContent = it },
                    label = { Text("Content") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onAddNote(noteTitle, noteContent)
                        noteTitle = ""
                        noteContent = ""
                    },
                    enabled = noteTitle.isNotBlank() || noteContent.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Offline Note") }
            }

            OutlinedTextField(
                value = noteSearch,
                onValueChange = { noteSearch = it },
                label = { Text("Search offline notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val filtered = state.notes.filter {
                noteSearch.isBlank() ||
                    it.title.contains(noteSearch, ignoreCase = true) ||
                    it.content.contains(noteSearch, ignoreCase = true)
            }
            if (filtered.isEmpty()) {
                HudPanelCard {
                    Text("No matching offline notes.", color = JarvisColors.TextMuted)
                }
            } else {
                filtered.forEach { n ->
                    HudPanelCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleMedium, color = JarvisColors.CyanGlow)
                                Spacer(Modifier.height(4.dp))
                                Text(n.content, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { onDeleteNote(n.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete note", tint = JarvisColors.RoseAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}
