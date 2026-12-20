package dev.privateavdiary

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.privateavdiary.backup.BackupManager
import dev.privateavdiary.data.AppDatabase
import dev.privateavdiary.data.DiaryRepository
import dev.privateavdiary.data.MediaFileStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
class DiaryRepositoryInstrumentedTest {
    private lateinit var context: Context
    private lateinit var databaseName: String
    private lateinit var database: AppDatabase
    private lateinit var store: MediaFileStore
    private lateinit var repository: DiaryRepository
    private val pathsToClean = mutableSetOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseName = "test-${UUID.randomUUID()}.db"
        store = MediaFileStore(context)
        openDatabase()
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        pathsToClean.forEach(store::deletePrivateFile)
    }

    @Test
    fun mediaImportKeepsOriginalAndPersistsAcrossReopen() = runBlocking {
        val original = temporaryMedia("original.jpg")
        val originalHash = store.sha256(original)
        val entry = repository.createEntry("重開測試", "原始檔不可改變", Uri.fromFile(original), null)
        val copiedPath = entry.visualPath!!
        pathsToClean += copiedPath

        assertEquals(originalHash, entry.visualSha256)
        assertEquals(originalHash, store.sha256(File(copiedPath)))
        assertNotEquals(original.absolutePath, copiedPath)
        assertEquals(store.mediaDirectory().canonicalFile, File(copiedPath).canonicalFile.parentFile)

        database.close()
        openDatabase()
        val restored = database.diaryDao().getById(entry.id)

        assertEquals("重開測試", restored?.title)
        assertEquals("原始檔不可改變", restored?.note)
        assertEquals(originalHash, restored?.visualSha256)
        assertTrue(File(restored?.visualPath!!).isFile)
        assertEquals(originalHash, store.sha256(original))
        assertTrue(original.delete())
        assertTrue(File(copiedPath).isFile)
    }

    @Test
    fun backupRoundTripRestoresMediaWithoutOverwriting() = runBlocking {
        val visual = temporaryMedia("backup-source.jpg")
        val audio = temporaryMedia("backup-voice.m4a")
        val visualHash = store.sha256(visual)
        val audioHash = store.sha256(audio)
        val entry = repository.createEntry(
            "備份測試",
            "先驗證才還原",
            Uri.fromFile(visual),
            Uri.fromFile(audio),
        )
        pathsToClean += entry.visualPath!!
        pathsToClean += entry.audioPath!!
        repository.setFavorite(entry.id, true)
        val backupFile = File(context.cacheDir, "backup-${UUID.randomUUID()}.zip")
        val manager = BackupManager(context, database, repository, store)

        assertEquals(1, manager.exportTo(Uri.fromFile(backupFile)))
        assertEquals(1, manager.importFrom(Uri.fromFile(backupFile)))

        val allEntries = database.diaryDao().getAllOnce()
        assertEquals(2, allEntries.size)
        val restored = allEntries.single { it.id != entry.id }
        pathsToClean += restored.visualPath!!
        pathsToClean += restored.audioPath!!
        assertEquals("備份測試", restored.title)
        assertEquals("先驗證才還原", restored.note)
        assertTrue(restored.isFavorite)
        assertEquals(visualHash, restored.visualSha256)
        assertEquals(audioHash, restored.audioSha256)
        assertEquals(visualHash, store.sha256(File(restored.visualPath!!)))
        assertEquals(audioHash, store.sha256(File(restored.audioPath!!)))
        assertNotEquals(entry.visualPath, restored.visualPath)
        assertNotEquals(entry.audioPath, restored.audioPath)
        assertTrue(File(entry.visualPath!!).isFile)
        assertTrue(File(entry.audioPath!!).isFile)
        assertEquals(visualHash, store.sha256(visual))
        assertEquals(audioHash, store.sha256(audio))
        backupFile.delete()
        Unit
    }

    @Test
    fun corruptedBackupLeavesExistingRowsAndFilesUntouched() = runBlocking {
        val original = temporaryMedia("corruption-source.jpg")
        val originalHash = store.sha256(original)
        val entry = repository.createEntry("不可覆寫", "負路測試", Uri.fromFile(original), null)
        pathsToClean += entry.visualPath!!
        val backupFile = File(context.cacheDir, "valid-${UUID.randomUUID()}.zip")
        val corruptedFile = File(context.cacheDir, "corrupt-${UUID.randomUUID()}.zip")
        val manager = BackupManager(context, database, repository, store)
        assertEquals(1, manager.exportTo(Uri.fromFile(backupFile)))
        corruptFirstMedia(backupFile, corruptedFile)
        val pathsBefore = store.mediaDirectory().listFiles()?.map { it.name }?.toSet().orEmpty()

        val failure = runCatching { manager.importFrom(Uri.fromFile(corruptedFile)) }.exceptionOrNull()

        assertNotNull(failure)
        assertTrue(failure?.message?.contains("雜湊") == true)
        assertEquals(1, database.diaryDao().getAllOnce().size)
        assertEquals("不可覆寫", database.diaryDao().getById(entry.id)?.title)
        assertEquals(pathsBefore, store.mediaDirectory().listFiles()?.map { it.name }?.toSet().orEmpty())
        assertEquals(originalHash, store.sha256(File(entry.visualPath!!)))
        backupFile.delete()
        corruptedFile.delete()
        Unit
    }

    private fun openDatabase() {
        database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName).build()
        repository = DiaryRepository(database, store)
    }

    private fun temporaryMedia(name: String): File = File(context.cacheDir, "${UUID.randomUUID()}-$name").apply {
        writeBytes(byteArrayOf(0, 1, 2, 3, 4, 5, 42, 127))
    }

    private fun corruptFirstMedia(source: File, destination: File) {
        var corrupted = false
        ZipInputStream(source.inputStream().buffered()).use { input ->
            ZipOutputStream(destination.outputStream().buffered()).use { output ->
                while (true) {
                    val entry = input.nextEntry ?: break
                    val bytes = input.readBytes()
                    output.putNextEntry(ZipEntry(entry.name))
                    if (!corrupted && entry.name.startsWith("media/")) {
                        bytes[0] = (bytes[0].toInt() xor 0xFF).toByte()
                        corrupted = true
                    }
                    output.write(bytes)
                    output.closeEntry()
                }
            }
        }
        check(corrupted) { "Test backup has no media to corrupt" }
    }
}
