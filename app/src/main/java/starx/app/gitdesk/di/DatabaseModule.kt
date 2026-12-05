package starx.app.gitdesk.di

import android.content.Context
import androidx.room.Room
import starx.app.gitdesk.data.local.db.GitDeskDatabase
import starx.app.gitdesk.data.local.db.TaskHistoryDao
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
    fun provideDatabase(@ApplicationContext context: Context): GitDeskDatabase {
        return Room.databaseBuilder(
            context,
            GitDeskDatabase::class.java,
            "gitdesk.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    @Singleton
    fun provideTaskHistoryDao(db: GitDeskDatabase): TaskHistoryDao {
        return db.taskHistoryDao()
    }
}
