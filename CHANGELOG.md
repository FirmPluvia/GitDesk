# GitDesk 更新日志 (v1.0.0 – v2.9.4)

- **项目仓库**：[FirmPluvia/GitDesk](https://github.com/FirmPluvia/GitDesk)
- **应用定位**：原生 Android GitHub 全量移动工作台（Kotlin + Jetpack Compose + Material 3 / Miuix）
- **应用包名**：`starx.app.gitdesk`
- **更新跨度**：v1.0.0（GitDrop 初期）至 v2.9.4（截至 2026-12-08）

---

## 版本总览

| 版本 | versionCode | 关键提交 | 核心里程碑 |
| --- | --- | --- | --- |
| [v2.9.4](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.9.4) | 29+ | `a9b7197` | 组织/协作者权限精细化、Actions `workflow_dispatch` 动态表单与日志分享、Releases 分页/Tag 定位、PR 状态徽章、全分页顶栏视觉对齐、仓库选择器全量分页、ARM ABI 瘦身、一键发版自动打 Tag 开关与 `#12` 短引用跳转 |
| [v2.9.3](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.9.3) | 30 | `5c3a28b` | 一键发版支持「设为预览发布 (Pre-release)」复选框、删除仓库仅需输入不区分大小写仓库名 |
| [v2.9.2](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.9.2) | 29 | `77df8af` | 讨论区完整工作流（新建/分类/搜索/分页/楼中楼/采纳答案/开关）、Release 卡片删除与同步删 Tag、Actions 运行记录分页/分类与全部工作流二级页、各分页独立最右侧刷新且切换不重刷 |
| [v2.9.1](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.9.1) | 28 | `c90d5e0` | README 居中区块/徽章/嵌套链接/表格/Mermaid 全面渲染优化、README/Release 应用内跳转、Release 权限隔离与长文件名双行下载按钮 |
| [v2.9.0](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.9.0) | 27 | `cd8fcb8` | 首页仓库顶栏图标与标题视觉对齐、重写中英双语 `README.md`、完整 `CHANGELOG.md` 归档入库（汇总 v2.8.1–v2.9.0 全部里程碑） |
| [v2.8.9](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.9) | 26 | `29502a5` | 修复 Android 15–17 全屏 Dialog 底部输入框截断、个人工作台聚合与动态流、Markdown 工具栏升级、分支合并、AI 多模型预设与一键起草 Issue/PR |
| [v2.8.8](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.8) | 25 | `046a5b3` | 问 AI 页面重构为标准 `Scaffold` 底栏布局并补齐 `ModalBottomSheet` 导航栏安全区适配 |
| [v2.8.7](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.7) | 24 | `f7610a8` | Android 14–17 全栈应用内预测性返回动画、Ask Repo 多文件源码上下文、代码阅读器 AI 解读、GitHub 热门趋势、草稿自动保存、App Shortcuts 与原生 Keystore AES-256-GCM 零警告存储 |
| [v2.8.6](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.6) | 23 | `e859640` | AI SSE 流式输出 / Ask Repo 多轮问答 / AI Release Notes、原生生物识别应用锁、PBKDF2+AES-256-GCM 加密备份还原、仓库洞察图表、Diff 语法高亮、预测性返回开关与全量 `AutoMirrored` 图标迁移 |
| [v2.8.5](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.5) | 22 | `72edde5` | AI 辅助工作流（Actions 报错诊断、README 摘要/翻译、Commit Message 生成、PR Diff 总结）、仓库置顶、PR 行内代码评审、发布向导与全量单元测试体系 |
| [v2.8.2](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.2) | 21 | `8a83cf2` | 浅色模式下二级界面状态栏时钟/图标清晰度修复、仓库详情页性能优化与代码重构 |
| [v2.8.1](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.1) | 20 | `ab28a8d` | 整合 README 超长表格虚拟化与全区域超链接跳转、Dialog 级彻底禁止下拉及术语视觉对齐 |
| [v2.8.0](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.8.0) | 19 | `9b54359` | 应用内更新与进度条、API 代理、Compare、组织/协作者/Webhooks、Discussions、多语言高亮、推送收藏、后台提醒与桌面小组件 |
| [v2.7.0](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.7.0) | 18 | `13d7815` | 第三方默认安装器修复与多级退回、自定义下载目录与 APK 行为、`gh.dpik.top` 下载加速、Markdown 表格对齐、二级界面防误触开关 |
| [v2.6.0](https://github.com/FirmPluvia/GitDesk/releases/tag/v2.6.0) | 17 | `d202712` | 中英双语与自定义 JSON 翻译、全量中文术语开关、社区合并面板、顶栏图标与左右滑动隔离优化 |
| v2.5.0 | — | `32ed413` | 仓库权限隔离（`isOwner`）、Markdown 图片与表格渲染升级、图片双指缩放、移除 Root/libsu 依赖 |
| v2.4.0 | — | `56cfdee` | 用户主页与 12 周贡献热力图、Gists 管理、PR 创建与 Review、Actions 全文日志、源码 ZIP、离线缓存、4 底栏重构 |
| v2.3.0 | — | `97a407b` | 通知收件箱、Starred 切换、分支/标签管理与同步上游、全局搜文件、在线编辑 Diff、应用更新检查、Release 附件管理、Deep Link |
| v2.2.0 | — | `4068e94` | 独立「探索 (Explore)」标签、全网搜索仓库/用户/代码、一键 Fork |
| v2.1.0 | — | `0f0e487` | Actions Artifacts 流式下载、个人资料与完整 Token 权限面板 |
| v2.0.0 | — | `e832f70` | 品牌与包名正式升级为 GitDesk（`starx.app.gitdesk`）、Actions Secrets 加密管理与签名模板、底栏/顶栏滑动开关拆分 |
| v1.2.0 – v1.x | — | `0020fad` – `aa71eb0` | 仓库详情页（Actions/Issues/PRs/Releases/README）、界面深度自定义、Miuix 主题、沉浸式系统栏与品牌更名准备 |
| v1.1.0 | — | `d2b02e1` / `f622f34` | 仓库在线代码浏览器、语法高亮阅读器与在线文件编辑提交 |
| v1.0.0 (GitDrop) | — | `bc365d5` – `6c79d8d` | 阶段 1–4 基础架构：GitHub 多账号认证、SAF/内置文件选择与压缩包解压、Git Data API 原子推送引擎、Room 任务历史与仓库管理 |

---

## v2.9.4（提交 `d586b07` – `a9b7197`）

- **权限判定精细化**：解析仓库与详情接口返回的 `permissions`（`admin` / `maintain` / `push`），支持拥有写权限的组织或协作仓库正常管理 Release 与 Secrets。
- **Actions 与 Releases 增强**：支持 `workflow_dispatch` 动态 `inputs` 参数表单（`string` / `boolean` / `choice` + 分支选择）、Actions 全文日志分享导出、4 等宽状态分类同屏展示、Releases 分页加载更多与 `/releases/tag/v*` 跳转定位高亮。
- **PR、Markdown 与代码浏览器补全**：PR 列表卡片新增 `Merged` / `Closed` / `Draft` / `Open` 状态徽章；Issue/PR 正文与评论支持 `#12` 短引用与跨仓库/Commit/Compare 应用内跳转；代码浏览器目录支持新建文件夹（自动创建 `.gitkeep`）。
- **一键发版向导与包体积优化**：新增默认开启的「自动创建并推送 Tag」首项复选框、复选框左对齐优化与 AI Release Notes 自动回写；推送及批量 Secrets 仓库选择器支持全量分页；`app/build.gradle.kts` 过滤冗余 `x86` / `x86_64` ABI 减小安装包体积。

---

## v2.9.3（`versionCode = 30`，提交 `5c3a28b`）

- **一键发版向导增强**：新增「设为预览发布 (Pre-release)」复选框，自动将新建或 CI 生成的 Release 标记为预览版。
- **删除仓库体验优化**：确认删除仓库时仅需输入仓库名（无需 `用户名/` 前缀）且不区分大小写。

---

## v2.9.2（`versionCode = 29`，提交 `77df8af`）

- **讨论区（Discussions）完整闭环**：支持发起新讨论、分类筛选栏与搜索、分页加载、楼中楼回复、采纳/取消采纳最佳答案以及关闭/重开讨论。
- **Release 与 Actions 管理体验**：Release 卡片编辑右侧新增删除按钮并支持「同时删除 Tag」复选框；Actions 运行记录支持分页「加载更多」、状态分类筛选，工作流默认展示最多 3 个并提供「查看全部工作流」二级面板。
- **分页刷新策略优化**：`Commits`、`Issues`、`Pull Requests`、`Actions`、`Releases` 顶栏最右侧统一提供刷新按钮，默认切换分页保留缓存不再自动重复请求。

---

## v2.9.1（`versionCode = 28`，提交 `c90d5e0`）

- **Markdown / README 渲染升级**：支持 `<div align="center">` 居中区块、含括号与 `flat-square` 样式的 Shields.io 徽章对比度自适应、加粗与链接嵌套、多级列表缩进、2 列表格自适应铺满容器以及 Mermaid 多分支 `FlowRow` 排版。
- **应用内跳转与 Release 权限/下载优化**：支持从 README 与 Release 正文直接跳转仓库内分支/文件、标签页与讨论区；非仓库所有者隐藏 Release 管理与删除按钮；Release 附件下载按钮重构为双行卡片避免长文件名截断。

---

## v2.9.0（`versionCode = 27`，提交 `cd8fcb8`）

- **首页仓库顶栏视觉对齐优化**：`ReposScreen` 顶栏左侧标题固定单行省略（`titleLarge`），右侧 5 个操作按钮（工作台、通知角标、组织、新建、刷新）统一为 `40.dp` 触控区与 `22.dp` 图标尺寸并垂直居中对齐。
- **文档体系全面升级**：
  - 全新重写中英双语 `README.md`（「更好的 GitHub 安卓客户端 / A Better GitHub Client for Android」），附徽章、能力对比表、Mermaid 架构图与最新技术栈；
  - 完整归档 `v1.0.0 – v2.9.0` 演进日志至仓库根目录 `CHANGELOG.md`。

---

## v2.8.9（`versionCode = 26`，提交 `29502a5`，[CI #47639990909](https://github.com/FirmPluvia/GitDesk/actions/runs/47639990909)）

### 关键修复与本地化
- **彻底修复 Android 15–17 全屏 Dialog 底部输入框截断**：在 `AppModalBottomSheet` 中清空 `WindowManager.LayoutParams.fitInsetsTypes` / `fitInsetsSides`，并显式启用 `FLAG_LAYOUT_IN_SCREEN` 与左上角 `(0, 0)` 满屏锚定，彻底解决「问 AI」底部输入框被状态栏高度下推裁切的问题。
- **中文文案优化**：仓库概览页入口与问答页标题在中文环境下统一显示为 **「问 AI」** / **「问 AI · 仓库问答」**（英文环境下保持 `Ask AI` / `Ask AI · Repo Q&A`）。

### 个人工作台聚合（My Dashboard）
- **跨仓库待办中心与动态流**：仓库页顶栏新增个人工作台入口（`MyDashboardSheet`），一站式聚合 **「指派给我」「待我 Review」「我发起的 PR」「动态流」**，点击条目直接跳转目标仓库对应 Tab。

### Markdown 工具栏与 Git 进阶操作
- **Markdown 快捷格式工具栏升级**：支持 `H2`、加粗、斜体、行内代码、代码块、任务清单、引用、链接、表格与折叠块 `<details>` 一键插入，并展示实时字数统计。
- **分支合并与提交快捷操作**：分支管理页新增 **「合并分支」**（`POST /repos/{owner}/{repo}/merges`）；Commit 详情页新增 **「从此提交建分支」** 与 **「从此提交打 Tag」**。

### AI 能力再进化
- **多模型配置预设**：AI 设置支持将多套服务商/模型/密钥保存为命名预设并一键切换，所有密钥继续使用原生 Keystore AES-256-GCM 加密存储。
- **AI 一键起草 Issue / PR 正文**：新建 Issue 与发起 PR 对话框新增「AI 一键起草」按钮，输入标题即可自动扩写结构化 Markdown 正文。

---

## v2.8.8（`versionCode = 25`，提交 `046a5b3`，[CI #47638009204](https://github.com/FirmPluvia/GitDesk/actions/runs/47638009204)）

- **问 AI 界面底栏布局重构**：将 `AskRepoSheet` 重构为标准 `Scaffold(topBar, bottomBar)` 固定底栏结构，由 `bottomBar` 承载 `.navigationBarsPadding().imePadding()`。
- **Dialog 与 ModalBottomSheet Insets 适配**：为全屏 `Dialog` 设置透明背景并触发 `ViewCompat.requestApplyInsets()`；为开启「下拉关闭二级界面」的 `ModalBottomSheet` 模式补齐底部导航栏安全区适配。

---

## v2.8.7（`versionCode = 24`，提交 `f7610a8`，[CI #47635521203](https://github.com/FirmPluvia/GitDesk/actions/runs/47635521203)）

### 预测性返回全栈实装（Android 14–17）
- **应用内真实跟手动画**：在所有二级页面（`AppModalBottomSheet`）、仓库详情页（`RepoDetailScreen`）、探索用户页（`ExploreScreen`）及添加账号页接入 `PredictiveBackHandler`，侧滑返回时实时缩放、圆角化、偏移并透出底层页面；受「启用预测性返回手势」开关动态控制。

### 问 AI 与代码阅读器全面升级
- **问 AI 体验增强**：新增流式自动滚底、停止生成、一键复制回答、错误一键重试、键盘 `Send` 快捷发送，以及中转接口非标准流式响应兜底。
- **Ask Repo 多文件源码上下文**：支持按路径搜索并附加最多 3 个仓库源码文件进入 AI 对话上下文。
- **代码阅读器增强**：文件内查找新增上一处 / 下一处匹配快速跳转与 `当前/总数` 指示；文件菜单新增 **「AI 解释与审查此文件」** 流式解读。

### 探索生态与日常效率
- **GitHub 热门趋势（Trending）**：探索页新增「热门趋势」频道，支持按今日 / 本周 / 本月与编程语言筛选热门新星项目。
- **Issue / PR 评论草稿自动保存与快捷回复**：自动按条目本地持久化草稿防误退丢失，内置常用快捷回复芯片一键填入。
- **Android 桌面长按快捷方式（App Shortcuts）**：长按桌面图标直达「一键推送」「探索热门」「我的仓库」。
- **仓库列表语言快筛**：自动聚合常用编程语言芯片，支持一键筛选。

### 底层安全现代化
- **原生 Android Keystore + AES-256-GCM 加密存储**：新增 `KeystoreEncryptedPrefs` 替换已弃用的 `EncryptedSharedPreferences`，首次启动自动无感迁移旧数据，实现全项目 **0 编译警告**。

---

## v2.8.6（`versionCode = 23`，提交 `e859640`，[CI #47631232176](https://github.com/FirmPluvia/GitDesk/actions/runs/47631232176)）

### AI 助手全面进化
- **SSE 流式打字机输出**：AI 代码审查、CI 日志诊断与助手对话支持实时流式渲染。
- **Ask Repo 多轮问答**：在仓库概览页新增问答入口，结合 README 上下文进行多轮交互式提问。
- **AI 自动生成 Release Notes**：发版向导新增一键读取最近提交记录并自动生成结构化更新日志。

### 安全与配置迁移
- **生物识别应用锁**：基于系统原生 `BiometricPrompt` 支持指纹 / 面容 / 设备锁屏密码解锁，保护账号与 Token 安全。
- **加密配置备份与恢复**：基于 PBKDF2-SHA256 + AES-256-GCM，支持自定义主密码导出/导入多账号配置、AI 参数、偏好设置与自定义翻译（附加密解密单元测试）。

### 开发者深度与可视化
- **仓库洞察面板（Repo Insights）**：展示多语言占比彩色堆叠条、近 16 周提交活跃度 `Canvas` 柱状图与核心贡献者排行。
- **Commit / PR Diff 语法高亮**：变更文件 Diff 卡片按文件扩展名渲染语法高亮，保留增删行背景区分。

### 界面与交互打磨
- **Android 14+ 预测性返回开关**：在 Manifest 启用 `enableOnBackInvokedCallback="true"` 并在「界面与布局自定义 → 手势与切换交互」中提供独立开关。
- **Release 卡片与文案优化**：优化版本标签与上传/编辑按钮两行排版；默认汉化 `Discussions` 为「讨论区」；清理探索页搜索栏括号提示；修复 Gists 页标题与自定义设置标签汉化细节。
- **图标全量迁移**：将已弃用的 `Icons.Filled.*` 方向图标全面迁移至 `Icons.AutoMirrored.Filled.*`。

---

## v2.8.5（`versionCode = 22`，提交 `72edde5`，[CI #47627035112](https://github.com/FirmPluvia/GitDesk/actions/runs/47627035112)）

- **AI 辅助工作流初版**：新增 OpenAI 兼容接口配置面板（`AiSettingsSheet`），支持 GitHub Actions 失败日志 AI 诊断、README AI 摘要与中文翻译、在线代码编辑 AI 自动生成 Conventional Commit 提交信息、PR Diff 智能总结。
- **开发者效率与代码评审**：新增仓库列表置顶（`togglePinRepo`）、PR 变更文件行内代码评审评论（Inline Review Comments）与 Release 发布向导（`ReleaseWizardSheet`）。
- **质量保障与单元测试**：完善本地离线构建与 8 套核心单元测试（含 AI 日志提取、Diff 解析、同步引擎、路径工具等）。

---

## v2.8.2（`versionCode = 21`，提交 `8a83cf2`）

- **修复浅色模式下二级界面状态栏文字/时钟显示不清**：重构 `AppModalBottomSheet` 窗口沉浸逻辑，清除 `FLAG_DIM_BEHIND` / `FLAG_TRANSLUCENT_STATUS` / `FLAG_TRANSLUCENT_NAVIGATION`，绑定 `WindowCompat.getInsetsController(window, window.decorView)` 并依据背景亮度自动切换深浅状态栏图标。
- **仓库详情页拆分与性能加固**：将 Overview / Actions / Releases 等区块从巨型文件拆分为独立组件，优化列表重组性能。

---

## v2.8.1（`versionCode = 20`，提交 `ab28a8d`）

### README 性能与超链接跳转（提交 `72e364c`，[CI #47607096746](https://github.com/FirmPluvia/GitDesk/actions/runs/47607096746)）
- **全区域超链接点击跳转**：升级 `MarkdownText` 使用 Compose 原生 `LinkAnnotation.Url`，支持段落、列表、表格单元格、标题、引用块、HTML `<a>` 标签、带链接徽章以及裸露 `http`/`https` 链接直接点击跳转浏览器；相对路径链接自动补全当前仓库与分支 URL。
- **超长 / 多表格 README 防卡顿适配**：超过 16 KB 自动在后台线程（`Dispatchers.Default`）异步解析；将仓库概览页重构为 `LazyColumn` 并将每张大表格按行虚拟化渲染（表头与数据行共享横向 `ScrollState` 同步滚动），彻底解决卡顿、卡死与内存飙升。

### 交互、术语与视觉对齐优化（提交 `0357ed9`，[CI #47606693634](https://github.com/FirmPluvia/GitDesk/actions/runs/47606693634)）
- **彻底禁止关闭状态下的二级界面下拉**：关闭「启用下拉关闭二级界面」时，二级界面由全屏 `Dialog` 承载，完全消除顶栏、空白区及列表顶部的误触下拉关闭，仅通过关闭按钮或系统返回键退出。
- **术语与翻译细节更新**：默认中文下将「我的 Gists」去掉括号、「Secrets 模板」统一命名，全量中文模式对应显示「我的代码片段」「签名密钥模板」；补全 `Compare`、`Discussions`、`Webhooks`、`Organizations`、`Diff` 等新增专业词条的三套翻译。
- **关于卡片与仓库页顶栏视觉对齐**：优化 `AboutSheet` 顶部图标徽章、胶囊版本号与项目地址行布局；仓库页分支、分支/标签、Compare 按钮统一为 `28.dp` 紧凑圆角描边标签（支持横向滚动），右侧状态与星数调整为 `公开 ★数字`（去除间隔号）。

---

## v2.8.0（`versionCode = 19`，提交 `9b54359`，[CI #47604794453](https://github.com/FirmPluvia/GitDesk/actions/runs/47604794453)）

### 1. 网络加速与下载体验（提交 `af97d46`，[CI #47601005990](https://github.com/FirmPluvia/GitDesk/actions/runs/47601005990)）
- **应用内一键更新安装**：启动自动检测与设置页手动检测更新弹窗均支持应用内直接下载 APK，展示实时进度条、已下载大小/百分比与取消按钮，下载后自动调起安装器，并保留浏览器下载备选。
- **下载实时进度与随时取消**：Release 附件/APK、分支源码 ZIP 与 Actions 构建产物下载均支持实时进度显示与取消下载（自动清理未完成临时文件）。
- **GitHub API 代理开关**：在「下载与加速设置」新增「GitHub API 同步走代理」开关（默认关闭），可将 `api.github.com` 请求转发至所配置的代理节点。

### 2. 仓库协作与 Git 深度能力（提交 `2c5632d`，[CI #47602151139](https://github.com/FirmPluvia/GitDesk/actions/runs/47602151139)）
- **分支 / Tag 对比（Compare）**：支持任选两个分支或 Tag 对比领先/落后状态、差异提交记录与可展开的文件 Diff。
- **单文件提交历史**：代码浏览器查看文件时可直接调出该文件的历史提交记录并一键复制 SHA。
- **Issue / PR 评论增强与 PR 状态管理**：支持评论快捷 Emoji 表情回应（👍 / ❤ / 🎉 / 🚀）、本人评论编辑与删除，以及关闭/重新打开未合并 PR。
- **组织（Organizations）浏览**：仓库页右上角新增组织入口，可查看已加入的组织及组织下属仓库。
- **协作者与 Webhooks 管理**：仓库设置内新增协作者邀请/移除（`pull`/`push`/`admin`）与 Webhook 新建/删除管理。
- **Discussions 讨论区（GraphQL）**：仓库概览页新增 Discussions 入口，支持浏览讨论列表、查看 Markdown 正文与回复并在线发表评论。

### 3. 代码浏览与在线编辑增强（提交 `4549725`，[CI #47603632400](https://github.com/FirmPluvia/GitDesk/actions/runs/47603632400)）
- **多语言语法高亮**：按文件后缀区分 Kotlin/Java/C/Rust/Go、JS/TS、Python/Shell、YAML/TOML、JSON、XML/HTML 及 Markdown 语法着色。
- **软换行开关与字号联动**：设置与代码阅读器顶栏均支持切换自动换行，阅读器同步联动自定义字号。
- **目录级文件操作**：支持在代码浏览器内直接上传本地文件并提交（最大 20 MB），以及在线重命名或移动文件路径。

### 4. 推送工作流优化与后台集成（提交 `47647b4` / `be653a3`，[CI #47604414857](https://github.com/FirmPluvia/GitDesk/actions/runs/47604414857)）
- **推送前 Diff 明细展开与常用方案收藏**：支持展开查看 `+ 新增 / ~ 修改 / - 删除` 具体文件清单；支持收藏「本地 SAF 目录 + 目标仓库 + 分支 + 同步策略」组合并一键加载。
- **WorkManager 后台通知与构建提醒**：设置页新增后台定期检查开关（15 / 30 / 60 分钟间隔及手动立即检查），自动提醒未读 GitHub 通知与 Actions 最新构建结果。
- **Android 桌面小组件**：支持在桌面添加 GitDesk 小组件，显示当前账号、缓存仓库数、未读通知数，并支持一键刷新与直达工作台。

### 5. 交互修复（提交 `db6d792`，[CI #47602663474](https://github.com/FirmPluvia/GitDesk/actions/runs/47602663474)）
- 修复仓库概览页点击 Commits 等快捷菜单无法正确跳转的竞态问题；将「允许下拉关闭二级界面」更名为「启用下拉关闭二级界面」（默认关闭）。

---

## v2.7.0（`versionCode = 18`，提交 `13d7815`，[CI #47599374920](https://github.com/FirmPluvia/GitDesk/actions/runs/47599374920)）

- **修复第三方默认安装器唤起失败**：补全 Android 11+ `<queries>` 安装器声明、显式授予 `FileProvider` 读取权限，并实现「默认安装器 → 系统选择器 → 旧版 `ACTION_INSTALL_PACKAGE` → 错误提示」多级退回策略。
- **自定义下载目录与 Release APK 点击行为**：支持通过 SAF 自定义保存目录（默认 `Download/GitDesk`），可选自动安装、仅下载或浏览器下载三种模式。
- **GitHub 下载加速代理**：支持自定义节点（默认 `https://gh.dpik.top/`），加速 Release 附件/APK、分支源码 ZIP、README Raw 图片与应用更新链接。
- **默认保留 Commits 不翻译 & README 表格对齐**：默认中文保留 `Commits`（全量中文下译为「提交历史」）；重写 Markdown 表格计算统一列宽与贯穿竖线/横线；全局新增二级界面下拉关闭开关（默认关闭）。

---

## v2.6.0（`versionCode = 17`，提交 `d202712`，[CI #47596642013](https://github.com/FirmPluvia/GitDesk/actions/runs/47596642013)）

- 新增中英双语引擎、「全量中文术语」开关与自定义 JSON 翻译导入/导出。
- 概览页贡献者/Stargazers/Forks 合并为「社区」入口，并在社区面板明确提示 Token 权限不足（HTTP 403）原因。
- 仓库详情顶栏图标放大至 `23.dp` 适配左侧标题；顶栏 Tab 直接绑定 `pagerState.currentPage` 消除滑动延迟；增加横向嵌套滚动边界拦截，防止滑到尽头误切主页面。

---

## v2.1.0 – v2.5.0 演进摘要

- **v2.5.0 (`32ed413`)**：修复非本人仓库误显设置/Secrets 入口；统一各二级弹窗顶栏样式；升级 README 图片/表格/HTML 渲染与图片双指缩放；移除 `libsu` 与 Root 相关代码。
- **v2.4.0 (`56cfdee`)**：新增开发者主页与 12 周公开贡献热力图、Gists 增删改查、社区面板、发起 PR 与 Code Review、Issue/PR 标签与指派人、Actions Job 全文日志、源码 ZIP 下载、离线缓存，并合并任务页精简为 4 底栏。
- **v2.3.0 (`97a407b`)**：新增通知收件箱、Starred 列表切换、分支/标签管理与同步 Fork、全局 Jump-to-File 搜索、文件内搜索、在线编辑撤销/重做/Diff 预览、关于与自动更新检查、Release 附件上传删除与 APK 安装、Actions Variables 管理、Deep Link 与分享导入。
- **v2.2.0 (`4068e94`)**：新增独立「探索 (Explore)」标签（热门项目、语言筛选、全网搜索仓库/用户/代码与一键 Fork）。
- **v2.1.0 (`0f0e487`)**：新增 Actions Artifacts 流式下载、个人资料编辑与完整 Token 权限查看面板。
- **v2.0.0 (`e832f70`)**：项目与包名正式升级为 GitDesk（`starx.app.gitdesk`）；新增 GitHub Actions Secrets 加密写入（Libsodium SealedBox）与 `.jks`/`.keystore` 签名模板；拆分底栏与仓库顶栏滑动开关并修复返回手势。

---

## v1.0.0 – v2.0.0 详细演进（GitDrop 诞生至 GitDesk v2.0.0）

### v2.0.0（提交 `aa71eb0`、`87caf21`、`b320db4`、`e832f70`）
- **品牌与包名正式升级**：项目由 GitDrop 全面更名为 **GitDesk**，应用包名与命名空间统一迁移为 `starx.app.gitdesk`，同步重绘应用图标并重写项目 README。
- **GitHub Actions Secrets 加密管理**：引入 Libsodium SealedBox 公钥加密能力，支持仓库 Actions Secrets 的查看、加密写入与删除；内置 `.jks`/`.keystore` 签名密钥模板库，支持一键按前后缀自动匹配写入。
- **手势与弹窗交互升级**：移除底部弹窗顶部拖拽条并修复 `ModalBottomSheet` 与状态栏重叠问题；将「底部主栏左右滑动」与「仓库详情顶栏左右滑动」拆分为独立开关；完善系统返回手势（`BackHandler`）在各层级的响应。

### v1.2.0 – v1.x 演进（提交 `0020fad` – `7b17014`）
- **GitHub App 风格仓库详情页（`0020fad`、`f0704ef`、`a5bd2ee`）**：
  - 完整构建仓库详情多标签体系，支持概览（README Markdown 渲染）、提交历史与单次 Commit Diff、Issues 新建/编辑/评论/开关、Pull Requests 变更文件与 Merge/Squash/Rebase 合并、Actions 工作流触发/重跑/失败日志以及 Releases 新建与编辑。
  - 代码编辑器补全行号显示，修复隐藏顶栏标签时的概览跳转与顶部 `WindowInsets` 适配。
- **界面与布局深度自定义（`0e93195`）**：支持自定义底部导航栏顺序与默认启动页、仓库顶栏顺序与显隐、概览菜单顺序与显隐、README 开关、浅色/深色/跟随系统主题及代码字号调节。
- **视觉与交互打磨（`9004ffa`、`0ce65ab`、`7b17014`）**：新增 **Miuix 主题风格** 与 Material You 动态取色；实现沉浸式透明状态栏/导航栏与页面左右滑动切换；修复卡片点击水波纹裁剪与弹窗顶栏沉浸式适配。

### v1.1.0（提交 `d2b02e1`、`f622f34`）
- **在线代码浏览与编辑**：新增仓库目录树浏览器（`CodeBrowserSheet`），支持按分支浏览目录、面包屑路径导航、基础语法高亮阅读，以及直接在手机端修改文本文件、新建文件、删除文件并提交 Commit。

### v1.0.0 — GitDrop 奠基阶段（提交 `bc365d5` – `6c79d8d`）
- **Stage 1：项目初始化与 GitHub 认证（`bc365d5` – `d1f818a`）**：搭建 Kotlin + Jetpack Compose + Material 3 + Hilt + Retrofit/OkHttp 架构与 GitHub Actions CI 自动构建流水线；实现 GitHub PAT 多账号加密存储与切换。
- **Stage 2：多源本地文件选择与暂存工作区（`371dc24`）**：支持系统文件选择器（SAF 文件夹/压缩包）、内置文件管理器多选，以及 `.zip` / `.tar` / `.tar.gz` / `.tgz` / `.7z` 压缩包自动解压、目录树预览与 `.gitignore`/自定义忽略规则过滤（初期亦包含 Root 文件读取实验性支持，后于 v2.4–v2.5 移除）。
- **Stage 3：Git Data API 原子 Commit 同步引擎（`e4b9640`）**：实现本地文件 SHA-1 计算、远程目录树比对（增量覆盖 / 完全镜像同步 / 子目录推送）、并发 Blob 上传与单次原子 Commit 推送，支持前台服务保活推送。
- **Stage 4：仓库管理、任务历史与稳定性加固（`6c79d8d`、`ed70bcd`）**：新增在线创建/编辑/删除仓库、Room 本地推送任务历史记录、API 重试与限流退避策略，以及 R8/ProGuard 混淆打包规则。
