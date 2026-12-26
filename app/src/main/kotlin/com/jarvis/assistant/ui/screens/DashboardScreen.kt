package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.core.domain.model.BrainMode
import com.jarvis.assistant.core.domain.model.MessageRole
import com.jarvis.assistant.ui.components.HudPanelCard
import com.jarvis.assistant.ui.components.JarvisCoreOrb
import com.jarvis.assistant.ui.components.StatusBadgeChip
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.viewmodel.JarvisUiState

@Composable
fun DashboardScreen(
    state: JarvisUiState,
    onOpenChat: () -> Unit,
    onOpenModels: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenDeviceControl: () -> Unit,
    onOpenPrivacySettings: () -> Unit,
    onModeChange: (BrainMode) -> Unit,
    onRefreshTelemetry: () -> Unit
) {
    val cap = state.capability
    val tel = state.telemetry

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = state.personality.assistantName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = JarvisColors.CyanGlow
                )
                Text(
                    text = cap.activeBrainHeadline,
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisColors.TextMuted
                )
            }
            IconButton(onClick = onOpenPrivacySettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings and Privacy",
                    tint = JarvisColors.CyanGlow
                )
            }
        }

        // Central Animated Core
        HudPanelCard(highlightBorder = true) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                JarvisCoreOrb(
                    isThinking = state.isThinking,
                    isOnline = cap.isOnline,
                    brainMode = cap.activeMode,
                    assistantName = state.personality.assistantName,
                    onClick = onOpenChat
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadgeChip(
                        label = cap.networkLabel,
                        accent = if (cap.isOnline) JarvisColors.EmeraldOk else JarvisColors.AmberWarn
                    )
                    StatusBadgeChip(
                        label = "Mode: ${cap.activeMode.name}",
                        accent = JarvisColors.CyanGlow
                    )
                }
                Spacer(Modifier.height(12.dp))
                // Real Brain Mode Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrainMode.entries.forEach { mode ->
                        FilterChip(
                            selected = cap.activeMode == mode,
                            onClick = { onModeChange(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        BrainMode.AUTO -> "Auto"
                                        BrainMode.ONLINE_ONLY -> "Online"
                                        BrainMode.OFFLINE_ONLY -> "Offline"
                                    },
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onOpenChat,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisColors.ElectricBlue)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open AI Console (Hindi / English / Hinglish)", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Live Device Telemetry Card
        HudPanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DEVICE TELEMETRY", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = onRefreshTelemetry) {
                    Text("Refresh")
                }
            }
            if (tel == null) {
                Text("Reading system telemetry...", style = MaterialTheme.typography.bodyMedium)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TelemetryStat("Battery", "${tel.batteryPercent}%${if (tel.isCharging) " ⚡" else ""}")
                    TelemetryStat("RAM Free", "${tel.availableRamMb} MB")
                    TelemetryStat("Storage Free", "${tel.availableStorageMb / 1024} GB")
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${tel.deviceModel} • ${tel.androidVersionLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisColors.TextMuted
                )
            }
        }

        // Conversation Preview
        HudPanelCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("RECENT CONVERSATION", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = onOpenChat) { Text("Open") }
            }
            val recent = state.messages.takeLast(2)
            if (recent.isEmpty()) {
                Text(
                    text = "No messages yet. Try asking: \"आज की तारीख बताओ\" or \"Open YouTube\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisColors.TextMuted
                )
            } else {
                recent.forEach { msg ->
                    val prefix = if (msg.role == MessageRole.USER) "You" else msg.source.badgeLabel
                    Text(
                        text = "[$prefix] ${msg.content}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }
        }

        // Functional Quick Action Grid (Zero fake buttons)
        Text("QUICK COMMAND MODULES", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                title = "AI Models",
                subtitle = if (cap.onlineKeyConfigured) "Key Ready" else "Configure",
                icon = Icons.Outlined.Psychology,
                onClick = onOpenModels,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                title = "Reminders & Notes",
                subtitle = "${state.reminders.count { !it.completed }} active • ${state.notes.size} notes",
                icon = Icons.Outlined.Alarm,
                onClick = onOpenTasks,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                title = "Memory",
                subtitle = "${state.memories.size} entries",
                icon = Icons.Outlined.Storage,
                onClick = onOpenMemory,
                modifier = Modifier.weight(1f)
            )
            QuickTile(
                title = "Device Control",
                subtitle = "${state.installedApps.size} apps • shortcuts",
                icon = Icons.Outlined.PhoneAndroid,
                onClick = onOpenDeviceControl,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                title = "Privacy & Permissions",
                subtitle = "XOS battery & security",
                icon = Icons.Outlined.Security,
                onClick = onOpenPrivacySettings,
                modifier = Modifier.weight(1f)
            )
        }

        // Honest Roadmap Status Card
        HudPanelCard {
            Text("PHASE ROADMAP STATUS (HONEST CAPABILITIES)", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "• Phase 1 Active: Dual-Brain Router, Offline Rules, Reminders, Notes, Memory, Device Control, Online API Client.\n" +
                    "• ${cap.voiceStatus}\n" +
                    "• Offline LLM: ${cap.localLlmStatus.label}\n" +
                    "• ${cap.visionStatus}\n" +
                    "• ${cap.webResearchStatus}",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisColors.TextMuted
            )
        }
    }
}

@Composable
private fun TelemetryStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium, color = JarvisColors.CyanGlow)
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = JarvisColors.CardElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, JarvisColors.BorderCyan)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = title, tint = JarvisColors.CyanGlow)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = JarvisColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
