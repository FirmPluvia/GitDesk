package starx.app.gitdesk.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class DownloadRecord(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val displayPath: String,
    val mimeType: String,
    val uriString: String,
    val sizeBytes: Long = 0L,
    val sourceUrl: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val status: String = STATUS_COMPLETED,
    val errorMessage: String? = null
) {
    fun toSavedDownloadFile(): SavedDownloadFile = SavedDownloadFile(
        displayPath = displayPath,
        fileName = fileName,
        mimeType = mimeType,
        uriString = uriString
    )

    companion object {
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_FAILED = "FAILED"
    }
}

/**
 * 供静态下载写入器自动记录下载历史的轻量桥接，避免逐个改动所有调用方。
 */
object DownloadHistoryBridge {
    @Volatile
    private var recorder: ((SavedDownloadFile, Long) -> Unit)? = null

    fun attach(onSaved: (SavedDownloadFile, Long) -> Unit) {
        recorder = onSaved
    }

    fun notifySaved(file: SavedDownloadFile, sizeBytes: Long) {
        recorder?.invoke(file, sizeBytes)
    }
}

@Singleton
class DownloadHistoryStorage @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _records = MutableStateFlow(loadRecords())
    val records: StateFlow<List<DownloadRecord>> = _records.asStateFlow()

    init {
        DownloadHistoryBridge.attach { file, sizeBytes ->
            recordCompleted(file, sizeBytes)
        }
    }

    fun recordCompleted(
        file: SavedDownloadFile,
        sizeBytes: Long = 0L,
        sourceUrl: String = ""
    ) {
        val entry = DownloadRecord(
            fileName = file.fileName,
            displayPath = file.displayPath,
            mimeType = file.mimeType,
            uriString = file.uriString,
            sizeBytes = sizeBytes,
            sourceUrl = sourceUrl,
            timestampMs = System.currentTimeMillis(),
            status = DownloadRecord.STATUS_COMPLETED
        )
        val next = (listOf(entry) + _records.value.filterNot {
            it.uriString.isNotBlank() && it.uriString == file.uriString
        }).take(MAX_RECORDS)
        persist(next)
    }

    fun recordFailure(
        fileName: String,
        sourceUrl: String = "",
        errorMessage: String
    ) {
        val entry = DownloadRecord(
            fileName = fileName,
            displayPath = "",
            mimeType = DownloadMimeHelper.guessMimeType(fileName),
            uriString = "",
            sourceUrl = sourceUrl,
            timestampMs = System.currentTimeMillis(),
            status = DownloadRecord.STATUS_FAILED,
            errorMessage = errorMessage
        )
        val next = (listOf(entry) + _records.value).take(MAX_RECORDS)
        persist(next)
    }

    fun removeRecord(id: String) {
        persist(_records.value.filterNot { it.id == id })
    }

    fun clearAll() {
        persist(emptyList())
    }

    private fun persist(list: List<DownloadRecord>) {
        _records.value = list
        runCatching {
            prefs.edit().putString(KEY_RECORDS, json.encodeToString(list)).apply()
        }
    }

    private fun loadRecords(): List<DownloadRecord> {
        val raw = prefs.getString(KEY_RECORDS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<DownloadRecord>>(raw) }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "gitdesk_download_history"
        private const val KEY_RECORDS = "records_v1"
        private const val MAX_RECORDS = 80
    }
}
