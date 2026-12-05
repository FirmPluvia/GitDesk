package com.gitdrop.app.di

import android.content.Context
import androidx.room.Room
import com.gitdrop.app.data.local.db.GitDropDatabase
import com.gitdrop.app.data.local.db.TaskHistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GitDropDatabase {
        return Room.databaseBuilder(
            context,
            GitDropDatabase::class.java,
            "gitdrop.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    @Singleton
    fun provideTaskHistoryDao(db: GitDropDatabase): TaskHistoryDao {
        return db.taskHistoryDao()
    }
}
