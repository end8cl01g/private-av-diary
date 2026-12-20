package dev.privateavdiary.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

data class StoredMedia(
    val path: String,
    val mimeType: String,
    val originalName: String?,
    val sha256: String,
    val sizeBytes: Long,
)

class MediaFileStore(private val context: Context) {
    private val mediaDirectory: File
        get() = File(context.filesDir, "media").apply { mkdirs() }

    suspend fun importFrom(uri: Uri): StoredMedia = withContext(Dispatchers.IO) {
        val originalName = displayName(uri)
        val mimeType = mimeType(uri, originalName)
        val destination = newMediaFile("$originalName.${MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)}")
        val temporary = File(mediaDirectory, ".${destination.name}.importing")
        var completed = false
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var size = 0L
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("無法讀取所選媒體")
            input.use { source ->
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        size += read
                    }
                    output.flush()
                }
            }
            if (!temporary.renameTo(destination)) throw IOException("無法保存媒體複本")
            completed = true
            StoredMedia(
                path = destination.absolutePath,
                mimeType = mimeType,
                originalName = originalName,
                sha256 = digest.digest().toHex(),
                sizeBytes = size,
            )
        } finally {
            if (!completed) {
                temporary.delete()
                destination.delete()
            }
        }
    }

    fun newMediaFile(hint: String): File {
        val extension = hint.substringAfterLast('.', "")
            .lowercase(Locale.ROOT)
            .filter { it.isLetterOrDigit() }
            .take(12)
            .ifEmpty { "bin" }
        var candidate: File
        do {
            candidate = File(mediaDirectory, "${UUID.randomUUID()}.$extension")
        } while (candidate.exists())
        return candidate
    }

    fun deletePrivateFile(path: String?) {
        if (path == null) return
        val directory = mediaDirectory.canonicalFile
        val file = File(path).canonicalFile
        if (file.parentFile == directory) file.delete()
    }

    fun mediaDirectory(): File = mediaDirectory

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    private fun displayName(uri: Uri): String? {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).name
        val cursor = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        }.getOrNull() ?: return null
        return cursor.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) it.getString(index) else null
            } else null
        }
    }

    private fun mimeType(uri: Uri, name: String?): String {
        context.contentResolver.getType(uri)?.let { return it }
        val extension = name?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            ?: "application/octet-stream"
    }

    companion object {
        fun ByteArray.toHex(): String = joinToString(separator = "") { "%02x".format(it) }
    }
}
