package starx.app.gitdesk.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryAndRateLimitTest {

    @Test
    fun identifiesRetryableHttpCodes() {
        assertTrue(isRetryableHttpCode(429))
        assertTrue(isRetryableHttpCode(500))
        assertTrue(isRetryableHttpCode(502))
        assertTrue(isRetryableHttpCode(503))
        assertTrue(isRetryableHttpCode(504))
        assertFalse(isRetryableHttpCode(200))
        assertFalse(isRetryableHttpCode(401))
        assertFalse(isRetryableHttpCode(403))
        assertFalse(isRetryableHttpCode(404))
    }

    @Test
    fun usesRetryAfterHeaderWhenInValidRange() {
        assertEquals(5000L, computeRetryBackoffMs(attempt = 0, retryAfterHeader = "5"))
        assertEquals(15000L, computeRetryBackoffMs(attempt = 2, retryAfterHeader = " 15 "))
    }

    @Test
    fun fallsBackToExponentialBackoffWhenHeaderMissingOrOutOfRange() {
        assertEquals(1000L, computeRetryBackoffMs(attempt = 0, retryAfterHeader = null))
        assertEquals(2000L, computeRetryBackoffMs(attempt = 1, retryAfterHeader = "0"))
        assertEquals(4000L, computeRetryBackoffMs(attempt = 2, retryAfterHeader = "120"))
        assertEquals(8000L, computeRetryBackoffMs(attempt = 3, retryAfterHeader = "invalid"))
    }
}
