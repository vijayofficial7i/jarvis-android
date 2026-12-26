package com.jarvis.assistant.ai.offline

import com.jarvis.assistant.core.domain.interfaces.RuleCommandHandler
import com.jarvis.assistant.core.domain.interfaces.RuleEvaluationResult
import com.jarvis.assistant.core.domain.model.PersonalityProfile
import com.jarvis.assistant.core.domain.model.ToolCallRequest
import com.jarvis.assistant.core.domain.validation.SafeMathEvaluator
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * Deterministic Hindi, English, and Hinglish local command handler.
 * Operates 100% offline with zero external API calls.
 */
class BilingualRuleCommandEngine : RuleCommandHandler {

    override suspend fun evaluate(
        userPrompt: String,
        personality: PersonalityProfile,
        nowMillis: Long,
        timezoneId: String
    ): RuleEvaluationResult {
        val text = userPrompt.trim()
        if (text.isEmpty()) {
            return RuleEvaluationResult(
                handled = true,
                responseText = "Please enter a command or question in Hindi, English, or Hinglish."
            )
        }
        val lower = text.lowercase(Locale.ROOT)
        val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault())
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)

        // 1. Greeting / Identity
        if (matchesAny(lower, "hello jarvis", "hi jarvis", "hey jarvis", "namaste", "namaskar", "who are you", "tum kaun ho", "kya kar sakte ho")) {
            val isHi = containsHindiOrHinglish(text)
            val reply = if (isHi) {
                "Namaste! Main ${personality.assistantName} hoon. Abhi main aapke phone par offline commands (time/date, battery/storage status, reminders, notes, personal memory, app launch, settings shortcuts, aur calculations) chala sakta hoon. Online AI key add karne par advanced reasoning aur coding help bhi chalu ho jayegi."
            } else {
                "Hello! I am ${personality.assistantName}. Right now I can run local offline commands (date/time, device telemetry, reminders, notes, personal memory, app launches, settings shortcuts, and calculations). Configure a free-tier Online AI key in AI Models to unlock cloud reasoning."
            }
            return RuleEvaluationResult(handled = true, responseText = reply)
        }

        // 2. Date & Time
        if (isDateOrTimeQuery(lower, text)) {
            val dateFmt = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.ENGLISH)
            val timeFmt = DateTimeFormatter.ofPattern("hh:mm a (z)", Locale.ENGLISH)
            val isHi = containsHindiOrHinglish(text)
            val response = if (isHi) {
                "Aaj ki tarikh ${now.format(dateFmt)} hai aur samay ${now.format(timeFmt)} hai."
            } else {
                "Today is ${now.format(dateFmt)}, and the current time is ${now.format(timeFmt)}."
            }
            return RuleEvaluationResult(handled = true, responseText = response)
        }

        // 3. Device Telemetry (Battery, Storage, Network, RAM)
        if (matchesAny(lower, "battery", "storage", "ram", "network", "internet status", "device status", "phone status", "बैटरी", "स्टोरेज", "नेटवर्क")) {
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(
                    callId = UUID.randomUUID().toString(),
                    toolName = "get_device_telemetry"
                )
            )
        }

        // 4. Reminder Listing
        if (matchesAny(lower, "list reminder", "show reminder", "my reminder", "reminders dikhao", "mere reminder", "kya reminder")) {
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(UUID.randomUUID().toString(), "list_reminders")
            )
        }

        // 5. Reminder Creation (Hindi / Hinglish / English)
        parseReminderCommand(text, lower, now)?.let { args ->
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(
                    callId = UUID.randomUUID().toString(),
                    toolName = "create_reminder",
                    arguments = args
                )
            )
        }

        // 6. Notes Listing / Search
        if (matchesAny(lower, "mere notes", "my notes", "open notes", "show notes", "notes dikhao", "notes खोलो", "notes kholo")) {
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(UUID.randomUUID().toString(), "list_notes")
            )
        }

        // 7. Save Note
        parseSaveNote(text)?.let { (title, content) ->
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(
                    callId = UUID.randomUUID().toString(),
                    toolName = "save_note",
                    arguments = mapOf("title" to title, "content" to content)
                )
            )
        }

        // 8. Save / Search Memory
        parseMemoryCommand(text, lower)?.let { (tool, args) ->
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(UUID.randomUUID().toString(), tool, args)
            )
        }

        // 9. System Settings Shortcuts
        parseSettingsShortcut(lower)?.let { shortcutName ->
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(
                    callId = UUID.randomUUID().toString(),
                    toolName = "open_settings",
                    arguments = mapOf("shortcut" to shortcutName)
                )
            )
        }

        // 10. Open Camera / Open App
        if (matchesAny(lower, "open camera", "camera kholo", "launch camera", "कैमरा खोलो")) {
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(UUID.randomUUID().toString(), "open_camera")
            )
        }
        parseOpenApp(text)?.let { appQuery ->
            return RuleEvaluationResult(
                handled = true,
                requestedTool = ToolCallRequest(
                    callId = UUID.randomUUID().toString(),
                    toolName = "open_application",
                    arguments = mapOf("app_name" to appQuery)
                )
            )
        }

        // 11. Safe Arithmetic
        parseMathQuery(text, lower)?.let { expr ->
            val eval = SafeMathEvaluator.evaluate(expr)
            if (eval.isSuccess) {
                val value = eval.getOrThrow()
                val formatted = if (value % 1.0 == 0.0) value.toLong().toString() else "%.4f".format(Locale.ROOT, value).trimEnd('0').trimEnd('.')
                return RuleEvaluationResult(
                    handled = true,
                    responseText = "$expr = $formatted"
                )
            }
        }

        // 12. Honest capability gaps for later phases (never pretend!)
        if (matchesAny(lower, "weather", "mausam", "मौसम", "news", "latest", "search internet", "google search")) {
            return RuleEvaluationResult(
                handled = false,
                note = "Requires Online AI or Phase 5 Web Research Engine"
            )
        }

        return RuleEvaluationResult(handled = false)
    }

    private fun isDateOrTimeQuery(lower: String, raw: String): Boolean {
        return matchesAny(
            lower,
            "what time", "current time", "time kya", "samay kya", "kitne baje",
            "what date", "today's date", "todays date", "aaj ki tarikh", "tarikh kya",
            "date batao", "time batao"
        ) || raw.contains("तारीख") || raw.contains("समय") || raw.contains("कितने बजे")
    }

    private fun parseReminderCommand(text: String, lower: String, now: ZonedDateTime): Map<String, String>? {
        val isReminder = lower.contains("remind") || lower.contains("reminder") ||
            lower.contains("yaad dila") || text.contains("याद दिला")
        if (!isReminder) return null

        // Relative minutes: e.g. "in 15 minutes", "15 minute baad"
        val minRegex = Regex("(\\d{1,3})\\s*(min|mins|minute|minutes|मिनट)", RegexOption.IGNORE_CASE)
        val hrRegex = Regex("(\\d{1,2})\\s*(hr|hrs|hour|hours|घंटे|घंटा)", RegexOption.IGNORE_CASE)
        var target = now
        var matchedTime = false

        minRegex.find(text)?.let { m ->
            val mins = m.groupValues[1].toLongOrNull() ?: 0L
            if (mins > 0) {
                target = now.plusMinutes(mins)
                matchedTime = true
            }
        }
        if (!matchedTime) {
            hrRegex.find(text)?.let { m ->
                val hrs = m.groupValues[1].toLongOrNull() ?: 0L
                if (hrs > 0) {
                    target = now.plusHours(hrs)
                    matchedTime = true
                }
            }
        }

        if (!matchedTime) {
            val isTomorrow = lower.contains("tomorrow") || lower.contains("kal") || text.contains("कल")
            val timeRegex = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|baje|बजे)?", RegexOption.IGNORE_CASE)
            val matches = timeRegex.findAll(text).toList()
            val chosen = matches.firstOrNull {
                val suffix = it.groupValues[3]
                suffix.isNotBlank() || it.groupValues[2].isNotBlank()
            }
            if (chosen != null) {
                var hour = chosen.groupValues[1].toIntOrNull() ?: 9
                val minute = chosen.groupValues[2].toIntOrNull() ?: 0
                val suffix = chosen.groupValues[3].lowercase(Locale.ROOT)
                val morningHint = lower.contains("subah") || text.contains("सुबह") || lower.contains("morning")
                val eveningHint = lower.contains("shaam") || text.contains("शाम") || lower.contains("raat") || lower.contains("night")
                if (suffix == "pm" && hour in 1..11) hour += 12
                else if (suffix == "am" && hour == 12) hour = 0
                else if (suffix in listOf("baje", "बजे")) {
                    if (eveningHint && hour in 1..11) hour += 12
                    else if (morningHint && hour == 12) hour = 0
                }
                if (hour in 0..23 && minute in 0..59) {
                    var candidate = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
                    if (isTomorrow || !candidate.isAfter(now)) {
                        candidate = candidate.plusDays(1)
                    }
                    target = candidate
                    matchedTime = true
                }
            }
        }

        if (!matchedTime) {
            target = now.plusMinutes(30)
        }

        val cleanedTitle = text
            .replace(Regex("^(hey\\s+)?jarvis[,:\\s]*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("(इंटरनेट के बिना|internet ke bina|offline)", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(120)
            .ifBlank { "J.A.R.V.I.S. Reminder" }

        return mapOf(
            "title" to cleanedTitle,
            "trigger_at_millis" to target.toInstant().toEpochMilli().toString(),
            "timezone_id" to now.zone.id
        )
    }

    private fun parseSaveNote(text: String): Pair<String, String>? {
        val prefixes = listOf("save note:", "save note ", "note save karo:", "note save karo ", "create note:", "note:")
        val lower = text.lowercase(Locale.ROOT)
        val matched = prefixes.firstOrNull { lower.startsWith(it) } ?: return null
        val content = text.substring(matched.length).trim()
        if (content.isBlank()) return null
        val title = content.lineSequence().first().take(48)
        return title to content
    }

    private fun parseMemoryCommand(text: String, lower: String): Pair<String, Map<String, String>>? {
        val savePrefixes = listOf("remember that ", "remember ", "yaad rakhna ", "yaad rakho ", "याद रखना ")
        for (prefix in savePrefixes) {
            if (lower.startsWith(prefix)) {
                val fact = text.substring(prefix.length).trim()
                if (fact.isNotBlank()) {
                    return "save_memory" to mapOf(
                        "title" to fact.take(48),
                        "content" to fact,
                        "category" to "PERSONAL_NOTE"
                    )
                }
            }
        }
        if (matchesAny(lower, "what do you remember", "mere bare mein kya yaad", "show memory", "search memory")) {
            return "search_memory" to mapOf("query" to "")
        }
        return null
    }

    private fun parseSettingsShortcut(lower: String): String? = when {
        lower.contains("wifi") || lower.contains("wi-fi") -> "WIFI"
        lower.contains("bluetooth") -> "BLUETOOTH"
        lower.contains("battery") && lower.contains("setting") -> "BATTERY_OPTIMIZATION"
        lower.contains("notification") && lower.contains("setting") -> "NOTIFICATIONS"
        lower.contains("sound") && lower.contains("setting") -> "SOUND"
        lower.contains("display") && lower.contains("setting") -> "DISPLAY"
        lower.contains("app info") || lower.contains("restricted setting") -> "APP_DETAILS"
        else -> null
    }

    private fun parseOpenApp(text: String): String? {
        val clean = text.replace(Regex("^(hey\\s+)?jarvis[,:\\s]*", RegexOption.IGNORE_CASE), "").trim()
        val engRegex = Regex("^(?:please\\s+)?(?:open|launch|start)\\s+(.+)$", RegexOption.IGNORE_CASE)
        engRegex.find(clean)?.let { match ->
            val target = match.groupValues[1]
                .split(Regex("\\s+(?:aur|and)\\s+", RegexOption.IGNORE_CASE))
                .firstOrNull()
                ?.trim()
                ?.trimEnd('.', '!', '?')
            if (!target.isNullOrBlank() && !target.contains("note", ignoreCase = true) && !target.contains("setting", ignoreCase = true)) {
                return target
            }
        }
        val hiRegex = Regex("^(.+?)\\s+(?:kholo|open karo|chalu karo|खोलो)$", RegexOption.IGNORE_CASE)
        hiRegex.find(clean)?.let { match ->
            val target = match.groupValues[1].trim()
            if (target.isNotBlank() && !target.contains("note", ignoreCase = true)) {
                return target
            }
        }
        return null
    }

    private fun parseMathQuery(text: String, lower: String): String? {
        val direct = text.trim()
        if (direct.any { it.isDigit() } && direct.any { it in "+-*/%^" } &&
            direct.all { it.isDigit() || it in "+-*/%^(). " }
        ) {
            return direct
        }
        val prefixes = listOf("calculate ", "calc ", "solve ", "what is ", "hisab karo ")
        for (p in prefixes) {
            if (lower.startsWith(p)) {
                val candidate = text.substring(p.length).trim().trimEnd('?')
                if (candidate.any { it.isDigit() } && candidate.all { it.isDigit() || it in "+-*/%^(). " }) {
                    return candidate
                }
            }
        }
        return null
    }

    private fun matchesAny(lower: String, vararg phrases: String): Boolean =
        phrases.any { lower.contains(it) }

    private fun containsHindiOrHinglish(text: String): Boolean {
        if (text.any { it in '\u0900'..'\u097F' }) return true
        val lower = text.lowercase(Locale.ROOT)
        return listOf("kya", "aaj", "kal", "karo", "batao", "kholo", "mera", "meri", "mere", "yaad", "kitna", "kitni", "hai", "hoon", "bina").any {
            Regex("\\b$it\\b").containsMatchIn(lower)
        }
    }
}
