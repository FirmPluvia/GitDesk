package starx.app.gitdesk.ui.screen.repos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import starx.app.gitdesk.data.local.VersionBumpHelper
import starx.app.gitdesk.ui.components.RepoInAppTarget
import starx.app.gitdesk.ui.components.parseGitHubInAppTarget

class RepoDetailUtilsTest {

    @Test
    fun `version bump helper detects and updates gradle kts`() {
        val gradle = """
            base {
                archivesName.set("GitDesk-v2.9.4")
            }
            android {
                defaultConfig {
                    versionCode = 29
                    versionName = "2.9.4"
                }
            }
        """.trimIndent()

        val detected = VersionBumpHelper.detectFromGradleKts("app/build.gradle.kts", "sha1", gradle)
        assertEquals("2.9.4", detected?.currentVersionName)
        assertEquals(29, detected?.currentVersionCode)
        assertEquals(30, detected?.suggestedVersionCode)

        val bumped = VersionBumpHelper.applyVersionBump("app/build.gradle.kts", gradle, "2.9.5", 30)
        assertTrue(bumped.contains("versionCode = 30"))
        assertTrue(bumped.contains("versionName = \"2.9.5\""))
        assertTrue(bumped.contains("GitDesk-v2.9.5"))
    }

    @Test
    fun `parseGitHubInAppTarget handles issue and pr short urls`() {
        val issueTarget = parseGitHubInAppTarget(
            "https://github.com/FirmPluvia/GitDesk/issues/42",
            "FirmPluvia",
            "GitDesk",
            "main"
        )
        assertEquals(RepoInAppTarget.IssueDetail(42), issueTarget)

        val prTarget = parseGitHubInAppTarget(
            "https://github.com/FirmPluvia/GitDesk/pull/99",
            "FirmPluvia",
            "GitDesk",
            "main"
        )
        assertEquals(RepoInAppTarget.PullRequestDetail(99), prTarget)
        assertFalse(issueTarget == prTarget)
    }
}
