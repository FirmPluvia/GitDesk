package starx.app.gitdesk.ui.screen.repos

import starx.app.gitdesk.domain.model.RepoTabId

data class DirectJumpTarget(
    val owner: String,
    val repoName: String,
    val initialTab: RepoTabId = RepoTabId.OVERVIEW,
    val label: String = "$owner/$repoName"
)

object CommandPaletteEngine {

    private val ownerRepoRegex = Regex("""^([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)(?:#(\d+))?$""")
    private val githubUrlRegex = Regex(
        """^https?://(?:www\.)?github\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)(?:/([A-Za-z0-9_.-]+))?(?:/.*)?$""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Scores a fuzzy match of [query] against [target].
     * Higher score = stronger match; returns -1 if not matched.
     */
    fun fuzzyScore(query: String, target: String): Int {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return 0
        val t = target.lowercase()
        if (t == q) return 1000
        if (t.startsWith(q)) return 800 - (t.length - q.length).coerceAtMost(200)
        val idx = t.indexOf(q)
        if (idx >= 0) {
            val boundaryBonus = if (idx > 0 && t[idx - 1] in charArrayOf('/', '-', '_', ' ')) 120 else 0
            return 500 + boundaryBonus - idx.coerceAtMost(150)
        }
        // Subsequence match
        var qi = 0
        var consecutive = 0
        var score = 100
        for (ti in t.indices) {
            if (t[ti] == q[qi]) {
                val isBoundary = ti == 0 || t[ti - 1] in charArrayOf('/', '-', '_', ' ')
                score += if (isBoundary) 25 else 8
                score += consecutive * 6
                consecutive++
                qi++
                if (qi == q.length) {
                    return score - (t.length - q.length).coerceAtMost(60)
                }
            } else {
                consecutive = 0
            }
        }
        return -1
    }

    /**
     * Parses direct jump expressions such as:
     * - `owner/repo`
     * - `owner/repo#42`
     * - `https://github.com/owner/repo/pulls`
     */
    fun parseDirectTarget(input: String): DirectJumpTarget? {
        val trimmed = input.trim().removeSuffix("/")
        if (trimmed.isEmpty()) return null

        githubUrlRegex.matchEntire(trimmed)?.let { m ->
            val owner = m.groupValues[1]
            val repo = m.groupValues[2].removeSuffix(".git")
            val section = m.groupValues[3].lowercase()
            val tab = when (section) {
                "issues" -> RepoTabId.ISSUES
                "pull", "pulls" -> RepoTabId.PULL_REQUESTS
                "actions" -> RepoTabId.ACTIONS
                "releases", "tags" -> RepoTabId.RELEASES
                "commits", "commit" -> RepoTabId.COMMITS
                else -> RepoTabId.OVERVIEW
            }
            val suffix = if (section.isNotEmpty()) "/$section" else ""
            return DirectJumpTarget(
                owner = owner,
                repoName = repo,
                initialTab = tab,
                label = "$owner/$repo$suffix"
            )
        }

        ownerRepoRegex.matchEntire(trimmed)?.let { m ->
            val owner = m.groupValues[1]
            val repo = m.groupValues[2].removeSuffix(".git")
            val issueNum = m.groupValues[3]
            val tab = if (issueNum.isNotEmpty()) RepoTabId.ISSUES else RepoTabId.OVERVIEW
            val suffix = if (issueNum.isNotEmpty()) "#$issueNum" else ""
            return DirectJumpTarget(
                owner = owner,
                repoName = repo,
                initialTab = tab,
                label = "$owner/$repo$suffix"
            )
        }

        return null
    }
}
