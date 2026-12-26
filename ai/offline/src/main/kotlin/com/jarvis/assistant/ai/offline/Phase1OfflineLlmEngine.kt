package com.jarvis.assistant.ai.offline

import com.jarvis.assistant.core.domain.interfaces.ModelCatalogRepository
import com.jarvis.assistant.core.domain.interfaces.OfflineLlmEngine
import com.jarvis.assistant.core.domain.model.LocalLlmStatus
import com.jarvis.assistant.core.domain.model.ModelDownloadStatus
import com.jarvis.assistant.core.domain.model.OfflineModelSpec
import com.jarvis.assistant.core.domain.model.ChatMessage
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * Phase 1 Local LLM Engine bridge.
 * Honestly distinguishes un-downloaded models vs Phase 3 native LiteRT-LM / llama.cpp runtime wiring.
 */
class Phase1OfflineLlmEngine(
    private val modelCatalogRepository: ModelCatalogRepository
) : OfflineLlmEngine {

    override fun currentStatus(): LocalLlmStatus {
        val selected = runBlocking { modelCatalogRepository.getSelectedModel() } ?: return LocalLlmStatus.NOT_INSTALLED
        val hasFile = selected.localPath?.let { File(it).exists() } == true
        return if (selected.status == ModelDownloadStatus.READY && hasFile) {
            LocalLlmStatus.ENGINE_PENDING_PHASE_3
        } else {
            LocalLlmStatus.NOT_INSTALLED
        }
    }

    override fun loadedModelName(): String? {
        val selected = runBlocking { modelCatalogRepository.getSelectedModel() } ?: return null
        return selected.displayName
    }

    override suspend fun generate(
        systemPrompt: String,
        history: List<ChatMessage>,
        userPrompt: String
    ): Result<String> {
        return Result.failure(
            IllegalStateException(
                "On-device neural LLM inference (LiteRT-LM / llama.cpp JNI) is scheduled for Phase 3. " +
                    "Rule-based offline command processing remains active."
            )
        )
    }
}

object ModelStorageAdvisor {
    data class CompatibilityAssessment(
        val canFitStorage: Boolean,
        val canFitRam: Boolean,
        val summary: String
    )

    fun assess(
        model: OfflineModelSpec,
        availableStorageMb: Long,
        totalRamMb: Long
    ): CompatibilityAssessment {
        val requiredStorageMb = (model.sizeBytes / (1024L * 1024L)) + 512L
        val requiredRamMb = model.minRamGb * 1024L - 512L // allow typical OS kernel reservation
        val fitsStorage = availableStorageMb >= requiredStorageMb
        val fitsRam = totalRamMb >= requiredRamMb
        val msg = buildString {
            append(if (fitsRam) "RAM OK" else "Low RAM (${totalRamMb}MB vs ${model.minRamGb}GB rec)")
            append(" • ")
            append(if (fitsStorage) "Storage OK" else "Need ${requiredStorageMb}MB free (${availableStorageMb}MB avail)")
        }
        return CompatibilityAssessment(fitsStorage, fitsRam, msg)
    }
}
