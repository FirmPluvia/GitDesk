# GitDesk

**GitDesk**（包名 `starx.app.gitdesk`）是一款面向开发者的原生 Android GitHub 全量移动工作台，基于 **Kotlin + Jetpack Compose** 构建，支持 **Material Design 3** 与 **Miuix（HyperOS 风格）** 双套界面主题。

你可以在手机端完成从仓库浏览、在线代码阅读与编辑、Commit Diff 审查、Issues / Pull Requests 协作、GitHub Actions 调试与密钥配置，到 Releases 发布以及本地目录/压缩包原子提交的全流程操作。

---

## 核心功能

### 1. 账号与安全
- **多方式登录**：支持 Personal Access Token (PAT) 与 OAuth Device Flow 登录。
- **多账号管理**：支持添加、切换与移除多个 GitHub 账号。
- **本地加密存储**：Token、账号信息与本地签名密钥模板均通过 `EncryptedSharedPreferences`（AES-256）加密保存。

### 2. 仓库全量管理与代码工作台
- **仓库生命周期**：支持仓库列表搜索与筛选（全部/私有/公开/Fork）、新建仓库、修改仓库设置（名称、简介、Homepage、Topics、默认分支、私有性、Issues/Wiki/Projects/Discussions 开关、归档）以及删除仓库。
- **概览与文档**：支持 Star / Unstar、分支切换与仓库 `README.md` 原生 Markdown 渲染。
- **代码阅读与在线编辑**：
  - 目录树导航、文件搜索与语言语法高亮（`CodeHighlighter`）。
  - 阅读与编辑双模式均内置同步行号显示，支持在线新建、修改、提交与删除文件。

### 3. 提交、Issues、PR、Actions 与 Releases
- **Commits 历史**：查看分支提交记录、增删行数统计及逐文件 Patch Diff 高亮对比。
- **Issues 协作**：按状态筛选、新建/编辑 Issue、关闭或重新打开、查看与发表评论。
- **Pull Requests**：查看 PR 详情、文件变更列表与 Diff，支持 Merge / Squash / Rebase 一键合并。
- **GitHub Actions (CI/CD)**：
  - 查看 Workflows 与最近运行记录，支持手动触发 (`workflow_dispatch`)、重跑 (`Rerun`) 与取消 (`Cancel`)。
  - 查看 Jobs、步骤耗时、失败注解 (`Annotations`) 与完整运行日志。
- **Releases 管理**：查看、创建、编辑与删除 Release（支持 Pre-release 标记）及下载构建产物。

### 4. Actions Secrets 密钥管理
- **本地签名模板**：在「设置 → 签名密钥模板」中导入 `.jks` / `.keystore` 文件（自动 Base64 编码）并录入密码与 Alias，加密保存于本机。
- **智能后缀匹配与前缀过滤**：在仓库管理界面打开 Actions Secrets，自动按后缀匹配现有密钥名（如 `KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD` 及自定义前缀如 `RELEASE_`），标注「覆盖 / 新建」状态并支持一键批量加密写入。
- **Libsodium 本地加密**：通过 `lazysodium-android`（`SealedBox`）使用仓库公钥在本地加密后再调用 GitHub API 上传，支持单条 Secret 的新建、覆盖更新与删除。

### 5. 本地原子批量推送
- **多源选择**：支持系统文件选择器 (SAF)、App 内置文件管理器以及 `libsu` Root 文件访问（支持 `/data/data` 等受限目录）。
- **压缩包直传**：基于 `commons-compress` 自动识别并解压 `.zip`、`.tar`、`.tar.gz`、`.tgz`、`.7z` 后直接推送。
- **安全拦截与对比**：自动匹配 `.gitignore` 规则并拦截超过 100MB 的大文件；推送前通过 Git Tree Diff 对比目标仓库变更（新增 / 修改 / 删除），支持多种同步策略（合并更新、覆盖分支等）。
- **后台保活与任务记录**：通过 `GitPushForegroundService` 前台服务执行 Git Data API 原子提交，配合 Room 数据库持久化保存推送任务历史。

### 6. 界面与交互自定义
- **双主题风格**：自由切换 **Material 3** 与 **Miuix 风格**，支持浅色 / 深色 / 跟随系统及动态取色（Material You）。
- **布局可定制**：支持自定义底部导航栏顺序与默认启动页、仓库详情顶栏标签页顺序与显隐、概览页菜单顺序与显隐。
- **精细交互**：底部主栏与仓库详情顶栏的左右滑动切换可独立开关，支持自定义代码阅读字号与默认推送同步策略。

---

## 技术栈

| 模块 | 技术方案 |
| :--- | :--- |
| 语言与 UI | Kotlin 2.1.0, Jetpack Compose (BOM 2025.02.00), Material 3 |
| 架构与依赖注入 | MVVM + Clean Architecture, Hilt 2.54, Coroutines & Flow |
| 网络与序列化 | Retrofit 2.11.0, OkHttp 4.12.0, Kotlinx Serialization |
| 本地存储与加密 | Room 2.6.1, EncryptedSharedPreferences, Lazysodium Android 5.2.0 |
| 文件与权限 | SAF, Apache Commons Compress 1.27.1, libsu 6.0.0 |
| 图片加载 | Coil Compose |

---

## 通过 GitHub Actions 云端编译与发布（无需本地 Android Studio）

1. 将代码推送到 `main` 分支，或在仓库 **Actions → Build Android APK → Run workflow** 手动触发调试/正式构建。
2. 等待工作流完成（约 2~4 分钟），在运行详情页底部的 **Artifacts** 下载 APK。
3. 推送 `v*` 标签（例如 `git tag v2.0.0 && git push origin v2.0.0`）将自动构建 Release APK、生成 `.sha256` 校验文件并发布到 **GitHub Releases**。
