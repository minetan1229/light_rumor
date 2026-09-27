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

        return res
    }
}
