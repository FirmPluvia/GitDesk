package com.gitdrop.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TaskHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GitDropDatabase : RoomDatabase() {
    abstract fun taskHistoryDao(): TaskHistoryDao
}
