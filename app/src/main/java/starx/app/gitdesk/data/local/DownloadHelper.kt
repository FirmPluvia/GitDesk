package starx.app.gitdesk.data.local

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import java.io.File
import java.io.InputStream
import java.io.OutputStream

object DownloadProxyHelper {
    const val DEFAULT_PROXY_URL = "https://gh.dpik.top/"

    private val proxiableHosts = setOf(
        "github.com",
        "www.github.com",
        "raw.githubusercontent.com",
        "gist.github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    fun applyProxyIfEnabled(url: String, config: UiCustomizationConfig): String {
        if (!config.enableDownloadProxy) return url
        val proxy = config.downloadProxyBaseUrl.trim()
        if (proxy.isBlank()) return url
        val normalizedProxy = if (proxy.endsWith("/")) proxy else "$proxy/"
        if (url.startsWith(normalizedProxy, ignoreCase = true)) return url

        val parsed = runCatching { java.net.URI(url) }.getOrNull() ?: return url
        val host = parsed.host?.lowercase() ?: return url
        if (host !in proxiableHosts) return url
        return "$normalizedProxy$url"
    }

    fun buildAcceleratedBranchZipUrl(
        owner: String,
        repo: String,
        branch: String,
        config: UiCustomizationConfig
    ): String {
        val raw = "https://github.com/$owner/$repo/archive/refs/heads/$branch.zip"
        return applyProxyIfEnabled(raw, config)
    }
}

suspend fun copyStreamWithProgress(
    input: InputStream,
    output: OutputStream,
    totalBytes: Long,
    onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
) {
    val buffer = ByteArray(16 * 1024)
    var readTotal = 0L
    var lastReport = 0L
    onProgress(0L, totalBytes)
    while (true) {
        currentCoroutineContext().ensureActive()
        val n = input.read(buffer)
        if (n < 0) break
        if (n > 0) {
            output.write(buffer, 0, n)
            readTotal += n
            if (readTotal - lastReport >= 64 * 1024 || (totalBytes > 0 && readTotal >= totalBytes)) {
                lastReport = readTotal
                onProgress(readTotal, totalBytes)
            }
        }
    }
    output.flush()
    onProgress(readTotal, totalBytes)
}

object DownloadFileWriter {

    suspend fun saveStream(
        context: Context,
        inputStream: InputStream,
        fileName: String,
        mimeType: String,
        config: UiCustomizationConfig,
        totalBytes: Long = -1L,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): String {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val customTreeUriStr = config.downloadDirUri.trim()

        // 1. Try user-selected SAF directory first if configured
        if (customTreeUriStr.isNotBlank()) {
            val customUri = runCatching {
                val treeUri = Uri.parse(customTreeUriStr)
                val parentDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching null
                parentDoc.findFile(safeName)?.delete()
                parentDoc.createFile(mimeType, safeName)
            }.getOrNull()
            if (customUri != null) {
                try {
                    context.contentResolver.openOutputStream(customUri.uri)?.use { out ->
                        inputStream.use { inp -> copyStreamWithProgress(inp, out, totalBytes, onProgress) }
                    } ?: throw IllegalStateException("无法写入自定义目录文件")
                    val dirLabel = config.downloadDirDisplayName.ifBlank { "自定义目录" }
                    return "$dirLabel/$safeName"
                } catch (e: Exception) {
                    runCatching { customUri.delete() }
                    throw e
                }
            }
        }

        // 2. Fallback / Default: Download/GitDesk
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/GitDesk")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("无法创建系统下载文件")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    inputStream.use { inp -> copyStreamWithProgress(inp, out, totalBytes, onProgress) }
                } ?: throw IllegalStateException("无法写入下载文件")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            "Download/GitDesk/$safeName"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GitDesk")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, safeName)
            try {
                outFile.outputStream().use { out ->
                    inputStream.use { inp -> copyStreamWithProgress(inp, out, totalBytes, onProgress) }
                }
            } catch (e: Exception) {
                runCatching { outFile.delete() }
                throw e
            }
            "Download/GitDesk/$safeName"
        }
    }
}

object ApkInstallerHelper {
    private const val APK_MIME = "application/vnd.android.package-archive"

    fun installApk(context: Context, apkFile: File): String? {
        val contentUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        }.getOrElse {
            return "生成安装包 URI 失败：${it.message}"
        }

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            setDataAndType(contentUri, APK_MIME)
            clipData = ClipData.newRawUri("apk", contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        grantUriToHandlers(context, viewIntent, contentUri)

        val primaryLaunched = runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
        if (primaryLaunched) return null

        val chooserLaunched = runCatching {
            val chooser = Intent.createChooser(viewIntent, "选择应用安装器").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
        if (chooserLaunched) return null

        @Suppress("DEPRECATION")
        val legacyLaunched = runCatching {
            val legacyIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = contentUri
                clipData = ClipData.newRawUri("apk", contentUri)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_RETURN_RESULT, false)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            grantUriToHandlers(context, legacyIntent, contentUri)
            context.startActivity(legacyIntent)
            true
        }.getOrDefault(false)
        if (legacyLaunched) return null

        return "无法唤起安装器，安装包已缓存在 ${apkFile.name}，可在「下载与加速设置」切换为「仅下载文件」后通过文件管理器安装"
    }

    private fun grantUriToHandlers(context: Context, intent: Intent, uri: Uri) {
        runCatching {
            val pm = context.packageManager
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolveInfos.forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                runCatching {
                    context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }
    }
}
