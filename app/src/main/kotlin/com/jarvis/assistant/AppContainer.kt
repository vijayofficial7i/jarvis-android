package com.jarvis.assistant

import android.content.Context
import com.jarvis.assistant.ai.offline.BilingualRuleCommandEngine
import com.jarvis.assistant.ai.offline.Phase1OfflineLlmEngine
import com.jarvis.assistant.ai.online.HttpOnlineAiClient
import com.jarvis.assistant.ai.orchestrator.DualBrainOrchestrator
import com.jarvis.assistant.ai.orchestrator.ToolRegistry
import com.jarvis.assistant.core.database.JarvisDataModule
import com.jarvis.assistant.core.database.repository.DataStoreSettingsRepository
import com.jarvis.assistant.core.domain.interfaces.*
import com.jarvis.assistant.core.security.AndroidKeystoreSecretVault
import com.jarvis.assistant.core.security.AndroidPermissionInspector
import com.jarvis.assistant.core.security.RedactingLogger
import com.jarvis.assistant.feature.actions.AndroidConnectivityMonitor
import com.jarvis.assistant.feature.actions.AndroidDeviceGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val logger: JarvisLogger = RedactingLogger()
    val secretVault: SecretVault = AndroidKeystoreSecretVault(appContext)
    val permissionInspector = AndroidPermissionInspector(appContext)

    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(
        context = appContext,
        hasOnlineApiKeyFlow = {
            runBlocking { secretVault.hasSecret(AndroidKeystoreSecretVault.KEY_ONLINE_API) }
        }
    )

    private val dataModule = JarvisDataModule(
        context = appContext,
        selectedOfflineModelIdFlow = settingsRepository.observeSelectedOfflineModelId()
    )

    val conversationRepository: ConversationRepository = dataModule.conversationRepository
    val memoryRepository: MemoryRepository = dataModule.memoryRepository
    val noteRepository: NoteRepository = dataModule.noteRepository
    val reminderRepository: ReminderRepository = dataModule.reminderRepository
    val auditRepository: AuditRepository = dataModule.auditRepository
    val modelCatalogRepository = dataModule.modelCatalogRepository

    val connectivityMonitor: ConnectivityMonitor = AndroidConnectivityMonitor(appContext)

    val deviceGateway: DeviceActionGateway = AndroidDeviceGateway(
        context = appContext,
        connectivityMonitor = connectivityMonitor,
        permissionProvider = { permissionInspector.snapshot() }
    )

    val onlineAiClient: OnlineAiClient = HttpOnlineAiClient(logger)
    val offlineLlmEngine: OfflineLlmEngine = Phase1OfflineLlmEngine(modelCatalogRepository)
    val ruleCommandHandler: RuleCommandHandler = BilingualRuleCommandEngine()

    val toolRegistry = ToolRegistry(
        deviceGateway = deviceGateway,
        noteRepository = noteRepository,
        reminderRepository = reminderRepository,
        memoryRepository = memoryRepository,
        settingsRepository = settingsRepository,
        auditRepository = auditRepository
    )

    val orchestrator: AiOrchestrator = DualBrainOrchestrator(
        connectivityMonitor = connectivityMonitor,
        settingsRepository = settingsRepository,
        secretVault = secretVault,
        modelCatalogRepository = modelCatalogRepository,
        conversationRepository = conversationRepository,
        memoryRepository = memoryRepository,
        ruleCommandHandler = ruleCommandHandler,
        offlineLlmEngine = offlineLlmEngine,
        onlineAiClient = onlineAiClient,
        toolRegistry = toolRegistry,
        auditRepository = auditRepository
    )

    init {
        scope.launch {
            modelCatalogRepository.ensureSeeded()
            conversationRepository.ensureConversation(DEFAULT_CONVERSATION_ID, "Primary JARVIS Channel")
        }
    }

    companion object {
        const val DEFAULT_CONVERSATION_ID = "primary_session"
    }
}
