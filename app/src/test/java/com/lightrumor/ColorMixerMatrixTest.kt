package com.lightrumor

import com.lightrumor.ui.buildPhotoDevelopColorMatrix
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorMixerMatrixTest {

    @Test
    fun testHslRedBandHueShiftModifiesMatrix() {
        val baseParams = DevelopmentParams()
        val baseMatrix = buildPhotoDevelopColorMatrix(baseParams).values

        val modifiedParams = baseParams.deepCopy()
        modifiedParams.hslBands[0] = HSLBandAdjust(hueShift = 45.0f) // Red band
        val modifiedMatrix = buildPhotoDevelopColorMatrix(modifiedParams).values

        var hasDifference = false
        for (i in 0 until 20) {
            if (kotlin.math.abs(baseMatrix[i] - modifiedMatrix[i]) > 1e-4f) {
                hasDifference = true
                break
            }
        }
        assertTrue("Red hueShift must modify preview color matrix", hasDifference)
    }

    @Test
    fun testHslBlueBandSaturationModifiesMatrix() {
        val baseParams = DevelopmentParams()
        val baseMatrix = buildPhotoDevelopColorMatrix(baseParams).values

        val modifiedParams = baseParams.deepCopy()
        modifiedParams.hslBands[5] = HSLBandAdjust(saturation = -80.0f) // Blue band desaturated
        val modifiedMatrix = buildPhotoDevelopColorMatrix(modifiedParams).values

        var hasDifference = false
        for (i in 0 until 20) {
            if (kotlin.math.abs(baseMatrix[i] - modifiedMatrix[i]) > 1e-4f) {
                hasDifference = true
                break
            }
        }
        assertTrue("Blue saturation must modify preview color matrix", hasDifference)
    }

    @Test
    fun testHslGreenBandLuminanceModifiesMatrix() {
        val baseParams = DevelopmentParams()
        val baseMatrix = buildPhotoDevelopColorMatrix(baseParams).values

        val modifiedParams = baseParams.deepCopy()
        modifiedParams.hslBands[3] = HSLBandAdjust(luminance = 60.0f) // Green band boosted
        val modifiedMatrix = buildPhotoDevelopColorMatrix(modifiedParams).values

        var hasDifference = false
        for (i in 0 until 20) {
            if (kotlin.math.abs(baseMatrix[i] - modifiedMatrix[i]) > 1e-4f) {
                hasDifference = true
                break
            }
        }
        assertTrue("Green luminance must modify preview color matrix", hasDifference)
    }

    @Test
    fun testMonochromeOrangeWeightModifiesMatrix() {
        val baseParams = DevelopmentParams(isMonochrome = true)
        val baseMatrix = buildPhotoDevelopColorMatrix(baseParams).values

        val modifiedParams = baseParams.deepCopy()
        // Boost Orange (index 1) from default ~0.24 to 0.80
        val weights = modifiedParams.monochromeWeights.clone()
        weights[1] = 0.80f
        modifiedParams.monochromeWeights = weights

        val modifiedMatrix = buildPhotoDevelopColorMatrix(modifiedParams).values

        var hasDifference = false
        for (i in 0 until 20) {
            if (kotlin.math.abs(baseMatrix[i] - modifiedMatrix[i]) > 1e-4f) {
                hasDifference = true
                break
            }
        }
        assertTrue("Monochrome Orange band weight must modify color matrix", hasDifference)
    }

    @Test
    fun testMonochromeAquaWeightModifiesMatrix() {
        val baseParams = DevelopmentParams(isMonochrome = true)
        val baseMatrix = buildPhotoDevelopColorMatrix(baseParams).values

        val modifiedParams = baseParams.deepCopy()
        // Boost Aqua (index 4) from default ~0.08 to 0.90
        val weights = modifiedParams.monochromeWeights.clone()
        weights[4] = 0.90f
        modifiedParams.monochromeWeights = weights

        val modifiedMatrix = buildPhotoDevelopColorMatrix(modifiedParams).values

        var hasDifference = false
        for (i in 0 until 20) {
            if (kotlin.math.abs(baseMatrix[i] - modifiedMatrix[i]) > 1e-4f) {
                hasDifference = true
                break
            }
        }
        assertTrue("Monochrome Aqua band weight must modify color matrix", hasDifference)
    }

    @Test
    fun testPrimaryCalibrationModifiesMatrix() {
        val baseParams = DevelopmentParams()
        val baseMatrix = buildPhotoDevelopColorMatrix(baseParams).values

        val modifiedParams = baseParams.deepCopy()
        modifiedParams.primaryRed = PrimaryCalibration(hueShift = 30.0f, saturationShift = -20.0f)
        val modifiedMatrix = buildPhotoDevelopColorMatrix(modifiedParams).values

        var hasDifference = false
        for (i in 0 until 20) {
            if (kotlin.math.abs(baseMatrix[i] - modifiedMatrix[i]) > 1e-4f) {
                hasDifference = true
                break
            }
        }
        assertTrue("Primary Red calibration must modify preview color matrix", hasDifference)
    }
}
