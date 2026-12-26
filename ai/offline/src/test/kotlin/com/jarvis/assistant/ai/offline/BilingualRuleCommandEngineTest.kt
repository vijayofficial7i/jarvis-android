package com.jarvis.assistant.ai.offline

import com.jarvis.assistant.core.domain.model.PersonalityProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class BilingualRuleCommandEngineTest {
    private val engine = BilingualRuleCommandEngine()
    private val profile = PersonalityProfile()
    private val fixedNow = 1766736000000L // 2025-12-26T08:00:00Z

    @Test
    fun `hindi date query handled offline`() = runTest {
        val res = engine.evaluate("आज की तारीख बताओ।", profile, fixedNow, "Asia/Kolkata")
        assertTrue(res.handled)
        assertTrue(res.responseText.contains("2025") || res.responseText.contains("tarikh"))
    }

    @Test
    fun `hinglish mixed open youtube command extracts app name`() = runTest {
        val res = engine.evaluate(
            "JARVIS, please open YouTube aur meri playlist play karo.",
            profile,
            fixedNow,
            "Asia/Kolkata"
        )
        assertTrue(res.handled)
        assertEquals("open_application", res.requestedTool?.toolName)
        assertEquals("YouTube", res.requestedTool?.arguments?.get("app_name"))
    }

    @Test
    fun `hindi reminder parses tomorrow 8 am locally`() = runTest {
        val res = engine.evaluate(
            "कल सुबह 8 बजे मुझे पढ़ाई के लिए याद दिलाना।",
            profile,
            fixedNow,
            "Asia/Kolkata"
        )
        assertTrue(res.handled)
        assertEquals("create_reminder", res.requestedTool?.toolName)
        val trigger = res.requestedTool?.arguments?.get("trigger_at_millis")?.toLongOrNull() ?: 0L
        assertTrue(trigger > fixedNow)
    }

    @Test
    fun `offline notes query routes to list_notes`() = runTest {
        val res = engine.evaluate(
            "Internet बंद है, फिर भी मेरे notes खोलो।",
            profile,
            fixedNow,
            "Asia/Kolkata"
        )
        assertTrue(res.handled)
        assertEquals("list_notes", res.requestedTool?.toolName)
    }

    @Test
    fun `weather query does not fake offline success`() = runTest {
        val res = engine.evaluate("JARVIS, आज का मौसम बताओ।", profile, fixedNow, "Asia/Kolkata")
        assertFalse(res.handled)
    }
}
