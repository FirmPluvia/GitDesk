# GitDesk

**GitDesk**（包名 `starx.app.gitdesk`）是由 **FirmPluvia** 开发的原生 Android GitHub 全量移动工作台，基于 **Kotlin + Jetpack Compose** 构建，支持 **Material Design 3** 与 **Miuix（HyperOS 风格）** 双套界面主题。

无需打开电脑，在手机端即可完成仓库浏览与探索、全局代码搜索与在线编辑、Commit Diff 审查、Issues / PR / 通知中心协作、GitHub Actions 调试与 Secrets/Variables 配置、Release 附件上传与 APK 一键安装，以及本地目录/压缩包原子批量推送。

---

## 核心功能

### 1. 账号管理、个人资料与更新检测
- **多方式登录与多账号切换**：支持 Personal Access Token (PAT) 与 OAuth Device Flow 登录，支持管理与一键切换多个 GitHub 账号。
- **个人资料与权限详情**：支持在线查看与编辑 GitHub 显示名称、简介（Bio）、公司、所在地与博客链接，快捷跳转网页更换头像，并以标签流式展示完整 Token 权限。
- **本地加密存储**：Token、账号信息与本地签名密钥模板均通过 `EncryptedSharedPreferences`（AES-256）加密保存。
- **启动自动更新检测**：启动时自动检查 `FirmPluvia/GitDesk` 最新 Release，支持在「设置 → 关于 GitDesk」手动检查更新并直链下载最新 APK。

### 2. 仓库管理、通知中心与 Starred 列表
- **我的仓库 & 我 Star 的仓库**：支持一键切换「我的仓库 / 我 Star 的」，支持关键词搜索、类型筛选（全部/私有/公开/Fork）及触底分页加载更多。
- **通知中心（Notifications）**：顶栏铃铛实时显示未读角标，支持切换「仅未读 / 全部通知」、一键全部已读、单条标为已读，点击通知直达对应仓库的 Issue / PR / Release / Commit 页面。
- **完整仓库生命周期**：支持新建仓库、Star/Unstar、一键 Fork、仓库设置（名称、简介、Homepage、Topics、默认分支、私有性、Issues/Wiki/Projects/Discussions 开关、归档）以及删除仓库。
- **分支与标签管理 & Sync Fork**：支持查看全部 Branches 与 Tags，基于当前分支新建分支/标签、删除非默认分支与标签；针对 Fork 仓库支持一键 **Sync Fork（同步上游分支）**。

### 3. 探索（Explore）与全站在线搜索
- **热门项目探索**：按开发语言（Kotlin / Java / Python / TypeScript / Go / Rust / C++ 等）与排序方式（最多 Star / 最近更新 / 最多 Fork）发现优质开源项目。
- **在线全局搜索**：支持搜索 GitHub 全站公开 **仓库**、**用户/组织**（点击进入其公开仓库列表）与 **公开代码片段**，支持分页加载更多。
- **快捷协作操作**：在探索结果中直接进入仓库详情、浏览代码、Star、一键 Fork（并支持直达 Fork 后的仓库）、复制克隆链接或在浏览器打开。

### 4. 代码阅读、全局搜文件与在线编辑
- **全局文件搜索（Jump to File）**：基于 Git Tree 跨多级目录实时模糊搜索仓库内任意文件并点击直达。
- **语法高亮与文件内查找**：阅读与编辑双模式均内置同步行号显示，支持代码语法高亮与当前文件内关键词查找（统计匹配行数与行号）。
- **图片原生预览**：支持 `.png` / `.jpg` / `.jpeg` / `.webp` / `.gif` / `.bmp` / `.ico` 图片原生渲染预览与浏览器查看原图。
- **在线编辑增强**：支持新建/修改/删除文件，编辑工具栏内置 **撤销（Undo）**、**重做（Redo）**、**快速插入缩进** 以及 **保存前逐行 Diff 对比预览**。

### 5. 提交、Issues、PR、Actions 与 Releases 闭环
- **Commits / Issues / Pull Requests**：全量支持分页加载更多；支持 Commit Patch Diff 对比、Issues 新建/编辑/评论/开关状态、PR 文件变更审查与 Merge / Squash / Rebase 一键合并。
- **GitHub Actions (CI/CD)**：
  - 查看 Workflows 与运行历史，支持手动触发（`workflow_dispatch`）、重跑（`Rerun`）与取消（`Cancel`）。
  - 查看 Jobs、步骤耗时、失败注解（`Annotations`）与完整日志。
  - **构建产物下载（Artifacts）**：支持在运行详情中带鉴权流式下载构建产物 ZIP 至 `Download/GitDesk/`。
- **Secrets & Variables 统一管理**：
  - **本地签名模板**：在「设置 → 签名密钥模板」导入 `.jks` / `.keystore` 文件（自动 Base64 编码）加密保存，打开仓库密钥面板自动按后缀匹配现有 Secret 名称（支持前缀过滤），通过 `lazysodium-android`（`SealedBox`）本地公钥加密后一键批量写入。
  - **Actions Variables**：支持明文环境变量的列表查看、一键复制、新建、编辑与删除。
- **Releases 全流程**：支持创建、编辑与删除 Release，支持从手机本地 **上传与删除 Release 附件**；点击 `.apk` 附件自动下载并调起系统安装器一键安装，非 APK 附件自动保存至 `Download/GitDesk/`。

### 6. 本地原子批量推送与系统级联动
- **多源选择与 Root 支持**：支持系统文件选择器（SAF）、App 内置文件管理器与 `libsu` Root 文件访问（支持 `/data/data` 等受限目录）。
- **压缩包直传与安全拦截**：支持 `.zip` / `.tar` / `.tar.gz` / `.tgz` / `.7z` 自动解压直传；自动匹配 `.gitignore` 与 100MB 大文件拦截，推送前支持 Git Tree Diff 预览与多种同步策略，通过前台服务保活与 Room 记录历史任务。
- **外部链接接管与分享直传**：支持在浏览器或其他应用中点击/分享 `https://github.com/owner/repo` 链接直接用 GitDesk 打开；支持在其他文件管理器中将文件「分享至 GitDesk」直接进入推送页。

### 7. 界面与交互高度自定义
- **双主题风格**：支持 **Material 3** 与 **Miuix 风格**，浅色 / 深色 / 跟随系统与动态取色。
- **布局与手势定制**：自定义底部主栏顺序与默认启动页、仓库详情顶栏标签与概览菜单顺序/显隐，底部主栏与仓库详情顶栏的左右滑动切换可独立开关，支持自定义代码字号与默认推送策略。

---

## 技术栈

| 模块 | 技术方案 |
| :--- | :--- |
| 语言与 UI | Kotlin 2.1.0, Jetpack Compose (BOM 2025.02.00), Material 3 |
| 架构与依赖注入 | MVVM + Clean Architecture, Hilt 2.54, Coroutines & Flow |
| 网络与序列化 | Retrofit 2.11.0, OkHttp 4.12.0, Kotlinx Serialization |
| 本地存储与加密 | Room 2.6.1, EncryptedSharedPreferences, Lazysodium Android 5.2.0 |
| 文件与权限 | SAF, FileProvider, Apache Commons Compress 1.27.1, libsu 6.0.0 |
| 图片加载 | Coil Compose |

---

## 通过 GitHub Actions 云端编译与发布（无需本地 Android Studio）

1. 将代码推送到 `main` 分支，或在仓库 **Actions → Build Android APK → Run workflow** 手动触发调试/正式构建。
2. 等待工作流完成（约 2~4 分钟），在运行详情页底部的 **Artifacts** 下载 APK。
3. 推送 `v*` 标签（例如 `git tag v2.3.0 && git push origin v2.3.0`）将自动构建 Release APK、生成 `.sha256` 校验文件并发布到 **GitHub Releases**。
