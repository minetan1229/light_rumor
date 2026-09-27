package com.lightrumor

import org.junit.Assert.*
import org.junit.Test

class DevelopmentParamsTest {

    @Test
    fun testDefaultParamsEqualityAndHashCode() {
        val params1 = DevelopmentParams()
        val params2 = DevelopmentParams()

        assertEquals("Two default instances must be equal", params1, params2)
        assertEquals("Two default instances must have identical hashCode", params1.hashCode(), params2.hashCode())
    }

    @Test
    fun testArrayInequalityChangesEquals() {
        val params1 = DevelopmentParams()
        val params2 = DevelopmentParams()

        // Modify an HSL band in params2
        params2.hslBands[0] = HSLBandAdjust(hueShift = 15.0f, saturation = 5.0f, luminance = -10.0f)
        assertNotEquals("Different HSL bands should make objects not equal", params1, params2)

        // Reset and modify monochromeWeights
        val params3 = DevelopmentParams()
        params3.monochromeWeights[0] = 0.5f
        assertNotEquals("Different monochrome weights should make objects not equal", params1, params3)

        // Reset and modify toneCurveLUT
        val params4 = DevelopmentParams()
        params4.toneCurveLUT = floatArrayOf(0.0f, 0.5f, 1.0f)
        assertNotEquals("Different tone curve LUT should make objects not equal", params1, params4)
    }

    @Test
    fun testDeepCopyIndependence() {
        val original = DevelopmentParams(
            exposureEV = 1.0f,
            kelvin = 6500.0f,
            toneCurveLUT = floatArrayOf(0.1f, 0.2f, 0.3f)
        )
        original.hslBands[0] = HSLBandAdjust(hueShift = 10f, saturation = 20f, luminance = 30f)
        original.geometry = CropTransformParams(cropX = 0.2f, cropY = 0.2f, cropW = 0.6f, cropH = 0.6f)

        val copy = original.deepCopy()

        // Must be equal initially
        assertEquals(original, copy)

        // Mutating copy must NOT affect original
        copy.exposureEV = 2.5f
        assertNotEquals(copy.exposureEV, original.exposureEV)

        copy.hslBands[0].hueShift = 99.0f
        assertNotEquals("Mutating copied HSL band must not affect original", original.hslBands[0].hueShift, copy.hslBands[0].hueShift)

        copy.monochromeWeights[0] = 0.99f
        assertNotEquals("Mutating copied mono weights must not affect original", original.monochromeWeights[0], copy.monochromeWeights[0])

        copy.toneCurveLUT[0] = 0.99f
        assertNotEquals("Mutating copied tone curve LUT must not affect original", original.toneCurveLUT[0], copy.toneCurveLUT[0])

        copy.geometry.cropX = 0.5f
        assertNotEquals("Mutating copied geometry must not affect original", original.geometry.cropX, copy.geometry.cropX)
    }

    @Test
    fun testBatchSyncOptionsMerge() {
        val source = DevelopmentParams(
            kelvin = 7000.0f,
            exposureEV = 1.5f,
            contrast = 30.0f,
            luminanceNR = 80.0f
        )
        source.hslBands[0] = HSLBandAdjust(hueShift = 25.0f)

        val target = DevelopmentParams(
            kelvin = 5000.0f,
            exposureEV = 0.0f,
            contrast = 10.0f,
            luminanceNR = 20.0f
        )

        // Only sync white balance and details, keep tone and color mixer untouched
        val options = BatchSyncOptions(
            syncWhiteBalance = true,
            syncBasicTone = false,
            syncColorMixer = false,
            syncDetailNR = true
        )

        options.merge(src = source, dst = target)

        // White balance should be synced into target
        assertEquals(7000.0f, target.kelvin, 0.001f)

        // Detail NR should be synced into target
        assertEquals(80.0f, target.luminanceNR, 0.001f)

        // Basic tone should NOT be synced (keep target value)
        assertEquals(0.0f, target.exposureEV, 0.001f)
        assertEquals(10.0f, target.contrast, 0.001f)

        // HSL should NOT be synced
        assertEquals(0.0f, target.hslBands[0].hueShift, 0.001f)
    }
}
