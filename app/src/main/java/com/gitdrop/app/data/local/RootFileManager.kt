package com.gitdrop.app.data.local

import com.gitdrop.app.domain.model.BrowserEntry
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.io.SuFile
import com.topjohnwu.superuser.io.SuFileInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RootFileManager @Inject constructor() {

    @Volatile
    private var initialized = false

    @Synchronized
    private fun ensureInitialized() {
        if (!initialized) {
            Shell.enableVerboseLogging = false
            Shell.setDefaultBuilder(
                Shell.Builder.create()
                    .setFlags(Shell.FLAG_MOUNT_MASTER)
                    .setTimeout(10)
            )
            initialized = true
        }
    }

    suspend fun checkRootAccess(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val shell = Shell.getShell()
            shell.isRoot
        }.getOrDefault(false)
    }

    suspend fun listDirectory(path: String): Result<List<BrowserEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val shell = Shell.getShell()
            if (!shell.isRoot) {
                throw SecurityException("未获取到 Root 权限")
            }
            val dir = SuFile.open(path)
            if (!dir.exists() || !dir.isDirectory) {
                throw IllegalArgumentException("目录不存在或无权访问: $path")
            }
            val children = dir.listFiles() ?: emptyArray()
            children.map { file ->
                BrowserEntry(
                    name = file.name,
                    path = file.absolutePath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModifiedMs = file.lastModified(),
                    isHidden = file.name.startsWith("."),
                    isRootPath = true
                )
            }
        }
    }

    suspend fun copyToStaging(sourcePaths: List<String>, targetDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized()
            val shell = Shell.getShell()
            if (!shell.isRoot) {
                throw SecurityException("未获取到 Root 权限")
            }
            for (path in sourcePaths) {
                val src = SuFile.open(path)
                if (!src.exists()) continue
                copySuFileRecursive(src, File(targetDir, src.name))
            }
        }
    }

    private fun copySuFileRecursive(src: SuFile, dst: File) {
        if (src.isDirectory) {
            if (!dst.exists()) dst.mkdirs()
            val children = src.listFiles() ?: return
            for (child in children) {
                copySuFileRecursive(child, File(dst, child.name))
            }
        } else {
            dst.parentFile?.let { if (!it.exists()) it.mkdirs() }
            SuFileInputStream.open(src).use { input ->
                FileOutputStream(dst).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
        }
    }
}
