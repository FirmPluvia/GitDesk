package starx.app.gitdesk.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionBumpHelperTest {

    @Test
    fun `incrementPatchVersion increments last numeric segment`() {
        assertEquals("2.8.3", VersionBumpHelper.incrementPatchVersion("2.8.2"))
        assertEquals("1.0.1", VersionBumpHelper.incrementPatchVersion("v1.0.0"))
        assertEquals("3.1", VersionBumpHelper.incrementPatchVersion("3.0"))
    }

    @Test
    fun `detectAndBump Gradle kts updates versionName, versionCode, and archivesName`() {
        val sample = """
            base {
                archivesName.set("GitDesk-v2.8.2")
            }
            android {
                defaultConfig {
                    versionCode = 21
                    versionName = "2.8.2"
                }
            }
        """.trimIndent()

        val detected = VersionBumpHelper.detectFromGradleKts("app/build.gradle.kts", "sha123", sample)
        assertNotNull(detected)
        assertEquals("2.8.2", detected!!.currentVersionName)
        assertEquals(21, detected.currentVersionCode)
        assertEquals("2.8.3", detected.suggestedVersionName)
        assertEquals(22, detected.suggestedVersionCode)

        val bumped = VersionBumpHelper.applyVersionBump("app/build.gradle.kts", sample, "2.8.3", 22)
        assertTrue(bumped.contains("""archivesName.set("GitDesk-v2.8.3")"""))
        assertTrue(bumped.contains("versionCode = 22"))
        assertTrue(bumped.contains("""versionName = "2.8.3""""))
    }

    @Test
    fun `detectAndBump package json updates version field`() {
        val pkg = """{ "name": "demo", "version": "1.2.3" }"""
        val detected = VersionBumpHelper.detectFromPackageJson("package.json", "sha456", pkg)
        assertNotNull(detected)
        assertEquals("1.2.4", detected!!.suggestedVersionName)
        val bumped = VersionBumpHelper.applyVersionBump("package.json", pkg, "1.2.4", null)
        assertTrue(bumped.contains(""""version": "1.2.4""""))
    }
}
