package com.lightrumor

/**
 * XmpPresetBlender: Preset blending engine for Lightroom-compatible presets.
 * Extracted from XmpPresetParser without modifying any logic or values.
 */
object XmpPresetBlender {

    /**
     * Linearly blends development parameters between base state and preset state by amount [0.0, 2.0].
     *
     * Photographic Preserving Logic:
     * - Exposure (exposureEV) is applied as a relative offset rather than an absolute override,
     *   faithfully preserving the user's calibrated base exposure.
     * - White Balance (kelvin, tint) is applied relative to the 5500K daylight neutral baseline,
     *   preventing severe color distortion when applied across photos of different lighting (daylight, tungsten, golden hour).
     * - Stylistic tone parameters (contrast, highlights, shadows, whites, blacks, vibrance, saturation, clarity, dehaze, texture)
     *   are blended smoothly as relative adjustments and clamped to operational ranges.
     * - Detail and noise reduction parameters scale proportionally with preset amount.
     * - Monochrome mode transitions cleanly when preset amount >= 30%.
     */
    fun applyPresetWithAmount(
        base: DevelopmentParams,
        presetParams: DevelopmentParams,
        amountPercent: Float
    ): DevelopmentParams {
        val t = (amountPercent / 100.0f).coerceAtLeast(0.0f)
        val res = base.deepCopy()

        // 1. Exposure: Relative offset blend (preserving user's exposure calibration)
        val exposureOffset = presetParams.exposureEV * t
        res.exposureEV = (base.exposureEV + exposureOffset).coerceIn(-5.0f, 5.0f)

        // 2. White Balance: Relative offset from daylight neutral baseline (5500K / 0 tint)
        val kelvinOffset = (presetParams.kelvin - 5500.0f) * t
        res.kelvin = (base.kelvin + kelvinOffset).coerceIn(2000.0f, 12000.0f)

        val tintOffset = presetParams.tint * t
        res.tint = (base.tint + tintOffset).coerceIn(-100.0f, 100.0f)

        // 3. Tonal & Stylistic Parameters: Relative additive offsets clamped to [-100, +100]
        res.contrast = (base.contrast + presetParams.contrast * t).coerceIn(-100.0f, 100.0f)
        res.highlights = (base.highlights + presetParams.highlights * t).coerceIn(-100.0f, 100.0f)
        res.shadows = (base.shadows + presetParams.shadows * t).coerceIn(-100.0f, 100.0f)
        res.whites = (base.whites + presetParams.whites * t).coerceIn(-100.0f, 100.0f)
        res.blacks = (base.blacks + presetParams.blacks * t).coerceIn(-100.0f, 100.0f)
        res.vibrance = (base.vibrance + presetParams.vibrance * t).coerceIn(-100.0f, 100.0f)
        res.saturation = (base.saturation + presetParams.saturation * t).coerceIn(-100.0f, 100.0f)
        res.clarity = (base.clarity + presetParams.clarity * t).coerceIn(-100.0f, 100.0f)
        res.dehaze = (base.dehaze + presetParams.dehaze * t).coerceIn(-100.0f, 100.0f)
        res.texture = (base.texture + presetParams.texture * t).coerceIn(-100.0f, 100.0f)

        // 4. Detail / Sharpness / Noise Reduction
        res.sharpeningAmount = (base.sharpeningAmount + presetParams.sharpeningAmount * t).coerceIn(0.0f, 150.0f)
        res.luminanceNR = (base.luminanceNR + presetParams.luminanceNR * t).coerceIn(0.0f, 100.0f)
        res.chromaNR = (base.chromaNR + presetParams.chromaNR * t).coerceIn(0.0f, 100.0f)

        // 5. Monochrome mode & Channel mixing
        if (presetParams.isMonochrome) {
            if (t >= 0.3f) {
                res.isMonochrome = true
                res.monochromeWeights = presetParams.monochromeWeights.clone()
            }
        } else if (base.isMonochrome && t >= 0.5f) {
            res.isMonochrome = false
        }

        // 6. HSL 8-Color Bands blending
        for (i in 0 until 8) {
            val baseBand = if (i < base.hslBands.size) base.hslBands[i] else HSLBandAdjust()
            val presetBand = if (i < presetParams.hslBands.size) presetParams.hslBands[i] else HSLBandAdjust()
            res.hslBands[i] = HSLBandAdjust(
                hueShift = (baseBand.hueShift + presetBand.hueShift * t).coerceIn(-100.0f, 100.0f),
                saturation = (baseBand.saturation + presetBand.saturation * t).coerceIn(-100.0f, 100.0f),
                luminance = (baseBand.luminance + presetBand.luminance * t).coerceIn(-100.0f, 100.0f)
            )
        }

        // 7. Split Toning blending
        val bSt = base.splitToning
        val pSt = presetParams.splitToning
        res.splitToning = SplitToningParams(
            highlightsHue = if (pSt.highlightsSat > 1e-3f) pSt.highlightsHue else bSt.highlightsHue,
            highlightsSat = (bSt.highlightsSat + pSt.highlightsSat * t).coerceIn(0.0f, 100.0f),
            shadowsHue = if (pSt.shadowsSat > 1e-3f) pSt.shadowsHue else bSt.shadowsHue,
            shadowsSat = (bSt.shadowsSat + pSt.shadowsSat * t).coerceIn(0.0f, 100.0f),
            balance = (bSt.balance + pSt.balance * t).coerceIn(-100.0f, 100.0f)
        )

        // 8. Primary Calibration blending
        res.primaryRed = PrimaryCalibration(
            hueShift = (base.primaryRed.hueShift + presetParams.primaryRed.hueShift * t).coerceIn(-100.0f, 100.0f),
            saturationShift = (base.primaryRed.saturationShift + presetParams.primaryRed.saturationShift * t).coerceIn(-100.0f, 100.0f)
        )
        res.primaryGreen = PrimaryCalibration(
            hueShift = (base.primaryGreen.hueShift + presetParams.primaryGreen.hueShift * t).coerceIn(-100.0f, 100.0f),
            saturationShift = (base.primaryGreen.saturationShift + presetParams.primaryGreen.saturationShift * t).coerceIn(-100.0f, 100.0f)
        )
        res.primaryBlue = PrimaryCalibration(
            hueShift = (base.primaryBlue.hueShift + presetParams.primaryBlue.hueShift * t).coerceIn(-100.0f, 100.0f),
            saturationShift = (base.primaryBlue.saturationShift + presetParams.primaryBlue.saturationShift * t).coerceIn(-100.0f, 100.0f)
        )

        // 9. Tone Curve blending
        if (presetParams.toneCurveLUT.size == 256) {
            val blendedLUT = FloatArray(256)
            for (i in 0 until 256) {
                val baseVal = if (base.toneCurveLUT.size == 256) base.toneCurveLUT[i] else (i / 255.0f)
                val presetVal = presetParams.toneCurveLUT[i]
                blendedLUT[i] = (baseVal + (presetVal - baseVal) * t).coerceIn(0.0f, 1.0f)
            }
            res.toneCurveLUT = blendedLUT
        }

        return res
    }
}
