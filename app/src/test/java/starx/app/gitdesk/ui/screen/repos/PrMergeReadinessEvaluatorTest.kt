package starx.app.gitdesk.ui.screen.repos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import starx.app.gitdesk.domain.model.PrCheckRun
import starx.app.gitdesk.domain.model.RepoPullRequest

class PrMergeReadinessEvaluatorTest {

    private fun samplePr(
        state: String = "open",
        isMerged: Boolean = false,
        isDraft: Boolean = false,
        mergeable: Boolean? = true,
        mergeableState: String = "clean"
    ) = RepoPullRequest(
        id = 1L,
        number = 12,
        title = "feat: test",
        body = "",
        state = state,
        authorLogin = "dev",
        headBranch = "feat/x",
        baseBranch = "main",
        isMerged = isMerged,
        isDraft = isDraft,
        mergeable = mergeable,
        mergeableState = mergeableState,
        additions = 10,
        deletions = 2,
        changedFiles = 1,
        createdAt = ""
    )

    @Test
    fun detectsDraftAndConflictAsNonMergeable() {
        val draft = PrMergeReadinessEvaluator.evaluate(samplePr(isDraft = true))
        assertEquals(PrMergeReadinessLevel.BLOCKED, draft.level)
        assertFalse(draft.canAttemptMerge)

        val conflict = PrMergeReadinessEvaluator.evaluate(samplePr(mergeable = false, mergeableState = "dirty"))
        assertEquals(PrMergeReadinessLevel.BLOCKED, conflict.level)
        assertFalse(conflict.canAttemptMerge)
    }

    @Test
    fun detectsBranchProtectionBlockedAndFailingChecks() {
        val blocked = PrMergeReadinessEvaluator.evaluate(samplePr(mergeableState = "blocked"))
        assertEquals(PrMergeReadinessLevel.BLOCKED, blocked.level)
        assertTrue(blocked.canAttemptMerge)

        val failing = PrMergeReadinessEvaluator.evaluate(
            samplePr(mergeableState = "clean"),
            checkRuns = listOf(PrCheckRun(1L, "CI", "completed", "failure"))
        )
        assertEquals(PrMergeReadinessLevel.WARNING, failing.level)
    }

    @Test
    fun reportsReadyWhenCleanAndAllChecksPass() {
        val ready = PrMergeReadinessEvaluator.evaluate(
            samplePr(mergeable = true, mergeableState = "clean"),
            checkRuns = listOf(PrCheckRun(1L, "CI", "completed", "success"))
        )
        assertEquals(PrMergeReadinessLevel.READY, ready.level)
        assertTrue(ready.canAttemptMerge)
    }
}
