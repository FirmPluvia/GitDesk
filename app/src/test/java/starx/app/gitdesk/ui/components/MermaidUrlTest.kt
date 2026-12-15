package starx.app.gitdesk.ui.components

import org.junit.Assert.assertTrue
import org.junit.Test

class MermaidUrlTest {

    @Test
    fun buildsValidMermaidInkSvgUrlForLightAndDark() {
        val code = "sequenceDiagram\n  Alice->>Bob: Hello"
        val lightUrl = buildMermaidInkSvgUrl(code, isDark = false)
        val darkUrl = buildMermaidInkSvgUrl(code, isDark = true)

        assertTrue(lightUrl.startsWith("https://mermaid.ink/svg/"))
        assertTrue(lightUrl.endsWith("?theme=default"))
        assertTrue(darkUrl.endsWith("?theme=dark"))
    }
}
