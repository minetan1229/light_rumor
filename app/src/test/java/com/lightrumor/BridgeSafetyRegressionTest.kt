package com.lightrumor

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BridgeSafetyRegressionTest {

    @Test
    fun testXmpPresetXmlUnescapeRoundTrip() {
        val original = XmpPreset(
            name = "B&W <Classic> \"Film\"",
            category = "FILM & RETRO",
            params = DevelopmentParams(colorProfile = "Custom & Vivid", exposureEV = 0.5f)
        )
        val xmp1 = XmpPresetParser.serializeToXmp(original)
        val parsed1 = XmpPresetParser.parseXmpString(xmp1)!!
        assertEquals(original.name, parsed1.name)
        assertEquals(original.category, parsed1.category)
        assertEquals("Custom & Vivid", parsed1.params.colorProfile)

        val xmp2 = XmpPresetParser.serializeToXmp(parsed1)
        val parsed2 = XmpPresetParser.parseXmpString(xmp2)!!
        assertEquals(original.name, parsed2.name)
    }

    @Test
    fun testXmpPresetParsesAcrLensBoolean1AndManualDistortion() {
        val xmp = """
            <x:xmpmeta xmlns:x="adobe:ns:meta/">
             <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
              <rdf:Description xmlns:crs="http://ns.adobe.com/camera-raw-settings/1.0/"
               crs:Temperature="5600"
               crs:LensProfileEnable="1"
               crs:LensManualDistortionAmount="-12.5"
               crs:VignetteAmount="20.0" />
             </rdf:RDF>
            </x:xmpmeta>
        """.trimIndent()
        val parsed = XmpPresetParser.parseXmpString(xmp)!!
        assertTrue(parsed.params.lensCorrection.enableProfileCorrection)
        assertEquals(-12.5f, parsed.params.lensCorrection.distortionCorrection, 0.01f)
        assertEquals(20.0f, parsed.params.lensCorrection.vignettingCorrection, 0.01f)
    }

    @Test
    fun testXmpSidecarDollarAndBackslashOverwriteSafety() = runBlocking {
        val dir = File(System.getProperty("java.io.tmpdir"), "lr_xmp_test_${System.nanoTime()}")
        dir.mkdirs()
        try {
            val photo = File(dir, "sample.dng").apply { writeText("dummy") }
            val meta = CullingItemMetadata(id = "test-1", filePath = photo.absolutePath, rating = 4, lensModel = "Lens \$1\\A", fNumber = "f/2.8\"x")
            val params = DevelopmentParams(colorProfile = "Film \$0\\Pro")

            assertTrue(XmpSidecarManager.writeSidecarDirect(photo.absolutePath, meta, params, setOf("lensModel", "fNumber")).isSuccess)
            assertTrue(XmpSidecarManager.writeSidecarDirect(photo.absolutePath, meta, params, setOf("lensModel", "fNumber")).isSuccess)

            val loaded = XmpSidecarManager.readSidecar(photo.absolutePath)!!
            assertEquals("Lens \$1\\A", loaded.first.lensModel)
            assertEquals("Film \$0\\Pro", loaded.second.colorProfile)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun testHistoryCatalogSerializerHandlesNaNAndInfinity() {
        val params = DevelopmentParams(
            exposureEV = Float.NaN,
            contrast = Float.POSITIVE_INFINITY,
            highlights = Float.NEGATIVE_INFINITY
        )
        val json = HistoryCatalogJsonSerializer.paramsToJson(params)
        val restored = HistoryCatalogJsonSerializer.jsonToParams(json)
        assertEquals(0.0f, restored.exposureEV, 0.001f)
        assertEquals(0.0f, restored.contrast, 0.001f)
        assertEquals(0.0f, restored.highlights, 0.001f)
    }

    @Test
    fun testDirectExifNormalizeDateTime() {
        assertEquals("2026:09:20 12:30:00", DirectExifWriter.normalizeExifDateTime("2026/09/20 12:30"))
        assertEquals("2026:09:20 12:30:45", DirectExifWriter.normalizeExifDateTime("2026-09-20T12:30:45Z"))
    }
}
