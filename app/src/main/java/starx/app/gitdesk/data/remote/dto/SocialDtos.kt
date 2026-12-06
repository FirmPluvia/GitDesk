package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ContributorDto(
    val id: Long,
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val contributions: Int = 0,
    @SerialName("html_url") val htmlUrl: String = ""
)

@Serializable
data class UserEventDto(
    val id: String = "",
    val type: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class GistDto(
    val id: String,
    val description: String? = null,
    val public: Boolean = true,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val files: Map<String, GistFileDto> = emptyMap()
)

@Serializable
data class GistFileDto(
    val filename: String? = null,
    val language: String? = null,
    val size: Long = 0L,
    val content: String? = null
)

@Serializable
data class UpsertGistRequestDto(
    val description: String,
    val public: Boolean? = null,
    val files: Map<String, GistFileContentDto>
)

@Serializable
data class GistFileContentDto(
    val content: String
)
