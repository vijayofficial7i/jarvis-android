package com.jarvis.assistant.core.domain.interfaces

import com.jarvis.assistant.core.domain.model.*
import kotlinx.coroutines.flow.Flow

interface SecretVault {
    suspend fun saveSecret(key: String, value: String)
    suspend fun readSecret(key: String): String?
    suspend fun hasSecret(key: String): Boolean
    suspend fun deleteSecret(key: String)
    suspend fun clearAllSecrets()
}

interface ConnectivityMonitor {
    fun observeOnlineStatus(): Flow<Boolean>
    fun isCurrentlyOnline(): Boolean
    fun currentNetworkLabel(): String
}

interface JarvisLogger {
    fun info(tag: String, message: String)
    fun warn(tag: String, message: String)
    fun error(tag: String, message: String, throwable: Throwable? = null)
}

interface DeviceActionGateway {
    suspend fun getTelemetry(): DeviceTelemetry
    suspend fun getPermissionSnapshot(): PermissionSnapshot
    suspend fun listInstalledApps(): List<InstalledAppInfo>
    suspend fun openApplication(query: String): ToolExecutionResult
    suspend fun openSystemShortcut(shortcut: SystemShortcut): ToolExecutionResult
    suspend fun openCamera(): ToolExecutionResult
    suspend fun shareText(title: String, text: String): ToolExecutionResult
    suspend fun setSystemAlarm(hour: Int, minute: Int, label: String): ToolExecutionResult
    suspend fun scheduleReminderNotification(reminder: ReminderItem): Boolean
    suspend fun cancelReminderNotification(reminderId: String)
}

data class OnlineCompletionRequest(
    val systemPrompt: String,
    val history: List<ChatMessage>,
    val userPrompt: String,
    val availableTools: List<ToolDefinition>,
    val config: OnlineProviderConfig,
    val apiKey: String?
)

sealed interface OnlineCompletionResult {
    data class TextResponse(
        val text: String,
        val providerLabel: String,
        val modelLabel: String,
        val toolCalls: List<ToolCallRequest> = emptyList()
    ) : OnlineCompletionResult

    data class Failure(
        val errorKind: AiErrorKind,
        val userMessage: String,
        val technicalDetail: String = ""
    ) : OnlineCompletionResult
}

interface OnlineAiClient {
    suspend fun generateResponse(request: OnlineCompletionRequest): OnlineCompletionResult
    suspend fun testConnection(config: OnlineProviderConfig, apiKey: String?): OnlineCompletionResult
}

interface OfflineLlmEngine {
    fun currentStatus(): LocalLlmStatus
    fun loadedModelName(): String?
    suspend fun generate(
        systemPrompt: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): Result<String>
}

data class RuleEvaluationResult(
    val handled: Boolean,
    val responseText: String = "",
    val requestedTool: ToolCallRequest? = null,
    val note: String = ""
)

interface RuleCommandHandler {
    suspend fun evaluate(
        userPrompt: String,
        personality: PersonalityProfile,
        nowMillis: Long,
        timezoneId: String
    ): RuleEvaluationResult
}

interface MemoryRepository {
    fun observeMemories(): Flow<List<MemoryEntry>>
    suspend fun searchMemories(query: String): List<MemoryEntry>
    suspend fun upsertMemory(entry: MemoryEntry)
    suspend fun deleteMemory(id: String)
    suspend fun exportJson(): String
    suspend fun importJson(json: String): Int
    suspend fun clearAll()
}

interface NoteRepository {
    fun observeNotes(): Flow<List<NoteItem>>
    suspend fun searchNotes(query: String): List<NoteItem>
    suspend fun upsertNote(note: NoteItem)
    suspend fun deleteNote(id: String)
    suspend fun clearAll()
}

interface ReminderRepository {
    fun observeReminders(): Flow<List<ReminderItem>>
    suspend fun getActiveReminders(): List<ReminderItem>
    suspend fun upsertReminder(reminder: ReminderItem)
    suspend fun markCompleted(id: String, completed: Boolean)
    suspend fun deleteReminder(id: String)
    suspend fun clearAll()
}

interface ConversationRepository {
    fun observeConversations(): Flow<List<ConversationSummary>>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>
    suspend fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage>
    suspend fun ensureConversation(id: String, title: String)
    suspend fun addMessage(message: ChatMessage)
    suspend fun resolveConfirmation(messageId: String, approved: Boolean)
    suspend fun clearConversation(conversationId: String)
    suspend fun clearAll()
}

interface ModelCatalogRepository {
    fun observeModels(): Flow<List<OfflineModelSpec>>
    suspend fun getSelectedModel(): OfflineModelSpec?
    suspend fun setModelStatus(modelId: String, status: ModelDownloadStatus, localPath: String?, downloadedBytes: Long)
    suspend fun deleteModelFiles(modelId: String): Boolean
}

interface SettingsRepository {
    fun observeBrainMode(): Flow<BrainMode>
    fun observePersonality(): Flow<PersonalityProfile>
    fun observeOnlineConfig(): Flow<OnlineProviderConfig>
    fun observeSelectedOfflineModelId(): Flow<String?>
    fun observeMemoryEnabled(): Flow<Boolean>
    fun observeOnboardingCompleted(): Flow<Boolean>

    suspend fun setBrainMode(mode: BrainMode)
    suspend fun setPersonality(profile: PersonalityProfile)
    suspend fun setOnlineConfig(config: OnlineProviderConfig)
    suspend fun setSelectedOfflineModelId(modelId: String?)
    suspend fun setMemoryEnabled(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
}

interface AuditRepository {
    fun observeRecentLogs(limit: Int = 50): Flow<List<ToolAuditEntry>>
    suspend fun log(entry: ToolAuditEntry)
    suspend fun clearAll()
}

interface AiOrchestrator {
    fun observeCapabilityReport(): Flow<CapabilityReport>
    suspend fun getCapabilityReport(): CapabilityReport
    suspend fun handleUserMessage(conversationId: String, userText: String): ChatMessage
    suspend fun resolveToolConfirmation(
        conversationId: String,
        messageId: String,
        approved: Boolean
    ): ChatMessage
}
