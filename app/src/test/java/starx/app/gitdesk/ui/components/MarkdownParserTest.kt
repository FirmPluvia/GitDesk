package starx.app.gitdesk.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun `toHeadingSlug generates github style anchors`() {
        assertEquals("hello-world", toHeadingSlug("Hello World!"))
        assertEquals("核心功能", toHeadingSlug("核心功能"))
        assertEquals("step-1-setup", toHeadingSlug("Step 1: `Setup`"))
    }

    @Test
    fun `parseBlocks merges consecutive badges into BadgeRow`() {
        val md = """
            [![Build](https://img.shields.io/badge/build-passing-green)](https://example.com/1)
            [![License](https://img.shields.io/badge/license-MIT-blue)](https://example.com/2)
            
            Normal paragraph
        """.trimIndent()

        val blocks = parseBlocks(md, null, "https://github.com/a/b/blob/main/")
        assertEquals(2, blocks.size)
        val badgeRow = blocks[0] as MdBlock.BadgeRow
        assertEquals(2, badgeRow.items.size)
        assertEquals("Build", badgeRow.items[0].alt)
        assertEquals("License", badgeRow.items[1].alt)
        assertTrue(blocks[1] is MdBlock.Paragraph)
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
}
