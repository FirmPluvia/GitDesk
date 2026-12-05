package starx.app.gitdesk.data.local

import android.os.Environment
import starx.app.gitdesk.domain.model.BrowserEntry
import starx.app.gitdesk.domain.model.FileSortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BuiltInFileBrowserRepository @Inject constructor(
    private val rootFileManager: RootFileManager
) {
    fun getInternalStoragePath(): String = Environment.getExternalStorageDirectory().absolutePath

    fun getDownloadPath(): String =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath

    suspend fun listDirectory(
        path: String,
        useRoot: Boolean,
        showHidden: Boolean,
        sortOrder: FileSortOrder,
        query: String
    ): Result<List<BrowserEntry>> = withContext(Dispatchers.IO) {
        val dir = File(path)
        val canReadNormally = dir.exists() && dir.isDirectory && dir.canRead() && dir.listFiles() != null

        val rawResult = if (canReadNormally && !isRestrictedAndroidDataPath(path)) {
            runCatching {
                (dir.listFiles() ?: emptyArray()).map { file ->
                    BrowserEntry(
                        name = file.name,
                        path = file.absolutePath,
                        isDirectory = file.isDirectory,
                        sizeBytes = if (file.isDirectory) 0L else file.length(),
                        lastModifiedMs = file.lastModified(),
                        isHidden = file.name.startsWith("."),
                        isRootPath = false
                    )
                }
            }
        } else if (useRoot) {
            rootFileManager.listDirectory(path)
        } else {
            Result.failure(SecurityException("无法读取目录，请授予“所有文件访问权限”或在设置中开启 Root 模式"))
        }

        rawResult.map { list ->
            list.filter { entry ->
                (showHidden || !entry.isHidden) &&
                    (query.isBlank() || entry.name.contains(query, ignoreCase = true))
            }.sortedWith(buildComparator(sortOrder))
        }
    }

    suspend fun copyPathsToStaging(paths: List<String>, targetDir: File, useRoot: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalPaths = mutableListOf<String>()
                val rootPaths = mutableListOf<String>()
                for (p in paths) {
                    val f = File(p)
                    if (f.exists() && f.canRead() && !isRestrictedAndroidDataPath(p)) {
                        normalPaths.add(p)
                    } else if (useRoot) {
                        rootPaths.add(p)
                    } else {
                        throw SecurityException("无权限读取: $p")
                    }
                }
                for (p in normalPaths) {
                    val src = File(p)
                    copyNormalRecursive(src, File(targetDir, src.name))
                }
                if (rootPaths.isNotEmpty()) {
                    rootFileManager.copyToStaging(rootPaths, targetDir).getOrThrow()
                }
            }
        }

    private fun copyNormalRecursive(src: File, dst: File) {
        if (src.isDirectory) {
            if (!dst.exists()) dst.mkdirs()
            val children = src.listFiles() ?: return
            for (child in children) {
                copyNormalRecursive(child, File(dst, child.name))
            }
        } else {
            dst.parentFile?.let { if (!it.exists()) it.mkdirs() }
            FileInputStream(src).use { input ->
                FileOutputStream(dst).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
        }
    }

    private fun isRestrictedAndroidDataPath(path: String): Boolean {
        return path.contains("/Android/data") || path.contains("/Android/obb") || path.startsWith("/data/")
    }

    private fun buildComparator(order: FileSortOrder): Comparator<BrowserEntry> {
        val dirFirst = compareByDescending<BrowserEntry> { it.isDirectory }
        return when (order) {
            FileSortOrder.NAME_ASC -> dirFirst.thenBy { it.name.lowercase() }
            FileSortOrder.SIZE_DESC -> dirFirst.thenByDescending { it.sizeBytes }.thenBy { it.name.lowercase() }
            FileSortOrder.DATE_DESC -> dirFirst.thenByDescending { it.lastModifiedMs }.thenBy { it.name.lowercase() }
        }
    }
}
