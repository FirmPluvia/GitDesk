package starx.app.gitdesk.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import starx.app.gitdesk.domain.model.GitHubRepo
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class BookmarkedRepoDto(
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
) {
    fun toDomain(): GitHubRepo = GitHubRepo(
        id = id,
        name = name,
        fullName = fullName,
        ownerLogin = ownerLogin,
        description = description,
        isPrivate = isPrivate,
        isFork = isFork,
        isArchived = isArchived,
        defaultBranch = defaultBranch,
        language = language,
        stargazersCount = stargazersCount,
        updatedAt = updatedAt,
        htmlUrl = htmlUrl.ifBlank { "https://github.com/$fullName" }
    )

    companion object {
        fun fromDomain(repo: GitHubRepo): BookmarkedRepoDto = BookmarkedRepoDto(
            id = repo.id,
            name = repo.name,
            fullName = repo.fullName,
            ownerLogin = repo.ownerLogin,
            description = repo.description,
            isPrivate = repo.isPrivate,
            isFork = repo.isFork,
            isArchived = repo.isArchived,
            defaultBranch = repo.defaultBranch,
            language = repo.language,
            stargazersCount = repo.stargazersCount,
            updatedAt = repo.updatedAt,
            htmlUrl = repo.htmlUrl
        )
    }
}

@Singleton
class LocalBookmarkStorage @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _bookmarks = MutableStateFlow(loadBookmarks())
    val bookmarks: StateFlow<List<GitHubRepo>> = _bookmarks.asStateFlow()

    fun isBookmarked(fullName: String): Boolean {
        return _bookmarks.value.any { it.fullName.equals(fullName, ignoreCase = true) }
    }

    fun toggleBookmark(repo: GitHubRepo): Boolean {
        val current = _bookmarks.value
        val exists = current.any { it.fullName.equals(repo.fullName, ignoreCase = true) }
        val next = if (exists) {
            current.filterNot { it.fullName.equals(repo.fullName, ignoreCase = true) }
        } else {
            (listOf(repo) + current).take(MAX_BOOKMARKS)
        }
        persist(next)
        return !exists
    }

    fun removeBookmark(fullName: String) {
        persist(_bookmarks.value.filterNot { it.fullName.equals(fullName, ignoreCase = true) })
    }

    fun clearAll() {
        persist(emptyList())
    }

    private fun persist(list: List<GitHubRepo>) {
        _bookmarks.value = list
        runCatching {
            val dtos = list.map { BookmarkedRepoDto.fromDomain(it) }
            prefs.edit().putString(KEY_BOOKMARKS, json.encodeToString(dtos)).apply()
        }
    }

    private fun loadBookmarks(): List<GitHubRepo> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<BookmarkedRepoDto>>(raw).map { it.toDomain() }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "gitdesk_local_bookmarks"
        private const val KEY_BOOKMARKS = "bookmarks_v1"
        private const val MAX_BOOKMARKS = 100
    }
}
