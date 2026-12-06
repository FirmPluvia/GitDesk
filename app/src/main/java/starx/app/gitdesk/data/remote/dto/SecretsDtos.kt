package starx.app.gitdesk.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RepoSecretsResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val secrets: List<RepoSecretDto> = emptyList()
)

@Serializable
data class RepoSecretDto(
    val name: String,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class RepoPublicKeyDto(
    @SerialName("key_id") val keyId: String,
    val key: String
)

@Serializable
data class PutRepoSecretRequestDto(
    @SerialName("encrypted_value") val encryptedValue: String,
    @SerialName("key_id") val keyId: String
)

@Serializable
data class RepoVariablesResponseDto(
    @SerialName("total_count") val totalCount: Int = 0,
    val variables: List<RepoVariableDto> = emptyList()
)

@Serializable
data class RepoVariableDto(
    val name: String,
    val value: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class UpsertRepoVariableRequestDto(
    val name: String,
    val value: String
)
