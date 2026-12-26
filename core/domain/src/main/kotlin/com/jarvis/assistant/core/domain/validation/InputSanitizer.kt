package com.jarvis.assistant.core.domain.validation

object InputSanitizer {
    private val safeUrlRegex = Regex("^https?://[A-Za-z0-9._~:/?#\\[\\]@!$&'()*+,;=%-]+$")
    private val packageNameRegex = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")
    private val secretPatterns = listOf(
        Regex("AIza[0-9A-Za-z_-]{20,}"),
        Regex("sk-[0-9A-Za-z_-]{16,}"),
        Regex("gsk_[0-9A-Za-z_-]{16,}"),
        Regex("hf_[0-9A-Za-z_-]{16,}"),
        Regex("Bearer\\s+[0-9A-Za-z._-]{12,}", RegexOption.IGNORE_CASE)
    )

    fun sanitizePrompt(raw: String, maxLength: Int = 8000): String {
        return raw.replace("\u0000", "").trim().take(maxLength)
    }

    fun isValidHttpUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.length <= 2048 && safeUrlRegex.matches(trimmed)
    }

    fun isValidBaseUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!isValidHttpUrl(trimmed)) return false
        val lower = trimmed.lowercase()
        if (lower.startsWith("https://")) return true
        return lower.startsWith("http://127.0.0.1") ||
            lower.startsWith("http://localhost") ||
            lower.startsWith("http://192.168.") ||
            lower.startsWith("http://10.")
    }

    fun isValidPackageName(pkg: String): Boolean = packageNameRegex.matches(pkg.trim())

    fun sanitizeLabel(raw: String, maxLen: Int = 120): String {
        return raw.replace(Regex("[\\r\\n\\u0000]"), " ").trim().take(maxLen)
    }

    fun redactSecrets(input: String): String {
        var out = input
        for (pattern in secretPatterns) {
            out = pattern.replace(out, "[REDACTED]")
        }
        return out
    }
}
