package com.jarvis.assistant.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

@Serializable
data class ChatMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val timestampMillis: Long,
    val source: ResponseSource = ResponseSource.RULE_ENGINE,
    val providerLabel: String? = null,
    val modelLabel: String? = null,
    val toolSummary: String? = null,
    val errorKind: AiErrorKind = AiErrorKind.NONE,
    val pendingConfirmation: ConfirmationRequest? = null
)

@Serializable
data class ConversationSummary(
    val id: String,
    val title: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val lastPreview: String = ""
)

@Serializable
enum class MemoryCategory(val displayName: String) {
    USER_PREFERENCE("User Preferences"),
    ASSISTANT_PREFERENCE("Assistant Preferences"),
    CONVERSATION_SUMMARY("Conversation Summaries"),
    PERSONAL_NOTE("User-Approved Notes"),
    FREQUENT_COMMAND("Frequently Used Commands"),
    CUSTOM_ROUTINE("Custom Routines"),
    PROJECT_INFO("Project Information")
}

@Serializable
data class MemoryEntry(
    val id: String,
    val category: MemoryCategory,
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val sensitive: Boolean = false,
    val userApproved: Boolean = true,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Serializable
data class ReminderItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val triggerAtMillis: Long,
    val timezoneId: String,
    val repeatDaily: Boolean = false,
    val completed: Boolean = false,
    val scheduledSystemAlarm: Boolean = false,
    val createdAtMillis: Long
)
