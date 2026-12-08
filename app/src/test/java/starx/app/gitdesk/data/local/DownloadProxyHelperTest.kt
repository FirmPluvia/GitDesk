package starx.app.gitdesk.data.local

import org.junit.Assert.assertEquals
import org.junit.Test
import starx.app.gitdesk.domain.model.UiCustomizationConfig

class DownloadProxyHelperTest {

    @Test
    fun `applyProxyIfEnabled rewrites github urls when enabled`() {
        val cfg = UiCustomizationConfig(
            enableDownloadProxy = true,
            downloadProxyBaseUrl = "https://gh.dpik.top"
        )
        val raw = "https://github.com/FirmPluvia/GitDesk/releases/download/v2.9.3/GitDesk.apk"
        assertEquals("https://gh.dpik.top/$raw", DownloadProxyHelper.applyProxyIfEnabled(raw, cfg))
    }

    @Test
    fun `applyProxyIfEnabled avoids double proxying and ignores non-github urls`() {
        val cfg = UiCustomizationConfig(
            enableDownloadProxy = true,
            downloadProxyBaseUrl = "https://gh.dpik.top/"
        )
        val alreadyProxied = "https://gh.dpik.top/https://github.com/FirmPluvia/GitDesk/archive/refs/heads/main.zip"
        assertEquals(alreadyProxied, DownloadProxyHelper.applyProxyIfEnabled(alreadyProxied, cfg))

        val external = "https://kotlinlang.org/docs/home.html"
        assertEquals(external, DownloadProxyHelper.applyProxyIfEnabled(external, cfg))
    }

    @Test
    fun `applyProxyIfEnabled returns original url when disabled`() {
        val cfg = UiCustomizationConfig(
            enableDownloadProxy = false,
            downloadProxyBaseUrl = "https://gh.dpik.top/"
        )
        val raw = "https://raw.githubusercontent.com/FirmPluvia/GitDesk/main/README.md"
        assertEquals(raw, DownloadProxyHelper.applyProxyIfEnabled(raw, cfg))
    }

    @Test
    fun `buildAcceleratedBranchZipUrl builds expected archive url`() {
        val cfg = UiCustomizationConfig(
            enableDownloadProxy = true,
            downloadProxyBaseUrl = "https://gh.dpik.top/"
        )
        assertEquals(
            "https://gh.dpik.top/https://github.com/FirmPluvia/GitDesk/archive/refs/heads/main.zip",
            DownloadProxyHelper.buildAcceleratedBranchZipUrl("FirmPluvia", "GitDesk", "main", cfg)
        )
    }
}
