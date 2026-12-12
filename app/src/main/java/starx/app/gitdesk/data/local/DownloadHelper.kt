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
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import starx.app.gitdesk.domain.model.UiCustomizationConfig
import java.io.File
import java.io.InputStream
import java.io.OutputStream

data class SavedDownloadFile(
    val displayPath: String,
    val fileName: String,
    val mimeType: String,
    val uriString: String
)

object DownloadMimeHelper {
    private val knownExtensions = mapOf(
        "apk" to "application/vnd.android.package-archive",
        "zip" to "application/zip",
        "tar" to "application/x-tar",
        "gz" to "application/gzip",
        "tgz" to "application/gzip",
        "7z" to "application/x-7z-compressed",
        "rar" to "application/vnd.rar",
        "pdf" to "application/pdf",
        "png" to "image/png",
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "webp" to "image/webp",
        "gif" to "image/gif",
        "svg" to "image/svg+xml",
        "mp4" to "video/mp4",
        "mkv" to "video/x-matroska",
        "mp3" to "audio/mpeg",
        "wav" to "audio/wav",
        "json" to "application/json",
        "xml" to "application/xml",
        "txt" to "text/plain",
        "md" to "text/markdown",
        "log" to "text/plain",
        "csv" to "text/csv",
        "html" to "text/html",
        "kt" to "text/plain",
        "java" to "text/plain",
        "py" to "text/plain",
        "js" to "text/plain",
        "ts" to "text/plain",
        "yml" to "text/plain",
        "yaml" to "text/plain"
    )

    fun guessMimeType(fileName: String, fallback: String = "application/octet-stream"): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isBlank()) return fallback
        knownExtensions[ext]?.let { return it }
        return runCatching {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
    }
}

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
    ): SavedDownloadFile {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val resolvedMime = if (mimeType.isBlank() || mimeType == "application/octet-stream") {
            DownloadMimeHelper.guessMimeType(safeName, mimeType.ifBlank { "application/octet-stream" })
        } else {
            mimeType
        }
        val customTreeUriStr = config.downloadDirUri.trim()
        var writtenBytes = 0L
        val trackedProgress: (Long, Long) -> Unit = { read, total ->
            writtenBytes = read
            onProgress(read, total)
        }

        // 1. Try user-selected SAF directory first if configured
        if (customTreeUriStr.isNotBlank()) {
            val customDoc = runCatching {
                val treeUri = Uri.parse(customTreeUriStr)
                val parentDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching null
                parentDoc.findFile(safeName)?.delete()
                parentDoc.createFile(resolvedMime, safeName)
            }.getOrNull()
            if (customDoc != null) {
                try {
                    context.contentResolver.openOutputStream(customDoc.uri)?.use { out ->
                        inputStream.use { inp -> copyStreamWithProgress(inp, out, totalBytes, trackedProgress) }
                    } ?: throw IllegalStateException("无法写入自定义目录文件")
                    val dirLabel = config.downloadDirDisplayName.ifBlank { "自定义目录" }
                    val saved = SavedDownloadFile(
                        displayPath = "$dirLabel/$safeName",
                        fileName = safeName,
                        mimeType = resolvedMime,
                        uriString = customDoc.uri.toString()
                    )
                    DownloadHistoryBridge.notifySaved(saved, writtenBytes)
                    return saved
                } catch (e: Exception) {
                    runCatching { customDoc.delete() }
                    throw e
                }
            }
        }

        // 2. Fallback / Default: Download/GitDesk
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/GitDesk")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("无法创建系统下载文件")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    inputStream.use { inp -> copyStreamWithProgress(inp, out, totalBytes, trackedProgress) }
                } ?: throw IllegalStateException("无法写入下载文件")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            SavedDownloadFile(
                displayPath = "Download/GitDesk/$safeName",
                fileName = safeName,
                mimeType = resolvedMime,
                uriString = uri.toString()
            ).also { DownloadHistoryBridge.notifySaved(it, writtenBytes) }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GitDesk")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, safeName)
            try {
                outFile.outputStream().use { out ->
                    inputStream.use { inp -> copyStreamWithProgress(inp, out, totalBytes, trackedProgress) }
                }
            } catch (e: Exception) {
                runCatching { outFile.delete() }
                throw e
            }
            val contentUri = runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            }.getOrElse { Uri.fromFile(outFile) }
            SavedDownloadFile(
                displayPath = "Download/GitDesk/$safeName",
                fileName = safeName,
                mimeType = resolvedMime,
                uriString = contentUri.toString()
            ).also { DownloadHistoryBridge.notifySaved(it, writtenBytes) }
        }
    }
}

object DownloadedFileOpener {
    fun openFile(context: Context, file: SavedDownloadFile): String? {
        val uri = runCatching { Uri.parse(file.uriString) }.getOrNull()
            ?: return "无效的文件路径：${file.displayPath}"

        if (file.fileName.endsWith(".apk", ignoreCase = true) ||
            file.mimeType.equals("application/vnd.android.package-archive", ignoreCase = true)
        ) {
            return ApkInstallerHelper.installApkUri(context, uri, file.fileName)
        }

        val mime = file.mimeType.ifBlank { DownloadMimeHelper.guessMimeType(file.fileName) }
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            setDataAndType(uri, mime)
            clipData = ClipData.newRawUri(file.fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ApkInstallerHelper.grantUriToHandlers(context, viewIntent, uri)

        val directOpened = runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
        if (directOpened) return null

        val chooserOpened = runCatching {
            val chooser = Intent.createChooser(viewIntent, file.fileName).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
        if (chooserOpened) return null

        val wildcardOpened = runCatching {
            val anyIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "*/*")
                clipData = ClipData.newRawUri(file.fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ApkInstallerHelper.grantUriToHandlers(context, anyIntent, uri)
            val chooser = Intent.createChooser(anyIntent, file.fileName).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
        if (wildcardOpened) return null

        return "未找到可打开 ${file.fileName} 的应用，文件已保存至 ${file.displayPath}"
    }
}

object ApkInstallerHelper {
    private const val APK_MIME = "application/vnd.android.package-archive"

    fun buildSavedApkFile(context: Context, apkFile: File): SavedDownloadFile {
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        }.getOrElse { Uri.fromFile(apkFile) }
        return SavedDownloadFile(
            displayPath = apkFile.name,
            fileName = apkFile.name,
            mimeType = APK_MIME,
            uriString = uri.toString()
        )
    }

    fun installApk(context: Context, apkFile: File): String? {
        val contentUri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        }.getOrElse {
            return "生成安装包 URI 失败：${it.message}"
        }
        return installApkUri(context, contentUri, apkFile.name)
    }

    fun installApkUri(context: Context, contentUri: Uri, fallbackName: String = "app.apk"): String? {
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

        return "无法唤起安装器，安装包已缓存在 $fallbackName，可在「下载与加速设置」切换为「仅下载文件」后通过文件管理器安装"
    }

    internal fun grantUriToHandlers(context: Context, intent: Intent, uri: Uri) {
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
