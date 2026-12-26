package com.jarvis.assistant.core.domain.validation

import org.junit.Assert.*
import org.junit.Test

class DomainValidationTest {
    @Test
    fun `safe math evaluator computes precedence and parentheses accurately`() {
        assertEquals(26.0, SafeMathEvaluator.evaluate("2 + 4 * 6").getOrThrow(), 0.0001)
        assertEquals(36.0, SafeMathEvaluator.evaluate("(2 + 4) * 6").getOrThrow(), 0.0001)
        assertEquals(4410.0, SafeMathEvaluator.evaluate("245 * 18").getOrThrow(), 0.0001)
        assertEquals(8.0, SafeMathEvaluator.evaluate("2 ^ 3").getOrThrow(), 0.0001)
    }

    @Test
    fun `safe math evaluator rejects division by zero and non-math code`() {
        assertTrue(SafeMathEvaluator.evaluate("10 / 0").isFailure)
        assertTrue(SafeMathEvaluator.evaluate("Runtime.getRuntime().exec('ls')").isFailure)
    }

    @Test
    fun `input sanitizer blocks insecure base urls and redacts secrets`() {
        assertTrue(InputSanitizer.isValidBaseUrl("https://generativelanguage.googleapis.com/v1beta"))
        assertTrue(InputSanitizer.isValidBaseUrl("http://127.0.0.1:11434/v1"))
        assertFalse(InputSanitizer.isValidBaseUrl("http://evil.example.com/v1"))
        assertFalse(InputSanitizer.isValidBaseUrl("javascript:alert(1)"))

        assertTrue(InputSanitizer.isValidPackageName("com.google.android.youtube"))
        assertFalse(InputSanitizer.isValidPackageName("bad pkg; rm -rf"))

        val redacted = InputSanitizer.redactSecrets("Auth Bearer secretToken1234567890 key=AIzaSyAbCdEfGhIjKlMnOpQrStUvWxYz")
        assertFalse(redacted.contains("secretToken1234567890"))
        assertFalse(redacted.contains("AIzaSyAbCdEfGhIjKlMnOpQrStUvWxYz"))
    }
}
