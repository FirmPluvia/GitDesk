package starx.app.gitdesk.data.repository

import starx.app.gitdesk.data.local.TokenStorage
import starx.app.gitdesk.data.remote.AuthInterceptor
import starx.app.gitdesk.data.remote.GitHubApiService
import starx.app.gitdesk.data.remote.GitHubAuthApiService
import starx.app.gitdesk.domain.model.DeviceFlowState
import starx.app.gitdesk.domain.model.GitHubAccount
import starx.app.gitdesk.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val tokenStorage: TokenStorage,
    private val authInterceptor: AuthInterceptor,
    private val apiService: GitHubApiService,
    private val authApiService: GitHubAuthApiService
) : AuthRepository {

    override val accounts: StateFlow<List<GitHubAccount>> = tokenStorage.accounts
    override val activeAccount: StateFlow<GitHubAccount?> = tokenStorage.activeAccount

    override suspend fun loginWithPat(token: String, apiBaseUrl: String): Result<GitHubAccount> {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return Result.failure(IllegalArgumentException("Token 不能为空"))
        }
        val normalizedBase = normalizeApiBaseUrl(apiBaseUrl)
        return try {
            authInterceptor.transientToken = cleanToken
            authInterceptor.transientBaseUrl = normalizedBase
            val response = apiService.getAuthenticatedUser()
            if (!response.isSuccessful) {
                val msg = when (response.code()) {
                    401 -> "Token 无效或已过期 (401)"
                    403 -> "权限不足或触发 API 限流 (403)"
                    else -> "GitHub 验证失败: HTTP ${response.code()}"
                }
                return Result.failure(IllegalStateException(msg))
            }
            val user = response.body() ?: return Result.failure(IllegalStateException("未获取到用户信息"))
            val rawScopes = response.headers()["X-OAuth-Scopes"].orEmpty()
            val scopes = rawScopes.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            val account = GitHubAccount(
                id = user.id,
                login = user.login,
                name = user.name,
                avatarUrl = user.avatarUrl,
                email = user.email,
                token = cleanToken,
                apiBaseUrl = normalizedBase,
                scopes = scopes
            )
            tokenStorage.upsertAccount(account)
            Result.success(account)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            authInterceptor.transientToken = null
            authInterceptor.transientBaseUrl = null
        }
    }

    override fun startDeviceFlow(clientId: String, apiBaseUrl: String): Flow<DeviceFlowState> = flow {
        val cleanClientId = clientId.trim()
        if (cleanClientId.isBlank()) {
            emit(DeviceFlowState.Error("请填写 GitHub OAuth App Client ID"))
            return@flow
        }
        val normalizedBase = normalizeApiBaseUrl(apiBaseUrl)
        val oauthHost = resolveOAuthHost(normalizedBase)

        try {
            val codeResp = authApiService.requestDeviceCode(
                url = "${oauthHost}login/device/code",
                clientId = cleanClientId
            )
            emit(
                DeviceFlowState.WaitingForUser(
                    userCode = codeResp.userCode,
                    verificationUri = codeResp.verificationUri,
                    expiresInSeconds = codeResp.expiresIn
                )
            )

            var pollIntervalMs = (codeResp.interval.coerceAtLeast(5)) * 1000L
            val deadlineMs = System.currentTimeMillis() + codeResp.expiresIn * 1000L

            while (System.currentTimeMillis() < deadlineMs) {
                delay(pollIntervalMs)
                val tokenResp = authApiService.pollAccessToken(
                    url = "${oauthHost}login/oauth/access_token",
                    clientId = cleanClientId,
                    deviceCode = codeResp.deviceCode
                )
                val accessToken = tokenResp.accessToken
                if (!accessToken.isNullOrBlank()) {
                    val result = loginWithPat(accessToken, normalizedBase)
                    result.fold(
                        onSuccess = { emit(DeviceFlowState.Authenticated(it)) },
                        onFailure = { emit(DeviceFlowState.Error(it.message ?: "获取用户信息失败")) }
                    )
                    return@flow
                }
                when (tokenResp.error) {
                    "authorization_pending" -> continue
                    "slow_down" -> pollIntervalMs += 5000L
                    "expired_token" -> {
                        emit(DeviceFlowState.Error("授权码已过期，请重新获取"))
                        return@flow
                    }
                    "access_denied" -> {
                        emit(DeviceFlowState.Error("用户取消了授权"))
                        return@flow
                    }
                    else -> {
                        emit(DeviceFlowState.Error(tokenResp.errorDescription ?: tokenResp.error ?: "OAuth 授权失败"))
                        return@flow
                    }
                }
            }
            emit(DeviceFlowState.Error("授权超时，请重试"))
        } catch (e: Exception) {
            emit(DeviceFlowState.Error(e.message ?: "网络请求失败"))
        }
    }

    override suspend fun switchAccount(accountId: Long) {
        tokenStorage.setActiveAccount(accountId)
    }

    override suspend fun removeAccount(accountId: Long) {
        tokenStorage.removeAccount(accountId)
    }

    override suspend fun refreshActiveAccount(): Result<GitHubAccount> {
        val current = tokenStorage.getActiveAccountSync()
            ?: return Result.failure(IllegalStateException("当前未登录"))
        return loginWithPat(current.token, current.apiBaseUrl)
    }

    private fun normalizeApiBaseUrl(raw: String): String {
        val trimmed = raw.trim().ifBlank { GitHubAccount.DEFAULT_API_BASE_URL }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    private fun resolveOAuthHost(apiBaseUrl: String): String {
        return if (apiBaseUrl.contains("api.github.com")) {
            "https://github.com/"
        } else {
            apiBaseUrl.replace("/api/v3/", "/").let { if (it.endsWith("/")) it else "$it/" }
        }
    }
}
