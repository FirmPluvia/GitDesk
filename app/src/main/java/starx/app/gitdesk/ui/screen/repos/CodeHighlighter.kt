package starx.app.gitdesk.ui.screen.repos

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

object CodeHighlighter {

    private val cLikeKeywords = setOf(
        "package", "import", "class", "interface", "object", "enum", "sealed", "data",
        "fun", "val", "var", "const", "private", "public", "internal", "protected",
        "override", "suspend", "return", "if", "else", "when", "for", "while", "do",
        "try", "catch", "finally", "throw", "true", "false", "null", "this", "super",
        "new", "static", "final", "void", "abstract", "extends", "implements", "switch",
        "case", "break", "continue", "struct", "impl", "trait", "fn", "let", "mut",
        "pub", "use", "mod", "match", "func", "type", "defer", "go", "chan", "select",
        "in", "is", "as", "by", "companion", "lateinit", "open", "operator", "inline"
    )

    private val jsKeywords = setOf(
        "import", "export", "default", "from", "as", "const", "let", "var", "function",
        "return", "if", "else", "switch", "case", "break", "continue", "for", "while",
        "try", "catch", "finally", "throw", "async", "await", "class", "extends",
        "new", "this", "super", "true", "false", "null", "undefined", "typeof",
        "interface", "type", "enum", "implements", "public", "private", "readonly"
    )

    private val pyKeywords = setOf(
        "def", "class", "import", "from", "as", "return", "if", "elif", "else", "for",
        "while", "break", "continue", "try", "except", "finally", "raise", "with",
        "async", "await", "yield", "lambda", "pass", "in", "is", "not", "and", "or",
        "True", "False", "None", "global", "nonlocal", "assert", "del"
    )

    private val shellKeywords = setOf(
        "if", "then", "else", "elif", "fi", "for", "while", "do", "done", "case",
        "esac", "in", "function", "return", "export", "local", "readonly", "exit",
        "echo", "cd", "set", "unset", "true", "false"
    )

    private val generalTokenRegex = Regex(
        """(//[^\n]*|/\*[\s\S]*?\*/|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|@[A-Za-z_][A-Za-z0-9_]*|\b[A-Za-z_][A-Za-z0-9_]*\b|\b\d+(?:\.\d+)?\b)"""
    )
    private val hashTokenRegex = Regex(
        """(#[^\n]*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\$[A-Za-z_][A-Za-z0-9_]*|\$\{[^}]+\}|@[A-Za-z_][A-Za-z0-9_]*|\b[A-Za-z_][A-Za-z0-9_]*\b|\b\d+(?:\.\d+)?\b)"""
    )
    private val yamlTokenRegex = Regex(
        """(#[^\n]*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|^[ \t-]*[A-Za-z0-9_.-]+(?=\s*:)|\b(?:true|false|null|yes|no)\b|\b\d+(?:\.\d+)?\b)""" ,
        setOf(RegexOption.MULTILINE)
    )
    private val jsonTokenRegex = Regex(
        """("(?:\\.|[^"\\])*"\s*:|"(?:\\.|[^"\\])*"|\b(?:true|false|null)\b|-?\b\d+(?:\.\d+)?\b)"""
    )
    private val xmlTokenRegex = Regex(
        """(<!--[\s\S]*?-->|</?[A-Za-z0-9_:-]+|/?>|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|\b[A-Za-z0-9_:-]+(?=\s*=))"""
    )
    private val mdTokenRegex = Regex(
        """(^#{1,6}\s+[^\n]*|`[^`\n]+`|\*\*[^*\n]+\*\*|\[[^\]]+\]\([^)]+\))""",
        setOf(RegexOption.MULTILINE)
    )

    fun highlight(code: String, isDark: Boolean, fileName: String = ""): AnnotatedString {
        if (code.length > 60_000) {
            return AnnotatedString(code)
        }

        val ext = fileName.substringAfterLast('.', "").lowercase()
        val keywordColor = if (isDark) Color(0xFFFF7B72) else Color(0xFFCF222E)
        val stringColor = if (isDark) Color(0xFFA5D6FF) else Color(0xFF0A3069)
        val commentColor = if (isDark) Color(0xFF8B949E) else Color(0xFF6E7781)
        val numberColor = if (isDark) Color(0xFF79C0FF) else Color(0xFF0550AE)
        val typeOrKeyColor = if (isDark) Color(0xFFD2A8FF) else Color(0xFF8250DF)
        val tagOrHeadingColor = if (isDark) Color(0xFF7EE787) else Color(0xFF116329)

        return buildAnnotatedString {
            append(code)
            when (ext) {
                "json", "json5" -> {
                    for (m in jsonTokenRegex.findAll(code)) {
                        val v = m.value
                        val color = when {
                            v.startsWith("\"") && v.endsWith(":") -> typeOrKeyColor
                            v.startsWith("\"") -> stringColor
                            v == "true" || v == "false" || v == "null" -> keywordColor
                            else -> numberColor
                        }
                        addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
                    }
                }
                "yml", "yaml", "toml", "properties", "ini" -> {
                    for (m in yamlTokenRegex.findAll(code)) {
                        val v = m.value
                        val color = when {
                            v.startsWith("#") -> commentColor
                            v.startsWith("\"") || v.startsWith("'") -> stringColor
                            v == "true" || v == "false" || v == "null" || v == "yes" || v == "no" -> keywordColor
                            v.first().isDigit() -> numberColor
                            else -> typeOrKeyColor
                        }
                        addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
                    }
                }
                "xml", "html", "htm", "svg", "xhtml" -> {
                    for (m in xmlTokenRegex.findAll(code)) {
                        val v = m.value
                        val color = when {
                            v.startsWith("<!--") -> commentColor
                            v.startsWith("<") || v == ">" || v == "/>" -> tagOrHeadingColor
                            v.startsWith("\"") || v.startsWith("'") -> stringColor
                            else -> typeOrKeyColor
                        }
                        addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
                    }
                }
                "md", "markdown" -> {
                    for (m in mdTokenRegex.findAll(code)) {
                        val v = m.value
                        when {
                            v.startsWith("#") -> addStyle(
                                SpanStyle(color = tagOrHeadingColor, fontWeight = FontWeight.Bold),
                                m.range.first,
                                m.range.last + 1
                            )
                            v.startsWith("`") -> addStyle(
                                SpanStyle(color = numberColor),
                                m.range.first,
                                m.range.last + 1
                            )
                            v.startsWith("**") -> addStyle(
                                SpanStyle(color = keywordColor, fontWeight = FontWeight.Bold),
                                m.range.first,
                                m.range.last + 1
                            )
                            else -> addStyle(
                                SpanStyle(color = stringColor),
                                m.range.first,
                                m.range.last + 1
                            )
                        }
                    }
                }
                "py", "sh", "bash", "zsh" -> {
                    val kw = if (ext == "py") pyKeywords else shellKeywords
                    for (m in hashTokenRegex.findAll(code)) {
                        val v = m.value
                        val color = when {
                            v.startsWith("#") -> commentColor
                            v.startsWith("\"") || v.startsWith("'") -> stringColor
                            v.startsWith("$") || v.startsWith("@") -> typeOrKeyColor
                            v.first().isDigit() -> numberColor
                            v in kw -> keywordColor
                            else -> null
                        }
                        if (color != null) {
                            addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
                        }
                    }
                }
                else -> {
                    val kw = if (ext in setOf("js", "jsx", "ts", "tsx", "mjs", "cjs")) jsKeywords else cLikeKeywords
                    for (m in generalTokenRegex.findAll(code)) {
                        val v = m.value
                        val color = when {
                            v.startsWith("//") || v.startsWith("/*") -> commentColor
                            v.startsWith("\"") || v.startsWith("'") -> stringColor
                            v.startsWith("@") -> typeOrKeyColor
                            v.first().isDigit() -> numberColor
                            v in kw -> keywordColor
                            v.first().isUpperCase() -> typeOrKeyColor
                            else -> null
                        }
                        if (color != null) {
                            addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
                        }
                    }
                }
            }
        }
    }
}
