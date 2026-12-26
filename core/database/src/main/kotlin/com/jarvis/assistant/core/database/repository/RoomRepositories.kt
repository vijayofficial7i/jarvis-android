package com.jarvis.assistant.core.database.repository

import com.jarvis.assistant.core.database.dao.*
import com.jarvis.assistant.core.database.entity.*
import com.jarvis.assistant.core.domain.interfaces.*
import com.jarvis.assistant.core.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val dbJson = Json { ignoreUnknownKeys = true; prettyPrint = true }

class RoomConversationRepository(
    private val dao: ConversationDao
) : ConversationRepository {

    override fun observeConversations(): Flow<List<ConversationSummary>> =
        dao.observeAll().map { list ->
            list.map {
                ConversationSummary(
                    id = it.id,
                    title = it.title,
                    createdAtMillis = it.createdAtMillis,
                    updatedAtMillis = it.updatedAtMillis,
                    lastPreview = it.lastPreview
                )
            }
        }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        dao.observeMessages(conversationId).map { list -> list.map { it.toDomain() } }

    override suspend fun getRecentMessages(conversationId: String, limit: Int): List<ChatMessage> =
        dao.getRecentMessagesDesc(conversationId, limit).reversed().map { it.toDomain() }

    override suspend fun ensureConversation(id: String, title: String) {
        if (dao.getById(id) == null) {
            val now = System.currentTimeMillis()
            dao.upsertConversation(
                ConversationEntity(
                    id = id,
                    title = title,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    lastPreview = ""
                )
            )
        }
    }

    override suspend fun addMessage(message: ChatMessage) {
        ensureConversation(message.conversationId, "JARVIS Session")
        dao.upsertMessage(message.toEntity())
        val existing = dao.getById(message.conversationId)
        val preview = message.content.replace("\n", " ").take(90)
        dao.upsertConversation(
            ConversationEntity(
                id = message.conversationId,
                title = existing?.title ?: "JARVIS Session",
                createdAtMillis = existing?.createdAtMillis ?: message.timestampMillis,
                updatedAtMillis = message.timestampMillis,
                lastPreview = preview
            )
        )
    }

    override suspend fun resolveConfirmation(messageId: String, approved: Boolean) {
        val entity = dao.getMessageById(messageId) ?: return
        val req = entity.pendingConfirmationJson?.let {
            runCatching { dbJson.decodeFromString<ConfirmationRequest>(it) }.getOrNull()
        } ?: return
        val updated = req.copy(resolved = true, approved = approved)
        dao.upsertMessage(entity.copy(pendingConfirmationJson = dbJson.encodeToString(updated)))
    }

    override suspend fun clearConversation(conversationId: String) {
        dao.deleteMessagesForConversation(conversationId)
    }

    override suspend fun clearAll() {
        dao.deleteAllConversations()
    }

    private fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
        id = id,
        conversationId = conversationId,
        role = runCatching { MessageRole.valueOf(role) }.getOrDefault(MessageRole.ASSISTANT),
        content = content,
        timestampMillis = timestampMillis,
        source = runCatching { ResponseSource.valueOf(source) }.getOrDefault(ResponseSource.RULE_ENGINE),
        providerLabel = providerLabel,
        modelLabel = modelLabel,
        toolSummary = toolSummary,
        errorKind = runCatching { AiErrorKind.valueOf(errorKind) }.getOrDefault(AiErrorKind.NONE),
        pendingConfirmation = pendingConfirmationJson?.let {
            runCatching { dbJson.decodeFromString<ConfirmationRequest>(it) }.getOrNull()
        }
    )

    private fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role.name,
        content = content,
        timestampMillis = timestampMillis,
        source = source.name,
        providerLabel = providerLabel,
        modelLabel = modelLabel,
        toolSummary = toolSummary,
        errorKind = errorKind.name,
        pendingConfirmationJson = pendingConfirmation?.let { dbJson.encodeToString(it) }
    )
}

class RoomMemoryRepository(private val dao: MemoryDao) : MemoryRepository {
    override fun observeMemories(): Flow<List<MemoryEntry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun searchMemories(query: String): List<MemoryEntry> =
        if (query.isBlank()) dao.getAll().map { it.toDomain() }
        else dao.search(query.trim()).map { it.toDomain() }

    override suspend fun upsertMemory(entry: MemoryEntry) {
        dao.upsert(entry.toEntity())
    }

    override suspend fun deleteMemory(id: String) {
        dao.deleteById(id)
    }

    override suspend fun exportJson(): String {
        val entries = dao.getAll().map { it.toDomain() }
        return dbJson.encodeToString(entries)
    }

    override suspend fun importJson(json: String): Int {
        val entries = dbJson.decodeFromString<List<MemoryEntry>>(json)
        dao.upsertAll(entries.map { it.toEntity() })
        return entries.size
    }

    override suspend fun clearAll() {
        dao.deleteAll()
    }

    private fun MemoryEntity.toDomain(): MemoryEntry = MemoryEntry(
        id = id,
        category = runCatching { MemoryCategory.valueOf(category) }.getOrDefault(MemoryCategory.PERSONAL_NOTE),
        title = title,
        content = content,
        tags = runCatching { dbJson.decodeFromString<List<String>>(tagsJson) }.getOrDefault(emptyList()),
        sensitive = sensitive,
        userApproved = userApproved,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    private fun MemoryEntry.toEntity(): MemoryEntity = MemoryEntity(
        id = id,
        category = category.name,
        title = title,
        content = content,
        tagsJson = dbJson.encodeToString(tags),
        sensitive = sensitive,
        userApproved = userApproved,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

class RoomNoteRepository(private val dao: NoteDao) : NoteRepository {
    override fun observeNotes(): Flow<List<NoteItem>> =
        dao.observeAll().map { list ->
            list.map { NoteItem(it.id, it.title, it.content, it.createdAtMillis, it.updatedAtMillis) }
        }

    override suspend fun searchNotes(query: String): List<NoteItem> =
        dao.search(query.trim()).map { NoteItem(it.id, it.title, it.content, it.createdAtMillis, it.updatedAtMillis) }

    override suspend fun upsertNote(note: NoteItem) {
        dao.upsert(NoteEntity(note.id, note.title, note.content, note.createdAtMillis, note.updatedAtMillis))
    }

    override suspend fun deleteNote(id: String) = dao.deleteById(id)
    override suspend fun clearAll() = dao.deleteAll()
}

class RoomReminderRepository(private val dao: ReminderDao) : ReminderRepository {
    override fun observeReminders(): Flow<List<ReminderItem>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getActiveReminders(): List<ReminderItem> =
        dao.getActive().map { it.toDomain() }

    override suspend fun upsertReminder(reminder: ReminderItem) {
        dao.upsert(
            ReminderEntity(
                id = reminder.id,
                title = reminder.title,
                notes = reminder.notes,
                triggerAtMillis = reminder.triggerAtMillis,
                timezoneId = reminder.timezoneId,
                repeatDaily = reminder.repeatDaily,
                completed = reminder.completed,
                scheduledSystemAlarm = reminder.scheduledSystemAlarm,
                createdAtMillis = reminder.createdAtMillis
            )
        )
    }

    override suspend fun markCompleted(id: String, completed: Boolean) = dao.markCompleted(id, completed)
    override suspend fun deleteReminder(id: String) = dao.deleteById(id)
    override suspend fun clearAll() = dao.deleteAll()

    private fun ReminderEntity.toDomain(): ReminderItem = ReminderItem(
        id = id,
        title = title,
        notes = notes,
        triggerAtMillis = triggerAtMillis,
        timezoneId = timezoneId,
        repeatDaily = repeatDaily,
        completed = completed,
        scheduledSystemAlarm = scheduledSystemAlarm,
        createdAtMillis = createdAtMillis
    )
}

class RoomAuditRepository(private val dao: ToolAuditDao) : AuditRepository {
    override fun observeRecentLogs(limit: Int): Flow<List<ToolAuditEntry>> =
        dao.observeRecent(limit).map { list ->
            list.map {
                ToolAuditEntry(
                    id = it.id,
                    timestampMillis = it.timestampMillis,
                    toolName = it.toolName,
                    sanitizedArgs = it.sanitizedArgs,
                    status = runCatching { ToolExecutionStatus.valueOf(it.status) }
                        .getOrDefault(ToolExecutionStatus.FAILED),
                    summary = it.summary,
                    sourceBrain = runCatching { ResponseSource.valueOf(it.sourceBrain) }
                        .getOrDefault(ResponseSource.RULE_ENGINE)
                )
            }
        }

    override suspend fun log(entry: ToolAuditEntry) {
        dao.insert(
            ToolAuditLogEntity(
                id = entry.id,
                timestampMillis = entry.timestampMillis,
                toolName = entry.toolName,
                sanitizedArgs = entry.sanitizedArgs,
                status = entry.status.name,
                summary = entry.summary,
                sourceBrain = entry.sourceBrain.name
            )
        )
    }

    override suspend fun clearAll() = dao.deleteAll()
}

class RoomModelCatalogRepository(
    private val dao: LocalModelDao,
    private val selectedIdFlow: Flow<String?>
) : ModelCatalogRepository {

    suspend fun ensureSeeded() {
        if (dao.count() == 0) {
            dao.insertAll(defaultModelCatalog())
        }
    }

    override fun observeModels(): Flow<List<OfflineModelSpec>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getSelectedModel(): OfflineModelSpec? {
        val selectedId = selectedIdFlow.firstOrNull() ?: return null
        return dao.getById(selectedId)?.toDomain()
    }

    override suspend fun setModelStatus(
        modelId: String,
        status: ModelDownloadStatus,
        localPath: String?,
        downloadedBytes: Long
    ) {
        dao.updateStatus(modelId, status.name, localPath, downloadedBytes)
    }

    override suspend fun deleteModelFiles(modelId: String): Boolean {
        val model = dao.getById(modelId) ?: return false
        model.localPath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.updateStatus(modelId, ModelDownloadStatus.NOT_DOWNLOADED.name, null, 0L)
        return true
    }

    private fun LocalModelEntity.toDomain(): OfflineModelSpec = OfflineModelSpec(
        id = id,
        displayName = displayName,
        backend = runCatching { OfflineBackendType.valueOf(backend) }.getOrDefault(OfflineBackendType.NONE),
        fileName = fileName,
        downloadUrl = downloadUrl,
        sizeBytes = sizeBytes,
        minRamGb = minRamGb,
        hindiQuality = hindiQuality,
        license = license,
        description = description,
        status = runCatching { ModelDownloadStatus.valueOf(status) }.getOrDefault(ModelDownloadStatus.NOT_DOWNLOADED),
        localPath = localPath,
        downloadedBytes = downloadedBytes
    )

    companion object {
        fun defaultModelCatalog(): List<LocalModelEntity> = listOf(
            LocalModelEntity(
                id = "qwen3.5-0.8b-q4",
                displayName = "Qwen 3.5 0.8B Instruct (Q4_K_M)",
                backend = OfflineBackendType.LLAMA_CPP_GGUF.name,
                fileName = "qwen3.5-0.8b-instruct-q4_k_m.gguf",
                downloadUrl = "https://huggingface.co/Qwen",
                sizeBytes = 580L * 1024L * 1024L,
                minRamGb = 4,
                hindiQuality = "Basic Hindi & Hinglish",
                license = "Apache 2.0",
                description = "Ultra-lightweight GGUF starter candidate for lower RAM budgets. Phase 3 native llama.cpp runtime will execute this model.",
                status = ModelDownloadStatus.NOT_DOWNLOADED.name,
                localPath = null,
                downloadedBytes = 0L
            ),
            LocalModelEntity(
                id = "llama-3.2-1b-q4",
                displayName = "Llama 3.2 1B Instruct (Q4_K_M)",
                backend = OfflineBackendType.LLAMA_CPP_GGUF.name,
                fileName = "llama-3.2-1b-instruct-q4_k_m.gguf",
                downloadUrl = "https://huggingface.co/meta-llama",
                sizeBytes = 810L * 1024L * 1024L,
                minRamGb = 6,
                hindiQuality = "Good English, Moderate Hindi",
                license = "Llama 3.2 Community License",
                description = "Fast 1B mobile GGUF candidate for everyday chat and offline drafting.",
                status = ModelDownloadStatus.NOT_DOWNLOADED.name,
                localPath = null,
                downloadedBytes = 0L
            ),
            LocalModelEntity(
                id = "gemma-4-e2b-litert",
                displayName = "Gemma 4 E2B Mobile (LiteRT-LM)",
                backend = OfflineBackendType.LITERT_LM.name,
                fileName = "gemma-4-E2B-it.litertlm",
                downloadUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm",
                sizeBytes = 2500L * 1024L * 1024L,
                minRamGb = 8,
                hindiQuality = "Strong Hindi, English & Hinglish",
                license = "Apache 2.0 / Gemma Terms",
                description = "Primary recommended model if device has 8GB+ RAM & 3GB+ free storage. Supports memory-mapped LiteRT-LM execution (Phase 3).",
                status = ModelDownloadStatus.NOT_DOWNLOADED.name,
                localPath = null,
                downloadedBytes = 0L
            )
        )
    }
}
