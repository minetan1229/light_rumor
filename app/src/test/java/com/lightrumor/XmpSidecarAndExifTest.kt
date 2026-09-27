package com.lightrumor

import org.junit.Assert.*
import org.junit.Test

class XmpSidecarAndExifTest {

    @Test
    fun testIsRawFileDetection() {
        val rawExtensions = listOf(
            "sample.ARW", "sample.arw",
            "photo.CR2", "photo.cr2",
            "photo.CR3", "photo.cr3",
            "shot.NEF", "shot.nef",
            "image.DNG", "image.dng",
            "fuji.RAF", "fuji.raf",
            "olympus.ORF", "olympus.orf",
            "panasonic.RW2", "panasonic.rw2"
        )
        for (file in rawExtensions) {
            assertTrue("Expected $file to be recognized as RAW", ThumbnailLoader.isRawFile(file))
        }

        val nonRawFiles = listOf(
            "image.jpg", "IMAGE.JPEG",
            "photo.png", "graphic.webp",
            "document.pdf", "text.txt"
        )
        for (file in nonRawFiles) {
            assertFalse("Expected $file NOT to be recognized as RAW", ThumbnailLoader.isRawFile(file))
        }
    }
}
