package com.jarvis.assistant.ai.orchestrator

import com.jarvis.assistant.core.domain.interfaces.*
import com.jarvis.assistant.core.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class DualBrainOrchestratorTest {

    @Test
    fun `online only mode while offline reports honest error`() = runTest {
        val h = TestHarness(online = false, mode = BrainMode.ONLINE_ONLY)
        val reply = h.orchestrator.handleUserMessage("conv1", "Explain quantum entanglement")
        assertEquals(ResponseSource.SYSTEM_STATUS, reply.source)
        assertEquals(AiErrorKind.OFFLINE, reply.errorKind)
    }

    @Test
    fun `auto mode with online rate limit reports error honestly`() = runTest {
        val h = TestHarness(
            online = true,
            mode = BrainMode.AUTO,
            apiKey = "AIzaTestFakeKey123456789012345",
            onlineResult = OnlineCompletionResult.Failure(
                AiErrorKind.RATE_LIMITED,
                "Rate limit reached (HTTP 429)"
            )
        )
        val reply = h.orchestrator.handleUserMessage("conv1", "Write a Kotlin coroutine example")
        assertEquals(AiErrorKind.RATE_LIMITED, reply.errorKind)
        assertTrue(reply.content.contains("429"))
    }

    @Test
    fun `sensitive tool call from online ai pauses for confirmation until approved`() = runTest {
        val alarmCall = ToolCallRequest(
            callId = "tc1",
            toolName = "set_system_alarm",
            arguments = mapOf("hour" to "7", "minute" to "30", "label" to "Study")
        )
        val h = TestHarness(
            online = true,
            mode = BrainMode.AUTO,
            apiKey = "AIzaTestFakeKey123456789012345",
            onlineResult = OnlineCompletionResult.TextResponse(
                text = "Setting your 7:30 AM alarm after confirmation.",
                providerLabel = "Google Gemini API",
                modelLabel = "gemini-2.5-flash",
                toolCalls = listOf(alarmCall)
            )
        )

        val reply = h.orchestrator.handleUserMessage("conv1", "Set alarm for 7:30 AM")
        assertEquals(ResponseSource.ONLINE_AI, reply.source)
        assertNotNull(reply.pendingConfirmation)
        assertEquals(0, h.alarmCallsCount)

        val denied = h.orchestrator.resolveToolConfirmation("conv1", reply.id, approved = false)
        assertTrue(denied.content.contains("canceled", ignoreCase = true))
        assertEquals(0, h.alarmCallsCount)

        val approved = h.orchestrator.resolveToolConfirmation("conv1", reply.id, approved = true)
        assertEquals(1, h.alarmCallsCount)
        assertTrue(approved.content.contains("07:30"))
    }

    private class TestHarness(
        online: Boolean,
        mode: BrainMode,
        apiKey: String? = null,
        onlineResult: OnlineCompletionResult = OnlineCompletionResult.TextResponse("OK", "Gemini", "gemini-2.5-flash")
    ) {
        var alarmCallsCount = 0
        private val messages = mutableListOf<ChatMessage>()
        private val audits = mutableListOf<ToolAuditEntry>()

        private val connectivity = object : ConnectivityMonitor {
            override fun observeOnlineStatus(): Flow<Boolean> = flowOf(online)
            override fun isCurrentlyOnline(): Boolean = online
            override fun currentNetworkLabel(): String = if (online) "Wi-Fi" else "Offline"
        }

        private val settings = object : SettingsRepository {
            override fun observeBrainMode(): Flow<BrainMode> = flowOf(mode)
            override fun observePersonality(): Flow<PersonalityProfile> = flowOf(PersonalityProfile())
            override fun observeOnlineConfig(): Flow<OnlineProviderConfig> = flowOf(
                OnlineProviderConfig(hasApiKey = apiKey != null)
            )
            override fun observeSelectedOfflineModelId(): Flow<String?> = flowOf(null)
            override fun observeMemoryEnabled(): Flow<Boolean> = flowOf(true)
            override fun observeOnboardingCompleted(): Flow<Boolean> = flowOf(true)
            override suspend fun setBrainMode(mode: BrainMode) {}
            override suspend fun setPersonality(profile: PersonalityProfile) {}
            override suspend fun setOnlineConfig(config: OnlineProviderConfig) {}
            override suspend fun setSelectedOfflineModelId(modelId: String?) {}
            override suspend fun setMemoryEnabled(enabled: Boolean) {}
            override suspend fun setOnboardingCompleted(completed: Boolean) {}
        }

        private val vault = object : SecretVault {
            override suspend fun saveSecret(key: String, value: String) {}
            override suspend fun readSecret(key: String): String? = apiKey
            override suspend fun hasSecret(key: String): Boolean = apiKey != null
            override suspend fun deleteSecret(key: String) {}
            override suspend fun clearAllSecrets() {}
        }

        private val convRepo = object : ConversationRepository {
            override fun observeConversations(): Flow<List<ConversationSummary>> = flowOf(emptyList())
            override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flowOf(messages.toList())
            override suspend fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage> = messages.takeLast(limit)
            override suspend fun ensureConversation(id: String, title: String) {}
            override suspend fun addMessage(message: ChatMessage) { messages.add(message) }
            override suspend fun resolveConfirmation(messageId: String, approved: Boolean) {}
            override suspend fun clearConversation(conversationId: String) { messages.clear() }
            override suspend fun clearAll() { messages.clear() }
        }

        private val memRepo = object : MemoryRepository {
            override fun observeMemories(): Flow<List<MemoryEntry>> = flowOf(emptyList())
            override suspend fun searchMemories(query: String): List<MemoryEntry> = emptyList()
            override suspend fun upsertMemory(entry: MemoryEntry) {}
            override suspend fun deleteMemory(id: String) {}
            override suspend fun exportJson(): String = "[]"
            override suspend fun importJson(json: String): Int = 0
            override suspend fun clearAll() {}
        }

        private val noteRepo = object : NoteRepository {
            override fun observeNotes(): Flow<List<NoteItem>> = flowOf(emptyList())
            override suspend fun searchNotes(query: String): List<NoteItem> = emptyList()
            override suspend fun upsertNote(note: NoteItem) {}
            override suspend fun deleteNote(id: String) {}
            override suspend fun clearAll() {}
        }

        private val remRepo = object : ReminderRepository {
            override fun observeReminders(): Flow<List<ReminderItem>> = flowOf(emptyList())
            override suspend fun getActiveReminders(): List<ReminderItem> = emptyList()
            override suspend fun upsertReminder(reminder: ReminderItem) {}
            override suspend fun markCompleted(id: String, completed: Boolean) {}
            override suspend fun deleteReminder(id: String) {}
            override suspend fun clearAll() {}
        }

        private val auditRepo = object : AuditRepository {
            override fun observeRecentLogs(limit: Int): Flow<List<ToolAuditEntry>> = flowOf(audits.toList())
            override suspend fun log(entry: ToolAuditEntry) { audits.add(entry) }
            override suspend fun clearAll() { audits.clear() }
        }

        private val modelRepo = object : ModelCatalogRepository {
            override fun observeModels(): Flow<List<OfflineModelSpec>> = flowOf(emptyList())
            override suspend fun getSelectedModel(): OfflineModelSpec? = null
            override suspend fun setModelStatus(modelId: String, status: ModelDownloadStatus, localPath: String?, downloadedBytes: Long) {}
            override suspend fun deleteModelFiles(modelId: String): Boolean = false
        }

        private val deviceGateway = object : DeviceActionGateway {
            override suspend fun getTelemetry() = DeviceTelemetry(80, false, online, "Wi-Fi", 4096, 128000, 8192, 3000, "Asia/Kolkata", "Infinix GT 30", "Android 15")
            override suspend fun getPermissionSnapshot() = PermissionSnapshot(true, true, true, false, false, false)
            override suspend fun listInstalledApps(): List<InstalledAppInfo> = emptyList()
            override suspend fun openApplication(query: String) = ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Opened $query")
            override suspend fun openSystemShortcut(shortcut: SystemShortcut) = ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Opened $shortcut")
            override suspend fun openCamera() = ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Camera")
            override suspend fun shareText(title: String, text: String) = ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Shared")
            override suspend fun setSystemAlarm(hour: Int, minute: Int, label: String): ToolExecutionResult {
                alarmCallsCount++
                return ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Alarm set for %02d:%02d".format(hour, minute))
            }
            override suspend fun scheduleReminderNotification(reminder: ReminderItem): Boolean = true
            override suspend fun cancelReminderNotification(reminderId: String) {}
        }

        private val ruleHandler = object : RuleCommandHandler {
            override suspend fun evaluate(userPrompt: String, personality: PersonalityProfile, nowMillis: Long, timezoneId: String) =
                RuleEvaluationResult(handled = false)
        }

        private val offlineLlm = object : OfflineLlmEngine {
            override fun currentStatus(): LocalLlmStatus = LocalLlmStatus.NOT_INSTALLED
            override fun loadedModelName(): String? = null
            override suspend fun generate(systemPrompt: String, history: List<ChatMessage>, userPrompt: String) =
                Result.failure<String>(IllegalStateException("Not installed"))
        }

        private val onlineClient = object : OnlineAiClient {
            override suspend fun generateResponse(request: OnlineCompletionRequest): OnlineCompletionResult = onlineResult
            override suspend fun testConnection(config: OnlineProviderConfig, apiKey: String?): OnlineCompletionResult = onlineResult
        }

        private val registry = ToolRegistry(deviceGateway, noteRepo, remRepo, memRepo, settings, auditRepo)

        val orchestrator = DualBrainOrchestrator(
            connectivityMonitor = connectivity,
            settingsRepository = settings,
            secretVault = vault,
            modelCatalogRepository = modelRepo,
            conversationRepository = convRepo,
            memoryRepository = memRepo,
            ruleCommandHandler = ruleHandler,
            offlineLlmEngine = offlineLlm,
            onlineAiClient = onlineClient,
            toolRegistry = registry,
            auditRepository = auditRepo
        )
    }
}
