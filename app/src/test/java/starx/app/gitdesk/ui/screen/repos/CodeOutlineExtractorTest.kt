package starx.app.gitdesk.ui.screen.repos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeOutlineExtractorTest {

    @Test
    fun extractsKotlinClassesInterfacesObjectsAndFunctions() {
        val code = """
            package demo

            interface Clickable {
                fun onClick()
            }

            // class IgnoredComment
            /*
             * fun ignoredBlockComment()
             */
            data class User(val id: Long)

            object UserMapper {
                suspend fun <T> mapItem(item: T): String = item.toString()
            }
        """.trimIndent()

        val symbols = CodeOutlineExtractor.extract("UserMapper.kt", code)
        assertEquals(
            listOf(
                Triple("Clickable", CodeSymbolKind.INTERFACE, 3),
                Triple("onClick", CodeSymbolKind.FUNCTION, 4),
                Triple("User", CodeSymbolKind.CLASS, 11),
                Triple("UserMapper", CodeSymbolKind.OBJECT, 13),
                Triple("mapItem", CodeSymbolKind.FUNCTION, 14)
            ),
            symbols.map { Triple(it.name, it.kind, it.lineNumber) }
        )
    }

    @Test
    fun extractsPythonClassesAndAsyncDefsWithDepth() {
        val code = """
            # def ignored()
            class RepoClient:
                def __init__(self):
                    pass

                async def fetch_all(self):
                    return []
        """.trimIndent()

        val symbols = CodeOutlineExtractor.extract("client.py", code)
        assertEquals(3, symbols.size)
        assertEquals("RepoClient", symbols[0].name)
        assertEquals(0, symbols[0].depth)
        assertEquals("fetch_all", symbols[2].name)
        assertEquals(1, symbols[2].depth)
        assertEquals(6, symbols[2].lineNumber)
    }

    @Test
    fun extractsTypeScriptAndGoAndRustSymbols() {
        val tsCode = """
            export interface RepoItem { id: number }
            export type RepoId = string
            export const formatRepo = async (x: string) => x
            export function loadRepos() {}
        """.trimIndent()
        val tsSymbols = CodeOutlineExtractor.extract("repo.ts", tsCode)
        assertEquals(listOf("RepoItem", "RepoId", "formatRepo", "loadRepos"), tsSymbols.map { it.name })

        val goCode = """
            type Server struct {}
            type Store interface {}
            func (s *Server) Start() {}
        """.trimIndent()
        val goSymbols = CodeOutlineExtractor.extract("server.go", goCode)
        assertEquals(listOf("Server", "Store", "Start"), goSymbols.map { it.name })

        val rsCode = """
            pub struct Config {}
            pub trait Runner {}
            pub async fn run_job() {}
        """.trimIndent()
        val rsSymbols = CodeOutlineExtractor.extract("lib.rs", rsCode)
        assertEquals(listOf("Config", "Runner", "run_job"), rsSymbols.map { it.name })
    }

    @Test
    fun extractsMarkdownHeadingsAndSkipsFencedCodeBlocks() {
        val md = """
            # GitDesk
            Some text
            ```bash
            # not a heading
            ```
            ## Features
            ### Code Outline
        """.trimIndent()

        val symbols = CodeOutlineExtractor.extract("README.md", md)
        assertEquals(listOf("GitDesk", "Features", "Code Outline"), symbols.map { it.name })
        assertEquals(listOf(0, 1, 2), symbols.map { it.depth })
        assertTrue(symbols.all { it.kind == CodeSymbolKind.HEADING })
    }
}
