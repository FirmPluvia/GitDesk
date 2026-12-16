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
enum class LiquidGlassMode(val label: String) {
    OFF("关闭"),
    FROSTED("轻量磨砂"),
    LIQUID("液态玻璃")
}

@Serializable
enum class LiquidGlassStyle(val label: String) {
    CRYSTAL("通透晶莹"),
    BALANCED("均衡标准"),
    HIGH_CONTRAST("高对比护眼")
}

@Serializable
enum class ReleaseApkBehavior(val label: String, val description: String) {
    DOWNLOAD_AND_INSTALL("下载并自动调起安装", "下载完成后自动调用默认安装器（支持第三方安装器及退回策略）"),
    DOWNLOAD_ONLY("仅下载到指定目录", "不自动调起安装，直接保存至自定义下载目录"),
    OPEN_IN_BROWSER("使用浏览器下载", "将链接（开启加速时自动附带代理前缀）交给系统浏览器下载")
}

@Serializable
enum class ReposTopBarActionId(val labelZh: String, val labelEn: String) {
    COMMAND_PALETTE("快捷命令面板", "Command Palette"),
    DASHBOARD("个人工作台", "My Dashboard"),
    NOTIFICATIONS("通知中心", "Notifications"),
    ORGANIZATIONS("我的组织", "Organizations"),
    CREATE_REPO("新建仓库", "New Repository"),
    REFRESH("刷新", "Refresh");

    companion object {
        const val MAX_VISIBLE_COUNT = 5
        val DEFAULT_ORDER: List<ReposTopBarActionId> = listOf(
            COMMAND_PALETTE,
            DASHBOARD,
            NOTIFICATIONS,
            CREATE_REPO,
            REFRESH,
            ORGANIZATIONS
        )
        val DEFAULT_HIDDEN: Set<ReposTopBarActionId> = setOf(ORGANIZATIONS)
    }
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
    COMMITS("Commits"),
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
    val allowSheetSwipeToDismiss: Boolean = false,
    val enablePredictiveBack: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val fullChineseTerms: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeStyle: ThemeStyle = ThemeStyle.MIUIX,
    val dynamicColor: Boolean = true,
    val liquidGlassMode: LiquidGlassMode = LiquidGlassMode.LIQUID,
    val liquidGlassStyle: LiquidGlassStyle = LiquidGlassStyle.BALANCED,
    val codeFontSizeSp: Int = 13,
    val codeSoftWrap: Boolean = false,
    val defaultSyncStrategyName: String = SyncStrategy.MERGE_UPDATE.name,
    val downloadDirUri: String = "",
    val downloadDirDisplayName: String = "Download/GitDesk",
    val releaseApkBehavior: ReleaseApkBehavior = ReleaseApkBehavior.DOWNLOAD_AND_INSTALL,
    val enableDownloadProxy: Boolean = false,
    val enableApiProxy: Boolean = false,
    val downloadProxyBaseUrl: String = "https://gh.dpik.top/",
    val enableBackgroundNotifications: Boolean = false,
    val backgroundCheckIntervalMinutes: Int = 30,
    val notifyUnreadInbox: Boolean = true,
    val notifyActionsOnlyFailures: Boolean = false,
    val reposTopBarActionOrder: List<ReposTopBarActionId> = ReposTopBarActionId.DEFAULT_ORDER,
    val hiddenReposTopBarActions: Set<ReposTopBarActionId> = ReposTopBarActionId.DEFAULT_HIDDEN
) {
    fun visibleReposTopBarActions(): List<ReposTopBarActionId> {
        return reposTopBarActionOrder
            .distinct()
            .filter { it !in hiddenReposTopBarActions }
            .take(ReposTopBarActionId.MAX_VISIBLE_COUNT)
    }
}
