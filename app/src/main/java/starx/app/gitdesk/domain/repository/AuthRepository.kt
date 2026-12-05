package starx.app.gitdesk.domain.repository

import starx.app.gitdesk.domain.model.DeviceFlowState
import starx.app.gitdesk.domain.model.GitHubAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val accounts: StateFlow<List<GitHubAccount>>
    val activeAccount: StateFlow<GitHubAccount?>

    suspend fun loginWithPat(token: String, apiBaseUrl: String): Result<GitHubAccount>
    fun startDeviceFlow(clientId: String, apiBaseUrl: String): Flow<DeviceFlowState>
    suspend fun switchAccount(accountId: Long)
    suspend fun removeAccount(accountId: Long)
    suspend fun refreshActiveAccount(): Result<GitHubAccount>
}
