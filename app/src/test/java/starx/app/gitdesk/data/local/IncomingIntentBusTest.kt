package starx.app.gitdesk.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class IncomingIntentBusTest {

    @Test
    fun parseActionsRunDeepLink() {
        val action = parseGitHubUrlParts(
            host = "github.com",
            pathSegments = listOf("FirmPluvia", "GitDesk", "actions", "runs", "48991412170")
        )
        assertNotNull(action)
        assertEquals("FirmPluvia", action!!.owner)
        assertEquals("GitDesk", action.repo)
        assertEquals(GitHubDeepLinkTarget.Actions(48991412170L), action.target)
    }

    @Test
    fun parseBlobWithLineFragment() {
        val action = parseGitHubUrlParts(
            host = "www.github.com",
            pathSegments = listOf("FirmPluvia", "GitDesk", "blob", "main", "app", "src", "Main.kt"),
            fragment = "L42-L58"
        )
        assertNotNull(action)
        val target = action!!.target as GitHubDeepLinkTarget.Code
        assertEquals("main", target.ref)
        assertEquals("app/src/Main.kt", target.path)
        assertEquals(true, target.isFile)
        assertEquals(42, target.lineNumber)
    }

    @Test
    fun parseIssueAndPrNumbers() {
        val issue = parseGitHubUrlParts("github.com", listOf("owner", "repo", "issues", "128"))
        assertEquals(GitHubDeepLinkTarget.Issues(128), issue?.target)

        val pr = parseGitHubUrlParts("github.com", listOf("owner", "repo", "pull", "45"))
        assertEquals(GitHubDeepLinkTarget.PullRequests(45), pr?.target)
    }

    @Test
    fun parseReleaseTagAndRejectReservedPaths() {
        val rel = parseGitHubUrlParts("github.com", listOf("owner", "repo", "releases", "tag", "v2.9.7"))
        assertEquals(GitHubDeepLinkTarget.Releases("v2.9.7"), rel?.target)

        assertNull(parseGitHubUrlParts("github.com", listOf("settings", "profile")))
        assertNull(parseGitHubUrlParts("example.com", listOf("owner", "repo")))
    }
}
