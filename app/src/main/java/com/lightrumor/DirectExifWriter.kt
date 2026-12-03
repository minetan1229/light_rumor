package com.lightrumor

import android.content.Context
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 端末情報・EXIFメタデータを実際の画像ファイルおよびXMPサイドカーに直接書き込み保存するライター。
 * - 写真ファイル自体のEXIFタグ (TAG_MODEL, TAG_MAKE, TAG_LENS_MODEL, TAG_F_NUMBER, TAG_EXPOSURE_TIME 等) を直接書き換え
 * - Adobe XMPサイドカー (.xmp) にも完全同期書き出し
 */
enum class ExifSaveResult {
    SUCCESS_FILE,    // 実画像ファイルに直接EXIF書き込み成功
    SUCCESS_SIDECAR, // XMPサイドカーファイルに保存成功
    FAILED           // 保存失敗
}

object DirectExifWriter {

    suspend fun writeMetadataDetailed(
        context: Context,
        item: PhotoItem,
        meta: CullingItemMetadata
    ): ExifSaveResult = withContext(Dispatchers.IO) {
        var sidecarSuccess = false
        var fileSuccess = false

        // 1. XMP サイドカーへの書き込み (ローカルファイルパスがある場合)
        if (item.filePath.isNotEmpty()) {
            val res = XmpSidecarManager.writeSidecarDirect(
                imageFilePath = item.filePath,
                meta = meta,
                params = item.developParams,
                modifiedFields = setOf("cameraModel", "cameraMake", "lensModel", "fNumber", "exposureTime", "isoSpeed", "focalLength", "captureDate")
            )
            sidecarSuccess = res.isSuccess
        }

        // 2. 実画像ファイル (JPEG / DNG / TIFF 等) の EXIF タグへの直接バイナリ書き込み
        val isRaw = ThumbnailLoader.isRawFile(item.filePath.ifEmpty { item.fileName })
        if (isRaw) {
            return@withContext if (sidecarSuccess) ExifSaveResult.SUCCESS_SIDECAR else ExifSaveResult.FAILED
        }

        try {
            val isSupportedFormat = isWritableExifFormat(item.filePath, item.uri, context)
            if (isSupportedFormat) {
                var exifToSave: ExifInterface? = null

                if (item.filePath.isNotEmpty()) {
                    try {
                        val f = File(item.filePath)
                        if (f.exists() && f.canWrite()) {
                            val fileExif = ExifInterface(f.absolutePath)
                            applyMetadataToExif(fileExif, meta)
                            fileExif.saveAttributes()
                            fileSuccess = true
                        }
                    } catch (_: Throwable) {
                        // File-path write failed (e.g., Scoped Storage); fall back to content:// FD below
                    }
                }

                // content:// URI の場合、ParcelFileDescriptor を "rw" で開いて直接 EXIF を上書き保存
                if (!fileSuccess && item.uri.scheme == "content") {
                    try {
                        context.contentResolver.openFileDescriptor(item.uri, "rw")?.use { pfd ->
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                val fdExif = ExifInterface(pfd.fileDescriptor)
                                applyMetadataToExif(fdExif, meta)
                                fdExif.saveAttributes()
                                fileSuccess = true
                            }
                        }
                    } catch (_: Throwable) {
                        // content URI が読み取り専用の場合は XMP サイドカーのみ保存
                    }
                }
            }
        } catch (e: Throwable) {
            e.printStackTrace()
        }

        when {
            fileSuccess -> ExifSaveResult.SUCCESS_FILE
            sidecarSuccess -> ExifSaveResult.SUCCESS_SIDECAR
            else -> ExifSaveResult.FAILED
        }
    }

    suspend fun writeMetadata(
        context: Context,
        item: PhotoItem,
        meta: CullingItemMetadata
    ): Boolean {
        val res = writeMetadataDetailed(context, item, meta)
        return res != ExifSaveResult.FAILED
    }


    private fun isWritableExifFormat(filePath: String, uri: Uri, context: Context): Boolean {
        if (filePath.isNotEmpty()) {
            val ext = filePath.substringAfterLast('.', "").lowercase()
            return ext in setOf("jpg", "jpeg", "dng", "webp")
        }
        val type = context.contentResolver.getType(uri)?.lowercase() ?: ""
        if (type.contains("jpeg") || type.contains("jpg") || type.contains("webp") || type.contains("dng")) {
            return true
        }
        val path = uri.path?.lowercase() ?: ""
        val ext = path.substringAfterLast('.', "")
        return ext in setOf("jpg", "jpeg", "dng", "webp")
    }

    private fun applyMetadataToExif(exif: ExifInterface, meta: CullingItemMetadata) {
        // 1. 端末情報 (カメラ機種名・メーカー・レンズ名)
        val resolvedMake = meta.cameraMake.ifEmpty {
            meta.cameraModel.split(" ").firstOrNull() ?: ""
        }
        if (resolvedMake.isNotEmpty()) {
            exif.setAttribute(ExifInterface.TAG_MAKE, resolvedMake)
        }
        if (meta.cameraModel.isNotEmpty()) {
            val cleanModel = if (resolvedMake.isNotEmpty() &&
                meta.cameraModel.startsWith("$resolvedMake ", ignoreCase = true)
            ) {
                meta.cameraModel.substring(resolvedMake.length).trim()
            } else {
                meta.cameraModel
            }
            exif.setAttribute(ExifInterface.TAG_MODEL, cleanModel.ifEmpty { meta.cameraModel })
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && meta.lensModel.isNotEmpty()) {
            exif.setAttribute(ExifInterface.TAG_LENS_MODEL, meta.lensModel)
        }

        // 2. 露出・光学パラメータ
        if (meta.fNumber.isNotEmpty()) {
            val fn = meta.fNumber.removePrefix("f/").trim().toDoubleOrNull()
            if (fn != null) {
                exif.setAttribute(ExifInterface.TAG_F_NUMBER, fn.toString())
            }
        }

        if (meta.exposureTime.isNotEmpty()) {
            val rawSec = parseExposureTimeToSeconds(meta.exposureTime)
            if (rawSec != null) {
                exif.setAttribute(ExifInterface.TAG_EXPOSURE_TIME, rawSec.toString())
            }
        }

        if (meta.isoSpeed.isNotEmpty()) {
            val iso = meta.isoSpeed.replace(Regex("[^0-9]"), "")
            if (iso.isNotEmpty()) {
                exif.setAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS, iso)
            }
        }

        if (meta.focalLength.isNotEmpty()) {
            val fl = meta.focalLength.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
            if (fl != null) {
                val flInt = kotlin.math.round((fl * 10.0)).toLong()
                exif.setAttribute(ExifInterface.TAG_FOCAL_LENGTH, "$flInt/10")
            }
        }

        // 3. 撮影日時 (EXIF 2.32: YYYY:MM:DD HH:MM:SS)
        if (meta.captureDate.isNotEmpty()) {
            val formattedDate = normalizeExifDateTime(meta.captureDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, formattedDate)
            exif.setAttribute(ExifInterface.TAG_DATETIME, formattedDate)
        }
    }

    internal fun normalizeExifDateTime(raw: String): String {
        val trimmed = raw.trim().replace("T", " ").replace("-", ":").replace("/", ":")
        val base = trimmed.substringBefore(".").substringBefore("Z").substringBefore("+").trim()
        val parts = base.split(" ")
        if (parts.size == 2) {
            val datePart = parts[0]
            val timeParts = parts[1].split(":")
            val normalizedTime = when (timeParts.size) {
                1 -> "${timeParts[0].padStart(2, '0')}:00:00"
                2 -> "${timeParts[0].padStart(2, '0')}:${timeParts[1].padStart(2, '0')}:00"
                else -> "${timeParts[0].padStart(2, '0')}:${timeParts[1].padStart(2, '0')}:${timeParts[2].padStart(2, '0')}"
            }
            return "$datePart $normalizedTime"
        }
        return base
    }

    private fun parseExposureTimeToSeconds(text: String): Double? {
        val clean = text.removeSuffix("s").trim()
        if (clean.contains("/")) {
            val parts = clean.split("/")
            if (parts.size == 2) {
                val num = parts[0].toDoubleOrNull() ?: return null
                val den = parts[1].toDoubleOrNull() ?: return null
                if (den != 0.0) return num / den
            }
        }
        return clean.toDoubleOrNull()
    }
}
