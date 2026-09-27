package com.lightrumor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.HapticManager
import com.lightrumor.LightRumorTheme
import com.lightrumor.MaskLayerState

@Composable
fun LocalAdjustmentsPanel(
    layer: MaskLayerState,
    onLayerUpdated: (MaskLayerState) -> Unit,
    hapticManager: HapticManager?
) {
    val colors = LightRumorTheme.colors
    val adj = layer.adjustments

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
    ) {
        Text(
            text = "局所調整: ${layer.name.uppercase()} (${layer.type.displayName})",
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = colors.accentAmber,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LocalSliderMini(
                label = "露出",
                value = adj.exposureEV,
                range = -3.0f..3.0f,
                unit = "EV",
                onValueChange = {
                    val updated = layer.deepCopy()
                    updated.adjustments.exposureEV = it
                    onLayerUpdated(updated)
                }
            )

            LocalSliderMini(
                label = "コントラスト",
                value = adj.contrast,
                range = -100.0f..100.0f,
                unit = "",
                onValueChange = {
                    val updated = layer.deepCopy()
                    updated.adjustments.contrast = it
                    onLayerUpdated(updated)
                }
            )

            LocalSliderMini(
                label = "ハイライト",
                value = adj.highlights,
                range = -100.0f..100.0f,
                unit = "",
                onValueChange = {
                    val updated = layer.deepCopy()
                    updated.adjustments.highlights = it
                    onLayerUpdated(updated)
                }
            )

            LocalSliderMini(
                label = "シャドウ",
                value = adj.shadows,
                range = -100.0f..100.0f,
                unit = "",
                onValueChange = {
                    val updated = layer.deepCopy()
                    updated.adjustments.shadows = it
                    onLayerUpdated(updated)
                }
            )

            LocalSliderMini(
                label = "彩度",
                value = adj.saturation,
                range = -100.0f..100.0f,
                unit = "%",
                onValueChange = {
                    val updated = layer.deepCopy()
                    updated.adjustments.saturation = it
                    onLayerUpdated(updated)
                }
            )

            LocalSliderMini(
                label = "明瞭度",
                value = adj.clarity,
                range = -100.0f..100.0f,
                unit = "",
                onValueChange = {
                    val updated = layer.deepCopy()
                    updated.adjustments.clarity = it
                    onLayerUpdated(updated)
                }
            )
        }
    }
}

@Composable
fun LocalSliderMini(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onValueChange: (Float) -> Unit
) {
    val colors = LightRumorTheme.colors
    Column(
        modifier = Modifier
            .width(100.dp)
            .background(colors.surfaceElevated, RoundedCornerShape(2.dp))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = colors.textSecondary
        )
        Text(
            text = "${if (value > 0) "+" else ""}${"%.2f".format(value)}$unit",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = colors.textPrimary,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "[-]",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accentAmber,
                modifier = Modifier
                    .clickable {
                        val step = (range.endInclusive - range.start) * 0.05f
                        onValueChange((value - step).coerceIn(range))
                    }
                    .padding(4.dp)
            )
            Text(
                text = "[+]",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.accentAmber,
                modifier = Modifier
                    .clickable {
                        val step = (range.endInclusive - range.start) * 0.05f
                        onValueChange((value + step).coerceIn(range))
                    }
                    .padding(4.dp)
            )
        }
    }
}
