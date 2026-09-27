package com.lightrumor

import org.junit.Assert.*
import org.junit.Test

class EditHistoryCatalogTest {

    @Test
    fun testParamsToJsonAndBackRoundTrip() {
        val original = DevelopmentParams(
            kelvin = 5600.0f,
            tint = -8.0f,
            exposureEV = 0.85f,
            contrast = 20.0f,
            highlights = -40.0f,
            shadows = 35.0f,
            whites = 10.0f,
            blacks = -15.0f,
            vibrance = 15.0f,
            saturation = -5.0f,
            dehaze = 12.0f,
            clarity = 8.0f,
            texture = 6.0f,
            sharpeningAmount = 50.0f,
            sharpeningRadius = 1.0f,
            sharpeningDetail = 25.0f,
            sharpeningMasking = 15.0f,
            luminanceNR = 20.0f,
            chromaNR = 30.0f,
            colorProfile = "cinetone",
            isMonochrome = false
        )
        original.hslBands[1] = HSLBandAdjust(hueShift = 12.0f, saturation = -8.0f, luminance = 14.0f) // Orange
        original.toneCurveLUT = floatArrayOf(0.0f, 0.25f, 0.5f, 0.75f, 1.0f)

        val json = EditHistoryCatalog.paramsToJson(original)
        assertNotNull(json)
        assertTrue(json.contains("\"exposureEV\":0.85"))

        val restored = EditHistoryCatalog.jsonToParams(json)
        assertEquals(original.kelvin, restored.kelvin, 0.01f)
        assertEquals(original.exposureEV, restored.exposureEV, 0.01f)
        assertEquals(original.contrast, restored.contrast, 0.01f)
        assertEquals(original.highlights, restored.highlights, 0.01f)
        assertEquals(original.shadows, restored.shadows, 0.01f)
        assertEquals(original.hslBands[1].hueShift, restored.hslBands[1].hueShift, 0.01f)
        assertArrayEquals(original.toneCurveLUT, restored.toneCurveLUT, 0.01f)
    }

    @Test
    fun testMasksToJsonAndBackRoundTrip() {
        val originalMasks = listOf(
            MaskLayerState(
                id = "mask_1",
                name = "Sky Gradient",
                type = MaskType.LINEAR_GRADIENT,
                enabled = true,
                inverted = false,
                opacity = 0.8f,
                linearStartX = 0.5f,
                linearStartY = 0.0f,
                linearEndX = 0.5f,
                linearEndY = 0.4f,
                linearFeather = 0.2f,
                adjustments = LocalAdjustmentState(exposureEV = -0.75f, highlights = -25f)
            ),
            MaskLayerState(
                id = "mask_2",
                name = "Subject Radial",
                type = MaskType.RADIAL_GRADIENT,
                enabled = true,
                inverted = true,
                opacity = 0.95f,
                radialCenterX = 0.45f,
                radialCenterY = 0.55f,
                radialRadiusX = 0.3f,
                radialRadiusY = 0.25f,
                radialFeather = 0.15f,
                adjustments = LocalAdjustmentState(exposureEV = 0.5f, clarity = 20f)
            )
        )

        val json = EditHistoryCatalog.masksToJson(originalMasks)
        assertNotNull(json)
        assertTrue(json.contains("Sky Gradient"))

        val restored = EditHistoryCatalog.jsonToMasks(json)
        assertEquals(2, restored.size)
        assertEquals("Sky Gradient", restored[0].name)
        assertEquals(MaskType.LINEAR_GRADIENT, restored[0].type)
        assertEquals(-0.75f, restored[0].adjustments.exposureEV, 0.01f)

        assertEquals("Subject Radial", restored[1].name)
        assertEquals(MaskType.RADIAL_GRADIENT, restored[1].type)
        assertTrue(restored[1].inverted)
        assertEquals(0.5f, restored[1].adjustments.exposureEV, 0.01f)
    }
}
