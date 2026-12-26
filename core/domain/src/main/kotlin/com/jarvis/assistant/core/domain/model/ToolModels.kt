package com.jarvis.assistant.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ToolRiskLevel {
    SAFE,
    SENSITIVE
}

@Serializable
data class ToolParameterSpec(
    val name: String,
    val type: String,
    val required: Boolean,
    val description: String
)

@Serializable
data class ToolDefinition(
    val name: String,
    val description: String,
    val riskLevel: ToolRiskLevel,
    val requiredPermission: String? = null,
    val parameters: List<ToolParameterSpec> = emptyList()
)

@Serializable
data class ToolCallRequest(
    val callId: String,
    val toolName: String,
    val arguments: Map<String, String> = emptyMap()
)

@Serializable
data class ConfirmationRequest(
    val actionId: String,
    val toolCall: ToolCallRequest,
    val humanTitle: String,
    val humanDetail: String,
    val riskReason: String,
    val resolved: Boolean = false,
    val approved: Boolean? = null
)

@Serializable
enum class ToolExecutionStatus {
    SUCCESS,
    FAILED,
    DENIED_BY_USER,
    PERMISSION_MISSING,
    VALIDATION_FAILED,
    CONFIRMATION_REQUIRED
}

@Serializable
data class ToolExecutionResult(
    val status: ToolExecutionStatus,
    val outputMessage: String,
    val metadata: Map<String, String> = emptyMap(),
    val confirmationRequest: ConfirmationRequest? = null
)

@Serializable
data class ToolAuditEntry(
    val id: String,
    val timestampMillis: Long,
    val toolName: String,
    val sanitizedArgs: String,
    val status: ToolExecutionStatus,
    val summary: String,
    val sourceBrain: ResponseSource
)
