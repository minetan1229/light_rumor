package com.lightrumor

/**
 * Built-in professional preset library.
 * Extracted from XmpPresetParser without modifying any preset definitions or values.
 */
object BuiltInPresets {

    val list: List<XmpPreset> = listOf(
        // LANDSCAPE
        XmpPreset(
            id = "preset_velvia_50",
            name = "Velvia 50",
            category = "LANDSCAPE",
            description = "High-saturation landscape slide classic with punchy greens and deep blues.",
            params = DevelopmentParams(
                kelvin = 5550.0f,
                tint = -2.0f,
                exposureEV = 0.0f,
                contrast = 28.0f,
                highlights = -18.0f,
                shadows = -8.0f,
                whites = 16.0f,
                blacks = -18.0f,
                vibrance = 32.0f,
                saturation = 18.0f,
                clarity = 14.0f,
                dehaze = 10.0f,
                sharpeningAmount = 45.0f
            )
        ),
        XmpPreset(
            id = "preset_alpine_mist",
            name = "Alpine Mist",
            category = "LANDSCAPE",
            description = "Atmospheric mountain look with cool balance, lifted shadows, and soft contrast.",
            params = DevelopmentParams(
                kelvin = 5100.0f,
                tint = -5.0f,
                exposureEV = +0.10f,
                contrast = -12.0f,
                highlights = -10.0f,
                shadows = 28.0f,
                whites = 6.0f,
                blacks = 8.0f,
                vibrance = 12.0f,
                saturation = -8.0f,
                dehaze = -10.0f
            )
        ),
        XmpPreset(
            id = "preset_golden_coast",
            name = "Golden Coast",
            category = "LANDSCAPE",
            description = "Warm Pacific sunset with rich golden tones and gentle highlights.",
            params = DevelopmentParams(
                kelvin = 6250.0f,
                tint = 10.0f,
                exposureEV = +0.10f,
                contrast = 16.0f,
                highlights = -30.0f,
                shadows = 18.0f,
                whites = 10.0f,
                blacks = -6.0f,
                vibrance = 26.0f,
                saturation = 8.0f
            )
        ),

        // PORTRAIT
        XmpPreset(
            id = "preset_portra_400",
            name = "Portra 400",
            category = "PORTRAIT",
            description = "Natural warm skin tones, gentle contrast curve, protected highlights, and lifted matte blacks.",
            params = DevelopmentParams(
                kelvin = 5700.0f,
                tint = 4.0f,
                exposureEV = +0.15f,
                contrast = -8.0f,
                highlights = -22.0f,
                shadows = 18.0f,
                whites = 6.0f,
                blacks = 10.0f,
                vibrance = 14.0f,
                saturation = -6.0f,
                clarity = -6.0f,
                texture = -4.0f
            )
        ),
        XmpPreset(
            id = "preset_pro_neg_hi",
            name = "Pro Neg Hi",
            category = "PORTRAIT",
            description = "Controlled studio contrast with precise skin tone separation and sharp detail.",
            params = DevelopmentParams(
                kelvin = 5450.0f,
                tint = 1.0f,
                exposureEV = 0.0f,
                contrast = 14.0f,
                highlights = -16.0f,
                shadows = 12.0f,
                whites = 10.0f,
                blacks = -6.0f,
                vibrance = 10.0f,
                saturation = -2.0f,
                clarity = 8.0f,
                sharpeningAmount = 35.0f
            )
        ),

        // FILM
        XmpPreset(
            id = "preset_classic_chrome",
            name = "Classic Chrome",
            category = "FILM",
            description = "Subdued color saturation, hard documentary shadow contrast, and cool cast.",
            params = DevelopmentParams(
                kelvin = 5350.0f,
                tint = -3.0f,
                exposureEV = -0.05f,
                contrast = 22.0f,
                highlights = -15.0f,
                shadows = -12.0f,
                whites = 8.0f,
                blacks = -16.0f,
                vibrance = -12.0f,
                saturation = -20.0f,
                clarity = 15.0f,
                dehaze = 6.0f
            )
        ),
        XmpPreset(
            id = "preset_kodachrome_64",
            name = "Kodachrome 64",
            category = "FILM",
            description = "Legendary warm documentary slide film with saturated primaries and bold contrast.",
            params = DevelopmentParams(
                kelvin = 5750.0f,
                tint = 6.0f,
                exposureEV = -0.08f,
                contrast = 26.0f,
                highlights = -14.0f,
                shadows = -8.0f,
                whites = 14.0f,
                blacks = -20.0f,
                vibrance = 26.0f,
                saturation = 10.0f,
                clarity = 14.0f
            )
        ),

        // MONOCHROME
        XmpPreset(
            id = "preset_trix_400",
            name = "Tri-X 400",
            category = "MONOCHROME",
            description = "Iconic photojournalism monochrome with punchy contrast, deep blacks, and gritty silver grain.",
            params = DevelopmentParams(
                isMonochrome = true,
                contrast = 36.0f,
                highlights = -12.0f,
                shadows = 8.0f,
                whites = 22.0f,
                blacks = -28.0f,
                clarity = 22.0f,
                sharpeningAmount = 48.0f,
                monochromeWeights = floatArrayOf(0.25f, 0.35f, 0.20f, 0.10f, 0.05f, 0.03f, 0.01f, 0.01f)
            )
        ),
        XmpPreset(
            id = "preset_ilford_hp5",
            name = "Ilford HP5 Plus",
            category = "MONOCHROME",
            description = "Quintessential versatile British black and white film with rich midtones.",
            params = DevelopmentParams(
                isMonochrome = true,
                contrast = 18.0f,
                highlights = -10.0f,
                shadows = 20.0f,
                whites = 12.0f,
                blacks = -12.0f,
                clarity = 12.0f,
                sharpeningAmount = 35.0f
            )
        ),
        XmpPreset(
            id = "preset_acros_100",
            name = "Acros 100",
            category = "MONOCHROME",
            description = "Ultra-fine tonal gradation, crisp micro-contrast, and deep lustrous shadows.",
            params = DevelopmentParams(
                isMonochrome = true,
                contrast = 30.0f,
                highlights = -18.0f,
                shadows = 6.0f,
                whites = 26.0f,
                blacks = -22.0f,
                clarity = 20.0f,
                sharpeningAmount = 55.0f
            )
        ),

        // URBAN
        XmpPreset(
            id = "preset_teal_orange",
            name = "Cine Teal Orange",
            category = "URBAN",
            description = "Cinematic complementary color contrast with moody shadows and warm highlights.",
            params = DevelopmentParams(
                kelvin = 5850.0f,
                tint = 7.0f,
                exposureEV = 0.0f,
                contrast = 24.0f,
                highlights = -18.0f,
                shadows = 14.0f,
                whites = 12.0f,
                blacks = -16.0f,
                vibrance = 28.0f,
                saturation = 6.0f,
                clarity = 16.0f
            )
        ),
        XmpPreset(
            id = "preset_tokyo_neon",
            name = "Tokyo Neon",
            category = "URBAN",
            description = "Night street photography look with deep blacks, high clarity, and vivid lighting.",
            params = DevelopmentParams(
                kelvin = 4850.0f,
                tint = 14.0f,
                exposureEV = -0.10f,
                contrast = 28.0f,
                highlights = -25.0f,
                shadows = 18.0f,
                whites = 16.0f,
                blacks = -22.0f,
                vibrance = 35.0f,
                saturation = 12.0f,
                clarity = 22.0f,
                dehaze = 12.0f
            )
        )
    )

    fun getBuiltinPresets(): List<XmpPreset> = list
}
