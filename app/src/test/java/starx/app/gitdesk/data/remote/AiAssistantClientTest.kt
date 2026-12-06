package starx.app.gitdesk.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAssistantClientTest {

    @Test
    fun `resolveChatCompletionsUrl normalizes openai compatible endpoints`() {
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            AiAssistantClient.resolveChatCompletionsUrl("https://api.openai.com/v1")
        )
        assertEquals(
            "https://api.deepseek.com/v1/chat/completions",
            AiAssistantClient.resolveChatCompletionsUrl("https://api.deepseek.com/")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
            AiAssistantClient.resolveChatCompletionsUrl("https://generativelanguage.googleapis.com/v1beta/openai")
        )
        assertEquals(
            "https://custom.ai/v1/chat/completions",
            AiAssistantClient.resolveChatCompletionsUrl("https://custom.ai/v1/chat/completions")
        )
    }

    @Test
    fun `extractErrorFocusedLog prioritizes error context for oversized logs`() {
        val noise = (1..400).joinToString("\n") { "INFO step $it ok " + "x".repeat(30) }
        val log = "$noise\nERROR: NullPointerException at Foo.kt:42\nstack frame 1\nBUILD FAILED"
        val extracted = AiAssistantClient.extractErrorFocusedLog(log, maxChars = 600)
        assertTrue(extracted.length <= 600)
        assertTrue(extracted.contains("NullPointerException"))
        assertTrue(extracted.contains("BUILD FAILED"))
    }

    @Test
    fun `buildCompactDiffHint captures changed lines`() {
        val diff = AiAssistantClient.buildCompactDiffHint("val a = 1\nval b = 2", "val a = 1\nval b = 3")
        assertTrue(diff.contains("- val b = 2"))
        assertTrue(diff.contains("+ val b = 3"))
    }
}
