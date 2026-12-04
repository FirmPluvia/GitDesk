# GitDrop

**GitDrop** 是一款原生 Android 应用（Kotlin + Jetpack Compose + Material Design 3），支持在手机上选择本地文件夹或压缩包（ZIP / TAR / TAR.GZ / 7Z），直接创建、批量原子提交（Git Data API）并管理 GitHub 仓库，按需支持 `libsu` Root 文件访问。

## 通过 GitHub Actions 云端编译并下载 APK（无需本地 Android Studio）

1. 将本仓库代码推送到 GitHub 的 `main` 分支，或在 GitHub 仓库页面进入 **Actions → Build Android APK → Run workflow** 手动触发。
2. 等待工作流执行完成（约 2~4 分钟）。
3. 在对应工作流运行详情页底部的 **Artifacts** 区域下载 `GitDrop-v1.0.0-debug.apk`（或 `release` APK），解压后即可直接在 Android 设备上安装。
4. 推送 `v*` 标签（如 `git tag v1.0.0 && git push origin v1.0.0`）会自动触发 Release 构建并发布到 GitHub Releases（附带 `.sha256` 校验文件）。

## 配置正式签名（可选）

当仓库未配置签名 Secrets 时，Actions 会自动使用 Debug 签名兜底，确保开箱即可安装。如需生成正式版 Release 签名 APK，请在 GitHub 仓库 **Settings → Secrets and variables → Actions** 中添加以下 Secrets：

| Secret 名称 | 说明 |
|---|---|
| `KEYSTORE_BASE64` | `.jks` / `.keystore` 文件的 Base64 编码字符串（`base64 -w 0 release.keystore`） |
| `KEYSTORE_PASSWORD` | Keystore 密码 |
| `KEY_ALIAS` | 密钥别名 |
| `KEY_PASSWORD` | 密钥密码 |
| `GITHUB_OAUTH_CLIENT_ID` | （可选）内置的 GitHub OAuth App Client ID，用于 Device Flow 登录 |
