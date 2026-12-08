package starx.app.gitdesk.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import starx.app.gitdesk.domain.model.AppLanguage
import starx.app.gitdesk.domain.model.BottomTabId
import starx.app.gitdesk.domain.model.OverviewItemId
import starx.app.gitdesk.domain.model.RepoFilter
import starx.app.gitdesk.domain.model.RepoListScope
import starx.app.gitdesk.domain.model.RepoTabId

@Immutable
class AppStrings(
    val entries: Map<String, String>,
    val isChinese: Boolean = true
) {
    operator fun get(key: String): String = entries[key] ?: key

    fun t(zh: String): String = if (isChinese) zh else (zhToEnTranslations[zh] ?: zh)

    fun t(zh: String, en: String): String = if (isChinese) zh else en

    // Terms
    val termActions get() = get("term.actions")
    val termIssues get() = get("term.issues")
    val termPr get() = get("term.pr")
    val termPrFull get() = get("term.pr_full")
    val termCommits get() = get("term.commits")
    val termReleases get() = get("term.releases")
    val termSecrets get() = get("term.secrets")
    val termVariables get() = get("term.variables")
    val termFork get() = get("term.fork")
    val termForks get() = get("term.forks")
    val termStar get() = get("term.star")
    val termStargazers get() = get("term.stargazers")
    val termGists get() = get("term.gists")
    val termContributors get() = get("term.contributors")
    val termOverview get() = get("term.overview")

    // Bottom tabs
    fun bottomTabLabel(tab: BottomTabId): String = when (tab) {
        BottomTabId.REPOS -> get("tab.repos")
        BottomTabId.EXPLORE -> get("tab.explore")
        BottomTabId.PUSH -> get("tab.push")
        BottomTabId.SETTINGS -> get("tab.settings")
    }

    fun repoTabLabel(tab: RepoTabId): String = when (tab) {
        RepoTabId.OVERVIEW -> termOverview
        RepoTabId.COMMITS -> termCommits
        RepoTabId.ISSUES -> termIssues
        RepoTabId.PULL_REQUESTS -> termPr
        RepoTabId.ACTIONS -> termActions
        RepoTabId.RELEASES -> termReleases
    }

    fun overviewItemTitle(item: OverviewItemId): String = when (item) {
        OverviewItemId.CODE -> get("repo.code_browse")
        OverviewItemId.COMMITS -> termCommits
        OverviewItemId.ISSUES -> termIssues
        OverviewItemId.PULL_REQUESTS -> termPrFull
        OverviewItemId.ACTIONS -> termActions
        OverviewItemId.RELEASES -> termReleases
    }

    fun overviewItemSubtitle(item: OverviewItemId): String = when (item) {
        OverviewItemId.CODE -> get("repo.code_browse_sub")
        OverviewItemId.COMMITS -> get("repo.commits_sub")
        OverviewItemId.ISSUES -> get("repo.issues_sub")
        OverviewItemId.PULL_REQUESTS -> get("repo.pr_sub")
        OverviewItemId.ACTIONS -> get("repo.actions_sub")
        OverviewItemId.RELEASES -> get("repo.releases_sub")
    }

    fun repoScopeLabel(scope: RepoListScope): String = when (scope) {
        RepoListScope.MY_REPOS -> get("repos.my_repos")
        RepoListScope.STARRED -> get("repos.starred")
    }

    fun repoFilterLabel(filter: RepoFilter): String = when (filter) {
        RepoFilter.ALL -> get("repos.filter_all")
        RepoFilter.PRIVATE -> get("repos.filter_private")
        RepoFilter.PUBLIC -> get("repos.filter_public")
        RepoFilter.FORK -> termFork
    }
}

val LocalStrings = staticCompositionLocalOf {
    I18nCatalog.resolve(AppLanguage.ZH, fullChineseTerms = false, customOverrides = emptyMap(), systemIsChinese = true)
}

object I18nCatalog {

    @Volatile
    var currentIsChinese: Boolean = true
        private set

    fun t(zh: String): String = if (currentIsChinese) zh else (zhToEnTranslations[zh] ?: zh)

    fun t(zh: String, en: String): String = if (currentIsChinese) zh else en

    val termKeys: List<String> = listOf(
        "term.actions",
        "term.issues",
        "term.pr",
        "term.pr_full",
        "term.commits",
        "term.releases",
        "term.secrets",
        "term.variables",
        "term.fork",
        "term.forks",
        "term.star",
        "term.stargazers",
        "term.gists",
        "term.contributors",
        "term.overview"
    )

    private val zhBase: Map<String, String> = mapOf(
        // Terms (Developer default: keep Git/GitHub English terms)
        "term.actions" to "Actions",
        "term.issues" to "Issues",
        "term.pr" to "PR",
        "term.pr_full" to "Pull Requests",
        "term.commits" to "Commits",
        "term.releases" to "Releases",
        "term.secrets" to "Secrets",
        "term.variables" to "Variables",
        "term.fork" to "Fork",
        "term.forks" to "Forks",
        "term.star" to "Star",
        "term.stargazers" to "Stargazers",
        "term.gists" to "Gists",
        "term.contributors" to "贡献者",
        "term.overview" to "概览",
        "term.compare" to "Compare",
        "term.discussions" to "讨论区",
        "repo.ask_ai" to "问 AI",
        "repo.ask_ai_title" to "问 AI · 仓库问答",
        "term.webhooks" to "Webhooks",
        "term.diff" to "Diff",

        // Bottom tabs
        "tab.repos" to "仓库",
        "tab.explore" to "探索",
        "tab.push" to "推送",
        "tab.settings" to "设置",

        // Repos screen
        "repos.title" to "GitHub 仓库",
        "repos.my_repos" to "我的仓库",
        "repos.starred" to "我 Star 的",
        "repos.search_hint" to "搜索仓库名称或简介…",
        "repos.empty" to "暂无匹配的仓库",
        "repos.filter_all" to "全部",
        "repos.filter_private" to "私有",
        "repos.filter_public" to "公开",
        "repos.load_more" to "加载更多仓库",
        "repos.loading_more" to "正在加载更多…",

        // Repo detail
        "repo.manage_secrets_vars" to "管理仓库 Secrets & Variables",
        "repo.branch_tag" to "分支/标签",
        "repo.sync_fork" to "同步上游",
        "repo.community" to "社区",
        "repo.source_zip" to "源码 ZIP",
        "repo.new_pr" to "新建 PR",
        "repo.new_issue" to "新建",
        "repo.new_release" to "新建 Release",
        "repo.code_browse" to "浏览与编辑代码",
        "repo.code_browse_sub" to "查看目录树、代码高亮与在线提交",
        "repo.commits_sub" to "查看当前分支最近提交与 Diff",
        "repo.issues_sub" to "查看、新建与评论议题",
        "repo.pr_sub" to "查看变更统计、代码审查与合并 PR",
        "repo.actions_sub" to "查看运行状态、日志、产物与手动触发",
        "repo.releases_sub" to "查看发版日志、上传附件与 APK 安装",

        // Explore
        "explore.title" to "探索 GitHub",
        "explore.search_repos_hint" to "搜索公开仓库…",
        "explore.search_users_hint" to "搜索 GitHub 用户或组织…",
        "explore.search_code_hint" to "搜索在线公开代码片段…",
        "explore.type_repos" to "仓库",
        "explore.type_users" to "用户",
        "explore.type_code" to "代码",
        "explore.view_profile" to "查看主页",
        "explore.load_more" to "加载更多结果",

        // Push
        "push.title" to "发布与同步",
        "push.tasks_title" to "推送任务",
        "push.target_title" to "配置目标仓库",
        "push.picker_mode" to "选择文件方式",
        "push.choose_folder" to "选择本地文件夹 (SAF)",
        "push.choose_archive" to "选择压缩包 (.zip / .tar.gz / .7z)",
        "push.open_builtin_browser" to "打开内置文件管理器（支持多选）",
        "push.next_step" to "下一步：选择目标仓库与同步策略",

        // Settings
        "settings.title" to "设置",
        "settings.section_account" to "GitHub 账号",
        "settings.add_account" to "添加或切换 GitHub 账号",
        "settings.profile_title" to "个人资料与账号权限",
        "settings.profile_sub" to "查看/编辑昵称、简介、公司、地区、博客、头像入口与完整 Token 权限",
        "settings.gists_title" to "我的 Gists",
        "settings.gists_sub" to "查看、新建、编辑与删除公开或私密 Gist 代码片段",
        "settings.section_ui" to "界面与交互自定义",
        "settings.custom_ui_title" to "界面与布局自定义",
        "settings.language_title" to "语言与翻译配置",
        "settings.language_sub" to "中英双语、全量中文术语开关与自定义 JSON 翻译导入/导出",
        "settings.section_secrets" to "签名与密钥管理",
        "settings.secret_templates_title" to "Secrets 模板",
        "settings.section_sync" to "默认推送同步策略",
        "settings.section_file" to "文件选择",
        "settings.cache_title" to "临时解压与工作区缓存",
        "settings.clear_cache" to "清理",
        "settings.section_about" to "关于",
        "settings.about_title" to "关于 GitDesk",
        "settings.download_title" to "下载与加速设置",
        "settings.section_notifications" to "通知与系统集成",
        "settings.bg_notify_title" to "后台通知与 Actions 提醒",
        "orgs.title" to "我的 Organizations",
        "repo.manage_access_webhooks" to "管理协作者与 Webhooks",

        // Code browser & logs & table
        "code.soft_wrap" to "自动换行",
        "code.copy" to "复制代码",
        "code.rename_move" to "重命名 / 移动",
        "code.history" to "提交历史",
        "code.delete" to "删除文件",
        "code.more_actions" to "更多操作",
        "code.find_in_file" to "文件内查找",
        "code.edit" to "编辑代码",
        "code.preview" to "切换只读预览",
        "code.commit_changes" to "提交更改",
        "log.all" to "全部日志",
        "log.errors_warnings" to "仅错误 / 警告",
        "log.filter_hint" to "过滤日志关键词（如 error / warning）…",
        "log.empty" to "无匹配日志行",
        "log.copy" to "复制日志",
        "table.fullscreen_search" to "全屏/搜索",
        "table.viewer_title" to "表格浏览",
        "table.search_hint" to "在表格中搜索关键词…",
        "table.empty" to "未找到匹配的表格行",
        "common.close" to "关闭",
        "common.clear" to "清除",
        "common.label_filter" to "标签",
        "common.category_filter" to "分类",
        "common.refresh" to "刷新",
        "common.cancel" to "取消",
        "common.delete" to "删除",
        "common.loading" to "加载中…",
        "commits.title" to "提交记录",
        "commits.load_more" to "加载更多提交",
        "pr.load_more" to "加载更多 PR",
        "actions.workflows" to "工作流",
        "actions.view_all" to "查看全部",
        "actions.view_all_workflows" to "查看全部工作流",
        "actions.all_workflows" to "全部工作流",
        "actions.search_workflows" to "搜索工作流名称或路径",
        "actions.run" to "运行",
        "actions.recent_runs" to "最近运行记录",
        "actions.search_runs" to "搜索工作流名称、分支或触发者",
        "actions.filter_all" to "全部",
        "actions.filter_running" to "进行中",
        "actions.filter_success" to "成功",
        "actions.filter_failed" to "失败",
        "actions.load_more_runs" to "加载更多运行记录",
        "actions.no_runs" to "暂无 Actions 运行记录",
        "actions.no_matching_runs" to "当前分类下暂无运行记录",
        "actions.share_log" to "分享/导出日志",
        "releases.title" to "版本发布",
        "releases.one_click" to "一键发版",
        "releases.load_more" to "加载更多 Release",
        "releases.delete_title" to "删除 Release",
        "releases.also_delete_tag" to "同时删除 Tag",
        "wizard.title" to "一键发版向导",
        "wizard.auto_tag" to "自动创建并推送 Tag",
        "wizard.track_actions" to "打标签后自动追踪 Actions 构建并准备 APK 直装",
        "wizard.prerelease" to "设为预览发布 (Pre-release)",
        "wizard.ai_notes" to "AI 自动生成 Release Notes",
        "wizard.start" to "一键启动发版流程",
        "disc.new" to "发起新讨论",
        "disc.search_hint" to "搜索讨论标题、内容或作者",
        "disc.all" to "全部",
        "disc.load_more" to "加载更多讨论",
        "disc.answered" to "已解决",
        "disc.closed" to "已关闭",
        "disc.mark_answer" to "采纳为答案",
        "disc.unmark_answer" to "取消采纳",
        "disc.reply" to "回复",
        "disc.send_reply" to "发表回复",
        "disc.close" to "关闭讨论",
        "disc.reopen" to "重新打开",
        "code.new_folder" to "新建文件夹",
        "code.new_folder_title" to "在当前目录新建文件夹",
        "code.new_folder_hint" to "文件夹名（如 docs/assets）",
        "code.create_commit" to "创建并提交",
        "common.save" to "保存",
        "common.copy" to "复制",
        "common.edit" to "编辑",
        "common.download" to "下载",
        "common.downloading" to "下载中…",
        "common.branch" to "分支",
        "common.status" to "状态",
        "common.back_list" to "返回列表",
        "common.open_browser" to "浏览器查看",
        "overview.insights" to "洞察",
        "overview.ai_summary" to "AI 摘要",
        "overview.ai_translate" to "AI 翻译",
        "overview.no_readme" to "该仓库暂无 README 文件",
        "commits.empty" to "暂无提交记录",
        "issues.empty" to "暂无 Issue",
        "issues.close" to "关闭 Issue",
        "issues.reopen" to "重新打开 Issue",
        "pr.empty" to "暂无 Pull Requests",
        "pr.close" to "关闭 PR",
        "pr.reopen" to "重新打开 PR",
        "actions.rerun" to "重新运行 (Re-run)",
        "actions.cancel_run" to "取消运行",
        "actions.artifacts" to "构建产物",
        "actions.expired" to "已过期",
        "actions.full_log" to "全文日志",
        "actions.annotations" to "错误注解 (Annotations)",
        "actions.error_excerpt" to "失败日志摘录",
        "actions.dispatch_title" to "触发工作流",
        "releases.empty" to "暂无 Release 发版",
        "releases.upload_asset" to "上传附件",
        "releases.edit" to "编辑 Release",
        "releases.delete" to "删除 Release",
        "releases.download_asset" to "下载附件",
        "releases.install_apk" to "下载并安装 APK",
        "releases.download_apk" to "下载 APK",
        "releases.download_browser" to "浏览器下载",
        "releases.delete_asset_title" to "删除 Release 附件",
        "releases.delete_asset_confirm" to "确认删除附件",
        "releases.delete_confirm" to "确认删除 Release",
        "releases.tag_hint" to "Tag 标签 (如 v1.4.0)",
        "releases.title_hint" to "发布标题",
        "releases.body_hint" to "更新说明 (支持 Markdown)",
        "releases.prerelease_label" to "标记为预发布 (Pre-release)",
        "releases.delete_this" to "删除此 Release",
        "wizard.detected_file" to "已自动识别版本文件",
        "wizard.current_version" to "当前版本",
        "wizard.no_version_file" to "未检测到 app/build.gradle.kts 或 package.json",
        "wizard.no_version_file_sub" to "将直接基于当前分支最新提交创建 Tag 并触发 CI 构建。",
        "wizard.target_version" to "目标版本号",
        "wizard.ai_generating" to "AI 正在整理 Release Notes…",
        "wizard.ai_result_title" to "AI 生成的更新日志",
        "wizard.running" to "执行中…",
        "wizard.logs_title" to "执行进度日志",
        "wizard.apk_ready" to "发现可用 APK 产物",
        "wizard.install_apk" to "下载并安装 APK",
        "wizard.downloading_apk" to "正在下载 APK…",
        "disc.empty" to "该仓库暂无 Discussions（或未开启讨论区）",
        "disc.no_match" to "没有匹配的讨论内容",
        "disc.replies_count" to "条回复",
        "disc.no_comments" to "暂无回复，快来发表第一条评论吧",
        "disc.accepted_answer" to "已采纳答案",
        "disc.replying_to" to "正在回复",
        "disc.reply_hint" to "发表回复（支持 Markdown）",
        "disc.is_closed_btn" to "讨论已关闭",
        "disc.sending" to "发送中…",
        "disc.send_nested" to "发送楼中楼回复",
        "disc.pick_category" to "选择分类",
        "disc.title_hint" to "讨论标题",
        "disc.body_hint" to "讨论内容（支持 Markdown）",
        "disc.publish" to "发布",
        "disc.publishing" to "发布中…"
    )

    private val zhFullTermsOverlay: Map<String, String> = mapOf(
        "term.actions" to "工作流",
        "term.issues" to "议题",
        "term.pr" to "拉取请求",
        "term.pr_full" to "拉取请求",
        "term.commits" to "提交历史",
        "term.releases" to "发行版",
        "term.secrets" to "密钥",
        "term.variables" to "环境变量",
        "term.fork" to "复刻",
        "term.forks" to "复刻列表",
        "term.star" to "星标",
        "term.stargazers" to "星标用户",
        "term.gists" to "代码片段",
        "term.contributors" to "贡献者",
        "term.overview" to "概览",
        "repos.starred" to "我的星标",
        "repo.manage_secrets_vars" to "管理仓库密钥与环境变量",
        "repo.new_pr" to "新建拉取请求",
        "repo.new_release" to "新建发行版",
        "repo.commits_sub" to "查看当前分支最近提交与差异对比",
        "repo.pr_sub" to "查看变更统计、代码审查与合并请求",
        "settings.gists_title" to "我的代码片段",
        "settings.gists_sub" to "查看、新建、编辑与删除公开或私密代码片段",
        "settings.secret_templates_title" to "签名密钥模板",
        "term.compare" to "分支对比",
        "term.discussions" to "讨论区",
        "repo.ask_ai" to "问 AI",
        "repo.ask_ai_title" to "问 AI · 仓库问答",
        "term.webhooks" to "网络钩子",
        "term.diff" to "差异",
        "settings.bg_notify_title" to "后台通知与构建状态提醒",
        "orgs.title" to "我的组织",
        "repo.manage_access_webhooks" to "管理协作者与网络钩子"
    )

    private val enBase: Map<String, String> = mapOf(
        // Terms
        "term.actions" to "Actions",
        "term.issues" to "Issues",
        "term.pr" to "PRs",
        "term.pr_full" to "Pull Requests",
        "term.commits" to "Commits",
        "term.releases" to "Releases",
        "term.secrets" to "Secrets",
        "term.variables" to "Variables",
        "term.fork" to "Fork",
        "term.forks" to "Forks",
        "term.star" to "Star",
        "term.stargazers" to "Stargazers",
        "term.gists" to "Gists",
        "term.contributors" to "Contributors",
        "term.overview" to "Overview",
        "term.compare" to "Compare",
        "term.discussions" to "Discussions",
        "repo.ask_ai" to "Ask AI",
        "repo.ask_ai_title" to "Ask AI · Repo Q&A",
        "term.webhooks" to "Webhooks",
        "term.diff" to "Diff",

        // Bottom tabs
        "tab.repos" to "Repos",
        "tab.explore" to "Explore",
        "tab.push" to "Push",
        "tab.settings" to "Settings",

        // Repos screen
        "repos.title" to "Repositories",
        "repos.my_repos" to "My Repos",
        "repos.starred" to "Starred",
        "repos.search_hint" to "Search repositories…",
        "repos.empty" to "No matching repositories",
        "repos.filter_all" to "All",
        "repos.filter_private" to "Private",
        "repos.filter_public" to "Public",
        "repos.load_more" to "Load more repositories",
        "repos.loading_more" to "Loading more…",

        // Repo detail
        "repo.manage_secrets_vars" to "Manage Secrets & Variables",
        "repo.branch_tag" to "Branches/Tags",
        "repo.sync_fork" to "Sync Fork",
        "repo.community" to "Community",
        "repo.source_zip" to "Source ZIP",
        "repo.new_pr" to "New PR",
        "repo.new_issue" to "New",
        "repo.new_release" to "New Release",
        "repo.code_browse" to "Browse & Edit Code",
        "repo.code_browse_sub" to "Directory tree, syntax highlight & online commit",
        "repo.commits_sub" to "Recent commits & patch diffs",
        "repo.issues_sub" to "Browse, create, label & comment issues",
        "repo.pr_sub" to "Review files, submit reviews & merge PRs",
        "repo.actions_sub" to "Workflow runs, full logs, artifacts & dispatch",
        "repo.releases_sub" to "Release notes, asset upload & APK install",

        // Explore
        "explore.title" to "Explore GitHub",
        "explore.search_repos_hint" to "Search public repositories…",
        "explore.search_users_hint" to "Search users or organizations…",
        "explore.search_code_hint" to "Search public code…",
        "explore.type_repos" to "Repos",
        "explore.type_users" to "Users",
        "explore.type_code" to "Code",
        "explore.view_profile" to "Profile",
        "explore.load_more" to "Load more results",

        // Push
        "push.title" to "Publish & Sync",
        "push.tasks_title" to "Push Tasks",
        "push.target_title" to "Target Repository",
        "push.picker_mode" to "File Picker Mode",
        "push.choose_folder" to "Pick Local Folder (SAF)",
        "push.choose_archive" to "Pick Archive (.zip / .tar.gz / .7z)",
        "push.open_builtin_browser" to "Open Built-in File Browser (Multi-select)",
        "push.next_step" to "Next: Target Repo & Sync Strategy",

        // Settings
        "settings.title" to "Settings",
        "settings.section_account" to "GitHub Accounts",
        "settings.add_account" to "Add or Switch GitHub Account",
        "settings.profile_title" to "Profile & Token Scopes",
        "settings.profile_sub" to "Edit name, bio, company, location, blog & view scopes",
        "settings.gists_title" to "My Gists",
        "settings.gists_sub" to "View, create, edit & delete public or secret gists",
        "settings.section_ui" to "Appearance & Language",
        "settings.custom_ui_title" to "Layout & Theme Customization",
        "settings.language_title" to "Language & Translation",
        "settings.language_sub" to "Bilingual, Full Chinese terms toggle & custom JSON overrides",
        "settings.section_secrets" to "Signing & Secrets",
        "settings.secret_templates_title" to "Secrets Templates",
        "settings.section_sync" to "Default Sync Strategy",
        "settings.section_file" to "File Picker",
        "settings.cache_title" to "Staging & Workspace Cache",
        "settings.clear_cache" to "Clear",
        "settings.section_about" to "About",
        "settings.about_title" to "About GitDesk",
        "settings.download_title" to "Downloads & Proxy",
        "settings.section_notifications" to "Notifications & System",
        "settings.bg_notify_title" to "Background Notifications & CI Alerts",
        "orgs.title" to "Organizations",
        "repo.manage_access_webhooks" to "Collaborators & Webhooks",

        // Code browser & logs & table
        "code.soft_wrap" to "Soft Wrap",
        "code.copy" to "Copy Code",
        "code.rename_move" to "Rename / Move",
        "code.history" to "File History",
        "code.delete" to "Delete File",
        "code.more_actions" to "More Actions",
        "code.find_in_file" to "Find in File",
        "code.edit" to "Edit File",
        "code.preview" to "Read-only Preview",
        "code.commit_changes" to "Commit Changes",
        "log.all" to "All Logs",
        "log.errors_warnings" to "Errors / Warnings",
        "log.filter_hint" to "Filter log keywords (e.g. error / warning)…",
        "log.empty" to "No matching log lines",
        "log.copy" to "Copy Logs",
        "table.fullscreen_search" to "Full / Search",
        "table.viewer_title" to "Table Viewer",
        "table.search_hint" to "Search in table…",
        "table.empty" to "No matching rows",
        "common.close" to "Close",
        "common.clear" to "Clear",
        "common.label_filter" to "Label",
        "common.category_filter" to "Category",
        "common.refresh" to "Refresh",
        "common.cancel" to "Cancel",
        "common.delete" to "Delete",
        "common.loading" to "Loading…",
        "commits.title" to "Commits",
        "commits.load_more" to "Load more commits",
        "pr.load_more" to "Load more PRs",
        "actions.workflows" to "Workflows",
        "actions.view_all" to "View All",
        "actions.view_all_workflows" to "View all workflows",
        "actions.all_workflows" to "All Workflows",
        "actions.search_workflows" to "Search workflow name or path",
        "actions.run" to "Run",
        "actions.recent_runs" to "Recent Runs",
        "actions.search_runs" to "Search workflow, branch or actor",
        "actions.filter_all" to "All",
        "actions.filter_running" to "Running",
        "actions.filter_success" to "Success",
        "actions.filter_failed" to "Failed",
        "actions.load_more_runs" to "Load more runs",
        "actions.no_runs" to "No workflow runs yet",
        "actions.no_matching_runs" to "No runs in this category",
        "actions.share_log" to "Share / Export Log",
        "releases.title" to "Releases",
        "releases.one_click" to "Wizard",
        "releases.load_more" to "Load more releases",
        "releases.delete_title" to "Delete Release",
        "releases.also_delete_tag" to "Also delete tag",
        "wizard.title" to "Release Wizard",
        "wizard.auto_tag" to "Auto create & push tag",
        "wizard.track_actions" to "Track Actions build & prepare APK install",
        "wizard.prerelease" to "Set as pre-release",
        "wizard.ai_notes" to "Generate Release Notes with AI",
        "wizard.start" to "Start Release Pipeline",
        "disc.new" to "New Discussion",
        "disc.search_hint" to "Search title, body or author",
        "disc.all" to "All",
        "disc.load_more" to "Load more discussions",
        "disc.answered" to "Answered",
        "disc.closed" to "Closed",
        "disc.mark_answer" to "Mark as answer",
        "disc.unmark_answer" to "Unmark answer",
        "disc.reply" to "Reply",
        "disc.send_reply" to "Post Reply",
        "disc.close" to "Close Discussion",
        "disc.reopen" to "Reopen Discussion",
        "code.new_folder" to "New Folder",
        "code.new_folder_title" to "Create Folder",
        "code.new_folder_hint" to "Folder name (e.g. docs/assets)",
        "code.create_commit" to "Create & Commit",
        "common.save" to "Save",
        "common.copy" to "Copy",
        "common.edit" to "Edit",
        "common.download" to "Download",
        "common.downloading" to "Downloading…",
        "common.branch" to "Branch",
        "common.status" to "Status",
        "common.back_list" to "Back to list",
        "common.open_browser" to "Open in browser",
        "overview.insights" to "Insights",
        "overview.ai_summary" to "AI Summary",
        "overview.ai_translate" to "AI Translate",
        "overview.no_readme" to "No README found in this repository",
        "commits.empty" to "No commits yet",
        "issues.empty" to "No issues",
        "issues.close" to "Close Issue",
        "issues.reopen" to "Reopen Issue",
        "pr.empty" to "No pull requests",
        "pr.close" to "Close PR",
        "pr.reopen" to "Reopen PR",
        "actions.rerun" to "Re-run",
        "actions.cancel_run" to "Cancel Run",
        "actions.artifacts" to "Artifacts",
        "actions.expired" to "Expired",
        "actions.full_log" to "Full Log",
        "actions.annotations" to "Annotations",
        "actions.error_excerpt" to "Failure Log Excerpt",
        "actions.dispatch_title" to "Dispatch Workflow",
        "releases.empty" to "No releases yet",
        "releases.upload_asset" to "Upload asset",
        "releases.edit" to "Edit release",
        "releases.delete" to "Delete release",
        "releases.download_asset" to "Download asset",
        "releases.install_apk" to "Download & install APK",
        "releases.download_apk" to "Download APK",
        "releases.download_browser" to "Download in browser",
        "releases.delete_asset_title" to "Delete Release Asset",
        "releases.delete_asset_confirm" to "Confirm deleting asset",
        "releases.delete_confirm" to "Confirm deleting release",
        "releases.tag_hint" to "Tag (e.g. v1.4.0)",
        "releases.title_hint" to "Release Title",
        "releases.body_hint" to "Release Notes (Markdown supported)",
        "releases.prerelease_label" to "Mark as pre-release",
        "releases.delete_this" to "Delete this release",
        "wizard.detected_file" to "Detected version file",
        "wizard.current_version" to "Current version",
        "wizard.no_version_file" to "No app/build.gradle.kts or package.json found",
        "wizard.no_version_file_sub" to "Will tag the latest commit on the current branch and trigger CI.",
        "wizard.target_version" to "Target version",
        "wizard.ai_generating" to "Generating Release Notes…",
        "wizard.ai_result_title" to "AI Release Notes",
        "wizard.running" to "Running…",
        "wizard.logs_title" to "Progress Logs",
        "wizard.apk_ready" to "APK Asset Ready",
        "wizard.install_apk" to "Download & Install APK",
        "wizard.downloading_apk" to "Downloading APK…",
        "disc.empty" to "No discussions yet (or Discussions disabled)",
        "disc.no_match" to "No matching discussions",
        "disc.replies_count" to "replies",
        "disc.no_comments" to "No comments yet. Start the conversation!",
        "disc.accepted_answer" to "Accepted Answer",
        "disc.replying_to" to "Replying to",
        "disc.reply_hint" to "Write a reply (Markdown supported)",
        "disc.is_closed_btn" to "Discussion Closed",
        "disc.sending" to "Sending…",
        "disc.send_nested" to "Send Reply",
        "disc.pick_category" to "Category",
        "disc.title_hint" to "Discussion Title",
        "disc.body_hint" to "Body (Markdown supported)",
        "disc.publish" to "Publish",
        "disc.publishing" to "Publishing…"
    )

    fun resolve(
        language: AppLanguage,
        fullChineseTerms: Boolean,
        customOverrides: Map<String, String>,
        systemIsChinese: Boolean
    ): AppStrings {
        val useChinese = when (language) {
            AppLanguage.ZH -> true
            AppLanguage.EN -> false
            AppLanguage.SYSTEM -> systemIsChinese
        }
        currentIsChinese = useChinese
        val merged = LinkedHashMap<String, String>(if (useChinese) zhBase else enBase)
        if (useChinese && fullChineseTerms) {
            merged.putAll(zhFullTermsOverlay)
        }
        if (customOverrides.isNotEmpty()) {
            merged.putAll(customOverrides)
        }
        return AppStrings(merged, isChinese = useChinese)
    }
}
