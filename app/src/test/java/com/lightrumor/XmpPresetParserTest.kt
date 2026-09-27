package com.lightrumor

import org.junit.Assert.*
import org.junit.Test

class XmpPresetParserTest {

    @Test
    fun testNonXmpContentThrowsException() {
        val invalidPlainText = "This is just a plain text file without any XMP packet."
        assertThrows(IllegalArgumentException::class.java) {
            XmpPresetParser.parseXmpString(invalidPlainText)
        }

        val invalidXml = "<root><data>Not an XMP packet</data></root>"
        assertThrows(IllegalArgumentException::class.java) {
            XmpPresetParser.parseXmpString(invalidXml)
        }

        val nonCrsXmp = """
            <x:xmpmeta xmlns:x="adobe:ns:meta/">
             <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
              <rdf:Description rdf:about="" xmlns:dc="http://purl.org/dc/elements/1.1/">
               <dc:title>Just a Title Without Camera Raw Settings</dc:title>
              </rdf:Description>
             </rdf:RDF>
            </x:xmpmeta>
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            XmpPresetParser.parseXmpString(nonCrsXmp)
        }
    }

    @Test
    fun testSerializationAndDeserializationRoundTrip() {
        val originalParams = DevelopmentParams(
            kelvin = 6200.0f,
            tint = 12.5f,
            exposureEV = 1.35f,
            contrast = 25.0f,
            highlights = -30.0f,
            shadows = 40.0f,
            whites = 15.0f,
            blacks = -20.0f,
            clarity = 18.0f,
            dehaze = 10.0f,
            texture = 8.0f,
            vibrance = 22.0f,
            saturation = -5.0f,
            sharpeningAmount = 60.0f,
            sharpeningRadius = 1.2f,
            sharpeningDetail = 30.0f,
            sharpeningMasking = 25.0f,
            luminanceNR = 15.0f,
            chromaNR = 25.0f,
            chromaNRDetail = 55.0f,
            chromaNRSmoothness = 60.0f,
            colorProfile = "cinetone",
            isMonochrome = false
        )

        // HSL adjustment
        originalParams.hslBands[0] = HSLBandAdjust(hueShift = 10.0f, saturation = -15.0f, luminance = 20.0f) // Red
        originalParams.hslBands[3] = HSLBandAdjust(hueShift = -5.0f, saturation = 30.0f, luminance = -10.0f) // Green

        // Tone curve LUT
        originalParams.toneCurveLUT = floatArrayOf(0.0f, 0.15f, 0.5f, 0.85f, 1.0f)

        // Split toning
        originalParams.splitToning = SplitToningParams(
            highlightsHue = 45.0f,
            highlightsSat = 20.0f,
            shadowsHue = 210.0f,
            shadowsSat = 25.0f,
            balance = 10.0f
        )

        // Calibration
        originalParams.primaryRed = PrimaryCalibration(hueShift = 5.0f, saturationShift = -10.0f)
        originalParams.primaryGreen = PrimaryCalibration(hueShift = -8.0f, saturationShift = 12.0f)
        originalParams.primaryBlue = PrimaryCalibration(hueShift = 3.0f, saturationShift = 5.0f)

        // Lens correction
        originalParams.lensCorrection = LensCorrectionParams(
            enableProfileCorrection = true,
            distortionCorrection = 85.0f,
            vignettingCorrection = 90.0f,
            chromaticAberration = 100.0f,
            defringePurple = 5.0f,
            defringeGreen = 3.0f
        )

        // Geometry / Crop
        originalParams.geometry = CropTransformParams(
            cropX = 0.1f,
            cropY = 0.15f,
            cropW = 0.8f,
            cropH = 0.7f,
            rotationDegrees = 2.5f,
            rotationSteps = 1,
            flipHorizontal = true,
            flipVertical = false,
            perspectiveVertical = 5.0f,
            perspectiveHorizontal = -3.0f,
            distortion = 1.5f,
            aspectRatio = AspectRatioMode.RATIO_16X9,
            guide = CompositionGuide.GOLDEN_RATIO
        )

        val preset = XmpPreset(
            name = "Test Landscape Pro",
            category = "CUSTOM",
            params = originalParams
        )

        val xmpXml = XmpPresetParser.serializeToXmp(preset)
        assertTrue(xmpXml.contains("<x:xmpmeta"))
        assertTrue(xmpXml.contains("crs:PresetName=\"Test Landscape Pro\""))
        assertTrue(xmpXml.contains("crs:HueAdjustmentRed=\"10\""))
        assertTrue(xmpXml.contains("crs:ToneCurvePV2012=\"0.0000,0.1500,0.5000,0.8500,1.0000\""))

        // Re-parse back from XML
        val restoredPreset = XmpPresetParser.parseXmpString(xmpXml)
        val p = restoredPreset.params

        assertEquals("Test Landscape Pro", restoredPreset.name)
        assertEquals("CUSTOM", restoredPreset.category)
        assertEquals(originalParams.kelvin, p.kelvin, 1.0f)
        assertEquals(originalParams.tint, p.tint, 0.1f)
        assertEquals(originalParams.exposureEV, p.exposureEV, 0.01f)
        assertEquals(originalParams.contrast, p.contrast, 1.0f)
        assertEquals(originalParams.highlights, p.highlights, 1.0f)
        assertEquals(originalParams.shadows, p.shadows, 1.0f)
        assertEquals(originalParams.whites, p.whites, 1.0f)
        assertEquals(originalParams.blacks, p.blacks, 1.0f)
        assertEquals(originalParams.clarity, p.clarity, 1.0f)
        assertEquals(originalParams.dehaze, p.dehaze, 1.0f)
        assertEquals(originalParams.texture, p.texture, 1.0f)

        // Verify HSL
        assertEquals(10.0f, p.hslBands[0].hueShift, 0.1f)
        assertEquals(-15.0f, p.hslBands[0].saturation, 0.1f)
        assertEquals(20.0f, p.hslBands[0].luminance, 0.1f)
        assertEquals(-5.0f, p.hslBands[3].hueShift, 0.1f)
        assertEquals(30.0f, p.hslBands[3].saturation, 0.1f)
        assertEquals(-10.0f, p.hslBands[3].luminance, 0.1f)

        // Verify Tone curve
        assertEquals(5, p.toneCurveLUT.size)
        assertEquals(0.15f, p.toneCurveLUT[1], 0.001f)

        // Verify Split toning
        assertEquals(45.0f, p.splitToning.highlightsHue, 1.0f)
        assertEquals(20.0f, p.splitToning.highlightsSat, 1.0f)
        assertEquals(210.0f, p.splitToning.shadowsHue, 1.0f)
        assertEquals(25.0f, p.splitToning.shadowsSat, 1.0f)
        assertEquals(10.0f, p.splitToning.balance, 1.0f)

        // Verify Lens correction
        assertTrue(p.lensCorrection.enableProfileCorrection)
        assertEquals(85.0f, p.lensCorrection.distortionCorrection, 1.0f)

        // Verify Crop & Geometry
        assertEquals(0.1f, p.geometry.cropX, 0.001f)
        assertEquals(0.15f, p.geometry.cropY, 0.001f)
        assertEquals(0.8f, p.geometry.cropW, 0.001f)
        assertEquals(0.7f, p.geometry.cropH, 0.001f)
        assertEquals(2.5f, p.geometry.rotationDegrees, 0.01f)
        assertEquals(1, p.geometry.rotationSteps)
        assertTrue(p.geometry.flipHorizontal)
        assertFalse(p.geometry.flipVertical)
        assertEquals(AspectRatioMode.RATIO_16X9, p.geometry.aspectRatio)
        assertEquals(CompositionGuide.GOLDEN_RATIO, p.geometry.guide)
    }
}
