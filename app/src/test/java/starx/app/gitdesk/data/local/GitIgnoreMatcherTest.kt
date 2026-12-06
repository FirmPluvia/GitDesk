package starx.app.gitdesk.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import starx.app.gitdesk.domain.model.RawStagedFile
import java.io.File

class GitIgnoreMatcherTest {

    private val matcher = GitIgnoreMatcher()

    @Test
    fun `detectCommonRootFolder strips single wrapper directory`() {
        val raw = listOf(
            RawStagedFile("proj/README.md", "/tmp/proj/README.md", 10),
            RawStagedFile("proj/src/Main.kt", "/tmp/proj/src/Main.kt", 20)
        )
        assertEquals("proj", matcher.detectCommonRootFolder(raw))
    }

    @Test
    fun `processFiles applies default, gitignore, custom rules and 100MB limit`() {
        val tmpIgnore = File.createTempFile("gitdesk_ignore", ".gitignore")
        try {
            tmpIgnore.writeText("*.log\nsecret/\n# comment\n")
            val raw = listOf(
                RawStagedFile("wrap/.gitignore", tmpIgnore.absolutePath, tmpIgnore.length()),
                RawStagedFile("wrap/app/Main.kt", "/a/Main.kt", 100),
                RawStagedFile("wrap/build/out.apk", "/a/out.apk", 100),
                RawStagedFile("wrap/debug.log", "/a/debug.log", 100),
                RawStagedFile("wrap/secret/key.txt", "/a/key.txt", 100),
                RawStagedFile("wrap/huge.bin", "/a/huge.bin", GitIgnoreMatcher.MAX_GITHUB_FILE_BYTES + 1),
                RawStagedFile("wrap/temp.tmp", "/a/temp.tmp", 50)
            )

            val entries = matcher.processFiles(
                rawFiles = raw,
                stripRootFolder = true,
                applyGitignore = true,
                useDefaultExcludes = true,
                customExcludesText = "*.tmp"
            ).associateBy { it.relativePath }

            assertFalse(entries.getValue("app/Main.kt").isExcluded)
            assertTrue(entries.getValue("build/out.apk").isExcluded)
            assertTrue(entries.getValue("debug.log").isExcluded)
            assertTrue(entries.getValue("secret/key.txt").isExcluded)
            assertTrue(entries.getValue("temp.tmp").isExcluded)
            assertTrue(entries.getValue("huge.bin").isOversized)
        } finally {
            tmpIgnore.delete()
        }
    }
}
