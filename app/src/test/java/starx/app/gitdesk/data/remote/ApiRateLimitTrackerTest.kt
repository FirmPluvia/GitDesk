package starx.app.gitdesk.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiRateLimitTrackerTest {

    @Test
    fun parsesCoreRateLimitAndOAuthScopes() {
        val nowMs = 1_700_000_000_000L
        val snap = ApiRateLimitParser.parseHeaders(
            limitHeader = "5000",
            remainingHeader = "4250",
            resetHeader = "1700001800",
            scopesHeader = "repo, workflow, notifications, gist",
            resourceHeader = "core",
            nowEpochMs = nowMs
        )
        assertNotNull(snap)
        snap!!
        assertEquals(5000, snap.limit)
        assertEquals(4250, snap.remaining)
        assertEquals(0.85f, snap.remainingFraction, 0.001f)
        assertFalse(snap.isLowQuota)
        assertTrue(snap.hasScopesHeader)
        assertEquals(listOf("repo", "workflow", "notifications", "gist"), snap.scopes)
        assertTrue(ApiRateLimitParser.hasScopeSatisfied(snap.scopes, "repo"))
        assertTrue(ApiRateLimitParser.hasScopeSatisfied(snap.scopes, "public_repo"))
        assertFalse(ApiRateLimitParser.hasScopeSatisfied(snap.scopes, "security_events"))
    }

    @Test
    fun preservesCoreQuotaWhenSearchResourceResponseArrives() {
        val core = ApiRateLimitParser.parseHeaders(
            limitHeader = "5000",
            remainingHeader = "4900",
            resetHeader = "1700003600",
            scopesHeader = "repo",
            resourceHeader = "core",
            nowEpochMs = 1_700_000_000_000L
        )!!
        val afterSearch = ApiRateLimitParser.parseHeaders(
            limitHeader = "30",
            remainingHeader = "29",
            resetHeader = "1700000060",
            scopesHeader = "repo, gist",
            resourceHeader = "search",
            previous = core,
            nowEpochMs = 1_700_000_005_000L
        )!!
        assertEquals(5000, afterSearch.limit)
        assertEquals(4900, afterSearch.remaining)
        assertEquals(listOf("repo", "gist"), afterSearch.scopes)
    }

    @Test
    fun formatsResetCountdownInChineseAndEnglish() {
        val nowMs = 1_700_000_000_000L
        assertEquals(
            "30 分钟 0 秒后",
            ApiRateLimitParser.formatResetCountdown(1_700_001_800L, nowMs, isEnglish = false)
        )
        assertEquals(
            "30m 0s",
            ApiRateLimitParser.formatResetCountdown(1_700_001_800L, nowMs, isEnglish = true)
        )
        assertEquals(
            "即将重置",
            ApiRateLimitParser.formatResetCountdown(1_699_999_000L, nowMs, isEnglish = false)
        )
    }

    @Test
    fun detectsLowAndCriticalQuotaThresholds() {
        val low = ApiRateLimitSnapshot(limit = 5000, remaining = 700, lastUpdatedEpochMs = 1L)
        assertTrue(low.isLowQuota)
        assertFalse(low.isCriticalQuota)

        val critical = ApiRateLimitSnapshot(limit = 5000, remaining = 300, lastUpdatedEpochMs = 1L)
        assertTrue(critical.isLowQuota)
        assertTrue(critical.isCriticalQuota)
    }
}
