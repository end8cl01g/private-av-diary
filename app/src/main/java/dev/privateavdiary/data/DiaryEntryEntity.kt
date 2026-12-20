package dev.privateavdiary.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean = false,
    val visualPath: String? = null,
    val visualMimeType: String? = null,
    val visualOriginalName: String? = null,
    val visualSha256: String? = null,
    val visualSizeBytes: Long? = null,
    val audioPath: String? = null,
    val audioMimeType: String? = null,
    val audioOriginalName: String? = null,
    val audioSha256: String? = null,
    val audioSizeBytes: Long? = null,
)
