package dev.privateavdiary.backup

import android.content.Context
import android.net.Uri
import dev.privateavdiary.data.AppDatabase
import dev.privateavdiary.data.DiaryEntryEntity
import dev.privateavdiary.data.DiaryRepository
import dev.privateavdiary.data.MediaFileStore
import dev.privateavdiary.data.StoredMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val repository: DiaryRepository,
    private val mediaFileStore: MediaFileStore,
) {
    suspend fun exportTo(destination: Uri): Int = withContext(Dispatchers.IO) {
        val entries = database.diaryDao().getAllOnce()
        val sources = entries.flatMap { entry ->
            sourceMedia(entry.visualPath, entry.visualMimeType, entry.visualOriginalName,
                entry.visualSha256, entry.visualSizeBytes, "visual") +
                sourceMedia(entry.audioPath, entry.audioMimeType, entry.audioOriginalName,
                    entry.audioSha256, entry.audioSizeBytes, "audio")
        }
        sources.forEach { source ->
            require(source.file.isFile) { "備份媒體不存在：${source.file.name}" }
            require(source.file.length() == source.sizeBytes) { "備份媒體大小不符：${source.file.name}" }
            require(mediaFileStore.sha256(source.file) == source.sha256) { "備份媒體雜湊不符：${source.file.name}" }
        }

        val manifest = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("application", "Private AV Diary")
            put("exportedAt", System.currentTimeMillis())
            put("entries", JSONArray().apply {
                entries.forEach { entry ->
                    put(JSONObject().apply {
                        put("title", entry.title)
                        put("note", entry.note)
                        put("createdAt", entry.createdAt)
                        put("updatedAt", entry.updatedAt)
                        put("isFavorite", entry.isFavorite)
                        entry.visualPath?.let {
                            put("visual", sourceJson(entry, "visual", File(it).name))
                        }
                        entry.audioPath?.let {
                            put("audio", sourceJson(entry, "audio", File(it).name))
                        }
                    })
                }
            })
        }

        val temporary = File(context.cacheDir, "export-${UUID.randomUUID()}.zip.tmp")
        try {
            FileOutputStream(temporary).use { raw ->
                ZipOutputStream(raw.buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry(MANIFEST_PATH))
                    zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    sources.forEach { source ->
                        zip.putNextEntry(ZipEntry(source.archivePath))
                        source.file.inputStream().buffered().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            val output = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("無法建立備份檔")
            output.use { destinationStream ->
                temporary.inputStream().buffered().use { it.copyTo(destinationStream) }
            }
            entries.size
        } finally {
            temporary.delete()
        }
    }

    suspend fun importFrom(source: Uri): Int = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "restore-${UUID.randomUUID()}")
        check(staging.mkdirs()) { "無法建立還原暫存區" }
        val stagedMedia = linkedMapOf<String, StagedMedia>()
        var manifest: JSONObject? = null
        var entryCount = 0
        val movedFiles = mutableListOf<File>()
        var committed = false
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw IOException("無法讀取備份檔")
            input.use { raw ->
                ZipInputStream(raw.buffered()).use { zip ->
                    var totalBytes = 0L
                    while (true) {
                        val zipEntry = zip.nextEntry ?: break
                        require(++entryCount <= MAX_ZIP_ENTRIES) { "備份項目過多" }
                        validateArchivePath(zipEntry.name)
                        when {
                            zipEntry.name == MANIFEST_PATH -> {
                                require(manifest == null) { "備份清單重複" }
                                val result = copyToManifest(zip)
                                totalBytes += result.sizeBytes
                                manifest = JSONObject(String(result.bytes, Charsets.UTF_8))
                            }
                            zipEntry.name.startsWith(MEDIA_PREFIX) && !zipEntry.isDirectory -> {
                                require(!stagedMedia.containsKey(zipEntry.name)) { "備份媒體重複" }
                                val target = File(staging, "${stagedMedia.size}.media")
                                val result = copyToFile(zip, target)
                                totalBytes += result.sizeBytes
                                require(totalBytes <= MAX_BACKUP_BYTES) { "備份解壓後過大" }
                                stagedMedia[zipEntry.name] = StagedMedia(
                                    archivePath = zipEntry.name,
                                    temporaryFile = target,
                                    sha256 = result.sha256,
                                    sizeBytes = result.sizeBytes,
                                )
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }

            val root = requireNotNull(manifest) { "備份缺少 manifest.json" }
            require(root.getInt("schemaVersion") == SCHEMA_VERSION) { "不支援的備份版本" }
            val jsonEntries = root.getJSONArray("entries")
            require(jsonEntries.length() <= MAX_DIARY_ENTRIES) { "日記筆數過多" }
            val usedArchives = mutableSetOf<String>()
            val pendingEntries = (0 until jsonEntries.length()).map { index ->
                val item = jsonEntries.getJSONObject(index)
                PendingEntry(
                    title = item.optString("title"),
                    note = item.optString("note"),
                    createdAt = item.getLong("createdAt"),
                    updatedAt = item.getLong("updatedAt"),
                    isFavorite = item.optBoolean("isFavorite", false),
                    visual = item.optJSONObject("visual")?.let {
                        pendingMedia(it, stagedMedia, usedArchives)
                    },
                    audio = item.optJSONObject("audio")?.let {
                        pendingMedia(it, stagedMedia, usedArchives)
                    },
                )
            }
            require(usedArchives == stagedMedia.keys) { "備份含未引用或重複引用的媒體" }

            val restoredEntries = pendingEntries.map { pending ->
                val visual = pending.visual?.let { commitMedia(it, movedFiles) }
                val audio = pending.audio?.let { commitMedia(it, movedFiles) }
                DiaryEntryEntity(
                    title = pending.title,
                    note = pending.note,
                    createdAt = pending.createdAt,
                    updatedAt = pending.updatedAt,
                    isFavorite = pending.isFavorite,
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
            }
            withContext(NonCancellable) {
                repository.importEntries(restoredEntries)
                committed = true
            }
            restoredEntries.size
        } finally {
            if (!committed) movedFiles.forEach { mediaFileStore.deletePrivateFile(it.absolutePath) }
            staging.deleteRecursively()
        }
    }

    private fun sourceMedia(
        path: String?,
        mimeType: String?,
        originalName: String?,
        sha256: String?,
        sizeBytes: Long?,
        role: String,
    ): List<SourceMedia> {
        if (path == null) return emptyList()
        val file = File(path)
        return listOf(
            SourceMedia(
                archivePath = "$MEDIA_PREFIX$role-${file.name}",
                file = file,
                mimeType = mimeType ?: "application/octet-stream",
                originalName = originalName,
                sha256 = requireNotNull(sha256),
                sizeBytes = requireNotNull(sizeBytes),
            ),
        )
    }

    private fun sourceJson(entry: DiaryEntryEntity, role: String, fileName: String): JSONObject {
        val isVisual = role == "visual"
        return JSONObject().apply {
            put("archivePath", "$MEDIA_PREFIX$role-$fileName")
            put("mimeType", if (isVisual) entry.visualMimeType else entry.audioMimeType)
            put("originalName", if (isVisual) entry.visualOriginalName else entry.audioOriginalName)
            put("sha256", if (isVisual) entry.visualSha256 else entry.audioSha256)
            put("sizeBytes", if (isVisual) entry.visualSizeBytes else entry.audioSizeBytes)
        }
    }

    private fun pendingMedia(
        json: JSONObject,
        stagedMedia: Map<String, StagedMedia>,
        usedArchives: MutableSet<String>,
    ): PendingMedia {
        val archivePath = json.getString("archivePath")
        require(usedArchives.add(archivePath)) { "同一媒體被重複引用" }
        val staged = requireNotNull(stagedMedia[archivePath]) { "清單引用了不存在的媒體" }
        require(json.getString("sha256") == staged.sha256) { "還原媒體雜湊不符" }
        require(json.getLong("sizeBytes") == staged.sizeBytes) { "還原媒體大小不符" }
        val mimeType = json.optString("mimeType", "application/octet-stream")
        val originalName = json.optString("originalName").ifEmpty { null }
        return PendingMedia(
            staged = staged,
            destination = mediaFileStore.newMediaFile("$originalName.${archivePath.substringAfterLast('.')}"),
            mimeType = mimeType,
            originalName = originalName,
        )
    }

    private fun commitMedia(pending: PendingMedia, movedFiles: MutableList<File>): StoredMedia {
        if (!pending.staged.temporaryFile.renameTo(pending.destination)) {
            throw IOException("無法接收還原媒體")
        }
        movedFiles += pending.destination
        return StoredMedia(
            path = pending.destination.absolutePath,
            mimeType = pending.mimeType,
            originalName = pending.originalName,
            sha256 = pending.staged.sha256,
            sizeBytes = pending.staged.sizeBytes,
        )
    }

    private fun validateArchivePath(path: String) {
        require(path.isNotBlank() && !path.startsWith('/') && !path.contains('\\')) { "備份路徑無效" }
        require(path.split('/').none { it.isEmpty() || it == "." || it == ".." }) { "備份路徑越界" }
    }

    private data class DigestResult(val bytes: ByteArray, val sizeBytes: Long, val sha256: String)

    private fun copyToManifest(input: ZipInputStream): DigestResult {
        val output = java.io.ByteArrayOutputStream()
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            size += read
            require(size <= MAX_MANIFEST_BYTES) { "備份清單過大" }
            output.write(buffer, 0, read)
            digest.update(buffer, 0, read)
        }
        return DigestResult(output.toByteArray(), size, digest.digest().toHex())
    }

    private fun copyToFile(input: ZipInputStream, target: File): DigestResult {
        val digest = MessageDigest.getInstance("SHA-256")
        var size = 0L
        FileOutputStream(target).use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                size += read
                require(size <= MAX_MEDIA_BYTES) { "單一媒體過大" }
                output.write(buffer, 0, read)
                digest.update(buffer, 0, read)
            }
        }
        return DigestResult(ByteArray(0), size, digest.digest().toHex())
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private data class SourceMedia(
        val archivePath: String,
        val file: File,
        val mimeType: String,
        val originalName: String?,
        val sha256: String,
        val sizeBytes: Long,
    )

    private data class StagedMedia(
        val archivePath: String,
        val temporaryFile: File,
        val sha256: String,
        val sizeBytes: Long,
    )

    private data class PendingMedia(
        val staged: StagedMedia,
        val destination: File,
        val mimeType: String,
        val originalName: String?,
    )

    private data class PendingEntry(
        val title: String,
        val note: String,
        val createdAt: Long,
        val updatedAt: Long,
        val isFavorite: Boolean,
        val visual: PendingMedia?,
        val audio: PendingMedia?,
    )

    companion object {
        private const val SCHEMA_VERSION = 1
        private const val MANIFEST_PATH = "manifest.json"
        private const val MEDIA_PREFIX = "media/"
        private const val MAX_ZIP_ENTRIES = 20_001
        private const val MAX_DIARY_ENTRIES = 10_000
        private const val MAX_MANIFEST_BYTES = 5L * 1024 * 1024
        private const val MAX_MEDIA_BYTES = 4L * 1024 * 1024 * 1024
        private const val MAX_BACKUP_BYTES = 20L * 1024 * 1024 * 1024
    }
}
