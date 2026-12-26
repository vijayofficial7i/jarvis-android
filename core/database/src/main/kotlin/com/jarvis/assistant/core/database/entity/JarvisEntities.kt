package com.jarvis.assistant.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val lastPreview: String
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId"), Index("timestampMillis")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String,
    val content: String,
    val timestampMillis: Long,
    val source: String,
    val providerLabel: String?,
    val modelLabel: String?,
    val toolSummary: String?,
    val errorKind: String,
    val pendingConfirmationJson: String?
)

@Entity(tableName = "memories", indices = [Index("category"), Index("updatedAtMillis")])
data class MemoryEntity(
    @PrimaryKey val id: String,
    val category: String,
    val title: String,
    val content: String,
    val tagsJson: String,
    val sensitive: Boolean,
    val userApproved: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "notes", indices = [Index("updatedAtMillis")])
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "reminders", indices = [Index("triggerAtMillis"), Index("completed")])
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val triggerAtMillis: Long,
    val timezoneId: String,
    val repeatDaily: Boolean,
    val completed: Boolean,
    val scheduledSystemAlarm: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "local_models")
data class LocalModelEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val backend: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val minRamGb: Int,
    val hindiQuality: String,
    val license: String,
    val description: String,
    val status: String,
    val localPath: String?,
    val downloadedBytes: Long
)

@Entity(tableName = "tool_audit_logs", indices = [Index("timestampMillis")])
data class ToolAuditLogEntity(
    @PrimaryKey val id: String,
    val timestampMillis: Long,
    val toolName: String,
    val sanitizedArgs: String,
    val status: String,
    val summary: String,
    val sourceBrain: String
)
