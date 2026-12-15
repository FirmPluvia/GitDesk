package starx.app.gitdesk.ui.screen.repos

enum class CodeSymbolKind(val badge: String, val labelZh: String, val labelEn: String) {
    CLASS("C", "类 / 结构体", "Class / Struct"),
    INTERFACE("I", "接口 / 协议", "Interface / Trait"),
    OBJECT("O", "对象 / 枚举", "Object / Enum"),
    FUNCTION("fn", "函数 / 方法", "Function / Method"),
    HEADING("#", "标题", "Heading")
}

data class CodeOutlineSymbol(
    val name: String,
    val kind: CodeSymbolKind,
    val lineNumber: Int,
    val depth: Int = 0,
    val signature: String = ""
)

object CodeOutlineExtractor {

    private const val MAX_SYMBOLS = 500

    private val mdHeadingRegex = Regex("""^(#{1,6})\s+(.+?)\s*#*$""")
    private val mdFenceRegex = Regex("""^\s*(```|~~~)""")

    // Kotlin
    private val ktClassRegex = Regex("""^(?:(?:public|private|protected|internal|open|final|abstract|sealed|data|inner|value|inline|annotation|expect|actual)\s+)*(enum\s+class|class|interface|object)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val ktFunRegex = Regex("""^(?:(?:public|private|protected|internal|open|final|abstract|override|suspend|inline|infix|operator|tailrec|external|expect|actual)\s+)*fun\s+(?:<[^>]+>\s+)?(?:[A-Za-z0-9_.,?<>]+\.)?([A-Za-z_`][A-Za-z0-9_`]*)""")

    // Java
    private val javaTypeRegex = Regex("""^(?:(?:public|private|protected|static|final|abstract|sealed|non-sealed|strictfp)\s+)*(class|interface|enum|record)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val javaMethodRegex = Regex("""^(?:(?:public|private|protected|static|final|abstract|synchronized|native|default)\s+)+(?:<[^>]+>\s+)?[A-Za-z0-9_<>\[\].,?]+\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(""")
    private val controlFlowKeywords = setOf("if", "for", "while", "switch", "catch", "synchronized", "return", "new", "throw", "else", "try")

    // Python
    private val pyClassRegex = Regex("""^class\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val pyDefRegex = Regex("""^(?:async\s+)?def\s+([A-Za-z_][A-Za-z0-9_]*)""")

    // JS / TS
    private val jsClassRegex = Regex("""^(?:export\s+)?(?:default\s+)?(?:abstract\s+)?(class|interface|enum)\s+([A-Za-z_$][A-Za-z0-9_$]*)""")
    private val jsTypeAliasRegex = Regex("""^(?:export\s+)?type\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*(?:<[^>]+>)?\s*=""")
    private val jsFuncRegex = Regex("""^(?:export\s+)?(?:default\s+)?(?:async\s+)?function\s*\*?\s*([A-Za-z_$][A-Za-z0-9_$]*)""")
    private val jsArrowRegex = Regex("""^(?:export\s+)?(?:const|let|var)\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*(?::[^=]+)?=\s*(?:async\s+)?(?:\([^)]*\)|[A-Za-z_$][A-Za-z0-9_$]*)\s*=>""")

    // Go
    private val goTypeRegex = Regex("""^type\s+([A-Za-z_][A-Za-z0-9_]*)\s+(struct|interface)\b""")
    private val goFuncRegex = Regex("""^func\s+(?:\([^)]+\)\s*)?([A-Za-z_][A-Za-z0-9_]*)\s*(?:\[[^\]]+\])?\(""")

    // Rust
    private val rsTypeRegex = Regex("""^(?:pub(?:\([^)]*\))?\s+)?(struct|enum|trait|mod)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val rsImplRegex = Regex("""^impl(?:<[^>]+>)?\s+(?:[A-Za-z0-9_:<>]+\s+for\s+)?([A-Za-z_][A-Za-z0-9_:]*)""")
    private val rsFnRegex = Regex("""^(?:pub(?:\([^)]*\))?\s+)?(?:async\s+)?(?:unsafe\s+)?(?:const\s+)?(?:extern\s+(?:"[^"]+"\s+)?)?fn\s+([A-Za-z_][A-Za-z0-9_]*)""")

    // Swift
    private val swiftTypeRegex = Regex("""^(?:(?:public|private|fileprivate|internal|open|final|indirect)\s+)*(class|struct|protocol|enum|actor|extension)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val swiftFuncRegex = Regex("""^(?:(?:public|private|fileprivate|internal|open|final|override|static|class|mutating|nonmutating)\s+)*func\s+([A-Za-z_][A-Za-z0-9_]*)""")

    // Dart
    private val dartTypeRegex = Regex("""^(?:(?:abstract|base|interface|final|sealed|mixin)\s+)*(class|mixin|enum|extension)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val dartFuncRegex = Regex("""^(?:(?:static|external|override|Future<[^>]+>|Stream<[^>]+>|void|int|double|bool|String|Widget|[A-Z][A-Za-z0-9_<>?]*)\s+)+([a-z_][A-Za-z0-9_]*)\s*\(""")

    // C / C++
    private val cppTypeRegex = Regex("""^(?:template\s*<[^>]+>\s*)?(class|struct|enum(?:\s+class)?|namespace)\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val cppFuncRegex = Regex("""^(?:(?:static|inline|virtual|extern|constexpr|const|unsigned|signed|struct)\s+)*[A-Za-z_][A-Za-z0-9_:<>]*[\s*&]+([A-Za-z_~][A-Za-z0-9_:~]*)\s*\([^;]*$""")

    fun extract(fileName: String, content: String): List<CodeOutlineSymbol> {
        if (content.isBlank()) return emptyList()
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val lines = content.lines()
        return when (ext) {
            "md", "markdown", "mdx" -> extractMarkdown(lines)
            "kt", "kts" -> extractCStyle(lines) { trimmed, indent -> matchKotlin(trimmed, indent) }
            "java" -> extractCStyle(lines) { trimmed, indent -> matchJava(trimmed, indent) }
            "py", "pyw" -> extractPython(lines)
            "js", "jsx", "ts", "tsx", "mjs", "cjs" -> extractCStyle(lines) { trimmed, indent -> matchJsTs(trimmed, indent) }
            "go" -> extractCStyle(lines) { trimmed, indent -> matchGo(trimmed, indent) }
            "rs" -> extractCStyle(lines) { trimmed, indent -> matchRust(trimmed, indent) }
            "swift" -> extractCStyle(lines) { trimmed, indent -> matchSwift(trimmed, indent) }
            "dart" -> extractCStyle(lines) { trimmed, indent -> matchDart(trimmed, indent) }
            "c", "h", "cpp", "cc", "cxx", "hpp", "hh" -> extractCStyle(lines) { trimmed, indent -> matchCpp(trimmed, indent) }
            else -> extractCStyle(lines) { trimmed, indent ->
                matchKotlin(trimmed, indent) ?: matchJsTs(trimmed, indent) ?: matchPythonLine(trimmed, indent)
            }
        }
    }

    private fun extractMarkdown(lines: List<String>): List<CodeOutlineSymbol> {
        val result = mutableListOf<CodeOutlineSymbol>()
        var inFence = false
        for (i in lines.indices) {
            if (result.size >= MAX_SYMBOLS) break
            val line = lines[i]
            if (mdFenceRegex.containsMatchIn(line)) {
                inFence = !inFence
                continue
            }
            if (inFence) continue
            val m = mdHeadingRegex.find(line) ?: continue
            val level = m.groupValues[1].length
            val title = m.groupValues[2].trim()
            if (title.isNotEmpty()) {
                result.add(
                    CodeOutlineSymbol(
                        name = title,
                        kind = CodeSymbolKind.HEADING,
                        lineNumber = i + 1,
                        depth = (level - 1).coerceAtLeast(0),
                        signature = m.groupValues[1]
                    )
                )
            }
        }
        return result
    }

    private fun extractPython(lines: List<String>): List<CodeOutlineSymbol> {
        val result = mutableListOf<CodeOutlineSymbol>()
        for (i in lines.indices) {
            if (result.size >= MAX_SYMBOLS) break
            val raw = lines[i]
            val trimmed = raw.trimStart()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val indent = (raw.length - trimmed.length) / 4
            val sym = matchPythonLine(trimmed, indent) ?: continue
            result.add(sym.copy(lineNumber = i + 1))
        }
        return result
    }

    private fun matchPythonLine(trimmed: String, indent: Int): CodeOutlineSymbol? {
        pyClassRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.CLASS, 0, indent)
        }
        pyDefRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.FUNCTION, 0, indent)
        }
        return null
    }

    private fun extractCStyle(
        lines: List<String>,
        matcher: (trimmed: String, indent: Int) -> CodeOutlineSymbol?
    ): List<CodeOutlineSymbol> {
        val result = mutableListOf<CodeOutlineSymbol>()
        var inBlockComment = false
        for (i in lines.indices) {
            if (result.size >= MAX_SYMBOLS) break
            val raw = lines[i]
            val trimmed = raw.trimStart()
            if (inBlockComment) {
                if (trimmed.contains("*/")) inBlockComment = false
                continue
            }
            if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("*")) continue
            if (trimmed.startsWith("/*")) {
                if (!trimmed.contains("*/")) inBlockComment = true
                continue
            }
            val indent = (raw.length - trimmed.length) / 4
            val sym = matcher(trimmed, indent) ?: continue
            result.add(sym.copy(lineNumber = i + 1))
        }
        return result
    }

    private fun matchKotlin(trimmed: String, indent: Int): CodeOutlineSymbol? {
        ktClassRegex.find(trimmed)?.let { m ->
            val kw = m.groupValues[1]
            val kind = when {
                kw == "interface" -> CodeSymbolKind.INTERFACE
                kw == "object" || kw.startsWith("enum") -> CodeSymbolKind.OBJECT
                else -> CodeSymbolKind.CLASS
            }
            return CodeOutlineSymbol(m.groupValues[2], kind, 0, indent)
        }
        ktFunRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1].trim('`'), CodeSymbolKind.FUNCTION, 0, indent)
        }
        return null
    }

    private fun matchJava(trimmed: String, indent: Int): CodeOutlineSymbol? {
        javaTypeRegex.find(trimmed)?.let { m ->
            val kind = when (m.groupValues[1]) {
                "interface" -> CodeSymbolKind.INTERFACE
                "enum" -> CodeSymbolKind.OBJECT
                else -> CodeSymbolKind.CLASS
            }
            return CodeOutlineSymbol(m.groupValues[2], kind, 0, indent)
        }
        javaMethodRegex.find(trimmed)?.let { m ->
            val name = m.groupValues[1]
            if (name !in controlFlowKeywords) {
                return CodeOutlineSymbol(name, CodeSymbolKind.FUNCTION, 0, indent)
            }
        }
        return null
    }

    private fun matchJsTs(trimmed: String, indent: Int): CodeOutlineSymbol? {
        jsClassRegex.find(trimmed)?.let { m ->
            val kind = when (m.groupValues[1]) {
                "interface" -> CodeSymbolKind.INTERFACE
                "enum" -> CodeSymbolKind.OBJECT
                else -> CodeSymbolKind.CLASS
            }
            return CodeOutlineSymbol(m.groupValues[2], kind, 0, indent)
        }
        jsTypeAliasRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.INTERFACE, 0, indent)
        }
        jsFuncRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.FUNCTION, 0, indent)
        }
        jsArrowRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.FUNCTION, 0, indent)
        }
        return null
    }

    private fun matchGo(trimmed: String, indent: Int): CodeOutlineSymbol? {
        goTypeRegex.find(trimmed)?.let { m ->
            val kind = if (m.groupValues[2] == "interface") CodeSymbolKind.INTERFACE else CodeSymbolKind.CLASS
            return CodeOutlineSymbol(m.groupValues[1], kind, 0, indent)
        }
        goFuncRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.FUNCTION, 0, indent)
        }
        return null
    }

    private fun matchRust(trimmed: String, indent: Int): CodeOutlineSymbol? {
        rsTypeRegex.find(trimmed)?.let { m ->
            val kind = when (m.groupValues[1]) {
                "trait" -> CodeSymbolKind.INTERFACE
                "enum", "mod" -> CodeSymbolKind.OBJECT
                else -> CodeSymbolKind.CLASS
            }
            return CodeOutlineSymbol(m.groupValues[2], kind, 0, indent)
        }
        rsImplRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol("impl ${m.groupValues[1]}", CodeSymbolKind.OBJECT, 0, indent)
        }
        rsFnRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.FUNCTION, 0, indent)
        }
        return null
    }

    private fun matchSwift(trimmed: String, indent: Int): CodeOutlineSymbol? {
        swiftTypeRegex.find(trimmed)?.let { m ->
            val kind = when (m.groupValues[1]) {
                "protocol" -> CodeSymbolKind.INTERFACE
                "enum", "extension" -> CodeSymbolKind.OBJECT
                else -> CodeSymbolKind.CLASS
            }
            return CodeOutlineSymbol(m.groupValues[2], kind, 0, indent)
        }
        swiftFuncRegex.find(trimmed)?.let { m ->
            return CodeOutlineSymbol(m.groupValues[1], CodeSymbolKind.FUNCTION, 0, indent)
        }
        return null
    }

    private fun matchDart(trimmed: String, indent: Int): CodeOutlineSymbol? {
        dartTypeRegex.find(trimmed)?.let { m ->
            val kind = when (m.groupValues[1]) {
                "enum", "extension", "mixin" -> CodeSymbolKind.OBJECT
                else -> CodeSymbolKind.CLASS
            }
            return CodeOutlineSymbol(m.groupValues[2], kind, 0, indent)
        }
        dartFuncRegex.find(trimmed)?.let { m ->
            val name = m.groupValues[1]
            if (name !in controlFlowKeywords) {
                return CodeOutlineSymbol(name, CodeSymbolKind.FUNCTION, 0, indent)
            }
        }
        return null
    }

    private fun matchCpp(trimmed: String, indent: Int): CodeOutlineSymbol? {
        cppTypeRegex.find(trimmed)?.let { m ->
            val kind = if (m.groupValues[1].startsWith("enum") || m.groupValues[1] == "namespace") {
                CodeSymbolKind.OBJECT
            } else {
                CodeSymbolKind.CLASS
            }
            return CodeOutlineSymbol(m.groupValues[2], kind, 0, indent)
        }
        if (trimmed.contains("(") && !trimmed.endsWith(";")) {
            cppFuncRegex.find(trimmed)?.let { m ->
                val name = m.groupValues[1]
                if (name !in controlFlowKeywords) {
                    return CodeOutlineSymbol(name, CodeSymbolKind.FUNCTION, 0, indent)
                }
            }
        }
        return null
    }
}
