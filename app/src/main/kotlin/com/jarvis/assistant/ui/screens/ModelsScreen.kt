package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.ai.offline.ModelStorageAdvisor
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.ui.components.HudPanelCard
import com.jarvis.assistant.ui.components.StatusBadgeChip
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.viewmodel.JarvisUiState

@Composable
fun ModelsScreen(
    state: JarvisUiState,
    onModeChange: (BrainMode) -> Unit,
    onSaveOnlineConfig: (OnlineProviderType, String, String, String?) -> Unit,
    onClearApiKey: () -> Unit,
    onTestConnection: () -> Unit,
    onSelectOfflineModel: (String?) -> Unit,
    onDeleteOfflineModel: (String) -> Unit
) {
    var selectedProvider by remember(state.onlineConfig.providerType) {
        mutableStateOf(state.onlineConfig.providerType)
    }
    var baseUrl by remember(state.onlineConfig.baseUrl) {
        mutableStateOf(state.onlineConfig.baseUrl)
    }
    var modelId by remember(state.onlineConfig.modelId) {
        mutableStateOf(state.onlineConfig.modelId)
    }
    var apiKeyInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("DUAL-BRAIN AI MODELS", style = MaterialTheme.typography.headlineSmall, color = JarvisColors.CyanGlow)

        // Status Overview
        HudPanelCard(highlightBorder = true) {
            Text("LIVE ENGINE STATUS", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            Text("Network: ${state.capability.networkLabel}", style = MaterialTheme.typography.bodyMedium)
            Text("Active Mode: ${state.capability.activeMode.name}", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Online Provider: ${state.capability.onlineProviderLabel} (${state.capability.onlineModelId})",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "API Key Status: ${if (state.capability.onlineKeyConfigured) "Encrypted in Android Keystore" else "Not configured (Optional)"}",
                style = MaterialTheme.typography.bodySmall,
                color = if (state.capability.onlineKeyConfigured) JarvisColors.EmeraldOk else JarvisColors.AmberWarn
            )
            Text(
                "Offline LLM Status: ${state.capability.localLlmStatus.label}",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisColors.SkyAccent
            )
        }

        // Mode Switcher
        HudPanelCard {
            Text("ROUTING MODE", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BrainMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.capability.activeMode == mode,
                        onClick = { onModeChange(mode) },
                        label = { Text(mode.name.replace("_", " "), maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Online AI Configuration
        HudPanelCard {
            Text("ONLINE AI PROVIDER (OPTIONAL • ₹0 FREE TIER)", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            OnlineProviderType.entries.forEach { provider ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = selectedProvider == provider,
                        onClick = {
                            selectedProvider = provider
                            baseUrl = provider.defaultBaseUrl
                            modelId = provider.defaultModel
                        }
                    )
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(provider.displayName, style = MaterialTheme.typography.bodyMedium)
                        Text(provider.keyHint, style = MaterialTheme.typography.labelSmall, color = JarvisColors.TextMuted)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = modelId,
                onValueChange = { modelId = it },
                label = { Text("Model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = {
                    Text(
                        if (state.capability.onlineKeyConfigured) "Replace API Key (Stored Encrypted)"
                        else "Paste API Key (Stored in Keystore)"
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onSaveOnlineConfig(selectedProvider, baseUrl, modelId, apiKeyInput.takeIf { it.isNotBlank() })
                        apiKeyInput = ""
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Save Settings") }

                OutlinedButton(
                    onClick = onTestConnection,
                    modifier = Modifier.weight(1f)
                ) { Text("Test Connection") }
            }
            if (state.capability.onlineKeyConfigured) {
                TextButton(onClick = onClearApiKey) {
                    Text("Remove Stored API Key", color = JarvisColors.RoseAlert)
                }
            }
            state.connectionTestStatus?.let { status ->
                Spacer(Modifier.height(6.dp))
                Text(status, style = MaterialTheme.typography.bodySmall, color = JarvisColors.CyanGlow)
            }
        }

        // Offline Model Catalog & Storage Advisor
        HudPanelCard {
            Text("OFFLINE LLM MODEL CATALOG (PHASE 3 RUNTIME)", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(6.dp))
            val availStorage = state.telemetry?.availableStorageMb ?: 0L
            val totalRam = state.telemetry?.totalRamMb ?: 0L
            Text(
                "Detected Device Memory: ${totalRam} MB RAM • ${availStorage / 1024} GB Free Storage",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisColors.TextMuted
            )
            Spacer(Modifier.height(8.dp))
            state.offlineModels.forEach { model ->
                val advice = ModelStorageAdvisor.assess(model, availStorage, totalRam)
                val selected = state.selectedOfflineModelId == model.id
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = JarvisColors.CardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(model.displayName, style = MaterialTheme.typography.titleSmall)
                            StatusBadgeChip(
                                label = model.backend.displayName,
                                accent = JarvisColors.SkyAccent
                            )
                        }
                        Text(
                            "Size: ${model.sizeBytes / (1024 * 1024)} MB • Min RAM: ${model.minRamGb} GB • License: ${model.license}",
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisColors.TextMuted
                        )
                        Text(
                            "Hindi/Hinglish: ${model.hindiQuality} • ${advice.summary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (advice.canFitRam && advice.canFitStorage) JarvisColors.EmeraldOk else JarvisColors.AmberWarn
                        )
                        Text(model.description, style = MaterialTheme.typography.bodySmall, color = JarvisColors.TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectOfflineModel(if (selected) null else model.id) },
                                label = { Text(if (selected) "Selected Profile" else "Select Profile") }
                            )
                            if (model.status == ModelDownloadStatus.READY) {
                                TextButton(onClick = { onDeleteOfflineModel(model.id) }) {
                                    Text("Delete Files", color = JarvisColors.RoseAlert)
                                }
                            }
                        }
                    }
                }
            }
            Text(
                "Note: Model weights are intentionally kept separate from the APK (zero APK bloat) and native inference bindings (LiteRT-LM / llama.cpp arm64-v8a) activate in Phase 3 once Infinix GT 30 RAM/storage is confirmed.",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisColors.TextMuted
            )
        }
    }
}
