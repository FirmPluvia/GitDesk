# GitDesk

**GitDesk** 是一款原生 Android GitHub 全量移动工作台（Kotlin + Jetpack Compose + Material Design 3 / Miuix），支持仓库管理、代码阅读与编辑、Commit Diff、Issues、PR 合并、Actions 日志与触发、Release 管理，以及选择本地文件夹或压缩包（ZIP / TAR / TAR.GZ / 7Z）直接原子批量提交到 GitHub（按需支持 `libsu` Root 文件访问）。

## 通过 GitHub Actions 云端编译并下载 APK（无需本地 Android Studio）

1. 将本仓库代码推送到 GitHub 的 `main` 分支，或在 GitHub 仓库页面进入 **Actions → Build Android APK → Run workflow** 手动触发。
2. 等待工作流执行完成（约 2~4 分钟）。
3. 在对应工作流运行详情页底部的 **Artifacts** 区域下载 APK 解压安装。
4. 推送 `v*` 标签（如 `git tag v1.9.0 && git push origin v1.9.0`）会自动触发 Release 构建并发布到 GitHub Releases（附带 `.sha256` 校验文件）。
