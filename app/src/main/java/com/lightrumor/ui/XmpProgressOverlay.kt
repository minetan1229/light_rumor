package com.lightrumor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lightrumor.LightRumorShapes
import com.lightrumor.LightRumorTheme

/**
 * Modal HUD Overlay displayed during XMP import/export processing.
 */
@Composable
fun XmpProgressOverlay(
    isProcessing: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isProcessing) return
    val colors = LightRumorTheme.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .background(colors.surfaceElevated, LightRumorShapes.Panel)
                .border(1.dp, colors.accentAmber, LightRumorShapes.Panel)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = colors.accentAmber,
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
            Text(
                text = "XMP処理中...",
                style = LightRumorTheme.typography.Body,
                color = colors.textPrimary
            )
        }
    }
}
