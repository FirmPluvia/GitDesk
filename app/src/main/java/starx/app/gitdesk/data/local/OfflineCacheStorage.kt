package starx.app.gitdesk.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import starx.app.gitdesk.domain.model.GitHubRepo
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class CachedRepoDto(
    val id: Long,
    val name: String,
    val fullName: String,
    val ownerLogin: String,
    val description: String? = null,
    val isPrivate: Boolean = false,
    val isFork: Boolean = false,
    val isArchived: Boolean = false,
    val defaultBranch: String = "main",
    val language: String? = null,
    val stargazersCount: Int = 0,
    val updatedAt: String = "",
    val htmlUrl: String = ""
)

@Singleton
class OfflineCacheStorage @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private val cacheRoot: File
        get() = File(context.cacheDir, "offline_cache").apply { if (!exists()) mkdirs() }

    fun saveRepos(key: String, repos: List<GitHubRepo>) {
        runCatching {
            val dtos = repos.map {
                CachedRepoDto(
                    id = it.id,
                    name = it.name,
                    fullName = it.fullName,
                    ownerLogin = it.ownerLogin,
                    description = it.description,
                    isPrivate = it.isPrivate,
                    isFork = it.isFork,
                    isArchived = it.isArchived,
                    defaultBranch = it.defaultBranch,
                    language = it.language,
                    stargazersCount = it.stargazersCount,
                    updatedAt = it.updatedAt,
                    htmlUrl = it.htmlUrl
                )
            }
            File(cacheRoot, "${safeKey(key)}.json").writeText(json.encodeToString(dtos))
        }
    }

    fun loadRepos(key: String): List<GitHubRepo> {
        return runCatching {
            val file = File(cacheRoot, "${safeKey(key)}.json")
            if (!file.exists()) return emptyList()
            json.decodeFromString<List<CachedRepoDto>>(file.readText()).map {
                GitHubRepo(
                    id = it.id,
                    name = it.name,
                    fullName = it.fullName,
                    ownerLogin = it.ownerLogin,
                    description = it.description,
                    isPrivate = it.isPrivate,
                    isFork = it.isFork,
                    isArchived = it.isArchived,
                    defaultBranch = it.defaultBranch,
                    language = it.language,
                    stargazersCount = it.stargazersCount,
                    updatedAt = it.updatedAt,
                    htmlUrl = it.htmlUrl
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveReadme(owner: String, repo: String, branch: String, markdown: String) {
        runCatching {
            File(cacheRoot, "readme_${safeKey("${owner}_${repo}_${branch}")}.md").writeText(markdown)
        }
    }

    fun loadReadme(owner: String, repo: String, branch: String): String? {
        return runCatching {
            val file = File(cacheRoot, "readme_${safeKey("${owner}_${repo}_${branch}")}.md")
            if (file.exists()) file.readText() else null
        }.getOrNull()
    }

    private fun safeKey(raw: String): String = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
