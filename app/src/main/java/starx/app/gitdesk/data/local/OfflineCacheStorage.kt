package starx.app.gitdesk.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import starx.app.gitdesk.domain.model.GitHubNotification
import starx.app.gitdesk.domain.model.GitHubRepo
import starx.app.gitdesk.domain.model.RepoFileContent
import starx.app.gitdesk.domain.model.RepoTreeItem
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class CachedTreeItemDto(
    val name: String,
    val path: String,
    val sha: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

@Serializable
private data class CachedFileContentDto(
    val name: String,
    val path: String,
    val sha: String,
    val sizeBytes: Long,
    val textContent: String? = null,
    val isBinaryOrTooLarge: Boolean = false,
    val downloadUrl: String? = null,
    val isImage: Boolean = false
)

@Serializable
private data class CachedNotificationDto(
    val id: String,
    val unread: Boolean,
    val reason: String,
    val updatedAt: String,
    val subjectTitle: String,
    val subjectType: String,
    val subjectUrl: String? = null,
    val repo: CachedRepoDto
)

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

    fun saveDirectoryEntries(
        owner: String,
        repo: String,
        branch: String,
        path: String,
        entries: List<RepoTreeItem>
    ) {
        runCatching {
            val dtos = entries.map {
                CachedTreeItemDto(it.name, it.path, it.sha, it.sizeBytes, it.isDirectory)
            }
            val key = safeKey("tree_${owner}_${repo}_${branch}_${path.ifBlank { "root" }}")
            File(cacheRoot, "$key.json").writeText(json.encodeToString(dtos))
        }
    }

    fun loadDirectoryEntries(
        owner: String,
        repo: String,
        branch: String,
        path: String
    ): List<RepoTreeItem> {
        return runCatching {
            val key = safeKey("tree_${owner}_${repo}_${branch}_${path.ifBlank { "root" }}")
            val file = File(cacheRoot, "$key.json")
            if (!file.exists()) return emptyList()
            json.decodeFromString<List<CachedTreeItemDto>>(file.readText()).map {
                RepoTreeItem(it.name, it.path, it.sha, it.sizeBytes, it.isDirectory)
            }
        }.getOrDefault(emptyList())
    }

    fun saveFileContent(
        owner: String,
        repo: String,
        branch: String,
        content: RepoFileContent
    ) {
        runCatching {
            if (content.isBinaryOrTooLarge) return@runCatching
            val dto = CachedFileContentDto(
                name = content.name,
                path = content.path,
                sha = content.sha,
                sizeBytes = content.sizeBytes,
                textContent = content.textContent,
                isBinaryOrTooLarge = content.isBinaryOrTooLarge,
                downloadUrl = content.downloadUrl,
                isImage = content.isImage
            )
            val key = safeKey("file_${owner}_${repo}_${branch}_${content.path}")
            File(cacheRoot, "$key.json").writeText(json.encodeToString(dto))
        }
    }

    fun loadFileContent(
        owner: String,
        repo: String,
        branch: String,
        path: String
    ): RepoFileContent? {
        return runCatching {
            val key = safeKey("file_${owner}_${repo}_${branch}_$path")
            val file = File(cacheRoot, "$key.json")
            if (!file.exists()) return null
            val dto = json.decodeFromString<CachedFileContentDto>(file.readText())
            RepoFileContent(
                name = dto.name,
                path = dto.path,
                sha = dto.sha,
                sizeBytes = dto.sizeBytes,
                textContent = dto.textContent,
                isBinaryOrTooLarge = dto.isBinaryOrTooLarge,
                downloadUrl = dto.downloadUrl,
                isImage = dto.isImage
            )
        }.getOrNull()
    }

    fun saveNotifications(accountKey: String, includeRead: Boolean, items: List<GitHubNotification>) {
        runCatching {
            val dtos = items.map { n ->
                CachedNotificationDto(
                    id = n.id,
                    unread = n.unread,
                    reason = n.reason,
                    updatedAt = n.updatedAt,
                    subjectTitle = n.subjectTitle,
                    subjectType = n.subjectType,
                    subjectUrl = n.subjectUrl,
                    repo = CachedRepoDto(
                        id = n.repo.id,
                        name = n.repo.name,
                        fullName = n.repo.fullName,
                        ownerLogin = n.repo.ownerLogin,
                        description = n.repo.description,
                        isPrivate = n.repo.isPrivate,
                        isFork = n.repo.isFork,
                        isArchived = n.repo.isArchived,
                        defaultBranch = n.repo.defaultBranch,
                        language = n.repo.language,
                        stargazersCount = n.repo.stargazersCount,
                        updatedAt = n.repo.updatedAt,
                        htmlUrl = n.repo.htmlUrl
                    )
                )
            }
            val key = safeKey("notif_${accountKey}_${if (includeRead) "all" else "unread"}")
            File(cacheRoot, "$key.json").writeText(json.encodeToString(dtos))
        }
    }

    fun loadNotifications(accountKey: String, includeRead: Boolean): List<GitHubNotification> {
        return runCatching {
            val key = safeKey("notif_${accountKey}_${if (includeRead) "all" else "unread"}")
            val file = File(cacheRoot, "$key.json")
            if (!file.exists()) return emptyList()
            json.decodeFromString<List<CachedNotificationDto>>(file.readText()).map { dto ->
                GitHubNotification(
                    id = dto.id,
                    unread = dto.unread,
                    reason = dto.reason,
                    updatedAt = dto.updatedAt,
                    subjectTitle = dto.subjectTitle,
                    subjectType = dto.subjectType,
                    subjectUrl = dto.subjectUrl,
                    repo = GitHubRepo(
                        id = dto.repo.id,
                        name = dto.repo.name,
                        fullName = dto.repo.fullName,
                        ownerLogin = dto.repo.ownerLogin,
                        description = dto.repo.description,
                        isPrivate = dto.repo.isPrivate,
                        isFork = dto.repo.isFork,
                        isArchived = dto.repo.isArchived,
                        defaultBranch = dto.repo.defaultBranch,
                        language = dto.repo.language,
                        stargazersCount = dto.repo.stargazersCount,
                        updatedAt = dto.repo.updatedAt,
                        htmlUrl = dto.repo.htmlUrl
                    )
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadPinnedRepoIds(): Set<Long> {
        return runCatching {
            val file = File(cacheRoot, "pinned_repo_ids.json")
            if (!file.exists()) return emptySet()
            json.decodeFromString<List<Long>>(file.readText()).toSet()
        }.getOrDefault(emptySet())
    }

    fun savePinnedRepoIds(ids: Set<Long>) {
        runCatching {
            File(cacheRoot, "pinned_repo_ids.json").writeText(json.encodeToString(ids.toList()))
        }
    }

    fun getReposCacheTimestamp(key: String): Long? {
        val file = File(cacheRoot, "repos_${safeKey(key)}.json")
        return if (file.exists() && file.length() > 0L) file.lastModified() else null
    }

    fun getCacheSizeBytes(): Long {
        return cacheRoot.listFiles()
            ?.filter { it.isFile && it.name != "pinned_repos.json" }
            ?.sumOf { it.length() } ?: 0L
    }

    fun getCachedFileCount(): Int {
        return cacheRoot.listFiles()
            ?.count { it.isFile && it.name != "pinned_repos.json" } ?: 0
    }

    fun clearOfflineCache() {
        runCatching {
            cacheRoot.listFiles()
                ?.filter { it.isFile && it.name != "pinned_repos.json" }
                ?.forEach { it.delete() }
        }
    }

    private fun safeKey(raw: String): String = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
