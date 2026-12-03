package com.lightrumor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlin.math.abs

/**
 * Optical Color Bands for 8-channel independent HSL and Monochrome adjustment.
 */
data class ColorBandInfo(
    val index: Int,
    val name: String,
    val code: String,
    val previewColor: Color
)

val COLOR_BANDS = listOf(
    ColorBandInfo(0, "レッド", "RED", Color(0xFFE53935)),
    ColorBandInfo(1, "オレンジ", "ORG", Color(0xFFFF9800)),
    ColorBandInfo(2, "イエロー", "YEL", Color(0xFFFFEB3B)),
    ColorBandInfo(3, "グリーン", "GRN", Color(0xFF4CAF50)),
    ColorBandInfo(4, "アクア", "AQU", Color(0xFF00BCD4)),
    ColorBandInfo(5, "ブルー", "BLU", Color(0xFF2196F3)),
    ColorBandInfo(6, "パープル", "PUR", Color(0xFF9C27B0)),
    ColorBandInfo(7, "マゼンタ", "MAG", Color(0xFFE91E63))
)

data class ColorBandVisual(
    val info: ColorBandInfo,
    val hueGradient: Brush,
    val satGradient: Brush,
    val lumGradient: Brush,
    val monoGradient: Brush
)

val COLOR_BAND_VISUALS = listOf(
    // 0: Red (prev: Magenta, center: Red, next: Orange)
    ColorBandVisual(
        info = COLOR_BANDS[0],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFFE91E63), Color(0xFFE53935), Color(0xFFFF9800))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFFEF5350), Color(0xFFFF1744))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFE53935), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFEF5350), Color(0xFFFFFFFF)))
    ),
    // 1: Orange (prev: Red, center: Orange, next: Yellow)
    ColorBandVisual(
        info = COLOR_BANDS[1],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFFE53935), Color(0xFFFF9800), Color(0xFFFFEB3B))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFFFFA726), Color(0xFFFF9100))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFFF9800), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFFFA726), Color(0xFFFFFFFF)))
    ),
    // 2: Yellow (prev: Orange, center: Yellow, next: Green)
    ColorBandVisual(
        info = COLOR_BANDS[2],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFFFF9800), Color(0xFFFFEB3B), Color(0xFF4CAF50))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFFFFEE58), Color(0xFFFFEA00))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFFFEB3B), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFFFEE58), Color(0xFFFFFFFF)))
    ),
    // 3: Green (prev: Yellow, center: Green, next: Aqua)
    ColorBandVisual(
        info = COLOR_BANDS[3],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFFFFEB3B), Color(0xFF4CAF50), Color(0xFF00BCD4))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFF66BB6A), Color(0xFF00E676))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFF4CAF50), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFF66BB6A), Color(0xFFFFFFFF)))
    ),
    // 4: Aqua (prev: Green, center: Aqua, next: Blue)
    ColorBandVisual(
        info = COLOR_BANDS[4],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFF4CAF50), Color(0xFF00BCD4), Color(0xFF2196F3))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFF26C6DA), Color(0xFF00E5FF))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFF00BCD4), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFF26C6DA), Color(0xFFFFFFFF)))
    ),
    // 5: Blue (prev: Aqua, center: Blue, next: Purple)
    ColorBandVisual(
        info = COLOR_BANDS[5],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFF00BCD4), Color(0xFF2196F3), Color(0xFF9C27B0))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFF42A5F5), Color(0xFF2979FF))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFF2196F3), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFF42A5F5), Color(0xFFFFFFFF)))
    ),
    // 6: Purple (prev: Blue, center: Purple, next: Magenta)
    ColorBandVisual(
        info = COLOR_BANDS[6],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFF2196F3), Color(0xFF9C27B0), Color(0xFFE91E63))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFFAB47BC), Color(0xFFD500F9))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFF9C27B0), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFAB47BC), Color(0xFFFFFFFF)))
    ),
    // 7: Magenta (prev: Purple, center: Magenta, next: Red)
    ColorBandVisual(
        info = COLOR_BANDS[7],
        hueGradient = Brush.horizontalGradient(listOf(Color(0xFF9C27B0), Color(0xFFE91E63), Color(0xFFE53935))),
        satGradient = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFFEC407A), Color(0xFFFF4081))),
        lumGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFE91E63), Color(0xFFFFFFFF))),
        monoGradient = Brush.horizontalGradient(listOf(Color(0xFF151515), Color(0xFFEC407A), Color(0xFFFFFFFF)))
    )
)

data class OpticalFilterPreset(
    val id: String,
    val label: String,
    val weights: FloatArray
)

val OPTICAL_FILTERS = listOf(
    OpticalFilterPreset("pan", "パンクロ", floatArrayOf(0.18f, 0.24f, 0.22f, 0.16f, 0.08f, 0.06f, 0.03f, 0.03f)),
    OpticalFilterPreset("red25a", "RED 25A", floatArrayOf(0.60f, 0.25f, 0.10f, 0.03f, 0.01f, 0.001f, 0.004f, 0.005f)),
    OpticalFilterPreset("orange", "ORANGE", floatArrayOf(0.35f, 0.40f, 0.15f, 0.06f, 0.02f, 0.01f, 0.005f, 0.005f)),
    OpticalFilterPreset("yellow", "YELLOW", floatArrayOf(0.15f, 0.30f, 0.35f, 0.12f, 0.04f, 0.02f, 0.01f, 0.01f)),
    OpticalFilterPreset("green", "GREEN", floatArrayOf(0.05f, 0.10f, 0.25f, 0.45f, 0.10f, 0.03f, 0.01f, 0.01f))
)

enum class MixerDisplayMode(val label: String) {
    SINGLE("色別"),
    HUE("色相"),
    SATURATION("彩度"),
    LUMINANCE("輝度")
}

/**
 * ColorMixerScreen: Professional 8-Color HSL & Advanced Monochrome Instrument.
 * Features:
 * - 8-color independent HSL band control with visual photographic gradient tracks
 * - All-in-viewport optical color palette with non-zero LED status indicators
 * - Dual-mode workflow: Single-Color deep adjustment & All-Bands attribute comparison
 * - Quick one-tap & double-tap zero snap resets
 * - Advanced B&W Monochrome Luminance Mixer with classic optical filters
 * - Camera Primary Calibration with visual color bars
 * - Strict Anti-AI styling: Obsidian chassis, titanium hairline accents, zero emojis
 */
@Composable
fun ColorMixerScreen(
    params: DevelopmentParams,
    onParamsChange: (DevelopmentParams) -> Unit,
    onParamsChangeFinished: (() -> Unit)? = null,
    hapticManager: HapticManager? = null,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    var selectedBandIndex by remember { mutableIntStateOf(0) }
    var displayMode by remember { mutableStateOf(MixerDisplayMode.SINGLE) }
    var showCalibration by remember { mutableStateOf(false) }

    // 現在のmonochromeWeightsと最も一致する光学フィルターを検出
    fun findMatchingFilterId(weights: FloatArray): String? {
        return OPTICAL_FILTERS.firstOrNull { filter ->
            if (filter.weights.size != weights.size) false
            else filter.weights.indices.all { i -> abs(filter.weights[i] - weights[i]) < 0.02f }
        }?.id
    }

    var activeFilterId by remember(params.monochromeWeights) {
        mutableStateOf(findMatchingFilterId(params.monochromeWeights))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 6.dp)
    ) {
        // -----------------------------------------------------------------
        // 1. Mode Switcher: HSL COLOR vs MONOCHROME MIXER
        // -----------------------------------------------------------------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .background(colors.surfaceElevated, LightRumorShapes.Panel)
                .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                .padding(2.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .background(
                        if (!params.isMonochrome) colors.accentAmber.copy(alpha = 0.2f) else Color.Transparent,
                        LightRumorShapes.SharpSquare
                    )
                    .clickable {
                        hapticManager?.performDialTick()
                        onParamsChange(params.copy(isMonochrome = false))
                        onParamsChangeFinished?.invoke()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "HSL カラー",
                    style = LightRumorTheme.typography.Button,
                    color = if (!params.isMonochrome) colors.accentAmber else colors.textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .background(
                        if (params.isMonochrome) colors.accentAmber.copy(alpha = 0.2f) else Color.Transparent,
                        LightRumorShapes.SharpSquare
                    )
                    .clickable {
                        hapticManager?.performDialTick()
                        onParamsChange(params.copy(isMonochrome = true))
                        onParamsChangeFinished?.invoke()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "モノクロ ミキサー",
                    style = LightRumorTheme.typography.Button,
                    color = if (params.isMonochrome) colors.accentAmber else colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (!params.isMonochrome) {
            // -----------------------------------------------------------------
            // MODE A: 8-COLOR HSL MIXER
            // -----------------------------------------------------------------

            // 1. All-in-Viewport 8-Color Palette Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                COLOR_BAND_VISUALS.forEach { visual ->
                    val band = visual.info
                    val isSelected = (band.index == selectedBandIndex)
                    val bandData = params.hslBands.getOrElse(band.index) { HSLBandAdjust() }
                    val isModified = (abs(bandData.hueShift) > 0.01f ||
                                      abs(bandData.saturation) > 0.01f ||
                                      abs(bandData.luminance) > 0.01f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                hapticManager?.performDialTick()
                                selectedBandIndex = band.index
                            }
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    ) {
                        // Outer selection ring
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    if (isSelected) colors.surfaceElevated else Color.Transparent,
                                    CircleShape
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colors.accentAmber else colors.borderSubtle,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Vibrant color chip
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(band.previewColor, CircleShape)
                                    .border(0.5.dp, Color.Black.copy(alpha = 0.4f), CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        // Status LED indicator (Amber if modified)
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(
                                    if (isModified) colors.accentAmber else Color.Transparent,
                                    CircleShape
                                )
                        )
                    }
                }
            }

            // 2. View Mode Selector: Single Color vs All Bands (Hue / Sat / Lum)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .background(colors.surfaceElevated, LightRumorShapes.Panel)
                    .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MixerDisplayMode.values().forEach { mode ->
                    val isCurrent = (displayMode == mode)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .background(
                                if (isCurrent) colors.accentAmber.copy(alpha = 0.2f) else Color.Transparent,
                                LightRumorShapes.SharpSquare
                            )
                            .clickable {
                                hapticManager?.performDialTick()
                                displayMode = mode
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = LightRumorTheme.typography.Tab,
                            color = if (isCurrent) colors.accentAmber else colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 3. Slider Section according to Display Mode
            when (displayMode) {
                MixerDisplayMode.SINGLE -> {
                    // Deep 3-slider adjustment for currently selected color band
                    val currentVisual = COLOR_BAND_VISUALS[selectedBandIndex]
                    val currentBand = params.hslBands.getOrElse(selectedBandIndex) { HSLBandAdjust() }
                    val isModified = (abs(currentBand.hueShift) > 0.01f ||
                                      abs(currentBand.saturation) > 0.01f ||
                                      abs(currentBand.luminance) > 0.01f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(currentVisual.info.previewColor, CircleShape)
                            )
                            Text(
                                text = "${currentVisual.info.name} 独立補正",
                                style = LightRumorTheme.typography.Header,
                                color = colors.textPrimary
                            )
                        }

                        if (isModified) {
                            Box(
                                modifier = Modifier
                                    .background(colors.surfaceElevated, LightRumorShapes.Panel)
                                    .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                                    .clickable {
                                        hapticManager?.performZeroSnap()
                                        val updated = safeCopyHslBands(params.hslBands)
                                        updated[selectedBandIndex] = HSLBandAdjust()
                                        onParamsChange(params.copy(hslBands = updated))
                                        onParamsChangeFinished?.invoke()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "RESET",
                                    style = LightRumorTheme.typography.Tab,
                                    color = colors.accentAmber
                                )
                            }
                        }
                    }

                    // Hue Slider with dynamic hue gradient track
                    LightroomSlider(
                        label = "${currentVisual.info.name} 色相",
                        value = currentBand.hueShift,
                        onValueChange = { newVal ->
                            val updated = safeCopyHslBands(params.hslBands)
                            updated[selectedBandIndex] = updated[selectedBandIndex].copy(hueShift = newVal)
                            onParamsChange(params.copy(hslBands = updated))
                        },
                        onValueChangeFinished = onParamsChangeFinished,
                        range = -100f..100f,
                        defaultValue = 0f,
                        displayDecimals = 0,
                        step = 1f,
                        hapticManager = hapticManager,
                        trackBrush = currentVisual.hueGradient,
                        trackHeightDp = 6f
                    )

                    // Saturation Slider with desat-to-vivid gradient track
                    LightroomSlider(
                        label = "${currentVisual.info.name} 彩度",
                        value = currentBand.saturation,
                        onValueChange = { newVal ->
                            val updated = safeCopyHslBands(params.hslBands)
                            updated[selectedBandIndex] = updated[selectedBandIndex].copy(saturation = newVal)
                            onParamsChange(params.copy(hslBands = updated))
                        },
                        onValueChangeFinished = onParamsChangeFinished,
                        range = -100f..100f,
                        defaultValue = 0f,
                        displayDecimals = 0,
                        step = 1f,
                        hapticManager = hapticManager,
                        trackBrush = currentVisual.satGradient,
                        trackHeightDp = 6f
                    )

                    // Luminance Slider with black-to-white gradient track
                    LightroomSlider(
                        label = "${currentVisual.info.name} 輝度",
                        value = currentBand.luminance,
                        onValueChange = { newVal ->
                            val updated = safeCopyHslBands(params.hslBands)
                            updated[selectedBandIndex] = updated[selectedBandIndex].copy(luminance = newVal)
                            onParamsChange(params.copy(hslBands = updated))
                        },
                        onValueChangeFinished = onParamsChangeFinished,
                        range = -100f..100f,
                        defaultValue = 0f,
                        displayDecimals = 0,
                        step = 1f,
                        hapticManager = hapticManager,
                        trackBrush = currentVisual.lumGradient,
                        trackHeightDp = 6f
                    )
                }

                MixerDisplayMode.HUE -> {
                    // All 8 bands Hue list with visual gradients
                    COLOR_BAND_VISUALS.forEach { visual ->
                        val b = visual.info
                        val band = params.hslBands.getOrElse(b.index) { HSLBandAdjust() }
                        LightroomSlider(
                            label = "${b.name} 色相",
                            value = band.hueShift,
                            onValueChange = { newVal ->
                                val updated = safeCopyHslBands(params.hslBands)
                                updated[b.index] = updated[b.index].copy(hueShift = newVal)
                                onParamsChange(params.copy(hslBands = updated))
                            },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager,
                            trackBrush = visual.hueGradient,
                            trackHeightDp = 6f
                        )
                    }
                }

                MixerDisplayMode.SATURATION -> {
                    // All 8 bands Saturation list with visual gradients
                    COLOR_BAND_VISUALS.forEach { visual ->
                        val b = visual.info
                        val band = params.hslBands.getOrElse(b.index) { HSLBandAdjust() }
                        LightroomSlider(
                            label = "${b.name} 彩度",
                            value = band.saturation,
                            onValueChange = { newVal ->
                                val updated = safeCopyHslBands(params.hslBands)
                                updated[b.index] = updated[b.index].copy(saturation = newVal)
                                onParamsChange(params.copy(hslBands = updated))
                            },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager,
                            trackBrush = visual.satGradient,
                            trackHeightDp = 6f
                        )
                    }
                }

                MixerDisplayMode.LUMINANCE -> {
                    // All 8 bands Luminance list with visual gradients
                    COLOR_BAND_VISUALS.forEach { visual ->
                        val b = visual.info
                        val band = params.hslBands.getOrElse(b.index) { HSLBandAdjust() }
                        LightroomSlider(
                            label = "${b.name} 輝度",
                            value = band.luminance,
                            onValueChange = { newVal ->
                                val updated = safeCopyHslBands(params.hslBands)
                                updated[b.index] = updated[b.index].copy(luminance = newVal)
                                onParamsChange(params.copy(hslBands = updated))
                            },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager,
                            trackBrush = visual.lumGradient,
                            trackHeightDp = 6f
                        )
                    }
                }
            }

            // 4. Primary Calibration Collapsible Section
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCalibration = !showCalibration }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "カメラプライマリキャリブレーション",
                    style = LightRumorTheme.typography.Header,
                    color = colors.accentAmber
                )
                Text(
                    text = if (showCalibration) "▲ 閉じる" else "▼ 調整",
                    style = LightRumorTheme.typography.Tab,
                    color = colors.textSecondary
                )
            }

            if (showCalibration) {
                // Red Primary
                LightroomSlider(
                    label = "レッド原色 色相",
                    value = params.primaryRed.hueShift,
                    onValueChange = { onParamsChange(params.copy(primaryRed = params.primaryRed.copy(hueShift = it))) },
                    onValueChangeFinished = onParamsChangeFinished,
                    range = -100f..100f,
                    defaultValue = 0f,
                    displayDecimals = 0,
                    step = 1f,
                    hapticManager = hapticManager,
                    trackBrush = Brush.horizontalGradient(listOf(Color(0xFFE91E63), Color(0xFFE53935), Color(0xFFFF9800))),
                    trackHeightDp = 5f
                )

                LightroomSlider(
                    label = "レッド原色 彩度",
                    value = params.primaryRed.saturationShift,
                    onValueChange = { onParamsChange(params.copy(primaryRed = params.primaryRed.copy(saturationShift = it))) },
                    onValueChangeFinished = onParamsChangeFinished,
                    range = -100f..100f,
                    defaultValue = 0f,
                    displayDecimals = 0,
                    step = 1f,
                    hapticManager = hapticManager,
                    trackBrush = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFFE53935))),
                    trackHeightDp = 5f
                )

                // Green Primary
                LightroomSlider(
                    label = "グリーン原色 色相",
                    value = params.primaryGreen.hueShift,
                    onValueChange = { onParamsChange(params.copy(primaryGreen = params.primaryGreen.copy(hueShift = it))) },
                    onValueChangeFinished = onParamsChangeFinished,
                    range = -100f..100f,
                    defaultValue = 0f,
                    displayDecimals = 0,
                    step = 1f,
                    hapticManager = hapticManager,
                    trackBrush = Brush.horizontalGradient(listOf(Color(0xFFFFEB3B), Color(0xFF4CAF50), Color(0xFF00BCD4))),
                    trackHeightDp = 5f
                )

                LightroomSlider(
                    label = "グリーン原色 彩度",
                    value = params.primaryGreen.saturationShift,
                    onValueChange = { onParamsChange(params.copy(primaryGreen = params.primaryGreen.copy(saturationShift = it))) },
                    onValueChangeFinished = onParamsChangeFinished,
                    range = -100f..100f,
                    defaultValue = 0f,
                    displayDecimals = 0,
                    step = 1f,
                    hapticManager = hapticManager,
                    trackBrush = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFF4CAF50))),
                    trackHeightDp = 5f
                )

                // Blue Primary
                LightroomSlider(
                    label = "ブルー原色 色相",
                    value = params.primaryBlue.hueShift,
                    onValueChange = { onParamsChange(params.copy(primaryBlue = params.primaryBlue.copy(hueShift = it))) },
                    onValueChangeFinished = onParamsChangeFinished,
                    range = -100f..100f,
                    defaultValue = 0f,
                    displayDecimals = 0,
                    step = 1f,
                    hapticManager = hapticManager,
                    trackBrush = Brush.horizontalGradient(listOf(Color(0xFF00BCD4), Color(0xFF2196F3), Color(0xFF9C27B0))),
                    trackHeightDp = 5f
                )

                LightroomSlider(
                    label = "ブルー原色 彩度",
                    value = params.primaryBlue.saturationShift,
                    onValueChange = { onParamsChange(params.copy(primaryBlue = params.primaryBlue.copy(saturationShift = it))) },
                    onValueChangeFinished = onParamsChangeFinished,
                    range = -100f..100f,
                    defaultValue = 0f,
                    displayDecimals = 0,
                    step = 1f,
                    hapticManager = hapticManager,
                    trackBrush = Brush.horizontalGradient(listOf(Color(0xFF555555), Color(0xFF2196F3))),
                    trackHeightDp = 5f
                )
            }
        } else {
            // -----------------------------------------------------------------
            // MODE B: B&W MONOCHROME MIXER & OPTICAL FILTERS
            // -----------------------------------------------------------------
            // Optical Filter Preset Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OPTICAL_FILTERS.forEach { filter ->
                    val isSelected = filter.id == activeFilterId
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSelected) colors.accentAmber.copy(alpha = 0.15f) else colors.surfaceElevated,
                                LightRumorShapes.Panel
                            )
                            .border(
                                1.dp,
                                if (isSelected) colors.accentAmber else colors.borderSubtle,
                                LightRumorShapes.Panel
                            )
                            .clickable {
                                hapticManager?.performDialTick()
                                activeFilterId = filter.id
                                onParamsChange(params.copy(monochromeWeights = filter.weights.clone()))
                                onParamsChangeFinished?.invoke()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            style = LightRumorTheme.typography.Tab,
                            color = if (isSelected) colors.accentAmber else colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 8-Channel Monochrome Luminance Sliders with visual color-tinted gradients
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                COLOR_BAND_VISUALS.forEach { visual ->
                    val band = visual.info
                    val currentWeight = params.monochromeWeights.getOrElse(band.index) { 0.125f }
                    LightroomSlider(
                        label = "${band.name} 輝度",
                        value = currentWeight * 100f,
                        onValueChange = { newVal ->
                            val updatedWeights = if (params.monochromeWeights.size == 8) {
                                params.monochromeWeights.clone()
                            } else {
                                FloatArray(8) { idx -> params.monochromeWeights.getOrElse(idx) { 0.125f } }
                            }
                            updatedWeights[band.index] = newVal * 0.01f
                            activeFilterId = "custom"
                            onParamsChange(params.copy(monochromeWeights = updatedWeights))
                        },
                        onValueChangeFinished = onParamsChangeFinished,
                        range = 0f..100f,
                        defaultValue = 12.5f,
                        unit = "%",
                        displayDecimals = 1,
                        step = 1f,
                        hapticManager = hapticManager,
                        trackBrush = visual.monoGradient,
                        trackHeightDp = 6f
                    )
                }
            }
        }
    }
}


internal fun safeCopyHslBands(source: Array<HSLBandAdjust>): Array<HSLBandAdjust> =
    Array(8) { idx -> source.getOrElse(idx) { HSLBandAdjust() } }
