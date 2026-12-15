package starx.app.gitdesk.ui.screen.repos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import starx.app.gitdesk.domain.model.RepoTabId

class CommandPaletteEngineTest {

    @Test
    fun ranksExactPrefixSubstringAndSubsequenceMatches() {
        val exact = CommandPaletteEngine.fuzzyScore("GitDesk", "GitDesk")
        val prefix = CommandPaletteEngine.fuzzyScore("git", "GitDesk")
        val boundary = CommandPaletteEngine.fuzzyScore("desk", "FirmPluvia/Git-Desk")
        val subseq = CommandPaletteEngine.fuzzyScore("gdk", "GitDesk")
        val miss = CommandPaletteEngine.fuzzyScore("xyz", "GitDesk")

        assertTrue(exact > prefix)
        assertTrue(prefix > boundary)
        assertTrue(boundary > subseq)
        assertTrue(subseq > 0)
        assertEquals(-1, miss)
    }

    @Test
    fun parsesOwnerRepoAndIssueShorthand() {
        val repo = CommandPaletteEngine.parseDirectTarget("FirmPluvia/GitDesk")
        assertNotNull(repo)
        assertEquals("FirmPluvia", repo!!.owner)
        assertEquals("GitDesk", repo.repoName)
        assertEquals(RepoTabId.OVERVIEW, repo.initialTab)

        val issue = CommandPaletteEngine.parseDirectTarget("FirmPluvia/GitDesk#42")
        assertNotNull(issue)
        assertEquals(RepoTabId.ISSUES, issue!!.initialTab)
        assertEquals("FirmPluvia/GitDesk#42", issue.label)
    }

    @Test
    fun parsesGitHubUrlsToTargetTabs() {
        val prUrl = CommandPaletteEngine.parseDirectTarget("https://github.com/FirmPluvia/GitDesk/pull/18")
        assertNotNull(prUrl)
        assertEquals(RepoTabId.PULL_REQUESTS, prUrl!!.initialTab)

        val actionsUrl = CommandPaletteEngine.parseDirectTarget("https://github.com/FirmPluvia/GitDesk/actions/runs/12345")
        assertNotNull(actionsUrl)
        assertEquals(RepoTabId.ACTIONS, actionsUrl!!.initialTab)

        assertNull(CommandPaletteEngine.parseDirectTarget("just a plain search"))
    }
}
