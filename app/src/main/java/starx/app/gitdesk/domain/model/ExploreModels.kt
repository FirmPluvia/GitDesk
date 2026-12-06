package starx.app.gitdesk.domain.model

enum class ExploreSearchType(val label: String) {
    REPOS("仓库"),
    TRENDING("热门趋势"),
    USERS("用户"),
    CODE("代码")
}

enum class TrendingRange(val label: String, val days: Long) {
    DAILY("今日", 1),
    WEEKLY("本周", 7),
    MONTHLY("本月", 30)
}

enum class ExploreSortOrder(val label: String, val apiSort: String) {
    STARS("最多 Star", "stars"),
    UPDATED("最近更新", "updated"),
    FORKS("最多 Fork", "forks")
}

data class ExploreUserItem(
    val id: Long,
    val login: String,
    val avatarUrl: String?,
    val type: String,
    val htmlUrl: String
)

data class ExploreCodeItem(
    val name: String,
    val path: String,
    val sha: String,
    val htmlUrl: String,
    val repo: GitHubRepo
)
