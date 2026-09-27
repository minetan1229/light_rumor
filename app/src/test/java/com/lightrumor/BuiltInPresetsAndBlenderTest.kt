package com.lightrumor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInPresetsAndBlenderTest {

    @Test
    fun testBuiltInPresetsCountAndNames() {
        val parserPresets = XmpPresetParser.getBuiltinPresets()
        val directList = BuiltInPresets.list
        val directFunction = BuiltInPresets.getBuiltinPresets()

        assertEquals(12, parserPresets.size)
        assertEquals(12, directList.size)
        assertEquals(12, directFunction.size)

        val expectedIds = listOf(
            "preset_velvia_50",
            "preset_alpine_mist",
            "preset_golden_coast",
            "preset_portra_400",
            "preset_pro_neg_hi",
            "preset_classic_chrome",
            "preset_kodachrome_64",
            "preset_trix_400",
            "preset_ilford_hp5",
            "preset_acros_100",
            "preset_teal_orange",
            "preset_tokyo_neon"
        )

        assertEquals(expectedIds, parserPresets.map { it.id })
        assertEquals(expectedIds, directList.map { it.id })
        assertEquals(expectedIds, directFunction.map { it.id })
    }

    @Test
    fun testPresetBlenderEquivalence() {
        val base = DevelopmentParams(exposureEV = 0.5f, kelvin = 5000f, contrast = 10f)
        val preset = BuiltInPresets.list.first { it.id == "preset_velvia_50" }

        val blendedViaParser = XmpPresetParser.applyPresetWithAmount(base, preset.params, 50.0f)
        val blendedViaBlender = XmpPresetBlender.applyPresetWithAmount(base, preset.params, 50.0f)

        assertEquals(blendedViaParser.exposureEV, blendedViaBlender.exposureEV, 0.0001f)
        assertEquals(blendedViaParser.kelvin, blendedViaBlender.kelvin, 0.0001f)
        assertEquals(blendedViaParser.tint, blendedViaBlender.tint, 0.0001f)
        assertEquals(blendedViaParser.contrast, blendedViaBlender.contrast, 0.0001f)
        assertEquals(blendedViaParser.highlights, blendedViaBlender.highlights, 0.0001f)
        assertEquals(blendedViaParser.shadows, blendedViaBlender.shadows, 0.0001f)
        assertEquals(blendedViaParser.whites, blendedViaBlender.whites, 0.0001f)
        assertEquals(blendedViaParser.blacks, blendedViaBlender.blacks, 0.0001f)
        assertEquals(blendedViaParser.vibrance, blendedViaBlender.vibrance, 0.0001f)
        assertEquals(blendedViaParser.saturation, blendedViaBlender.saturation, 0.0001f)
        assertEquals(blendedViaParser.clarity, blendedViaBlender.clarity, 0.0001f)
        assertEquals(blendedViaParser.dehaze, blendedViaBlender.dehaze, 0.0001f)
        assertEquals(blendedViaParser.texture, blendedViaBlender.texture, 0.0001f)
        assertEquals(blendedViaParser.sharpeningAmount, blendedViaBlender.sharpeningAmount, 0.0001f)
    }

    @Test
    fun testMonochromeBlend() {
        val base = DevelopmentParams(isMonochrome = false)
        val monoPreset = BuiltInPresets.list.first { it.id == "preset_trix_400" }

        val blendLow = XmpPresetBlender.applyPresetWithAmount(base, monoPreset.params, 20.0f)
        assertFalse(blendLow.isMonochrome)

        val blendHigh = XmpPresetBlender.applyPresetWithAmount(base, monoPreset.params, 50.0f)
        assertTrue(blendHigh.isMonochrome)
    }
}
