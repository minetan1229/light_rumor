package com.lightrumor

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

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

    @Test
    fun testXmpSidecarNonExistentFileReturnsNull() = runBlocking {
        val result = XmpSidecarManager.readSidecar("non_existent_file_path_12345.arw")
        assertNull(result)
    }

    @Test
    fun testXmpSidecarReadWriteRoundtrip() = runBlocking {
        val tempImage = File.createTempFile("test_sample_photo_", ".ARW")
        tempImage.deleteOnExit()
        val sidecarFile = XmpSidecarManager.getSidecarFile(tempImage.absolutePath)
        sidecarFile.deleteOnExit()

        try {
            val meta = CullingItemMetadata(id = tempImage.absolutePath, filePath = tempImage.absolutePath).apply {
                rating = 4
                pickStatus = PickStatus.PICKED
                colorLabel = ColorLabel.RED
                cameraMake = "SONY"
                cameraModel = "ILCE-7RM5"
                lensModel = "FE 50mm F1.2 GM"
                captureDate = "2026-09-28T01:00:00"
            }

            val params = DevelopmentParams().apply {
                exposureEV = 0.75f
                kelvin = 5600f
                tint = 12.0f
                contrast = 15f
                highlights = -20f
                shadows = 25f
                whites = 10f
                blacks = -5f
                vibrance = 10f
                saturation = -5f
                clarity = 8f
                dehaze = 12f
                sharpeningAmount = 45f
                sharpeningRadius = 1.2f
                sharpeningDetail = 30f
                sharpeningMasking = 15f
                chromaNR = 25f
                chromaNRDetail = 50f
                chromaNRSmoothness = 50f
                hslBands[0].hueShift = 5f
                hslBands[0].saturation = -10f
                hslBands[0].luminance = 3f
                splitToning.highlightsHue = 45f
                splitToning.highlightsSat = 20f
                splitToning.shadowsHue = 215f
                splitToning.shadowsSat = 15f
                splitToning.balance = -10f
                lensCorrection.enableProfileCorrection = true
                lensCorrection.distortionCorrection = 100f
                lensCorrection.vignettingCorrection = 80f
            }

            val modifiedFields = setOf("captureDate", "cameraModel", "cameraMake", "lensModel")
            val writeResult = XmpSidecarManager.writeSidecarDirect(tempImage.absolutePath, meta, params, modifiedFields)

            assertTrue("writeSidecarDirect should succeed", writeResult.isSuccess)
            assertTrue("XMP sidecar file must exist on disk", sidecarFile.exists())

            val roundtrip = XmpSidecarManager.readSidecar(tempImage.absolutePath)
            assertNotNull("readSidecar should return parsed data", roundtrip)

            val (readMeta, readParams) = roundtrip!!

            // Metadata assertions
            assertEquals(4, readMeta.rating)
            assertEquals(PickStatus.PICKED, readMeta.pickStatus)
            assertEquals(ColorLabel.RED, readMeta.colorLabel)
            assertEquals("SONY", readMeta.cameraMake)
            assertEquals("ILCE-7RM5", readMeta.cameraModel)
            assertEquals("FE 50mm F1.2 GM", readMeta.lensModel)
            assertEquals("2026-09-28T01:00:00", readMeta.captureDate)

            // Basic Tone & Color assertions
            assertEquals(0.75f, readParams.exposureEV, 0.01f)
            assertEquals(5600f, readParams.kelvin, 1.0f)
            assertEquals(12.0f, readParams.tint, 0.1f)
            assertEquals(15f, readParams.contrast, 0.1f)
            assertEquals(-20f, readParams.highlights, 0.1f)
            assertEquals(25f, readParams.shadows, 0.1f)
            assertEquals(10f, readParams.whites, 0.1f)
            assertEquals(-5f, readParams.blacks, 0.1f)
            assertEquals(10f, readParams.vibrance, 0.1f)
            assertEquals(-5f, readParams.saturation, 0.1f)
            assertEquals(8f, readParams.clarity, 0.1f)
            assertEquals(12f, readParams.dehaze, 0.1f)

            // Detail & NR assertions
            assertEquals(45f, readParams.sharpeningAmount, 0.1f)
            assertEquals(1.2f, readParams.sharpeningRadius, 0.01f)
            assertEquals(30f, readParams.sharpeningDetail, 0.1f)
            assertEquals(15f, readParams.sharpeningMasking, 0.1f)
            assertEquals(25f, readParams.chromaNR, 0.1f)
            assertEquals(50f, readParams.chromaNRDetail, 0.1f)
            assertEquals(50f, readParams.chromaNRSmoothness, 0.1f)

            // HSL Band assertions
            assertEquals(5f, readParams.hslBands[0].hueShift, 0.1f)
            assertEquals(-10f, readParams.hslBands[0].saturation, 0.1f)
            assertEquals(3f, readParams.hslBands[0].luminance, 0.1f)

            // Split Toning assertions
            assertEquals(45f, readParams.splitToning.highlightsHue, 0.1f)
            assertEquals(20f, readParams.splitToning.highlightsSat, 0.1f)
            assertEquals(215f, readParams.splitToning.shadowsHue, 0.1f)
            assertEquals(15f, readParams.splitToning.shadowsSat, 0.1f)
            assertEquals(-10f, readParams.splitToning.balance, 0.1f)

            // Lens correction assertions
            assertTrue(readParams.lensCorrection.enableProfileCorrection)
            assertEquals(100f, readParams.lensCorrection.distortionCorrection, 0.1f)
            assertEquals(80f, readParams.lensCorrection.vignettingCorrection, 0.1f)
        } finally {
            if (sidecarFile.exists()) sidecarFile.delete()
            if (tempImage.exists()) tempImage.delete()
        }
    }
}
