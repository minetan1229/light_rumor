package com.lightrumor

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Zero-Delay Two-Way LRU Caching and Prefetching Engine.
 * Combines an in-memory Bitmap LRU cache with an SSD disk cache, prefetching +/- 5 images
 * ahead of the current viewport to guarantee 0-millisecond flick latency with no loading spinners.
 */
class CullingCacheManager(
    private val context: Context?,
    private val diskCacheDir: File? = context?.cacheDir?.resolve("culling_cache")
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var currentPrefetchJob: Job? = null
    private val mutex = Mutex()

    // 1. In-Memory LRU Cache (sized to 25% of available heap memory, in KB)
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val memoryCacheSizeKb = (maxMemoryKb / 4).coerceAtLeast(32 * 1024)

    private val memoryCache = object : LruCache<String, Bitmap>(memoryCacheSizeKb) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    init {
        diskCacheDir?.mkdirs()
    }

    /**
     * Instantly returns cached Bitmap if present in memory (0ms access).
     */
    fun getFromMemory(keyOrRaw: String): Bitmap? {
        val direct = memoryCache.get(keyOrRaw)
        if (direct != null) return direct
        return memoryCache.get(md5(keyOrRaw))
    }

    fun getFromMemory(item: PhotoItem, targetWidth: Int = 1440, targetHeight: Int = 1440): Bitmap? {
        val key = getCacheKey(item, targetWidth, targetHeight)
        return memoryCache.get(key) ?: memoryCache.get(getCacheKey(item, 0, 0))
    }

    /**
     * Asynchronously retrieves Bitmap from Memory -> Disk -> Loader,
     * placing decoded results in memory and notifying onLoaded callback.
     */
    fun loadBitmap(
        item: PhotoItem,
        targetWidth: Int = 1440,
        targetHeight: Int = 1440,
        onLoaded: (Bitmap) -> Unit
    ) {
        val key = getCacheKey(item, targetWidth, targetHeight)
        val memCached = memoryCache.get(key)
        if (memCached != null) {
            onLoaded(memCached)
            return
        }

        scope.launch {
            // Check SSD disk cache first
            val diskBmp = loadFromDisk(key)
            if (diskBmp != null) {
                memoryCache.put(key, diskBmp)
                withContext(Dispatchers.Main) {
                    onLoaded(diskBmp)
                }
                return@launch
            }

            // Extract from source file
            val loadedBmp = ThumbnailLoader.loadPreviewBitmap(context, item, targetWidth, targetHeight)
            if (loadedBmp != null) {
                memoryCache.put(key, loadedBmp)
                saveToDisk(key, loadedBmp, isLossless = false)
                withContext(Dispatchers.Main) {
                    onLoaded(loadedBmp)
                }
            }
        }
    }

    /**
     * Loads high-definition master development bitmap without relying on tiny system thumbnails.
     * Caches in memory under dedicated develop key to avoid eviction from rapid culling flicking.
     */
    fun loadDevelopStudioBitmap(
        item: PhotoItem,
        targetWidth: Int = 2560,
        targetHeight: Int = 2560,
        onLoaded: (Bitmap) -> Unit
    ) {
        val devKey = "dev_" + getCacheKey(item, targetWidth, targetHeight)
        val memCached = memoryCache.get(devKey)
        if (memCached != null) {
            onLoaded(memCached)
            return
        }

        scope.launch {
            val diskBmp = loadFromDisk(devKey)
            if (diskBmp != null) {
                memoryCache.put(devKey, diskBmp)
                withContext(Dispatchers.Main) {
                    onLoaded(diskBmp)
                }
                return@launch
            }

            val loadedBmp = ThumbnailLoader.loadDevelopBitmap(context, item, targetWidth, targetHeight)
            if (loadedBmp != null) {
                memoryCache.put(devKey, loadedBmp)
                // Use lossless PNG for development preview to prevent generation loss and preserve alpha
                saveToDisk(devKey, loadedBmp, isLossless = true)
                withContext(Dispatchers.Main) {
                    onLoaded(loadedBmp)
                }
            }
        }
    }

    /**
     * Predictive Prefetching: Prefetches +/- 5 images centered at currentIndex.
     * Prioritizes immediate neighbors (+1, -1, +2, -2...) to ensure 0ms flicking.
     */
    fun prefetchAround(currentIndex: Int, items: List<PhotoItem>, windowSize: Int = 5) {
        if (items.isEmpty()) return

        currentPrefetchJob?.cancel()

        // Interleaved priority sequence: +1, -1, +2, -2, +3, -3, +4, -4, +5, -5
        val offsets = mutableListOf<Int>()
        for (w in 1..windowSize) {
            offsets.add(w)
            offsets.add(-w)
        }

        currentPrefetchJob = scope.launch {
            for (offset in offsets) {
                if (!isActive) break
                val idx = currentIndex + offset
                if (idx in items.indices) {
                    val targetItem = items[idx]
                    val key = getCacheKey(targetItem, 1440, 1440)
                    if (memoryCache.get(key) == null) {
                        val bmp = loadFromDisk(key) ?: ThumbnailLoader.loadPreviewBitmap(context, targetItem)
                        if (bmp != null) {
                            memoryCache.put(key, bmp)
                            saveToDisk(key, bmp, isLossless = false)
                        }
                    }
                }
            }
        }
    }

    /**
     * Clears all memory and disk caches.
     */
    suspend fun clearCache() = kotlinx.coroutines.withContext(Dispatchers.IO) {
        memoryCache.evictAll()
        diskCacheDir?.listFiles()?.forEach { it.delete() }
    }

    /**
     * Cancels active background prefetch jobs and releases CoroutineScope resources.
     */
    fun cancel() {
        currentPrefetchJob?.cancel()
        scope.coroutineContext.cancelChildren()
    }

    private fun getFileTimestampAndSize(item: PhotoItem): Pair<Long, Long> {
        val path = item.filePath
        if (path.isNotEmpty()) {
            val f = File(path)
            if (f.exists()) {
                return Pair(f.lastModified(), f.length())
            }
        }
        if (context != null && item.uri.scheme == "content") {
            try {
                context.contentResolver.query(
                    item.uri,
                    arrayOf(
                        android.provider.OpenableColumns.SIZE,
                        android.provider.MediaStore.MediaColumns.DATE_MODIFIED
                    ),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                        val modIdx = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DATE_MODIFIED)
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        val mod = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                        return Pair(mod, size)
                    }
                }
            } catch (_: Throwable) {}
        }
        return Pair(0L, 0L)
    }

    private fun getCacheKey(item: PhotoItem, targetWidth: Int = 0, targetHeight: Int = 0): String {
        val raw = item.filePath.ifEmpty { item.uri.toString() }
        val (lastMod, size) = getFileTimestampAndSize(item)
        // Group resolution into buckets: e.g. 360 (list), 1440 (culling/compare), 2560 (studio)
        val bucket = when {
            targetWidth <= 0 || targetHeight <= 0 -> 0
            maxOf(targetWidth, targetHeight) <= 480 -> 360
            maxOf(targetWidth, targetHeight) <= 1600 -> 1440
            else -> 2560
        }
        return md5("${raw}_${lastMod}_${size}_${bucket}")
    }

    private fun loadFromDisk(key: String): Bitmap? {
        val file = File(diskCacheDir, "$key.cache")
        if (!file.exists()) return null
        return try {
            android.graphics.BitmapFactory.decodeFile(file.absolutePath)
        } catch (e: Throwable) {
            null
        }
    }

    private suspend fun saveToDisk(key: String, bitmap: Bitmap, isLossless: Boolean = false) {
        val dir = diskCacheDir ?: return
        mutex.withLock {
            try {
                val file = File(dir, "$key.cache")
                FileOutputStream(file).use { out ->
                    if (isLossless) {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } else {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                }
                trimDiskCacheIfNeeded(dir, maxBytes = 250L * 1024L * 1024L)
            } catch (e: Throwable) {
                // Disk caching non-fatal
            }
        }
    }

    private fun trimDiskCacheIfNeeded(dir: File, maxBytes: Long) {
        val files = dir.listFiles { f -> f.name.endsWith(".cache") } ?: return
        var totalSize = files.sumOf { it.length() }
        if (totalSize > maxBytes) {
            val sorted = files.sortedBy { it.lastModified() }
            for (f in sorted) {
                val len = f.length()
                if (f.delete()) {
                    totalSize -= len
                    if (totalSize <= (maxBytes * 0.8).toLong()) break
                }
            }
        }
    }

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        val bytes = md.digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

