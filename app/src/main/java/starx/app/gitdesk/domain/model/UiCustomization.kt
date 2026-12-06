package starx.app.gitdesk.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色模式"),
    DARK("深色模式")
}

@Serializable
enum class AppLanguage(val label: String) {
    SYSTEM("跟随系统 / System"),
    ZH("简体中文"),
    EN("English")
}

@Serializable
enum class ThemeStyle(val label: String) {
    MATERIAL("Material 3"),
    MIUIX("Miuix 风格")
}

@Serializable
enum class BottomTabId(val label: String) {
    REPOS("仓库"),
    EXPLORE("探索"),
    PUSH("推送"),
    SETTINGS("设置")
}

@Serializable
enum class RepoTabId(val label: String) {
    OVERVIEW("概览"),
    COMMITS("提交"),
    ISSUES("Issues"),
    PULL_REQUESTS("PR"),
    ACTIONS("Actions"),
    RELEASES("Releases")
}

@Serializable
enum class OverviewItemId(val title: String, val subtitle: String) {
    CODE("浏览与编辑代码", "查看目录树、代码高亮与在线提交"),
    COMMITS("提交历史 (Commits)", "查看当前分支最近提交"),
    ISSUES("Issues", "查看、新建与评论议题"),
    PULL_REQUESTS("Pull Requests", "查看变更统计与合并 PR"),
    ACTIONS("Actions (CI/CD)", "查看运行状态、Jobs、重跑与手动触发"),
    RELEASES("Releases", "查看发版日志与 APK/构建产物下载")
}

@Serializable
data class UiCustomizationConfig(
    val bottomTabOrder: List<BottomTabId> = BottomTabId.entries,
    val startTab: BottomTabId = BottomTabId.REPOS,
    val repoTabOrder: List<RepoTabId> = RepoTabId.entries,
    val hiddenRepoTabs: Set<RepoTabId> = emptySet(),
    val overviewItemOrder: List<OverviewItemId> = OverviewItemId.entries,
    val hiddenOverviewItems: Set<OverviewItemId> = emptySet(),
    val showReadmeInOverview: Boolean = true,
    val enableBottomBarSwipe: Boolean = true,
    val enableRepoTopBarSwipe: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val fullChineseTerms: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: ThemeStyle = ThemeStyle.MATERIAL,
    val dynamicColor: Boolean = true,
    val codeFontSizeSp: Int = 13,
    val defaultSyncStrategyName: String = SyncStrategy.MERGE_UPDATE.name
)
