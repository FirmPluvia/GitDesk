package starx.app.gitdesk.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class GitHubAccount(
    val id: Long,
    val login: String,
    val name: String?,
    val avatarUrl: String?,
    val email: String?,
    val token: String,
    val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    val scopes: List<String> = emptyList(),
    val addedAtEpochMs: Long = System.currentTimeMillis()
) {
    val hasRepoScope: Boolean
        get() = scopes.isEmpty() || scopes.any { it.equals("repo", ignoreCase = true) || it.equals("public_repo", ignoreCase = true) }

    val hasDeleteRepoScope: Boolean
        get() = scopes.isEmpty() || scopes.any { it.equals("delete_repo", ignoreCase = true) }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://api.github.com/"
    }
}

sealed interface DeviceFlowState {
    data object Idle : DeviceFlowState
    data class WaitingForUser(
        val userCode: String,
        val verificationUri: String,
        val expiresInSeconds: Int
    ) : DeviceFlowState
    data class Authenticated(val account: GitHubAccount) : DeviceFlowState
    data class Error(val message: String) : DeviceFlowState
}

data class GitHubUserProfile(
    val id: Long,
    val login: String,
    val name: String = "",
    val avatarUrl: String? = null,
    val email: String = "",
    val bio: String = "",
    val company: String = "",
    val location: String = "",
    val blog: String = "",
    val followers: Int = 0,
    val following: Int = 0,
    val publicRepos: Int = 0
)
