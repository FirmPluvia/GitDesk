package starx.app.gitdesk.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FriendlyErrorClassifierTest {

    @Test
    fun classifiesRateLimitErrors() {
        assertEquals(
            FriendlyErrorKind.RATE_LIMIT,
            classifyGitHubError("HTTP 403: API rate limit exceeded for 1.2.3.4")
        )
        assertEquals(
            FriendlyErrorKind.RATE_LIMIT,
            classifyGitHubError("触发 API 限流，请稍后再试")
        )
    }

    @Test
    fun classifiesAuthErrors() {
        assertEquals(
            FriendlyErrorKind.AUTH_INVALID,
            classifyGitHubError("HTTP 401 Bad credentials")
        )
        assertEquals(
            FriendlyErrorKind.AUTH_INVALID,
            classifyGitHubError("Token is invalid or revoked")
        )
    }

    @Test
    fun classifiesNetworkErrors() {
        assertEquals(
            FriendlyErrorKind.NETWORK,
            classifyGitHubError("java.net.SocketTimeoutException: timed out")
        )
        assertEquals(
            FriendlyErrorKind.NETWORK,
            classifyGitHubError("Unable to resolve host api.github.com")
        )
        assertEquals(
            FriendlyErrorKind.NETWORK,
            classifyGitHubError("SSLHandshakeException: Connection reset")
        )
    }

    @Test
    fun fallsBackToGenericError() {
        assertEquals(
            FriendlyErrorKind.GENERIC,
            classifyGitHubError("HTTP 404 Not Found")
        )
    }
}
