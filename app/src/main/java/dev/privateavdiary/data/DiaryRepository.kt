package dev.privateavdiary.data

import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DiaryRepository(
    private val database: AppDatabase,
    private val mediaFileStore: MediaFileStore,
) {
    private val dao = database.diaryDao()

    val entries: Flow<List<DiaryEntryEntity>> = dao.observeEntries()

    suspend fun createEntry(
        title: String,
        note: String,
        visualUri: Uri?,
        audioUri: Uri?,
    ): DiaryEntryEntity {
        val validationError = DiaryDraftValidator.errorFor(
            title = title,
            note = note,
            hasVisual = visualUri != null,
            hasAudio = audioUri != null,
        )
        require(validationError == null) { validationError.orEmpty() }

        var visual: StoredMedia? = null
        var audio: StoredMedia? = null
        var inserted = false
        try {
            visual = visualUri?.let { mediaFileStore.importFrom(it) }
            audio = audioUri?.let { mediaFileStore.importFrom(it) }
            val now = System.currentTimeMillis()
            val entry = DiaryEntryEntity(
                title = title.trim(),
                note = note.trim(),
                createdAt = now,
                updatedAt = now,
                visualPath = visual?.path,
                visualMimeType = visual?.mimeType,
                visualOriginalName = visual?.originalName,
                visualSha256 = visual?.sha256,
                visualSizeBytes = visual?.sizeBytes,
                audioPath = audio?.path,
                audioMimeType = audio?.mimeType,
                audioOriginalName = audio?.originalName,
                audioSha256 = audio?.sha256,
                audioSizeBytes = audio?.sizeBytes,
            )
            val id = withContext(NonCancellable) {
                val newId = database.withTransaction { dao.insert(entry) }
                inserted = true
                newId
            }
            return entry.copy(id = id)
        } finally {
            if (!inserted) {
                mediaFileStore.deletePrivateFile(visual?.path)
                mediaFileStore.deletePrivateFile(audio?.path)
            }
        }
    }

    suspend fun updateText(id: Long, title: String, note: String) {
        val current = requireNotNull(dao.getById(id)) { "日記不存在" }
        val existing = current.visualPath != null || current.audioPath != null
        val validationError = DiaryDraftValidator.errorFor(title, note, existing, false)
        require(validationError == null) { validationError.orEmpty() }
        dao.update(
            current.copy(
                title = title.trim(),
                note = note.trim(),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        val current = requireNotNull(dao.getById(id)) { "日記不存在" }
        if (current.isFavorite == favorite) return
        dao.update(current.copy(isFavorite = favorite, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteEntry(entry: DiaryEntryEntity) = withContext(Dispatchers.IO) {
        database.withTransaction { dao.delete(entry) }
        mediaFileStore.deletePrivateFile(entry.visualPath)
        mediaFileStore.deletePrivateFile(entry.audioPath)
    }

    suspend fun importEntries(entries: List<DiaryEntryEntity>) {
        if (entries.isEmpty()) return
        database.withTransaction { dao.insertAll(entries) }
    }
}
