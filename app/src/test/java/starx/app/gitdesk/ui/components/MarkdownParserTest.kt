package starx.app.gitdesk.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test
import starx.app.gitdesk.domain.model.RepoTabId
import starx.app.gitdesk.ui.screen.repos.parseWorkflowDispatchInputs

class MarkdownParserTest {

    @Test
    fun `toHeadingSlug generates github style anchors`() {
        assertEquals("hello-world", toHeadingSlug("Hello World!"))
        assertEquals("核心功能", toHeadingSlug("核心功能"))
        assertEquals("step-1-setup", toHeadingSlug("Step 1: `Setup`"))
    }

    @Test
    fun `parseBlocks merges consecutive badges including urls with parentheses into BadgeRow`() {
        val md = """
            [![Build](https://img.shields.io/badge/build-passing-green)](https://example.com/1)
            [![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026–35%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/FirmPluvia/GitDesk/releases)
            [![License](https://img.shields.io/badge/license-MIT-blue)](https://example.com/2)
            
            Normal paragraph
        """.trimIndent()

        val blocks = parseBlocks(md, null, "https://github.com/a/b/blob/main/")
        assertEquals(2, blocks.size)
        val badgeRow = blocks[0] as MdBlock.BadgeRow
        assertEquals(3, badgeRow.items.size)
        assertEquals("Build", badgeRow.items[0].alt)
        assertEquals("Android", badgeRow.items[1].alt)
        assertTrue(badgeRow.items[1].url.contains("(API%2026–35%2B)"))
        assertEquals("License", badgeRow.items[2].alt)
        assertTrue(blocks[1] is MdBlock.Paragraph)
    }

    @Test
    fun `parseBlocks respects div align center and nested lists`() {
        val md = """
            <div align="center">

            # GitDesk

            **更好的 GitHub 安卓客户端**

            [![Release](https://img.shields.io/github/v/release/FirmPluvia/GitDesk)](https://github.com/FirmPluvia/GitDesk/releases/latest)

            </div>

            - Top item
              - Nested item
                - Deep item
        """.trimIndent()

        val blocks = parseBlocks(md, null, "https://github.com/FirmPluvia/GitDesk/blob/main/")
        val heading = blocks[0] as MdBlock.Heading
        assertTrue(heading.centered)
        val para = blocks[1] as MdBlock.Paragraph
        assertTrue(para.centered)
        val badgeRow = blocks[2] as MdBlock.BadgeRow
        assertTrue(badgeRow.centered)

        val listItems = blocks.filterIsInstance<MdBlock.ListItem>()
        assertEquals(3, listItems.size)
        assertEquals(0, listItems[0].indentLevel)
        assertEquals("•", listItems[0].bullet)
        assertEquals(1, listItems[1].indentLevel)
        assertEquals("◦", listItems[1].bullet)
        assertEquals(2, listItems[2].indentLevel)
        assertEquals("▪", listItems[2].bullet)
    }

    @Test
    fun `parseBlocks parses code language, details, task items, and tables`() {
        val md = """
            # Title
            
            - [x] Done task
            - [ ] Pending task
            
            ```kotlin
            val x = 1
            ```
            
            <details>
            <summary>More info</summary>
            Hidden content
            </details>
            
            | Name | Value |
            | --- | --- |
            | A | 1 |
            | B | 2 |
        """.trimIndent()

        val blocks = parseBlocks(md, null, null)
        val heading = blocks.filterIsInstance<MdBlock.Heading>().single()
        assertEquals("title", heading.anchorSlug)
        assertFalse(heading.centered)

        val tasks = blocks.filterIsInstance<MdBlock.TaskItem>()
        assertEquals(2, tasks.size)
        assertTrue(tasks[0].checked)
        assertFalse(tasks[1].checked)

        val code = blocks.filterIsInstance<MdBlock.CodeBlock>().single()
        assertEquals("kotlin", code.language)
        assertEquals("val x = 1", code.code)

        val details = blocks.filterIsInstance<MdBlock.Details>().single()
        assertEquals("More info", details.summary)
        assertEquals("Hidden content", details.body)

        val table = blocks.filterIsInstance<MdBlock.Table>().single()
        assertEquals(listOf("Name", "Value"), table.headers)
        assertEquals(2, table.rows.size)
    }

    @Test
    fun `parseMermaidFlowchart parses fan-out architecture diagram`() {
        val code = """
            flowchart TD
                UI["UI 表现层<br/>Jetpack Compose"] --> VM["状态管理层<br/>ViewModels"]
                VM --> Domain["领域层<br/>Domain Models"]
                Domain --> Data["数据与本地引擎<br/>Retrofit / OkHttp"]
                Data --> GH["GitHub REST & GraphQL API<br/>可选 API / 下载加速代理"]
                Data --> AI["OpenAI 兼容 AI 接口<br/>本机直连 · SSE 流式输出"]
                Data --> Sec["安全与加密层<br/>Android Keystore AES-256-GCM"]
        """.trimIndent()

        val graph = parseMermaidFlowchart(code)
        assertNotNull(graph)
        assertEquals(5, graph!!.layers.size)
        assertEquals(3, graph.layers[4].size)
        assertEquals("GitHub REST & GraphQL API", graph.layers[4][0].first)
    }

    @Test
    fun `parseRepoInAppTarget resolves in-repo links and ignores external urls`() {
        assertEquals(
            RepoInAppTarget.CodePath("main", "CHANGELOG.md", isFile = true),
            parseRepoInAppTarget("https://github.com/FirmPluvia/GitDesk/blob/main/CHANGELOG.md", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.CodePath("main", "app/src", isFile = false),
            parseRepoInAppTarget("https://github.com/firmpluvia/gitdesk/tree/main/app/src", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.Tab(RepoTabId.RELEASES),
            parseRepoInAppTarget("https://github.com/FirmPluvia/GitDesk/releases/latest", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.Tab(RepoTabId.ACTIONS),
            parseRepoInAppTarget("https://github.com/FirmPluvia/GitDesk/actions/workflows/build-apk.yml", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.Tab(RepoTabId.ISSUES),
            parseRepoInAppTarget("https://github.com/FirmPluvia/GitDesk/issues", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.Discussions,
            parseRepoInAppTarget("https://github.com/FirmPluvia/GitDesk/discussions", "FirmPluvia", "GitDesk", "main")
        )
        assertNull(parseRepoInAppTarget("https://kotlinlang.org/", "FirmPluvia", "GitDesk", "main"))
        assertNull(parseRepoInAppTarget("https://github.com/other/repo/releases", "FirmPluvia", "GitDesk", "main"))
    }

    @Test
    fun `parseGitHubInAppTarget resolves compare, commit, external repo, user profile, and ignores downloads`() {
        assertEquals(
            RepoInAppTarget.Compare("v2.8.0", "v2.9.0"),
            parseGitHubInAppTarget("https://github.com/FirmPluvia/GitDesk/compare/v2.8.0...v2.9.0", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.Commit("304a3c9"),
            parseGitHubInAppTarget("https://github.com/FirmPluvia/GitDesk/commit/304a3c9", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.ExternalRepo("google", "dagger", RepoTabId.RELEASES),
            parseGitHubInAppTarget("https://github.com/google/dagger/releases", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.UserProfile("FirmPluvia"),
            parseGitHubInAppTarget("https://github.com/FirmPluvia", "FirmPluvia", "GitDesk", "main")
        )
        assertNull(
            parseGitHubInAppTarget(
                "https://github.com/FirmPluvia/GitDesk/releases/download/v2.9.0/GitDesk-v2.9.0-release.apk",
                "FirmPluvia",
                "GitDesk",
                "main"
            )
        )
        assertNull(parseGitHubInAppTarget("https://github.com/settings/tokens", "FirmPluvia", "GitDesk", "main"))
    }

    @Test
    fun `parseGitHubInAppTarget resolves release tag, issue number, and pr number`() {
        assertEquals(
            RepoInAppTarget.ReleaseTag("v2.9.3"),
            parseGitHubInAppTarget("https://github.com/FirmPluvia/GitDesk/releases/tag/v2.9.3", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.IssueDetail(12),
            parseGitHubInAppTarget("https://github.com/FirmPluvia/GitDesk/issues/12", "FirmPluvia", "GitDesk", "main")
        )
        assertEquals(
            RepoInAppTarget.PullRequestDetail(34),
            parseGitHubInAppTarget("https://github.com/FirmPluvia/GitDesk/pull/34", "FirmPluvia", "GitDesk", "main")
        )
    }

    @Test
    fun `parseWorkflowDispatchInputs parses string, boolean, and choice inputs`() {
        val yaml = """
            name: Build
            on:
              workflow_dispatch:
                inputs:
                  version:
                    description: 'Target version'
                    required: true
                    default: '1.0.0'
                    type: string
                  dry_run:
                    description: 'Dry run'
                    type: boolean
                    default: 'true'
                  flavor:
                    type: choice
                    options:
                      - release
                      - debug
        """.trimIndent()
        val parsed = parseWorkflowDispatchInputs(yaml)
        assertEquals(3, parsed.size)
        assertEquals("version", parsed[0].name)
        assertTrue(parsed[0].required)
        assertEquals("1.0.0", parsed[0].defaultValue)
        assertEquals("boolean", parsed[1].type)
        assertEquals("choice", parsed[2].type)
        assertEquals(listOf("release", "debug"), parsed[2].options)
    }
}
