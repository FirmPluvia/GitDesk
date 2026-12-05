package starx.app.gitdesk.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RetryAndRateLimitInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var attempt = 0
        val maxRetries = 3
        var lastException: IOException? = null

        while (attempt <= maxRetries) {
            try {
                val response = chain.proceed(request)
                val code = response.code
                val shouldRetry = code == 429 || code == 500 || code == 502 || code == 503 || code == 504
                if (!shouldRetry || attempt == maxRetries) {
                    return response
                }

                val retryAfterSec = response.header("Retry-After")?.toLongOrNull()
                response.close()
                val backoffMs = if (retryAfterSec != null && retryAfterSec in 1..15) {
                    retryAfterSec * 1000L
                } else {
                    1000L * (1 shl attempt)
                }
                Thread.sleep(backoffMs)
            } catch (ioe: IOException) {
                lastException = ioe
                if (attempt == maxRetries) {
                    throw ioe
                }
                Thread.sleep(1000L * (1 shl attempt))
            }
            attempt++
        }
        throw lastException ?: IOException("网络请求重试失败")
    }
}
