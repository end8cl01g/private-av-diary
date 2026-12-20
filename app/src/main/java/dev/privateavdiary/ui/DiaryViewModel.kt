package dev.privateavdiary.ui

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.privateavdiary.PrivateAvDiaryApplication
import dev.privateavdiary.backup.BackupManager
import dev.privateavdiary.data.DiaryEntryEntity
import dev.privateavdiary.data.DiaryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DiaryViewModel(
    private val repository: DiaryRepository,
    private val backupManager: BackupManager,
) : ViewModel() {
    val entries = repository.entries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set

    fun createEntry(title: String, note: String, visual: Uri?, audio: Uri?, onSaved: () -> Unit) {
        launchOperation {
            repository.createEntry(title, note, visual, audio)
            onSaved()
        }
    }

    fun updateEntry(id: Long, title: String, note: String, onSaved: () -> Unit) {
        launchOperation {
            repository.updateText(id, title, note)
            onSaved()
        }
    }

    fun deleteEntry(entry: DiaryEntryEntity, onDeleted: () -> Unit) {
        launchOperation {
            repository.deleteEntry(entry)
            onDeleted()
        }
    }

    fun exportBackup(uri: Uri) {
        launchOperation {
            val count = backupManager.exportTo(uri)
            notice = "已滙出 $count 則日記"
        }
    }

    fun importBackup(uri: Uri) {
        launchOperation {
            val count = backupManager.importFrom(uri)
            notice = "已還原 $count 則日記"
        }
    }

    fun toggleFavorite(entry: DiaryEntryEntity) {
        launchOperation {
            repository.setFavorite(entry.id, !entry.isFavorite)
        }
    }

    fun clearMessages() {
        error = null
        notice = null
    }

    private fun launchOperation(operation: suspend () -> Unit) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            error = null
            notice = null
            try {
                operation()
            } catch (exception: Exception) {
                error = exception.message ?: "操作失敗，請再試一次"
            } finally {
                busy = false
            }
        }
    }

    class Factory(private val application: PrivateAvDiaryApplication) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(DiaryViewModel::class.java))
            @Suppress("UNCHECKED_CAST")
            return DiaryViewModel(application.repository, application.backupManager) as T
        }
    }
}
