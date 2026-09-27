package com.lightrumor

import com.lightrumor.ui.PhotoSortOrder
import com.lightrumor.ui.sortedByOrder
import org.junit.Assert.*
import org.junit.Test

class PhotoSortAndCatalogDeleteTest {

    private fun createPhoto(
        fileName: String,
        captureDate: String,
        rating: Int = 0
    ): PhotoItem {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val field = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }
        val unsafe = field.get(null)
        val allocateMethod = unsafeClass.getMethod("allocateInstance", Class::class.java)
        val item = allocateMethod.invoke(unsafe, PhotoItem::class.java) as PhotoItem

        // フィールドに値をセット
        PhotoItem::class.java.getDeclaredField("fileName").apply {
            isAccessible = true
            set(item, fileName)
        }
        PhotoItem::class.java.getDeclaredField("filePath").apply {
            isAccessible = true
            set(item, "/sdcard/")
        }
        PhotoItem::class.java.getDeclaredField("isRaw").apply {
            isAccessible = true
            setBoolean(item, fileName.endsWith(".dng", ignoreCase = true))
        }

        val meta = CullingItemMetadata(id = fileName, filePath = "/sdcard/").apply {
            this.captureDate = captureDate
            this.rating = rating
        }
        PhotoItem::class.java.getDeclaredField("metadata").apply {
            isAccessible = true
            set(item, meta)
        }
        return item
    }

    @Test
    fun testSortByDateDesc() {
        val p1 = createPhoto("photo1.jpg", "2026/01/10 10:00")
        val p2 = createPhoto("photo2.jpg", "2026/05/20 15:30")
        val p3 = createPhoto("photo3.jpg", "2025/12/31 23:59")

        val sorted = listOf(p1, p2, p3).sortedByOrder(PhotoSortOrder.DATE_DESC)

        assertEquals("photo2.jpg", sorted[0].fileName)
        assertEquals("photo1.jpg", sorted[1].fileName)
        assertEquals("photo3.jpg", sorted[2].fileName)
    }

    @Test
    fun testSortByDateAsc() {
        val p1 = createPhoto("photo1.jpg", "2026/01/10 10:00")
        val p2 = createPhoto("photo2.jpg", "2026/05/20 15:30")
        val p3 = createPhoto("photo3.jpg", "2025/12/31 23:59")

        val sorted = listOf(p1, p2, p3).sortedByOrder(PhotoSortOrder.DATE_ASC)

        assertEquals("photo3.jpg", sorted[0].fileName)
        assertEquals("photo1.jpg", sorted[1].fileName)
        assertEquals("photo2.jpg", sorted[2].fileName)
    }

    @Test
    fun testSortByRatingDesc() {
        val pNoStar = createPhoto("low.jpg", "2026/03/01 10:00", rating = 0)
        val pStar3 = createPhoto("mid.jpg", "2026/02/01 10:00", rating = 3)
        val pStar5New = createPhoto("high_new.jpg", "2026/05/01 10:00", rating = 5)
        val pStar5Old = createPhoto("high_old.jpg", "2026/04/01 10:00", rating = 5)

        val sorted = listOf(pNoStar, pStar3, pStar5Old, pStar5New).sortedByOrder(PhotoSortOrder.RATING_DESC)

        assertEquals("high_new.jpg", sorted[0].fileName) // ★5 & 最新
        assertEquals("high_old.jpg", sorted[1].fileName) // ★5 & やや古い
        assertEquals("mid.jpg", sorted[2].fileName)      // ★3
        assertEquals("low.jpg", sorted[3].fileName)      // ★0
    }

    @Test
    fun testSortByNameAsc() {
        val pB = createPhoto("b_image.jpg", "2026/01/01 10:00")
        val pA = createPhoto("A_image.jpg", "2026/01/01 10:00")
        val pC = createPhoto("c_image.jpg", "2026/01/01 10:00")

        val sorted = listOf(pB, pC, pA).sortedByOrder(PhotoSortOrder.NAME_ASC)

        assertEquals("A_image.jpg", sorted[0].fileName)
        assertEquals("b_image.jpg", sorted[1].fileName)
        assertEquals("c_image.jpg", sorted[2].fileName)
    }

    @Test
    fun testCatalogEntryFilteringLogic() {
        val entries = mutableListOf(
            EditHistoryCatalog.CatalogEntry(uri = "content://photo1", fileName = "photo1.jpg"),
            EditHistoryCatalog.CatalogEntry(uri = "content://photo2", fileName = "photo2.jpg"),
            EditHistoryCatalog.CatalogEntry(uri = "content://photo3", fileName = "photo3.jpg")
        )

        // 1件削除
        val removed = entries.removeAll { it.uri == "content://photo2" }
        assertTrue(removed)
        assertEquals(2, entries.size)
        assertEquals("content://photo1", entries[0].uri)
        assertEquals("content://photo3", entries[1].uri)

        // 存在しないURI
        val removedNonExistent = entries.removeAll { it.uri == "content://not_exist" }
        assertFalse(removedNonExistent)

        // 複数一括削除
        val urisToDelete = setOf("content://photo1", "content://photo3", "content://dummy")
        val countBefore = entries.size
        entries.removeAll { it.uri in urisToDelete }
        val countRemoved = countBefore - entries.size
        assertEquals(2, countRemoved)
        assertTrue(entries.isEmpty())
    }
}
