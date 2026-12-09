package com.jewale.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.jewale.core.model.DuplicateFileGroup
import com.jewale.core.model.FileCategory
import com.jewale.core.model.FileItem
import com.jewale.core.model.StorageOverview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

class StorageAndFileManagerRepository(private val context: Context) {

    suspend fun getStorageOverview(): StorageOverview = withContext(Dispatchers.IO) {
        val statFs = StatFs(Environment.getDataDirectory().path)
        val total = statFs.totalBytes
        val free = statFs.availableBytes
        val used = total - free

        var imgBytes = 0L
        var vidBytes = 0L
        var audBytes = 0L
        var docBytes = 0L
        var apkBytes = 0L

        try {
            val projection = arrayOf(MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.DATA)
            context.contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                projection,
                null,
                null,
                null
            )?.use { c ->
                val sizeIdx = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val mimeIdx = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)

                while (c.moveToNext()) {
                    val size = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
                    val mime = (if (mimeIdx >= 0) c.getString(mimeIdx) else null)?.lowercase() ?: ""
                    val path = (if (dataIdx >= 0) c.getString(dataIdx) else null)?.lowercase() ?: ""

                    when {
                        mime.startsWith("image/") -> imgBytes += size
                        mime.startsWith("video/") -> vidBytes += size
                        mime.startsWith("audio/") -> audBytes += size
                        mime.contains("pdf") || mime.contains("document") || mime.contains("text/") || path.endsWith(".doc") || path.endsWith(".docx") || path.endsWith(".pdf") -> docBytes += size
                        mime == "application/vnd.android.package-archive" || path.endsWith(".apk") -> apkBytes += size
                    }
                }
            }
        } catch (_: Exception) {}

        StorageOverview(
            totalBytes = total,
            usedBytes = used,
            freeBytes = free,
            imagesBytes = imgBytes,
            videosBytes = vidBytes,
            audioBytes = audBytes,
            documentsBytes = docBytes,
            apksBytes = apkBytes
        )
    }

    suspend fun queryFiles(category: FileCategory = FileCategory.ALL): List<FileItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<FileItem>()

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATA
        )

        val uri = MediaStore.Files.getContentUri("external")
        try {
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { c ->
                val idIdx = c.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val dateIdx = c.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeIdx = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)

                while (c.moveToNext()) {
                    val id = if (idIdx >= 0) c.getLong(idIdx) else continue
                    val name = if (nameIdx >= 0) c.getString(nameIdx) ?: "Unknown" else "Unknown"
                    val size = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
                    val date = if (dateIdx >= 0) c.getLong(dateIdx) * 1000L else System.currentTimeMillis()
                    val mime = if (mimeIdx >= 0) c.getString(mimeIdx) ?: "application/octet-stream" else "application/octet-stream"
                    val path = if (dataIdx >= 0) c.getString(dataIdx) ?: "" else ""

                    val ext = name.substringAfterLast(".", "").lowercase()
                    val cat = resolveCategory(mime, ext)

                    if (category == FileCategory.ALL || cat == category) {
                        val contentUri = ContentUris.withAppendedId(uri, id).toString()
                        items.add(
                            FileItem(
                                uriString = contentUri,
                                path = path,
                                name = name,
                                sizeBytes = size,
                                lastModified = date,
                                mimeType = mime,
                                extension = ext,
                                category = cat,
                                isSuspicious = ext == "apk" && (name.contains("mod", ignoreCase = true) || name.contains("hack", ignoreCase = true))
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}

        items
    }

    suspend fun getLargeFiles(thresholdBytes: Long = 100 * 1024 * 1024L): List<FileItem> = withContext(Dispatchers.IO) {
        val all = queryFiles(FileCategory.ALL)
        all.filter { it.sizeBytes >= thresholdBytes }.sortedByDescending { it.sizeBytes }
    }

    /**
     * Reliable Multi-Stage Duplicate Detection Engine:
     * Stage 1: Group candidates by (name, extension, size).
     * Stage 2: Calculate SHA-256 stream hashes for candidates and match exact byte contents.
     */
    suspend fun findDuplicateFiles(): List<DuplicateFileGroup> = withContext(Dispatchers.IO) {
        val allFiles = queryFiles(FileCategory.ALL).filter { it.sizeBytes > 1024L } // Ignore 0-byte or tiny files

        // Stage 1: Candidate grouping by size and extension
        val candidateGroups = allFiles.groupBy { "${it.sizeBytes}_${it.extension.lowercase()}" }
            .filter { it.value.size > 1 }

        val exactDuplicateGroups = mutableListOf<DuplicateFileGroup>()

        // Stage 2: Compute SHA-256 for candidate files
        for ((key, candidates) in candidateGroups) {
            val hashToFiles = mutableMapOf<String, MutableList<FileItem>>()

            for (file in candidates) {
                val hash = calculateSha256(file.path)
                if (hash != null) {
                    val updated = file.copy(sha256 = hash)
                    hashToFiles.getOrPut(hash) { mutableListOf() }.add(updated)
                }
            }

            for ((hash, files) in hashToFiles) {
                if (files.size > 1) {
                    val original = files.first()
                    val duplicates = files.drop(1)
                    val reclaimable = duplicates.sumOf { it.sizeBytes }
                    exactDuplicateGroups.add(
                        DuplicateFileGroup(
                            fileKey = hash.take(12),
                            original = original,
                            duplicates = duplicates,
                            reclaimableBytes = reclaimable
                        )
                    )
                }
            }
        }

        exactDuplicateGroups.sortedByDescending { it.reclaimableBytes }
    }

    suspend fun deleteFileItem(item: FileItem): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val uri = Uri.parse(item.uriString)
            val deletedRows = context.contentResolver.delete(uri, null, null)
            if (deletedRows > 0) {
                true
            } else {
                // Fallback to File.delete if path accessible
                val f = File(item.path)
                f.exists() && f.delete()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveCategory(mime: String, ext: String): FileCategory {
        val ml = mime.lowercase()
        val el = ext.lowercase()
        return when {
            ml.startsWith("image/") || el in listOf("jpg", "jpeg", "png", "webp", "gif", "svg") -> FileCategory.IMAGES
            ml.startsWith("video/") || el in listOf("mp4", "mkv", "avi", "mov", "webm", "3gp") -> FileCategory.VIDEOS
            ml.startsWith("audio/") || el in listOf("mp3", "m4a", "wav", "aac", "ogg", "flac") -> FileCategory.AUDIO
            ml.contains("pdf") || el == "pdf" || el in listOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt") -> FileCategory.DOCUMENTS
            el in listOf("zip", "rar", "7z", "tar", "gz") -> FileCategory.ARCHIVES
            ml == "application/vnd.android.package-archive" || el == "apk" -> FileCategory.APKS
            el in listOf("download", "crdownload") -> FileCategory.DOWNLOADS
            else -> FileCategory.OTHER
        }
    }

    private fun calculateSha256(filePath: String): String? {
        if (filePath.isBlank()) return null
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) return null

        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            FileInputStream(file).use { fis ->
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    digest.update(buffer, 0, bytesRead)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }
}
