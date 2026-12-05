package starx.app.gitdesk.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SafFileManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun persistTreePermission(uri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
    }

    fun getDisplayName(uri: Uri, isTree: Boolean): String {
        if (isTree) {
            return DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment ?: "已选文件夹"
        }
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return DocumentFile.fromSingleUri(context, uri)?.name ?: uri.lastPathSegment ?: "archive.zip"
    }

    suspend fun copyTreeToDir(treeUri: Uri, targetDir: File): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
                ?: throw IllegalArgumentException("无法读取所选文件夹")
            val name = rootDoc.name ?: "folder"
            copyDocRecursive(rootDoc, targetDir, isRoot = true)
            name
        }
    }

    suspend fun copySingleFileToDir(fileUri: Uri, targetDir: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val name = getDisplayName(fileUri, isTree = false)
            val outFile = File(targetDir, name)
            context.contentResolver.openInputStream(fileUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("无法打开文件流: $name")
            outFile
        }
    }

    private fun copyDocRecursive(doc: DocumentFile, targetDir: File, isRoot: Boolean) {
        if (doc.isDirectory) {
            val dir = if (isRoot) targetDir else File(targetDir, doc.name ?: "dir")
            if (!dir.exists()) dir.mkdirs()
            for (child in doc.listFiles()) {
                copyDocRecursive(child, dir, isRoot = false)
            }
        } else if (doc.isFile) {
            val name = doc.name ?: return
            val outFile = File(targetDir, name)
            context.contentResolver.openInputStream(doc.uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
        }
    }
}
