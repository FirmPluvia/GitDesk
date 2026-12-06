package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchReposResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val items: List<GitHubRepoDto> = emptyList()
)

@Serializable
data class SearchUsersResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val items: List<SearchUserDto> = emptyList()
)

@Serializable
data class SearchUserDto(
    val id: Long,
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val type: String = "User",
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class SearchCodeResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val items: List<SearchCodeItemDto> = emptyList()
)

@Serializable
data class SearchCodeItemDto(
    val name: String,
    val path: String,
    val sha: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val repository: GitHubRepoDto
)
