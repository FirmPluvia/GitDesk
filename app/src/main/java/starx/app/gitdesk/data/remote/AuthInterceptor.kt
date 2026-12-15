package starx.app.gitdesk.data.remote

import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.data.local.UiPreferencesStorage
import starx.app.gitdesk.domain.model.GitHubAccount
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val uiPreferencesStorage: UiPreferencesStorage,
    private val apiRateLimitTracker: ApiRateLimitTracker
) : Interceptor {

    @Volatile
    var transientToken: String? = null

    @Volatile
    var transientBaseUrl: String? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val activeAccount = tokenStorage.getActiveAccountSync()
        val token = transientToken ?: activeAccount?.token
        val baseUrlStr = (transientBaseUrl ?: activeAccount?.apiBaseUrl ?: GitHubAccount.DEFAULT_API_BASE_URL)
            .let { if (it.endsWith("/")) it else "$it/" }

        val targetBaseUrl = baseUrlStr.toHttpUrlOrNull()
        val isGitHubApiHost = original.url.host == "api.github.com" ||
            original.url.host == "uploads.github.com" ||
            (targetBaseUrl != null && original.url.host == targetBaseUrl.host)

        val cfg = uiPreferencesStorage.getConfigSync()
        val useApiProxy = cfg.enableApiProxy &&
            original.url.host == "api.github.com" &&
            (targetBaseUrl == null || targetBaseUrl.host == "api.github.com") &&
            cfg.downloadProxyBaseUrl.isNotBlank()

        val newUrl = when {
            useApiProxy -> {
                val proxyBase = cfg.downloadProxyBaseUrl.trim().let {
                    if (it.endsWith("/")) it else "$it/"
                }
                val proxied = "${proxyBase}${original.url}".toHttpUrlOrNull()
                proxied ?: original.url
            }
            targetBaseUrl != null && original.url.host == "api.github.com" -> {
                val baseSegments = targetBaseUrl.pathSegments.filter { it.isNotEmpty() }
                val originalSegments = original.url.pathSegments.filter { it.isNotEmpty() }
                val builder = original.url.newBuilder()
                    .scheme(targetBaseUrl.scheme)
                    .host(targetBaseUrl.host)
                    .port(targetBaseUrl.port)
                if (baseSegments.isNotEmpty()) {
                    val combined = (baseSegments + originalSegments).joinToString("/")
                    builder.encodedPath("/$combined")
                }
                builder.build()
            }
            else -> original.url
        }

        val requestBuilder = original.newBuilder().url(newUrl)
        if (isGitHubApiHost) {
            requestBuilder
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
        }

        val response = chain.proceed(requestBuilder.build())
        if (isGitHubApiHost) {
            apiRateLimitTracker.recordResponse(response)
        }
        return response
    }
}
