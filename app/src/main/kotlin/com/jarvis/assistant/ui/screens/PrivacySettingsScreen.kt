package com.jarvis.assistant.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.ui.components.HudPanelCard
import com.jarvis.assistant.ui.components.StatusBadgeChip
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.viewmodel.JarvisUiState

@Composable
fun PrivacySettingsScreen(
    state: JarvisUiState,
    onRefreshPermissions: () -> Unit,
    onOpenShortcut: (SystemShortcut) -> Unit,
    onUpdatePersonality: (PersonalityProfile) -> Unit
) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    var assistantName by remember(state.personality.assistantName) {
        mutableStateOf(state.personality.assistantName)
    }
    var language by remember(state.personality.language) {
        mutableStateOf(state.personality.language)
    }
    var formality by remember(state.personality.formality) {
        mutableStateOf(state.personality.formality)
    }

    val perms = state.permissions

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("PRIVACY, PERMISSIONS & PERSONALITY", style = MaterialTheme.typography.headlineSmall, color = JarvisColors.CyanGlow)

        // Permissions Panel
        HudPanelCard(highlightBorder = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("ANDROID PERMISSION STATUS", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = onRefreshPermissions) { Text("Refresh") }
            }

            PermissionRow(
                name = "Notifications (POST_NOTIFICATIONS)",
                granted = perms?.notificationsGranted == true,
                explanation = "Required for offline reminders.",
                actionLabel = if (perms?.notificationsGranted == true) "Settings" else "Grant",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && perms?.notificationsGranted != true) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onOpenShortcut(SystemShortcut.NOTIFICATIONS)
                    }
                }
            )
            PermissionRow(
                name = "Exact Alarms (SCHEDULE_EXACT_ALARM)",
                granted = perms?.exactAlarmsAllowed == true,
                explanation = "Ensures reminders trigger on the exact minute.",
                actionLabel = "Configure",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val i = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(i) }
                    } else {
                        onOpenShortcut(SystemShortcut.APP_DETAILS)
                    }
                }
            )
            PermissionRow(
                name = "Battery Unrestricted",
                granted = perms?.batteryOptimizationIgnored == true,
                explanation = "Prevents XOS / Doze from delaying local reminders.",
                actionLabel = "Battery Settings",
                onAction = { onOpenShortcut(SystemShortcut.BATTERY_OPTIMIZATION) }
            )
        }

        // Infinix XOS Guidance Card
        HudPanelCard {
            Text("INFINIX GT 30 (XOS / PHONE MASTER) CHECKLIST", style = MaterialTheme.typography.labelMedium, color = JarvisColors.AmberWarn)
            Spacer(Modifier.height(6.dp))
            Text(
                "1. Settings -> Apps -> JARVIS -> Battery -> Unrestricted.\n" +
                    "2. Phone Master -> Startup Manager / Auto-start -> Enable JARVIS.\n" +
                    "3. Exclude JARVIS from Deep Sleep / App Freeze.\n" +
                    "4. For future Phase 2/4 Accessibility or Notification Listener permissions on sideloaded APKs: App Info -> three-dot menu -> Allow restricted settings.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisColors.TextMuted
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onOpenShortcut(SystemShortcut.APP_DETAILS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Open JARVIS App Info") }
        }

        // Personality Customization
        HudPanelCard {
            Text("PERSONALITY & LANGUAGE", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = assistantName,
                onValueChange = { assistantName = it.take(24) },
                label = { Text("Assistant Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text("Language", style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextMuted)
            LanguagePreference.entries.forEach { lang ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = language == lang, onClick = { language = lang })
                    Text(lang.displayName, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Response Style", style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextMuted)
            FormalityLevel.entries.forEach { lvl ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = formality == lvl, onClick = { formality = lvl })
                    Text(lvl.displayName, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    onUpdatePersonality(
                        state.personality.copy(
                            assistantName = assistantName,
                            language = language,
                            formality = formality
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Personality Settings") }
        }
    }
}

@Composable
private fun PermissionRow(
    name: String,
    granted: Boolean,
    explanation: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyMedium)
                Text(explanation, style = MaterialTheme.typography.bodySmall, color = JarvisColors.TextMuted)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                StatusBadgeChip(
                    label = if (granted) "Granted" else "Action Needed",
                    accent = if (granted) JarvisColors.EmeraldOk else JarvisColors.AmberWarn
                )
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
        }
        HorizontalDivider(color = JarvisColors.BorderCyan.copy(alpha = 0.3f))
    }
}
