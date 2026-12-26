package com.jarvis.assistant.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jarvis.assistant.AppContainer
import com.jarvis.assistant.core.domain.interfaces.OnlineCompletionResult
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.core.security.AndroidKeystoreSecretVault
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.TimeZone
import java.util.UUID

data class JarvisUiState(
    val onboardingCompleted: Boolean = false,
    val capability: CapabilityReport = CapabilityReport(
        isOnline = false,
        networkLabel = "Checking...",
        activeMode = BrainMode.AUTO,
        onlineProviderLabel = OnlineProviderType.GEMINI.displayName,
        onlineModelId = OnlineProviderType.GEMINI.defaultModel,
        onlineKeyConfigured = false,
        localModelName = null,
        localLlmStatus = LocalLlmStatus.NOT_INSTALLED
    ),
    val personality: PersonalityProfile = PersonalityProfile(),
    val onlineConfig: OnlineProviderConfig = OnlineProviderConfig(),
    val selectedOfflineModelId: String? = null,
    val memoryEnabled: Boolean = true,
    val telemetry: DeviceTelemetry? = null,
    val permissions: PermissionSnapshot? = null,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val memories: List<MemoryEntry> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val offlineModels: List<OfflineModelSpec> = emptyList(),
    val auditLogs: List<ToolAuditEntry> = emptyList(),
    val isThinking: Boolean = false,
    val connectionTestStatus: String? = null,
    val statusBanner: String? = null
)

class JarvisViewModel(private val container: AppContainer) : ViewModel() {

    private val _telemetry = MutableStateFlow<DeviceTelemetry?>(null)
    private val _permissions = MutableStateFlow<PermissionSnapshot?>(null)
    private val _apps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val _isThinking = MutableStateFlow(false)
    private val _connectionTestStatus = MutableStateFlow<String?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)

    private val coreFlows = combine(
        container.settingsRepository.observeOnboardingCompleted(),
        container.orchestrator.observeCapabilityReport(),
        container.settingsRepository.observePersonality(),
        container.settingsRepository.observeOnlineConfig(),
        container.settingsRepository.observeSelectedOfflineModelId()
    ) { onboarded, cap, personality, onlineCfg, selectedOffline ->
        CoreBundle(onboarded, cap, personality, onlineCfg, selectedOffline)
    }

    private val dataFlows = combine(
        container.conversationRepository.observeMessages(AppContainer.DEFAULT_CONVERSATION_ID),
        container.memoryRepository.observeMemories(),
        container.noteRepository.observeNotes(),
        container.reminderRepository.observeReminders(),
        container.modelCatalogRepository.observeModels()
    ) { msgs, mems, notes, rems, models ->
        DataBundle(msgs, mems, notes, rems, models)
    }

    private val sysFlows = combine(
        _telemetry,
        _permissions,
        _apps,
        _isThinking,
        _connectionTestStatus
    ) { tel, perms, apps, thinking, testStatus ->
        SysBundle(tel, perms, apps, thinking, testStatus)
    }

    val uiState: StateFlow<JarvisUiState> = combine(
        coreFlows,
        dataFlows,
        sysFlows,
        container.settingsRepository.observeMemoryEnabled(),
        container.auditRepository.observeRecentLogs(40),
        _statusBanner
    ) { arr ->
        val core = arr[0] as CoreBundle
        val data = arr[1] as DataBundle
        val sys = arr[2] as SysBundle
        val memEnabled = arr[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val audits = arr[4] as List<ToolAuditEntry>
        val banner = arr[5] as String?

        JarvisUiState(
            onboardingCompleted = core.onboarded,
            capability = core.capability,
            personality = core.personality,
            onlineConfig = core.onlineConfig,
            selectedOfflineModelId = core.selectedOfflineId,
            memoryEnabled = memEnabled,
            telemetry = sys.telemetry,
            permissions = sys.permissions,
            installedApps = sys.apps,
            messages = data.messages,
            memories = data.memories,
            notes = data.notes,
            reminders = data.reminders,
            offlineModels = data.models,
            auditLogs = audits,
            isThinking = sys.isThinking,
            connectionTestStatus = sys.testStatus,
            statusBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = JarvisUiState()
    )

    init {
        refreshSystemSnapshot()
    }

    fun refreshSystemSnapshot() {
        viewModelScope.launch {
            _telemetry.value = container.deviceGateway.getTelemetry()
            _permissions.value = container.deviceGateway.getPermissionSnapshot()
            _apps.value = container.deviceGateway.listInstalledApps()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun completeOnboarding(assistantName: String, language: LanguagePreference) {
        viewModelScope.launch {
            val current = container.settingsRepository.observePersonality().first()
            container.settingsRepository.setPersonality(
                current.copy(
                    assistantName = assistantName.ifBlank { "J.A.R.V.I.S." },
                    language = language
                )
            )
            container.settingsRepository.setOnboardingCompleted(true)
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank() || _isThinking.value) return
        viewModelScope.launch {
            _isThinking.value = true
            try {
                container.orchestrator.handleUserMessage(AppContainer.DEFAULT_CONVERSATION_ID, text)
                refreshSystemSnapshot()
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun resolveConfirmation(messageId: String, approved: Boolean) {
        viewModelScope.launch {
            _isThinking.value = true
            try {
                container.orchestrator.resolveToolConfirmation(
                    AppContainer.DEFAULT_CONVERSATION_ID,
                    messageId,
                    approved
                )
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            container.conversationRepository.clearConversation(AppContainer.DEFAULT_CONVERSATION_ID)
            _statusBanner.value = "Conversation cleared."
        }
    }

    fun setBrainMode(mode: BrainMode) {
        viewModelScope.launch {
            container.settingsRepository.setBrainMode(mode)
        }
    }

    fun saveOnlineProviderConfig(
        providerType: OnlineProviderType,
        baseUrl: String,
        modelId: String,
        newApiKey: String?
    ) {
        viewModelScope.launch {
            if (!newApiKey.isNullOrBlank()) {
                container.secretVault.saveSecret(AndroidKeystoreSecretVault.KEY_ONLINE_API, newApiKey.trim())
            }
            val hasKey = container.secretVault.hasSecret(AndroidKeystoreSecretVault.KEY_ONLINE_API)
            container.settingsRepository.setOnlineConfig(
                OnlineProviderConfig(
                    providerType = providerType,
                    baseUrl = baseUrl.trim().ifBlank { providerType.defaultBaseUrl },
                    modelId = modelId.trim().ifBlank { providerType.defaultModel },
                    hasApiKey = hasKey
                )
            )
            _statusBanner.value = "Saved ${providerType.displayName} settings (API key encrypted in Android Keystore)."
        }
    }

    fun clearOnlineApiKey() {
        viewModelScope.launch {
            container.secretVault.deleteSecret(AndroidKeystoreSecretVault.KEY_ONLINE_API)
            val current = container.settingsRepository.observeOnlineConfig().first()
            container.settingsRepository.setOnlineConfig(current.copy(hasApiKey = false))
            _connectionTestStatus.value = "API key cleared from Keystore."
        }
    }

    fun testOnlineConnection() {
        viewModelScope.launch {
            _connectionTestStatus.value = "Testing connection..."
            val cfg = container.settingsRepository.observeOnlineConfig().first()
            val key = container.secretVault.readSecret(AndroidKeystoreSecretVault.KEY_ONLINE_API)
            val res = container.onlineAiClient.testConnection(cfg, key)
            _connectionTestStatus.value = when (res) {
                is OnlineCompletionResult.TextResponse -> "Connected: ${res.providerLabel} (${res.modelLabel}) responded."
                is OnlineCompletionResult.Failure -> "Failed (${res.errorKind}): ${res.userMessage}"
            }
        }
    }

    fun selectOfflineModel(modelId: String?) {
        viewModelScope.launch {
            container.settingsRepository.setSelectedOfflineModelId(modelId)
            _statusBanner.value = if (modelId == null) "Offline LLM selection cleared." else "Selected offline model profile."
        }
    }

    fun deleteOfflineModelFiles(modelId: String) {
        viewModelScope.launch {
            container.modelCatalogRepository.deleteModelFiles(modelId)
            _statusBanner.value = "Cleaned offline model storage."
        }
    }

    fun addNote(title: String, content: String) {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            container.noteRepository.upsertNote(
                NoteItem(
                    id = UUID.randomUUID().toString(),
                    title = title.trim().ifBlank { content.trim().take(40) },
                    content = content.trim(),
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            _statusBanner.value = "Offline note saved."
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch { container.noteRepository.deleteNote(id) }
    }

    fun addReminder(title: String, minutesFromNow: Long, repeatDaily: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val triggerAt = now + (minutesFromNow.coerceAtLeast(1L) * 60_000L)
            val item = ReminderItem(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                triggerAtMillis = triggerAt,
                timezoneId = TimeZone.getDefault().id,
                repeatDaily = repeatDaily,
                createdAtMillis = now
            )
            val exact = container.deviceGateway.scheduleReminderNotification(item)
            container.reminderRepository.upsertReminder(item.copy(scheduledSystemAlarm = true))
            _statusBanner.value = if (exact) {
                "Reminder scheduled with exact alarm."
            } else {
                "Reminder saved (inexact alarm; allow Exact Alarms in Privacy for exact timing)."
            }
        }
    }

    fun toggleReminderCompleted(id: String, completed: Boolean) {
        viewModelScope.launch {
            container.reminderRepository.markCompleted(id, completed)
            if (completed) {
                container.deviceGateway.cancelReminderNotification(id)
            }
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            container.deviceGateway.cancelReminderNotification(id)
            container.reminderRepository.deleteReminder(id)
        }
    }

    fun addMemory(category: MemoryCategory, title: String, content: String, sensitive: Boolean) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            container.memoryRepository.upsertMemory(
                MemoryEntry(
                    id = UUID.randomUUID().toString(),
                    category = category,
                    title = title.trim(),
                    content = content.trim(),
                    sensitive = sensitive,
                    userApproved = true,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )
            _statusBanner.value = "Memory saved locally."
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { container.memoryRepository.deleteMemory(id) }
    }

    fun setMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setMemoryEnabled(enabled) }
    }

    fun exportMemoriesJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            onResult(container.memoryRepository.exportJson())
        }
    }

    fun importMemoriesJson(json: String) {
        viewModelScope.launch {
            runCatching { container.memoryRepository.importJson(json) }
                .onSuccess { count -> _statusBanner.value = "Imported $count memory entries." }
                .onFailure { _statusBanner.value = "Invalid memory JSON format." }
        }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            container.conversationRepository.clearAll()
            container.memoryRepository.clearAll()
            container.noteRepository.clearAll()
            container.reminderRepository.clearAll()
            container.auditRepository.clearAll()
            container.secretVault.clearAllSecrets()
            val cfg = container.settingsRepository.observeOnlineConfig().first()
            container.settingsRepository.setOnlineConfig(cfg.copy(hasApiKey = false))
            _statusBanner.value = "All local data, memory, history, and encrypted keys cleared."
        }
    }

    fun launchInstalledApp(appNameOrPackage: String) {
        viewModelScope.launch {
            val res = container.deviceGateway.openApplication(appNameOrPackage)
            _statusBanner.value = res.outputMessage
        }
    }

    fun openShortcut(shortcut: SystemShortcut) {
        viewModelScope.launch {
            val res = container.deviceGateway.openSystemShortcut(shortcut)
            _statusBanner.value = res.outputMessage
        }
    }

    fun openCameraApp() {
        viewModelScope.launch {
            val res = container.deviceGateway.openCamera()
            _statusBanner.value = res.outputMessage
        }
    }

    fun shareSummary(title: String, text: String) {
        viewModelScope.launch {
            val res = container.deviceGateway.shareText(title, text)
            _statusBanner.value = res.outputMessage
        }
    }

    fun updatePersonality(profile: PersonalityProfile) {
        viewModelScope.launch {
            container.settingsRepository.setPersonality(profile)
            _statusBanner.value = "Personality settings updated."
        }
    }

    private data class CoreBundle(
        val onboarded: Boolean,
        val capability: CapabilityReport,
        val personality: PersonalityProfile,
        val onlineConfig: OnlineProviderConfig,
        val selectedOfflineId: String?
    )

    private data class DataBundle(
        val messages: List<ChatMessage>,
        val memories: List<MemoryEntry>,
        val notes: List<NoteItem>,
        val reminders: List<ReminderItem>,
        val models: List<OfflineModelSpec>
    )

    private data class SysBundle(
        val telemetry: DeviceTelemetry?,
        val permissions: PermissionSnapshot?,
        val apps: List<InstalledAppInfo>,
        val isThinking: Boolean,
        val testStatus: String?
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JarvisViewModel(container) as T
        }
    }
}
