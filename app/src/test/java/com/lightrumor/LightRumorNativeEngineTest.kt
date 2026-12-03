package com.lightrumor

import org.junit.Assert.assertEquals
import org.junit.Test

class LightRumorNativeEngineTest {

    @Test
    fun testResolveExportFormatMatchesCanonicalIds() {
        assertEquals(ExportFormat.JPEG, LightRumorNativeEngine.resolveExportFormat(0))
        assertEquals(ExportFormat.TIFF16, LightRumorNativeEngine.resolveExportFormat(1))
        assertEquals(ExportFormat.TIFF8, LightRumorNativeEngine.resolveExportFormat(2))
        assertEquals(ExportFormat.WebP, LightRumorNativeEngine.resolveExportFormat(3))
        assertEquals(ExportFormat.LinearDNG, LightRumorNativeEngine.resolveExportFormat(4))
        assertEquals(ExportFormat.JPEG, LightRumorNativeEngine.resolveExportFormat(-1))
        assertEquals(ExportFormat.JPEG, LightRumorNativeEngine.resolveExportFormat(999))
    }

    @Test
    fun testResolveColorSpaceMatchesCanonicalIds() {
        assertEquals(ColorSpace.LinearRec2020, LightRumorNativeEngine.resolveColorSpace(0))
        assertEquals(ColorSpace.LinearSRGB, LightRumorNativeEngine.resolveColorSpace(1))
        assertEquals(ColorSpace.ACEScg, LightRumorNativeEngine.resolveColorSpace(2))
        assertEquals(ColorSpace.sRGB, LightRumorNativeEngine.resolveColorSpace(3))
        assertEquals(ColorSpace.DisplayP3, LightRumorNativeEngine.resolveColorSpace(4))
        assertEquals(ColorSpace.AdobeRGB, LightRumorNativeEngine.resolveColorSpace(5))
        assertEquals(ColorSpace.sRGB, LightRumorNativeEngine.resolveColorSpace(-1))
        assertEquals(ColorSpace.sRGB, LightRumorNativeEngine.resolveColorSpace(999))
    }
}
