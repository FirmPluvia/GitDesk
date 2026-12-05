package starx.app.gitdesk.ui.screen.repos

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

object CodeHighlighter {
    private val keywords = setOf(
        "package", "import", "class", "interface", "object", "enum", "sealed", "data",
        "fun", "val", "var", "const", "private", "public", "internal", "protected",
        "override", "suspend", "return", "if", "else", "when", "for", "while", "try",
        "catch", "finally", "throw", "true", "false", "null", "this", "super",
        "def", "from", "as", "async", "await", "function", "export", "default",
        "let", "in", "is", "void", "int", "boolean", "string", "true", "false"
    )

    private val tokenRegex = Regex(
        """(//[^\n]*|#[^\n]*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\b[A-Za-z_][A-Za-z0-9_]*\b|\b\d+(?:\.\d+)?\b)"""
    )

    fun highlight(code: String, isDark: Boolean): AnnotatedString {
        val keywordColor = if (isDark) Color(0xFFFF7B72) else Color(0xFFCF222E)
        val stringColor = if (isDark) Color(0xFFA5D6FF) else Color(0xFF0A3069)
        val commentColor = if (isDark) Color(0xFF8B949E) else Color(0xFF6E7781)
        val numberColor = if (isDark) Color(0xFF79C0FF) else Color(0xFF0550AE)

        if (code.length > 60_000) {
            return AnnotatedString(code)
        }

        return buildAnnotatedString {
            append(code)
            for (match in tokenRegex.findAll(code)) {
                val value = match.value
                val start = match.range.first
                val end = match.range.last + 1
                val color = when {
                    value.startsWith("//") || value.startsWith("/*") || value.startsWith("#") -> commentColor
                    value.startsWith("\"") || value.startsWith("'") -> stringColor
                    value.first().isDigit() -> numberColor
                    value in keywords -> keywordColor
                    else -> null
                }
                if (color != null) {
                    addStyle(SpanStyle(color = color), start, end)
                }
            }
        }
    }
}
