package starx.app.gitdesk.data.local

import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import starx.app.gitdesk.domain.model.BrowserEntry
import starx.app.gitdesk.domain.model.FileSortOrder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BuiltInFileBrowserRepository @Inject constructor() {

    fun getInternalStoragePath(): String = Environment.getExternalStorageDirectory().absolutePath

    fun getDownloadPath(): String =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath

    suspend fun listDirectory(
        path: String,
        showHidden: Boolean,
        sortOrder: FileSortOrder,
        query: String
    ): Result<List<BrowserEntry>> = withContext(Dispatchers.IO) {
        val dir = File(path)
        val canReadNormally = dir.exists() && dir.isDirectory && dir.canRead() && dir.listFiles() != null

        val rawResult = if (canReadNormally) {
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
        } else {
            Result.failure(SecurityException("无法读取目录，请授予“所有文件访问权限”"))
        }

        rawResult.map { list ->
            list.filter { entry ->
                (showHidden || !entry.isHidden) &&
                    (query.isBlank() || entry.name.contains(query, ignoreCase = true))
            }.sortedWith(buildComparator(sortOrder))
        }
    }

    suspend fun copyPathsToStaging(paths: List<String>, targetDir: File): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                for (p in paths) {
                    val src = File(p)
                    if (!src.exists() || !src.canRead()) {
                        throw SecurityException("无权限读取: $p")
                    }
                    copyNormalRecursive(src, File(targetDir, src.name))
                }
            }
        }

    private fun copyNormalRecursive(src: File, dst: File) {
        if (src.isDirectory) {
            if (!dst.exists()) dst.mkdirs()
            src.listFiles()?.forEach { child ->
                copyNormalRecursive(child, File(dst, child.name))
            }
        } else {
            dst.parentFile?.mkdirs()
            FileInputStream(src).use { input ->
                FileOutputStream(dst).use { output ->
                    input.copyTo(output)
                }
            }
        }
    }

    private fun buildComparator(order: FileSortOrder): Comparator<BrowserEntry> {
        val dirFirst = compareByDescending<BrowserEntry> { it.isDirectory }
        return when (order) {
            FileSortOrder.NAME_ASC -> dirFirst.thenBy { it.name.lowercase() }
            FileSortOrder.MODIFIED_DESC -> dirFirst.thenByDescending { it.lastModifiedMs }
            FileSortOrder.SIZE_DESC -> dirFirst.thenByDescending { it.sizeBytes }
        }
    }
}
