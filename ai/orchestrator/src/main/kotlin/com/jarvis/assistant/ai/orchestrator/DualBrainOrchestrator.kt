package com.jarvis.assistant.ai.orchestrator

import com.jarvis.assistant.core.domain.interfaces.*
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.core.domain.validation.InputSanitizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.TimeZone
import java.util.UUID

class DualBrainOrchestrator(
    private val connectivityMonitor: ConnectivityMonitor,
    private val settingsRepository: SettingsRepository,
    private val secretVault: SecretVault,
    private val modelCatalogRepository: ModelCatalogRepository,
    private val conversationRepository: ConversationRepository,
    private val memoryRepository: MemoryRepository,
    private val ruleCommandHandler: RuleCommandHandler,
    private val offlineLlmEngine: OfflineLlmEngine,
    private val onlineAiClient: OnlineAiClient,
    private val toolRegistry: ToolRegistry,
    private val auditRepository: AuditRepository
) : AiOrchestrator {

    override fun observeCapabilityReport(): Flow<CapabilityReport> = combine(
        connectivityMonitor.observeOnlineStatus(),
        settingsRepository.observeBrainMode(),
        settingsRepository.observeOnlineConfig(),
        modelCatalogRepository.observeModels(),
        settingsRepository.observeSelectedOfflineModelId()
    ) { isOnline, mode, onlineCfg, models, selectedId ->
        val selectedModel = models.firstOrNull { it.id == selectedId }
        CapabilityReport(
            isOnline = isOnline,
            networkLabel = connectivityMonitor.currentNetworkLabel(),
            activeMode = mode,
            onlineProviderLabel = onlineCfg.providerType.displayName,
            onlineModelId = onlineCfg.modelId,
            onlineKeyConfigured = onlineCfg.hasApiKey,
            localModelName = selectedModel?.displayName,
            localLlmStatus = offlineLlmEngine.currentStatus()
        )
    }

    override suspend fun getCapabilityReport(): CapabilityReport = observeCapabilityReport().first()

    override suspend fun handleUserMessage(
        conversationId: String,
        userText: String
    ): ChatMessage {
        val sanitized = InputSanitizer.sanitizePrompt(userText)
        val now = System.currentTimeMillis()
        conversationRepository.addMessage(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                role = MessageRole.USER,
                content = sanitized,
                timestampMillis = now,
                source = ResponseSource.SYSTEM_STATUS
            )
        )

        val personality = settingsRepository.observePersonality().first()
        val mode = settingsRepository.observeBrainMode().first()
        val onlineCfg = settingsRepository.observeOnlineConfig().first()
        val apiKey = secretVault.readSecret(KEY_ONLINE_API)
        val effectiveOnlineCfg = onlineCfg.copy(hasApiKey = !apiKey.isNullOrBlank())
        val isOnline = connectivityMonitor.isCurrentlyOnline()

        // 1. Evaluate deterministic local commands first (unless forced ONLINE_ONLY without device action)
        val ruleResult = ruleCommandHandler.evaluate(
            userPrompt = sanitized,
            personality = personality,
            nowMillis = now,
            timezoneId = TimeZone.getDefault().id
        )

        if (ruleResult.handled) {
            val requestedTool = ruleResult.requestedTool
            val reply = if (requestedTool != null) {
                val execResult = toolRegistry.execute(
                    call = requestedTool,
                    sourceBrain = ResponseSource.RULE_ENGINE
                )
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    role = MessageRole.ASSISTANT,
                    content = execResult.outputMessage,
                    timestampMillis = System.currentTimeMillis(),
                    source = ResponseSource.RULE_ENGINE,
                    toolSummary = "${requestedTool.toolName}: ${execResult.status}",
                    pendingConfirmation = execResult.confirmationRequest
                )
            } else {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    role = MessageRole.ASSISTANT,
                    content = ruleResult.responseText,
                    timestampMillis = System.currentTimeMillis(),
                    source = ResponseSource.RULE_ENGINE
                )
            }
            conversationRepository.addMessage(reply)
            return reply
        }

        // 2. Route to Offline LLM or Online AI according to Dual-Brain Mode
        val reply = when (mode) {
            BrainMode.OFFLINE_ONLY -> routeOfflineOnly(conversationId, sanitized, personality)
            BrainMode.ONLINE_ONLY -> routeOnline(
                conversationId, sanitized, personality, effectiveOnlineCfg, apiKey, isOnline, allowFallback = false
            )
            BrainMode.AUTO -> {
                val canTryOnline = isOnline &&
                    (effectiveOnlineCfg.hasApiKey || effectiveOnlineCfg.providerType == OnlineProviderType.CUSTOM_OPENAI_COMPATIBLE)
                if (canTryOnline) {
                    routeOnline(
                        conversationId, sanitized, personality, effectiveOnlineCfg, apiKey, isOnline, allowFallback = true
                    )
                } else {
                    routeOfflineFallback(
                        conversationId = conversationId,
                        userPrompt = sanitized,
                        personality = personality,
                        reason = if (!isOnline) {
                            "Internet is unavailable"
                        } else {
                            "No Online AI key is configured in AI Model Settings"
                        }
                    )
                }
            }
        }

        conversationRepository.addMessage(reply)
        return reply
    }

    override suspend fun resolveToolConfirmation(
        conversationId: String,
        messageId: String,
        approved: Boolean
    ): ChatMessage {
        conversationRepository.resolveConfirmation(messageId, approved)
        val recent = conversationRepository.getRecentMessages(conversationId, 30)
        val targetMsg = recent.firstOrNull { it.id == messageId }
        val req = targetMsg?.pendingConfirmation

        val followUp = if (req == null) {
            ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                role = MessageRole.ASSISTANT,
                content = "Could not find the pending confirmation request.",
                timestampMillis = System.currentTimeMillis(),
                source = ResponseSource.SYSTEM_STATUS
            )
        } else if (!approved) {
            auditRepository.log(
                ToolAuditEntry(
                    id = UUID.randomUUID().toString(),
                    timestampMillis = System.currentTimeMillis(),
                    toolName = req.toolCall.toolName,
                    sanitizedArgs = InputSanitizer.redactSecrets(req.toolCall.arguments.toString()),
                    status = ToolExecutionStatus.DENIED_BY_USER,
                    summary = "User canceled sensitive action",
                    sourceBrain = targetMsg.source
                )
            )
            ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                role = MessageRole.ASSISTANT,
                content = "Action canceled as requested (`${req.toolCall.toolName}` was not executed).",
                timestampMillis = System.currentTimeMillis(),
                source = ResponseSource.SYSTEM_STATUS
            )
        } else {
            val result = toolRegistry.execute(
                call = req.toolCall,
                sourceBrain = targetMsg.source,
                bypassConfirmation = true
            )
            ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                role = MessageRole.ASSISTANT,
                content = result.outputMessage,
                timestampMillis = System.currentTimeMillis(),
                source = targetMsg.source,
                toolSummary = "${req.toolCall.toolName}: ${result.status}"
            )
        }
        conversationRepository.addMessage(followUp)
        return followUp
    }

    private suspend fun routeOnline(
        conversationId: String,
        userPrompt: String,
        personality: PersonalityProfile,
        config: OnlineProviderConfig,
        apiKey: String?,
        isOnline: Boolean,
        allowFallback: Boolean
    ): ChatMessage {
        if (!isOnline) {
            return if (allowFallback) {
                routeOfflineFallback(conversationId, userPrompt, personality, "Device is currently offline")
            } else {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    role = MessageRole.ASSISTANT,
                    content = "Online AI Mode is active, but your device is offline. Connect to Wi-Fi/Mobile Data or switch to Auto / Offline Mode.",
                    timestampMillis = System.currentTimeMillis(),
                    source = ResponseSource.SYSTEM_STATUS,
                    errorKind = AiErrorKind.OFFLINE
                )
            }
        }

        val history = conversationRepository.getRecentMessages(conversationId, 12)
            .dropLast(1) // exclude current user message just inserted
        val memoryEnabled = settingsRepository.observeMemoryEnabled().first()
        val relevantMemories = if (memoryEnabled) {
            memoryRepository.searchMemories(userPrompt.take(40)).take(5)
        } else {
            emptyList()
        }

        val systemPrompt = buildSystemPrompt(personality, relevantMemories)
        val result = onlineAiClient.generateResponse(
            OnlineCompletionRequest(
                systemPrompt = systemPrompt,
                history = history,
                userPrompt = userPrompt,
                availableTools = toolRegistry.definitions,
                config = config,
                apiKey = apiKey
            )
        )

        return when (result) {
            is OnlineCompletionResult.TextResponse -> {
                val toolOutputs = mutableListOf<String>()
                var pendingConf: ConfirmationRequest? = null
                for (tc in result.toolCalls) {
                    val exec = toolRegistry.execute(tc, ResponseSource.ONLINE_AI)
                    toolOutputs.add("${tc.toolName}: ${exec.outputMessage}")
                    if (exec.confirmationRequest != null && pendingConf == null) {
                        pendingConf = exec.confirmationRequest
                    }
                }
                val combinedText = buildString {
                    if (result.text.isNotBlank()) append(result.text)
                    if (toolOutputs.isNotEmpty()) {
                        if (isNotEmpty()) append("\n\n")
                        append(toolOutputs.joinToString("\n"))
                    }
                    if (isEmpty()) append("Online AI completed the request.")
                }
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    role = MessageRole.ASSISTANT,
                    content = combinedText,
                    timestampMillis = System.currentTimeMillis(),
                    source = ResponseSource.ONLINE_AI,
                    providerLabel = result.providerLabel,
                    modelLabel = result.modelLabel,
                    toolSummary = if (toolOutputs.isNotEmpty()) toolOutputs.joinToString(" | ") else null,
                    pendingConfirmation = pendingConf
                )
            }
            is OnlineCompletionResult.Failure -> {
                if (allowFallback && offlineLlmEngine.currentStatus() == LocalLlmStatus.READY) {
                    routeOfflineFallback(conversationId, userPrompt, personality, result.userMessage)
                } else {
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        conversationId = conversationId,
                        role = MessageRole.ASSISTANT,
                        content = result.userMessage,
                        timestampMillis = System.currentTimeMillis(),
                        source = ResponseSource.SYSTEM_STATUS,
                        providerLabel = config.providerType.displayName,
                        modelLabel = config.modelId,
                        errorKind = result.errorKind
                    )
                }
            }
        }
    }

    private suspend fun routeOfflineOnly(
        conversationId: String,
        userPrompt: String,
        personality: PersonalityProfile
    ): ChatMessage {
        if (offlineLlmEngine.currentStatus() == LocalLlmStatus.READY) {
            val history = conversationRepository.getRecentMessages(conversationId, 8).dropLast(1)
            val generated = offlineLlmEngine.generate(
                buildSystemPrompt(personality, emptyList()),
                history,
                userPrompt
            )
            if (generated.isSuccess) {
                return ChatMessage(
                    id = UUID.randomUUID().toString(),
                    conversationId = conversationId,
                    role = MessageRole.ASSISTANT,
                    content = generated.getOrThrow(),
                    timestampMillis = System.currentTimeMillis(),
                    source = ResponseSource.OFFLINE_LLM,
                    modelLabel = offlineLlmEngine.loadedModelName()
                )
            }
        }
        return routeOfflineFallback(
            conversationId = conversationId,
            userPrompt = userPrompt,
            personality = personality,
            reason = "Offline Mode is selected (${offlineLlmEngine.currentStatus().label})"
        )
    }

    private fun routeOfflineFallback(
        conversationId: String,
        userPrompt: String,
        personality: PersonalityProfile,
        reason: String
    ): ChatMessage {
        val modelStatus = offlineLlmEngine.currentStatus()
        val msg = buildString {
            appendLine("$reason, and no local neural LLM runtime is active yet (${modelStatus.label}).")
            appendLine()
            appendLine("Honest capability status (Phase 1):")
            appendLine("• Rule-based offline commands work right now: date/time, math (`25*4`), battery/network/storage status, reminders, notes, personal memory, app launch (`open YouTube`), and settings shortcuts.")
            append("• For open-ended questions, Hindi/Hinglish reasoning, or coding help right now, add a free-tier API key in **AI Models** or wait for Phase 3 on-device GGUF/LiteRT-LM inference.")
        }
        return ChatMessage(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = msg,
            timestampMillis = System.currentTimeMillis(),
            source = ResponseSource.RULE_ENGINE
        )
    }

    private fun buildSystemPrompt(
        personality: PersonalityProfile,
        memories: List<MemoryEntry>
    ): String = buildString {
        appendLine("You are ${personality.assistantName} (Just A Rather Very Intelligent System), a helpful, honest personal Android assistant.")
        appendLine("Personality: ${personality.formality.displayName}. Preferred language mode: ${personality.language.displayName}.")
        appendLine("Understand and reply naturally in Hindi, English, or Hinglish to match the user.")
        appendLine("Never claim an action succeeded unless a tool confirmed it succeeded. Never fabricate citations or files.")
        if (memories.isNotEmpty()) {
            appendLine("User-approved local memory context:")
            memories.forEach { appendLine("- [${it.category.displayName}] ${it.title}: ${it.content}") }
        }
    }

    companion object {
        const val KEY_ONLINE_API = "online_provider_api_key"
    }
}
