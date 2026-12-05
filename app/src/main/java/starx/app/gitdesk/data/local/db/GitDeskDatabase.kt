package starx.app.gitdesk.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TaskHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GitDeskDatabase : RoomDatabase() {
    abstract fun taskHistoryDao(): TaskHistoryDao
}
