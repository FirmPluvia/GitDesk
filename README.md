<div align="center">

# GitDesk

**更好的 GitHub 安卓客户端 · A Better GitHub Client for Android**

原生 Android GitHub 全量移动工作台，基于 **Kotlin + Jetpack Compose** 构建，融合 **Material Design 3** 与 **Miuix** 双套界面风格

[![Release](https://img.shields.io/github/v/release/FirmPluvia/GitDesk?style=flat-square&logo=github&color=2563EB)](https://github.com/FirmPluvia/GitDesk/releases/latest)
[![Build APK](https://img.shields.io/github/actions/workflow/status/FirmPluvia/GitDesk/build-apk.yml?style=flat-square&logo=githubactions&label=Build%20APK)](https://github.com/FirmPluvia/GitDesk/actions/workflows/build-apk.yml)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026–35%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/FirmPluvia/GitDesk/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20%2F%20Miuix-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Downloads](https://img.shields.io/github/downloads/FirmPluvia/GitDesk/total?style=flat-square&color=10B981)](https://github.com/FirmPluvia/GitDesk/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=flat-square)](LICENSE)

**[简体中文](#简体中文)** · **[English](#english)** · **[更新日志 / Changelog](CHANGELOG.md)** · **[下载最新 APK](https://github.com/FirmPluvia/GitDesk/releases/latest)**

</div>

---

## 简体中文

**GitDesk**（包名 `starx.app.gitdesk`）致力于成为**更好的 GitHub 安卓客户端**——不仅能顺滑浏览项目与探索热门趋势，更把真正高频的开发者工作流完整装进手机：从 **AI 代码解读与多文件仓库问答**、**PR 行内评审与分支合并**、**Actions 日志诊断与 Secrets 加密管理**，到 **Release 发版向导、APK 一键安装与本地目录/压缩包原子批量推送**，无需电脑即可闭环处理。

### 为什么选择 GitDesk？

| 维度 | GitDesk 能力 |
| :--- | :--- |
| **AI 原生工作流** | SSE 流式打字机输出、问 AI（支持附加最多 3 个源码文件）、Actions 报错诊断、README 摘要/翻译、Commit / PR / Release Notes 一键起草、多模型预设一键切换 |
| **开发者深度体验** | 多语言代码/Diff 语法高亮、全局搜文件 & 文内上下匹配跳转、PR 行内评审、分支对比/合并、仓库洞察图表（语言/提交/贡献者）、Markdown 富文本工具栏 |
| **个人工作台与探索** | 跨仓库「指派给我 / 待我 Review / 我发起的 PR / 动态流」聚合面板、GitHub 热门趋势（日/周/月 + 语言筛选）、离线缓存与置顶快筛 |
| **CI/CD 与移动推送** | Actions 触发/重跑/全文日志/产物下载、Secrets 本地公钥加密与签名模板、Release 附件管理、SAF/压缩包原子批量推送、下载与 API 加速代理 |
| **安全隐私与迁移** | 原生 Android Keystore + AES-256-GCM 加密存储、生物识别应用锁、PBKDF2-SHA256 + AES-256-GCM 加密配置备份与跨设备还原 |
| **旗舰视觉与交互** | Material 3 / Miuix 双主题、Android 14–17 全栈应用内预测性返回（带开关）、中英双语 + 自定义 JSON 翻译、桌面小组件与长按快捷方式 |

---

### 核心功能一览

#### 1. AI 辅助开发工作流（OpenAI 兼容，本机直连）
- **问 AI · 仓库多轮问答**：支持围绕当前仓库自由提问，自动载入 README 上下文，并可按路径搜索**附加最多 3 个仓库源码文件**参与问答；支持 SSE 流式输出、自动滚底、停止生成、一键复制与失败重试。
- **全场景 AI 赋能**：
  - **代码阅读器**：一键「AI 解释与审查此文件」，流式解读职责、核心逻辑与优化建议；
  - **Actions 排错**：自动聚焦错误片段并诊断 CI 失败原因与修复方案；
  - **写作提效**：支持 README 摘要/翻译、在线改代码自动生成 Conventional Commit、PR Diff 总结、Release Notes 自动汇总以及新建 Issue/PR 正文一键起草。
- **多模型配置预设**：支持保存多套服务商/模型/密钥（OpenAI、DeepSeek、Gemini、OpenRouter、本地 Ollama 等）并一键切换，所有请求本机直发，绝不附带 GitHub Token。

#### 2. 个人工作台、仓库协作与 Git 进阶
- **个人工作台（My Dashboard）**：仓库页顶栏一键聚合「指派给我」「待我 Review」「我发起的 PR」与「动态流」，点击直达目标仓库对应标签页。
- **代码阅读与在线编辑**：全局 Jump-to-File 模糊搜文件、多语言语法高亮、文件内查找上下匹配跳转与行号跳转、图片双指缩放、在线编辑撤销/重做/保存前逐行 Diff、目录级上传/重命名/移动文件与单文件提交历史。
- **完整协作闭环**：
  - **Issues / PR / Discussions**：支持 PR 变更文件 Diff 语法高亮与**点击代码行发表行内评审评论**、Merge/Squash/Rebase 合并、Emoji 回应、评论草稿自动保存与快捷回复芯片、Markdown 富文本快捷工具栏（含表格/折叠块/字数统计）；
  - **Git 进阶操作**：分支/标签管理、**分支直接合并（Merge）**、分支/Tag 对比（Compare）、Fork 一键同步上游（Sync Fork）、Commit 详情一键建分支/打 Tag；
  - **仓库洞察（Repo Insights）**：可视化展示多语言占比堆叠条、近 16 周提交活跃度柱状图与核心贡献者排行。

#### 3. 探索热门、CI/CD 与本地原子推送
- **探索与 GitHub Trending**：内置「热门趋势」频道（今日/本周/本月 + 编程语言筛选），并支持全站搜索公开仓库、用户/组织与代码片段，一键 Star / Fork。
- **Actions & Releases 全流程**：支持手动触发/重跑/取消工作流、查看完整日志与构建产物下载；支持 Actions Secrets（Libsodium SealedBox 公钥加密 + `.jks`/`.keystore` 签名模板）与 Variables；内置 Release 发版向导、附件上传删除、APK 应用内下载与多级退回安装器，以及可自定义的下载/API 加速代理。
- **本地原子批量推送**：支持 SAF、内置文件管理器与 `.zip`/`.tar`/`.tar.gz`/`.7z` 压缩包自动解压直传，支持 `.gitignore` 过滤、推送前 Diff 展开、常用方案收藏、前台服务保活与 Room 历史记录。

#### 4. 安全隐私、自定义与系统深度集成
- **原生 Keystore + AES-256-GCM 加密存储**：零弃用依赖，本地 Token、AI Key 与敏感配置全程硬件级密钥保护。
- **生物识别应用锁与加密备份**：支持指纹/面容/设备密码解锁；支持自定义主密码导出/恢复完整加密配置包（PBKDF2-SHA256 + AES-256-GCM）。
- **深度个性化与系统融合**：支持 Material 3 / Miuix 主题与动态取色、底部栏/仓库顶栏/概览菜单排序与显隐、**Android 14–17 应用内预测性返回动画与独立开关**、中英双语与自定义 JSON 翻译、桌面长按快捷方式（App Shortcuts）、桌面小组件、后台定时通知与 Deep Link 链接接管。

---

### 架构与技术栈

```mermaid
flowchart TD
    UI["UI 表现层<br/>Jetpack Compose · Material 3 / Miuix · Predictive Back"] --> VM["状态管理层<br/>ViewModels · StateFlow · Coroutines"]
    VM --> Domain["领域层<br/>Domain Models · Repository Interfaces"]
    Domain --> Data["数据与本地引擎<br/>Retrofit / OkHttp · Room · Offline Cache · Push Engine"]
    Data --> GH["GitHub REST & GraphQL API<br/>可选 API / 下载加速代理"]
    Data --> AI["OpenAI 兼容 AI 接口<br/>本机直连 · SSE 流式输出"]
    Data --> Sec["安全与加密层<br/>Android Keystore AES-256-GCM · BiometricPrompt · PBKDF2"]
```

| 模块 | 技术方案 |
| :--- | :--- |
| **语言与 UI** | Kotlin 2.1.0 · Jetpack Compose (BOM 2025.02.00) · Material 3 / Miuix · Coil Compose |
| **架构与依赖注入** | MVVM + Clean Architecture · Hilt 2.54 · Kotlin Coroutines & Flow |
| **网络与序列化** | Retrofit 2.11.0 · OkHttp 4.12.0 (SSE Streaming) · Kotlinx Serialization |
| **存储与安全** | Room 2.6.1 · Native Android Keystore AES-256-GCM · BiometricPrompt · PBKDF2-SHA256 |
| **文件与系统集成** | SAF · FileProvider · Apache Commons Compress 1.27.1 · WorkManager · AppWidget · App Shortcuts |

---

### 获取与构建

- **直接安装**：前往 [GitHub Releases](https://github.com/FirmPluvia/GitDesk/releases/latest) 下载最新 `GitDesk-v*-release.apk`（附 `.sha256` 校验文件）。
- **云端编译**：Fork 本仓库后推送代码至 `main` 或在 **Actions → Build Android APK** 手动触发工作流，2~4 分钟即可获取构建产物；推送 `v*` 标签将自动发布对应 Release。

---

## English

**GitDesk** (`starx.app.gitdesk`) is **a better GitHub client for Android** — a native, full-featured mobile workbench built with **Kotlin + Jetpack Compose**, supporting both **Material Design 3** and **Miuix** themes.

Designed for developers who want real productivity on mobile, GitDesk goes far beyond basic repo browsing: it combines **streaming AI workflows**, **inline PR code reviews**, **multi-language code editing**, **GitHub Actions & encrypted Secrets management**, **Release publishing**, and an **atomic local-to-GitHub batch push engine** in one fast, zero-warning Android app.

### Key Highlights

| Category | Capabilities |
| :--- | :--- |
| **AI-Native Workbench** | Real-time SSE streaming, **Ask AI** multi-turn repo Q&A with up to **3 attached source files**, Code Viewer AI Explain, Actions failure log diagnosis, README summary/translation, AI Commit Message / PR Diff / Release Notes / Issue & PR drafting, plus multi-provider saved presets |
| **Code & Git Power Tools** | Multi-language code & Diff syntax highlighting, Jump-to-File global search, in-file prev/next match navigation, inline PR review comments, Branch Compare & Merge, Sync Fork, quick branch/tag creation from commits, rich Markdown toolbar, and Repo Insights charts |
| **Dashboard & Discovery** | Cross-repo **My Dashboard** (Assigned Issues, Review Requested, My PRs, Activity Feed), **GitHub Trending** (daily/weekly/monthly + language filter), full-site repo/user/code search, offline README/repo caching, repo pinning & language chips |
| **CI/CD, Releases & Push** | Trigger/rerun/cancel Actions workflows, full job logs & artifact downloads, encrypted Actions Secrets (Libsodium SealedBox + keystore templates), Release Wizard & APK installer, customizable download/API proxy, and atomic SAF/archive batch push |
| **Security & Migration** | Native **Android Keystore + AES-256-GCM** encrypted preferences, **Biometric App Lock**, and **PBKDF2-SHA256 + AES-256-GCM** encrypted backup & cross-device restore |
| **Modern Android Polish** | Full-stack **Android 14–17 in-app Predictive Back** animations (with runtime toggle), bilingual CN/EN + custom JSON i18n, App Shortcuts, Home Screen Widget, WorkManager background alerts, and Deep Link / Share intent support |

### Download & CI Build

1. Download the latest signed APK from [**GitHub Releases**](https://github.com/FirmPluvia/GitDesk/releases/latest) (SHA-256 checksum included).
2. Or build in the cloud via **GitHub Actions** (`Build Android APK` workflow) with zero local IDE setup — pushing a `v*` tag automatically builds, signs, and publishes a GitHub Release.
3. For full version history from `v1.0.0` to `v2.9.0`, see [CHANGELOG.md](CHANGELOG.md).
