package com.jarvis.assistant.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BrainMode {
    AUTO,
    ONLINE_ONLY,
    OFFLINE_ONLY
}

@Serializable
enum class ResponseSource(val badgeLabel: String) {
    ONLINE_AI("Online AI"),
    OFFLINE_LLM("Offline LLM"),
    RULE_ENGINE("Rule Engine • Offline"),
    SYSTEM_STATUS("System Status")
}

@Serializable
enum class LanguagePreference(val displayName: String) {
    AUTO("Auto (Hindi / English / Hinglish)"),
    ENGLISH("English"),
    HINDI("हिन्दी (Hindi)"),
    HINGLISH("Hinglish")
}

@Serializable
enum class FormalityLevel(val displayName: String) {
    CONCISE_PROFESSIONAL("Concise & Professional"),
    BALANCED_FRIENDLY("Professional + Friendly (Default)"),
    DETAILED_TUTORIAL("Detailed Explanations")
}

@Serializable
data class PersonalityProfile(
    val assistantName: String = "J.A.R.V.I.S.",
    val language: LanguagePreference = LanguagePreference.AUTO,
    val formality: FormalityLevel = FormalityLevel.BALANCED_FRIENDLY,
    val spokenResponsesEnabled: Boolean = false
)

@Serializable
enum class OnlineProviderType(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val keyHint: String
) {
    GEMINI(
        displayName = "Google Gemini API",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash",
        keyHint = "Google AI Studio API Key (Free tier subject to rate limits)"
    ),
    GROQ(
        displayName = "Groq (OpenAI-Compatible)",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.1-8b-instant",
        keyHint = "Groq Console API Key (Tightened free tier RPD caps apply)"
    ),
    OPENROUTER(
        displayName = "OpenRouter Free Router",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "openrouter/free",
        keyHint = "OpenRouter API Key (Free :free models daily limit)"
    ),
    MISTRAL(
        displayName = "Mistral La Plateforme",
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModel = "mistral-small-latest",
        keyHint = "Mistral Experiment Plan API Key (~1 req/s; training terms apply)"
    ),
    CUSTOM_OPENAI_COMPATIBLE(
        displayName = "Custom / Self-Hosted (Ollama / vLLM)",
        defaultBaseUrl = "http://127.0.0.1:11434/v1",
        defaultModel = "llama3.2",
        keyHint = "Optional Bearer token for local/remote OpenAI-compatible server"
    )
}

@Serializable
data class OnlineProviderConfig(
    val providerType: OnlineProviderType = OnlineProviderType.GEMINI,
    val baseUrl: String = OnlineProviderType.GEMINI.defaultBaseUrl,
    val modelId: String = OnlineProviderType.GEMINI.defaultModel,
    val hasApiKey: Boolean = false
)

@Serializable
enum class OfflineBackendType(val displayName: String) {
    NONE("Rule Engine Only"),
    LITERT_LM("LiteRT-LM (.litertlm)"),
    LLAMA_CPP_GGUF("llama.cpp (.gguf)")
}

@Serializable
enum class ModelDownloadStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    READY,
    FAILED
}

@Serializable
enum class LocalLlmStatus(val label: String) {
    NOT_INSTALLED("No Offline LLM Downloaded"),
    ENGINE_PENDING_PHASE_3("Model Staged • Inference Runtime Scheduled for Phase 3"),
    READY("Offline LLM Ready"),
    LOADING("Loading Offline Model"),
    ERROR("Offline Model Error")
}

@Serializable
data class OfflineModelSpec(
    val id: String,
    val displayName: String,
    val backend: OfflineBackendType,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val minRamGb: Int,
    val hindiQuality: String,
    val license: String,
    val description: String,
    val status: ModelDownloadStatus = ModelDownloadStatus.NOT_DOWNLOADED,
    val localPath: String? = null,
    val downloadedBytes: Long = 0L
)

@Serializable
enum class AiErrorKind {
    NONE,
    OFFLINE,
    AUTH_ERROR,
    RATE_LIMITED,
    TIMEOUT,
    SERVER_ERROR,
    MODEL_UNAVAILABLE,
    VALIDATION_ERROR
}

@Serializable
data class CapabilityReport(
    val isOnline: Boolean,
    val networkLabel: String,
    val activeMode: BrainMode,
    val onlineProviderLabel: String,
    val onlineModelId: String,
    val onlineKeyConfigured: Boolean,
    val localModelName: String?,
    val localLlmStatus: LocalLlmStatus,
    val offlineRuleEngineReady: Boolean = true,
    val voiceStatus: String = "Phase 2 (Vosk STT / Male TTS Planned)",
    val visionStatus: String = "Phase 4 (CameraX / PDF Planned)",
    val webResearchStatus: String = "Phase 5 (Open-Meteo / Wikimedia Planned)"
) {
    val activeBrainHeadline: String
        get() = when {
            activeMode == BrainMode.OFFLINE_ONLY -> {
                if (localLlmStatus == LocalLlmStatus.READY) "Offline LLM Active ($localModelName)"
                else "Offline Rule Engine Active"
            }
            isOnline && onlineKeyConfigured -> "Online AI Ready ($onlineProviderLabel)"
            localLlmStatus == LocalLlmStatus.READY -> "Offline LLM Active ($localModelName)"
            else -> "Offline Rule Engine Active (Online Key Optional)"
        }
}
