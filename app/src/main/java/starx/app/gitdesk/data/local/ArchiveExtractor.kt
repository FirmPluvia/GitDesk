package starx.app.gitdesk.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.ArchiveEntry
import org.apache.commons.compress.archivers.ArchiveInputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArchiveExtractor @Inject constructor() {

    fun isSupportedArchive(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".zip") ||
            lower.endsWith(".tar") ||
            lower.endsWith(".tar.gz") ||
            lower.endsWith(".tgz") ||
            lower.endsWith(".7z")
    }

    suspend fun extract(archiveFile: File, targetDir: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!targetDir.exists()) targetDir.mkdirs()
            val lower = archiveFile.name.lowercase()
            when {
                lower.endsWith(".7z") -> extractSevenZ(archiveFile, targetDir)
                lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> {
                    BufferedInputStream(FileInputStream(archiveFile)).use { bis ->
                        GzipCompressorInputStream(bis).use { gzis ->
                            TarArchiveInputStream(gzis).use { tis ->
                                extractStream(tis, targetDir)
                            }
                        }
                    }
                }
                lower.endsWith(".tar") -> {
                    BufferedInputStream(FileInputStream(archiveFile)).use { bis ->
                        TarArchiveInputStream(bis).use { tis ->
                            extractStream(tis, targetDir)
                        }
                    }
                }
                lower.endsWith(".zip") -> {
                    BufferedInputStream(FileInputStream(archiveFile)).use { bis ->
                        ZipArchiveInputStream(bis, "UTF-8", true, true).use { zis ->
                            extractStream(zis, targetDir)
                        }
                    }
                }
                else -> throw IllegalArgumentException("不支持的压缩格式: ${archiveFile.name}")
            }
        }
    }

    private fun extractStream(ais: ArchiveInputStream<out ArchiveEntry>, targetDir: File) {
        val targetCanonical = targetDir.canonicalPath
        var entry = ais.nextEntry
        while (entry != null) {
            val outFile = safeResolve(targetDir, targetCanonical, entry.name)
            if (entry.isDirectory) {
                if (!outFile.exists()) outFile.mkdirs()
            } else {
                outFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
                FileOutputStream(outFile).use { out ->
                    ais.copyTo(out, bufferSize = 64 * 1024)
                }
            }
            entry = ais.nextEntry
        }
    }

    private fun extractSevenZ(archiveFile: File, targetDir: File) {
        val targetCanonical = targetDir.canonicalPath
        SevenZFile.builder().setFile(archiveFile).get().use { sevenZ ->
            val buffer = ByteArray(64 * 1024)
            var entry = sevenZ.nextEntry
            while (entry != null) {
                val outFile = safeResolve(targetDir, targetCanonical, entry.name)
                if (entry.isDirectory) {
                    if (!outFile.exists()) outFile.mkdirs()
                } else {
                    outFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
                    FileOutputStream(outFile).use { out ->
                        var read: Int
                        while (sevenZ.read(buffer).also { read = it } > 0) {
                            out.write(buffer, 0, read)
                        }
                    }
                }
                entry = sevenZ.nextEntry
            }
        }
    }

    private fun safeResolve(targetDir: File, targetCanonical: String, entryName: String): File {
        val outFile = File(targetDir, entryName)
        val outCanonical = outFile.canonicalPath
        if (!outCanonical.startsWith(targetCanonical + File.separator) && outCanonical != targetCanonical) {
            throw SecurityException("检测到非法压缩包路径 (Zip Slip): $entryName")
        }
        return outFile
    }
}
