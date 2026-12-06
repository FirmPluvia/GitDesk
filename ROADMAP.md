# GitDesk 功能优化与演进路线（Roadmap）

> 起始版本：`v2.8.2`  
> 目标：在稳固现有全量移动工作台能力的基础上，按四大模块分阶段补全功能闭环、深化核心体验、治理代码架构并构建移动端差异化优势。

---

## 第一大块：现存功能缺口与断链补全（P0）

- [x] **DeepLink 全路径直达与空回调修复**
  - 修复 `GitDeskNavGraph` 中深度链接进入仓库后 `onOpenSettings = {}` 无响应的问题。
  - 扩展 `IncomingIntentBus` 解析 `issues/{num}`、`pull/{num}`、`releases(/tag/{tag})`、`blob/{branch}/{path}`、`tree/{branch}/{path}`、`actions`、`commits` 等路径并直达对应页面/Tab。
- [x] **标签与分类芯片交互补全**
  - `RepoDetailScreen`：点击 Issue Label 芯片支持按 Label 筛选（带清除筛选条）；点击 Release Tag 芯片直接以该 Tag 打开代码浏览器。
  - `RepoDiscussionsSheet`：点击分类芯片支持按分类过滤 Discussions（带清除筛选条）。
- [x] **Actions 日志排查能力补强**
  - 日志查看器升级为全屏页面，支持关键词实时搜索、`LazyColumn` 虚拟化按行渲染、错误/警告行高亮、「仅错误 / 警告」筛选开关与一键复制日志。
- [x] **国际化（i18n）覆盖率提升（首批核心页面）**
  - 在 `AppStrings` 中补全代码浏览器、日志查看、表格浏览器与筛选通用中/英键值，并接入 `CodeBrowserSheet`、`MarkdownText` 等高频二级界面（其余次要页面后续持续补齐）。

---

## 第二大块：核心体验深度优化（P1）

- [x] **README / Markdown 渲染增强**
  - 页内 `#anchor` 锚点定位滚动跳转（不再跳外部浏览器）。
  - 连续 Badge 徽章横向 `FlowRow` 紧凑排列。
  - 支持 HTML `<details>/<summary>` 折叠块与任务列表 `- [x]`。
  - 代码块一键复制 + 复用 `CodeHighlighter` 语法高亮。
  - README 图片点击全屏双指缩放预览。
- [x] **代码阅读与编辑增强**
  - 大文件按行 `LazyColumn` 虚拟化阅读与「跳转到指定行号（Go to Line）」。
  - 代码浏览器内 Markdown 文件支持「源码 / 渲染预览」一键切换。
  - 代理/镜像加速扩展覆盖代码浏览器图片与 Markdown Raw 资源。
- [x] **离线缓存扩展**
  - 扩展 `OfflineCacheStorage` 缓存最近浏览的文件树、代码文件与通知列表，并在网络不可用时自动回退离线缓存与状态提示。

---

## 第三大块：架构与工程健康度（P1/P2）

- [x] **拆分超大单文件**
  - 已将 `RepoDetailScreen.kt` 按领域拆出 `RepoOverviewSection.kt`、`RepoActionsSection.kt`、`RepoReleasesSection.kt`（瘦身近 800 行，保持零破坏性）。
- [x] **建立单元测试与 CI 门禁**
  - 新增 `MarkdownParserTest`、`GitSha1HasherTest`、`GitIgnoreMatcherTest`、`AppStringsTest`、`OverlayBackStackTest` 单元测试套件。
  - 在 `.github/workflows/build-apk.yml` 中加入 `:app:testDebugUnitTest` 自动门禁检查。
- [x] **路由与返回栈统一**
  - 新增 `OverlayBackStack<T>` 统一返回栈组件，并在 `GitDeskNavGraph` 中将 DeepLink 多层二级页弹窗迁移为类型安全的统一返回栈管理。

---

## 第四大块：差异化产品演进方向（P2）

- [x] **移动端「发版与运维控制台」**
  - 一键发版向导（`ReleaseWizardSheet`）：自动识别 `app/build.gradle.kts` / `package.json` → bump 提交 → 打 `v*` Tag → 自动轮询追踪 Actions 构建 → 完成后一键下载直装 APK。
  - 多仓库批量 Secrets 同步（`BatchSecretsSyncSheet`）：在签名密钥模板中多选仓库一键 SealedBox 加密批量写入。
- [x] **更强的手机端轻量开发与推送**
  - 本地推送内置 Git Blob SHA-1 增量差异对比、目录↔仓库映射预设与 AI 根据本次变更自动生成 Commit Message。
  - PR 行内代码评审评论：Diff 解析真实新行号，支持查看已有行内评论并点击任意代码行直接发表行内评审评论。
- [x] **AI 辅助工作流（OpenAI / DeepSeek / Gemini 兼容 API）**
  - 加密保存自定义 Base URL / API Key / Model 与连通性测试；支持一键生成 Commit Message、总结 PR Diff、诊断 Actions 报错日志、摘要或翻译 README。
- [x] **系统级体验打磨**
  - 桌面小组件增加未读通知数、一键刷新与快捷进入「推送」页入口。
  - 平板/折叠屏（`screenWidthDp >= 720`）双栏自适应 Master-Detail 布局 + 常用仓库置顶（Pin / Unpin 持久化）。
