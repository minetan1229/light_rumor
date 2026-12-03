package com.lightrumor

import com.lightrumor.ui.buildPhotoDevelopColorMatrix
import com.lightrumor.ui.matchMonochromeFilterId
import com.lightrumor.ui.quantizeSliderValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiPreviewAndSyncRegressionTest {

    @Test
    fun testTintAffectsBothRedAndBlueSymmetrically() {
        val neutral = buildPhotoDevelopColorMatrix(DevelopmentParams(tint = 0f)).values
        val magenta = buildPhotoDevelopColorMatrix(DevelopmentParams(tint = 100f)).values
        // Diagonal elements: index 0 = R, index 6 = G, index 12 = B
        assertTrue("Positive tint should boost Red gain", magenta[0] > neutral[0])
        assertTrue("Positive tint should reduce Green gain", magenta[6] < neutral[6])
        assertTrue("Positive tint should boost Blue gain (magenta = R + B)", magenta[12] > neutral[12])
    }

    @Test
    fun testMatchMonochromeFilterIdMatchesPresets() {
        assertEquals("red25a", matchMonochromeFilterId(floatArrayOf(0.60f, 0.30f, 0.10f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)))
        assertEquals("orange_o2", matchMonochromeFilterId(floatArrayOf(0.45f, 0.35f, 0.20f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)))
        assertEquals("green_x0", matchMonochromeFilterId(floatArrayOf(0.05f, 0.15f, 0.25f, 0.45f, 0.10f, 0.0f, 0.0f, 0.0f)))
        assertEquals("std", matchMonochromeFilterId(floatArrayOf(0.18f, 0.24f, 0.22f, 0.18f, 0.08f, 0.04f, 0.03f, 0.03f)))
    }

    @Test
    fun testQuantizeSliderValueSnapsToStep() {
        assertEquals(5450f, quantizeSliderValue(5432.71f, 2000f..10000f, 50f), 0.001f)
        assertEquals(12f, quantizeSliderValue(12.4f, -100f..100f, 1f), 0.001f)
        assertEquals(100f, quantizeSliderValue(150f, -100f..100f, 1f), 0.001f)
    }
}
