package dev.privateavdiary

import android.app.Application
import androidx.room.Room
import dev.privateavdiary.backup.BackupManager
import dev.privateavdiary.data.AppDatabase
import dev.privateavdiary.data.DiaryRepository
import dev.privateavdiary.data.MediaFileStore

class PrivateAvDiaryApplication : Application() {
    private val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .build()
    }
    val mediaFileStore: MediaFileStore by lazy { MediaFileStore(this) }
    val repository: DiaryRepository by lazy { DiaryRepository(database, mediaFileStore) }
    val backupManager: BackupManager by lazy {
        BackupManager(this, database, repository, mediaFileStore)
    }
}
