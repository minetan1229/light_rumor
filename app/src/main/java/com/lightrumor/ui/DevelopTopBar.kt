package com.lightrumor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lightrumor.CullingItemMetadata
import com.lightrumor.HapticManager
import com.lightrumor.LightRumorShapes
import com.lightrumor.LightRumorTheme

/**
 * Top Status and Header Bar for DevelopStudioScreen.
 * Displays chevron back button, filename, EXIF readout, mode selection chips, waveform toggle, export trigger, and theme toggle.
 */
@Composable
fun DevelopTopBar(
    fileName: String,
    metadata: CullingItemMetadata,
    studioMode: StudioMode,
    maskLayersCount: Int,
    isWaveActive: Boolean,
    isDarkTheme: Boolean,
    onBack: () -> Unit,
    onModeSelect: (StudioMode) -> Unit,
    onToggleWaveform: () -> Unit,
    onExportClick: () -> Unit,
    onToggleTheme: () -> Unit,
    hapticManager: HapticManager,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(colors.surface)
            .border(1.dp, colors.borderStrong)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Back Button & Photo Metadata HUD
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            // Minimalist Vector Chevron Back Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable { onBack() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Canvas(modifier = Modifier.size(10.dp, 14.dp)) {
                    val path = Path().apply {
                        moveTo(size.width, 0f)
                        lineTo(0f, size.height / 2f)
                        lineTo(size.width, size.height)
                    }
                    drawPath(
                        path = path,
                        color = colors.accentAmber,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Square,
                            join = StrokeJoin.Miter
                        )
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "選別",
                    style = LightRumorTheme.typography.Button,
                    color = colors.accentAmber
                )
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .height(20.dp)
                    .width(1.dp)
                    .background(colors.borderSubtle)
            )

            // 2-Line Filename & EXIF Readout
            val exifParts = listOfNotNull(
                metadata.fNumber.takeIf { it.isNotBlank() },
                metadata.exposureTime.takeIf { it.isNotBlank() },
                metadata.isoSpeed.takeIf { it.isNotBlank() },
                metadata.focalLength.takeIf { it.isNotBlank() }
            )

            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = fileName,
                    style = LightRumorTheme.typography.Header,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (exifParts.isNotEmpty()) {
                    Text(
                        text = exifParts.joinToString("  "),
                        style = LightRumorTheme.typography.MicroIndex,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Studio Mode Selector Chips & Theme Toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            // Studio Mode Selector Chips
            StudioMode.entries.forEach { mode ->
                val isSel = (studioMode == mode)
                val modeLabel = when (mode) {
                    StudioMode.Develop -> "現像"
                    StudioMode.Masks -> if (maskLayersCount > 0) "マスク($maskLayersCount)" else "マスク"
                    StudioMode.Presets -> "プリセット"
                    StudioMode.Reel -> "履歴"
                }
                Box(
                    modifier = Modifier
                        .background(if (isSel) colors.accentAmber.copy(alpha = 0.15f) else colors.surfaceElevated, LightRumorShapes.Panel)
                        .border(1.dp, if (isSel) colors.accentAmber else colors.borderSubtle, LightRumorShapes.Panel)
                        .clickable {
                            hapticManager.performDialTick()
                            onModeSelect(mode)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = modeLabel,
                        style = LightRumorTheme.typography.Button,
                        color = if (isSel) colors.accentAmber else colors.textSecondary
                    )
                }
            }

            // Waveform Monitor Toggle Chip
            Box(
                modifier = Modifier
                    .background(if (isWaveActive) colors.accentAmber.copy(alpha = 0.15f) else colors.surfaceElevated, LightRumorShapes.Panel)
                    .border(1.dp, if (isWaveActive) colors.accentAmber else colors.borderSubtle, LightRumorShapes.Panel)
                    .clickable {
                        hapticManager.performDialTick()
                        onToggleWaveform()
                    }
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "波形",
                    style = LightRumorTheme.typography.Badge,
                    color = if (isWaveActive) colors.accentAmber else colors.textSecondary
                )
            }

            // Export Button Chip
            Box(
                modifier = Modifier
                    .background(colors.accentAmber.copy(alpha = 0.2f), LightRumorShapes.Panel)
                    .border(1.dp, colors.accentAmber, LightRumorShapes.Panel)
                    .clickable {
                        hapticManager.performDialTick()
                        onExportClick()
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "書出",
                    style = LightRumorTheme.typography.Badge,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentAmber
                )
            }

            // Compact Theme Toggle Icon
            Box(
                modifier = Modifier
                    .background(colors.surfaceElevated, LightRumorShapes.Panel)
                    .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                    .clickable {
                        hapticManager.performDialTick()
                        onToggleTheme()
                    }
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isDarkTheme) "DARK" else "LIGHT",
                    style = LightRumorTheme.typography.Badge,
                    color = colors.accentAmber
                )
            }
        }
    }
}
