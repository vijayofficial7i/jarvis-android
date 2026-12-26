package com.jarvis.assistant.ai.orchestrator

import com.jarvis.assistant.core.domain.interfaces.*
import com.jarvis.assistant.core.domain.model.*
import com.jarvis.assistant.core.domain.validation.InputSanitizer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class ToolRegistry(
    private val deviceGateway: DeviceActionGateway,
    private val noteRepository: NoteRepository,
    private val reminderRepository: ReminderRepository,
    private val memoryRepository: MemoryRepository,
    private val settingsRepository: SettingsRepository,
    private val auditRepository: AuditRepository
) : ToolExecutor {

    val definitions: List<ToolDefinition> = listOf(
        ToolDefinition(
            name = "open_application",
            description = "Open an installed Android app by name or package ID.",
            riskLevel = ToolRiskLevel.SAFE,
            parameters = listOf(ToolParameterSpec("app_name", "string", true, "App display name or package name"))
        ),
        ToolDefinition(
            name = "open_settings",
            description = "Open a specific Android system settings screen.",
            riskLevel = ToolRiskLevel.SAFE,
            parameters = listOf(ToolParameterSpec("shortcut", "string", true, "One of WIFI, BLUETOOTH, SOUND, DISPLAY, BATTERY_OPTIMIZATION, APP_DETAILS, NOTIFICATIONS, DATE_TIME"))
        ),
        ToolDefinition(
            name = "open_camera",
            description = "Launch the Android Camera app.",
            riskLevel = ToolRiskLevel.SAFE
        ),
        ToolDefinition(
            name = "get_device_telemetry",
            description = "Read live battery, network, storage, RAM, and device status.",
            riskLevel = ToolRiskLevel.SAFE
        ),
        ToolDefinition(
            name = "create_reminder",
            description = "Save a local offline reminder and schedule an Android notification.",
            riskLevel = ToolRiskLevel.SAFE,
            parameters = listOf(
                ToolParameterSpec("title", "string", true, "Reminder title"),
                ToolParameterSpec("trigger_at_millis", "string", true, "Epoch milliseconds in future"),
                ToolParameterSpec("timezone_id", "string", false, "IANA timezone ID")
            )
        ),
        ToolDefinition(
            name = "list_reminders",
            description = "List active upcoming local reminders.",
            riskLevel = ToolRiskLevel.SAFE
        ),
        ToolDefinition(
            name = "save_note",
            description = "Save an offline note locally in Room database.",
            riskLevel = ToolRiskLevel.SAFE,
            parameters = listOf(
                ToolParameterSpec("title", "string", true, "Note title"),
                ToolParameterSpec("content", "string", true, "Note body")
            )
        ),
        ToolDefinition(
            name = "list_notes",
            description = "List or search locally stored offline notes.",
            riskLevel = ToolRiskLevel.SAFE,
            parameters = listOf(ToolParameterSpec("query", "string", false, "Optional search text"))
        ),
        ToolDefinition(
            name = "save_memory",
            description = "Store a user-approved personal memory entry locally.",
            riskLevel = ToolRiskLevel.SAFE,
            parameters = listOf(
                ToolParameterSpec("title", "string", true, "Memory title"),
                ToolParameterSpec("content", "string", true, "Memory detail"),
                ToolParameterSpec("category", "string", false, "MemoryCategory name")
            )
        ),
        ToolDefinition(
            name = "search_memory",
            description = "Search user-approved local memory entries.",
            riskLevel = ToolRiskLevel.SAFE,
            parameters = listOf(ToolParameterSpec("query", "string", false, "Optional query"))
        ),
        ToolDefinition(
            name = "set_system_alarm",
            description = "Open the Android Clock app to confirm setting a device alarm.",
            riskLevel = ToolRiskLevel.SENSITIVE,
            parameters = listOf(
                ToolParameterSpec("hour", "string", true, "Hour 0-23"),
                ToolParameterSpec("minute", "string", true, "Minute 0-59"),
                ToolParameterSpec("label", "string", false, "Alarm label")
            )
        ),
        ToolDefinition(
            name = "share_text",
            description = "Open Android Sharesheet to share text with another app.",
            riskLevel = ToolRiskLevel.SENSITIVE,
            parameters = listOf(
                ToolParameterSpec("title", "string", true, "Share sheet title"),
                ToolParameterSpec("text", "string", true, "Text to share")
            )
        )
    )

    override suspend fun execute(
        call: ToolCallRequest,
        sourceBrain: ResponseSource,
        bypassConfirmation: Boolean
    ): ToolExecutionResult {
        val definition = definitions.firstOrNull { it.name == call.toolName }
            ?: return logAndReturn(
                call,
                sourceBrain,
                ToolExecutionResult(
                    ToolExecutionStatus.VALIDATION_FAILED,
                    "Unknown or unsupported tool: ${call.toolName}"
                )
            )

        // Validate required parameters
        for (param in definition.parameters) {
            if (param.required && call.arguments[param.name].isNullOrBlank()) {
                return logAndReturn(
                    call,
                    sourceBrain,
                    ToolExecutionResult(
                        ToolExecutionStatus.VALIDATION_FAILED,
                        "Missing required argument '${param.name}' for ${call.toolName}."
                    )
                )
            }
        }

        // Sensitive action confirmation gate
        if (definition.riskLevel == ToolRiskLevel.SENSITIVE && !bypassConfirmation) {
            val confirmation = ConfirmationRequest(
                actionId = UUID.randomUUID().toString(),
                toolCall = call,
                humanTitle = "Confirm ${definition.name.replace('_', ' ')}",
                humanDetail = call.arguments.entries.joinToString(", ") { "${it.key}: ${it.value}" }
                    .ifBlank { definition.description },
                riskReason = "This action interacts with external device apps or system alarms."
            )
            val result = ToolExecutionResult(
                status = ToolExecutionStatus.CONFIRMATION_REQUIRED,
                outputMessage = "Please confirm before I run `${call.toolName}`.",
                confirmationRequest = confirmation
            )
            auditRepository.log(
                ToolAuditEntry(
                    id = UUID.randomUUID().toString(),
                    timestampMillis = System.currentTimeMillis(),
                    toolName = call.toolName,
                    sanitizedArgs = InputSanitizer.redactSecrets(call.arguments.toString()),
                    status = ToolExecutionStatus.CONFIRMATION_REQUIRED,
                    summary = "Awaiting user confirmation",
                    sourceBrain = sourceBrain
                )
            )
            return result
        }

        val executionResult = runValidatedTool(call)
        return logAndReturn(call, sourceBrain, executionResult)
    }

    private suspend fun runValidatedTool(call: ToolCallRequest): ToolExecutionResult {
        return when (call.toolName) {
            "open_application" -> deviceGateway.openApplication(call.arguments["app_name"].orEmpty())
            "open_settings" -> {
                val raw = call.arguments["shortcut"].orEmpty().uppercase(Locale.ROOT)
                val shortcut = runCatching { SystemShortcut.valueOf(raw) }.getOrNull()
                    ?: return ToolExecutionResult(
                        ToolExecutionStatus.VALIDATION_FAILED,
                        "Unsupported settings shortcut '$raw'."
                    )
                deviceGateway.openSystemShortcut(shortcut)
            }
            "open_camera" -> deviceGateway.openCamera()
            "get_device_telemetry" -> {
                val t = deviceGateway.getTelemetry()
                val perms = deviceGateway.getPermissionSnapshot()
                val summary = buildString {
                    appendLine("Device: ${t.deviceModel} (${t.androidVersionLabel})")
                    appendLine("Battery: ${if (t.batteryPercent >= 0) "${t.batteryPercent}%" else "Unknown"} (${if (t.isCharging) "Charging" else "On Battery"})")
                    appendLine("Network: ${t.networkTransport}")
                    appendLine("Storage Free: ${t.availableStorageMb} MB / ${t.totalStorageMb} MB")
                    appendLine("RAM Available: ${t.availableRamMb} MB / ${t.totalRamMb} MB")
                    append("Permissions: Notifications=${perms.notificationsGranted}, ExactAlarms=${perms.exactAlarmsAllowed}, BatteryUnrestricted=${perms.batteryOptimizationIgnored}")
                }
                ToolExecutionResult(ToolExecutionStatus.SUCCESS, summary)
            }
            "create_reminder" -> {
                val title = InputSanitizer.sanitizeLabel(call.arguments["title"].orEmpty(), 120)
                val triggerAt = call.arguments["trigger_at_millis"]?.toLongOrNull()
                    ?: return ToolExecutionResult(ToolExecutionStatus.VALIDATION_FAILED, "Invalid trigger timestamp.")
                val now = System.currentTimeMillis()
                if (triggerAt <= now - 60_000L) {
                    return ToolExecutionResult(ToolExecutionStatus.VALIDATION_FAILED, "Reminder time must be in the future.")
                }
                val tz = call.arguments["timezone_id"]?.takeIf { it.isNotBlank() } ?: ZoneId.systemDefault().id
                val reminder = ReminderItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    triggerAtMillis = triggerAt,
                    timezoneId = tz,
                    createdAtMillis = now
                )
                val exact = deviceGateway.scheduleReminderNotification(reminder)
                reminderRepository.upsertReminder(reminder.copy(scheduledSystemAlarm = true))
                val perms = deviceGateway.getPermissionSnapshot()
                val formattedTime = DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.ENGLISH)
                    .withZone(runCatching { ZoneId.of(tz) }.getOrDefault(ZoneId.systemDefault()))
                    .format(Instant.ofEpochMilli(triggerAt))
                val warning = buildString {
                    if (!perms.notificationsGranted) append(" Note: Enable Notification permission so alerts can display.")
                    if (!exact) append(" Exact alarm permission is off; Android may deliver slightly flexibly.")
                }
                ToolExecutionResult(
                    ToolExecutionStatus.SUCCESS,
                    "Reminder saved locally for $formattedTime: \"$title\".$warning"
                )
            }
            "list_reminders" -> {
                val active = reminderRepository.getActiveReminders()
                if (active.isEmpty()) {
                    ToolExecutionResult(ToolExecutionStatus.SUCCESS, "You have no active reminders right now.")
                } else {
                    val fmt = DateTimeFormatter.ofPattern("dd MMM hh:mm a", Locale.ENGLISH)
                    val lines = active.take(10).mapIndexed { idx, r ->
                        val whenStr = fmt.withZone(runCatching { ZoneId.of(r.timezoneId) }.getOrDefault(ZoneId.systemDefault()))
                            .format(Instant.ofEpochMilli(r.triggerAtMillis))
                        "${idx + 1}. ${r.title} — $whenStr"
                    }
                    ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Active Reminders:\n${lines.joinToString("\n")}")
                }
            }
            "save_note" -> {
                val title = InputSanitizer.sanitizeLabel(call.arguments["title"].orEmpty(), 80)
                val content = InputSanitizer.sanitizePrompt(call.arguments["content"].orEmpty(), 4000)
                val now = System.currentTimeMillis()
                noteRepository.upsertNote(
                    NoteItem(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        content = content,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Saved offline note \"$title\".")
            }
            "list_notes" -> {
                val query = call.arguments["query"].orEmpty()
                val notes = noteRepository.searchNotes(query)
                if (notes.isEmpty()) {
                    ToolExecutionResult(ToolExecutionStatus.SUCCESS, "No offline notes found.")
                } else {
                    val lines = notes.take(10).mapIndexed { idx, n ->
                        "${idx + 1}. ${n.title}: ${n.content.take(90)}"
                    }
                    ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Offline Notes:\n${lines.joinToString("\n")}")
                }
            }
            "save_memory" -> {
                val title = InputSanitizer.sanitizeLabel(call.arguments["title"].orEmpty(), 80)
                val content = InputSanitizer.sanitizePrompt(call.arguments["content"].orEmpty(), 1000)
                val cat = runCatching {
                    MemoryCategory.valueOf(call.arguments["category"] ?: MemoryCategory.PERSONAL_NOTE.name)
                }.getOrDefault(MemoryCategory.PERSONAL_NOTE)
                val now = System.currentTimeMillis()
                memoryRepository.upsertMemory(
                    MemoryEntry(
                        id = UUID.randomUUID().toString(),
                        category = cat,
                        title = title,
                        content = content,
                        userApproved = true,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Saved to personal memory (${cat.displayName}): \"$title\".")
            }
            "search_memory" -> {
                val query = call.arguments["query"].orEmpty()
                val entries = memoryRepository.searchMemories(query)
                if (entries.isEmpty()) {
                    ToolExecutionResult(ToolExecutionStatus.SUCCESS, "No matching personal memory entries found.")
                } else {
                    val lines = entries.take(8).mapIndexed { idx, m ->
                        "${idx + 1}. [${m.category.displayName}] ${m.title}: ${m.content.take(100)}"
                    }
                    ToolExecutionResult(ToolExecutionStatus.SUCCESS, "Stored Memory:\n${lines.joinToString("\n")}")
                }
            }
            "set_system_alarm" -> {
                val hour = call.arguments["hour"]?.toIntOrNull()
                    ?: return ToolExecutionResult(ToolExecutionStatus.VALIDATION_FAILED, "Invalid hour")
                val minute = call.arguments["minute"]?.toIntOrNull()
                    ?: return ToolExecutionResult(ToolExecutionStatus.VALIDATION_FAILED, "Invalid minute")
                deviceGateway.setSystemAlarm(hour, minute, call.arguments["label"].orEmpty())
            }
            "share_text" -> deviceGateway.shareText(
                call.arguments["title"].orEmpty(),
                call.arguments["text"].orEmpty()
            )
            else -> ToolExecutionResult(ToolExecutionStatus.FAILED, "Unhandled tool ${call.toolName}")
        }
    }

    private suspend fun logAndReturn(
        call: ToolCallRequest,
        sourceBrain: ResponseSource,
        result: ToolExecutionResult
    ): ToolExecutionResult {
        auditRepository.log(
            ToolAuditEntry(
                id = UUID.randomUUID().toString(),
                timestampMillis = System.currentTimeMillis(),
                toolName = call.toolName,
                sanitizedArgs = InputSanitizer.redactSecrets(call.arguments.toString()),
                status = result.status,
                summary = result.outputMessage.take(160),
                sourceBrain = sourceBrain
            )
        )
        return result
    }
}

interface ToolExecutor {
    suspend fun execute(
        call: ToolCallRequest,
        sourceBrain: ResponseSource,
        bypassConfirmation: Boolean = false
    ): ToolExecutionResult
}
