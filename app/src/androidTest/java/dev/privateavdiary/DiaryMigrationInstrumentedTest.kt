package dev.privateavdiary

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.privateavdiary.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DiaryMigrationInstrumentedTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val databaseName = "migration-${UUID.randomUUID()}.db"

    @Before
    fun createVersionOneDatabase() {
        val file = context.getDatabasePath(databaseName).apply { parentFile?.mkdirs() }
        val sqlite = SQLiteDatabase.openOrCreateDatabase(file, null)
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `diary_entries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                `visualPath` TEXT,
                `visualMimeType` TEXT,
                `visualOriginalName` TEXT,
                `visualSha256` TEXT,
                `visualSizeBytes` INTEGER,
                `audioPath` TEXT,
                `audioMimeType` TEXT,
                `audioOriginalName` TEXT,
                `audioSha256` TEXT,
                `audioSizeBytes` INTEGER
            )
            """.trimIndent(),
        )
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        sqlite.execSQL(
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '1052b54081c7257c075aed75176ee793')",
        )
        sqlite.execSQL(
            """
            INSERT INTO diary_entries (title, note, createdAt, updatedAt)
            VALUES ('舊版日記', '升級前的文字', 1700000000000, 1700000000000)
            """.trimIndent(),
        )
        sqlite.version = 1
        sqlite.close()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migrate1To2PreservesExistingDiaryAsNotFavorite() = runBlocking {
        val migrated = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        try {
            val entries = migrated.diaryDao().getAllOnce()
            assertEquals(1, entries.size)
            assertEquals("舊版日記", entries.single().title)
            assertEquals("升級前的文字", entries.single().note)
            assertFalse(entries.single().isFavorite)
        } finally {
            migrated.close()
        }
    }
}
