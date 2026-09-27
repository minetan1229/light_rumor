package com.lightrumor

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * Repository responsible for resolving PhotoItem instances from Android URIs,
 * caching RAW files locally for native engine access, and managing cache trimming.
 * Extracted from MainActivity to separate data/file I/O from UI presentation.
 */
class PhotoRepository(
    private val context: Context,
    private val editHistoryCatalog: EditHistoryCatalog
) {

    suspend fun resolvePhotoItem(uri: Uri): PhotoItem {
        var fileName = ""
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex >= 0) {
                            fileName = cursor.getString(nameIndex) ?: ""
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        if (fileName.isEmpty()) {
            val p = uri.path ?: ""
            fileName = File(p).name.ifEmpty { "PHOTO_${System.currentTimeMillis() % 10000}.jpg" }
        }

        var resolvedPath = if (uri.scheme == "file") (uri.path ?: "") else ""
        if (resolvedPath.isEmpty() && ThumbnailLoader.isRawFile(fileName)) {
            try {
                val tempDir = File(context.cacheDir, "raw_cache").apply { if (!exists()) mkdirs() }
                trimRawCache(tempDir)
                val safeRawName = "${uri.toString().hashCode()}_$fileName"
                val tempFile = File(tempDir, safeRawName)
                if (!tempFile.exists() || tempFile.length() == 0L) {
                    val partialFile = File(tempDir, "$safeRawName.tmp")
                    try {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            partialFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (partialFile.exists() && partialFile.length() > 0L) {
                            if (tempFile.exists()) tempFile.delete()
                            partialFile.renameTo(tempFile)
                        }
                    } finally {
                        if (partialFile.exists()) {
                            partialFile.delete()
                        }
                    }
                }
                if (tempFile.exists() && tempFile.length() > 0L) {
                    resolvedPath = tempFile.absolutePath
                }
            } catch (_: Exception) {}
        }

        val existingParams = editHistoryCatalog.getParamsForUri(uri.toString()) ?: DevelopmentParams()
        val existingMasks = editHistoryCatalog.getMasksForUri(uri.toString())

        val item = PhotoItem(
            uri = uri,
            filePath = resolvedPath,
            fileName = fileName,
            isRaw = ThumbnailLoader.isRawFile(fileName),
            developParams = existingParams,
            maskLayers = existingMasks
        )
        editHistoryCatalog.applyMetadataFromCatalog(uri.toString(), item.metadata)
        if (item.metadata.cameraModel.isEmpty() || item.metadata.cameraMake.isEmpty() || item.metadata.width == 0 || item.metadata.height == 0) {
            ThumbnailLoader.extractExif(context, item)
            editHistoryCatalog.saveMetadataOnly(uri.toString(), fileName, resolvedPath, item.metadata)
        }
        return item
    }

    fun trimRawCache(cacheDir: File, maxSizeBytes: Long = 500L * 1024 * 1024) {
        try {
            val files = cacheDir.listFiles()?.filter { it.isFile } ?: return
            var totalSize = files.sumOf { it.length() }
            if (totalSize > maxSizeBytes) {
                val sortedFiles = files.sortedBy { it.lastModified() }
                for (f in sortedFiles) {
                    val len = f.length()
                    if (f.delete()) {
                        totalSize -= len
                        if (totalSize <= (maxSizeBytes * 0.8).toLong()) {
                            break
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }
}
