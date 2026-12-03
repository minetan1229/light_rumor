package com.lightrumor.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ColorWaveformView: Real-Time Cinema RGB Waveform Monitor & RGB Parade.
 * Inspired by Sony Venice and DaVinci Resolve scopes.
 * Real-time 60fps tracking responding to exposure, white balance, and tone curve adjustments.
 */
enum class WaveformSize { EXPANDED, NORMAL, MINIMIZED }

@Composable
fun ColorWaveformView(
    previewBitmap: Bitmap?,
    params: DevelopmentParams,
    waveformSize: WaveformSize = WaveformSize.NORMAL,
    onSizeChange: (WaveformSize) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    var mode by remember { mutableIntStateOf(0) } // 0: RGB Overlay, 1: RGB Parade, 2: Histogram
    var waveformBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderTrigger by remember { mutableIntStateOf(0) }

    // Recompute waveform texture whenever previewBitmap or development params change
    LaunchedEffect(previewBitmap, params, mode, waveformSize) {
        if (waveformSize == WaveformSize.MINIMIZED) return@LaunchedEffect
        if (previewBitmap == null || previewBitmap.isRecycled) return@LaunchedEffect

        withContext(Dispatchers.Default) {
            try {
                val w = 512
                val h = 256
                val aspect = (previewBitmap.width.toFloat() / previewBitmap.height.coerceAtLeast(1).toFloat()).coerceIn(0.2f, 5.0f)
                val sampleW = 256
                val sampleH = (sampleW / aspect).toInt().coerceIn(128, 512)
                val reqSize = sampleW * sampleH

                val softBmp = Bitmap.createScaledBitmap(previewBitmap, sampleW, sampleH, true)
                val pixels = IntArray(reqSize)
                val byteBuf = ByteArray(reqSize * 4)

                softBmp.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
                if (softBmp != previewBitmap) {
                    softBmp.recycle()
                }

                // Apply photographic development parameters (exposure, WB, tone, HSL mixer, monochrome)
                val cm = buildPhotoDevelopColorMatrix(params).values
                val m00 = cm[0]; val m01 = cm[1]; val m02 = cm[2]; val m04 = cm[4]
                val m10 = cm[5]; val m11 = cm[6]; val m12 = cm[7]; val m14 = cm[9]
                val m20 = cm[10]; val m21 = cm[11]; val m22 = cm[12]; val m24 = cm[14]

                for (i in 0 until reqSize) {
                    val p = pixels[i]
                    val origR = ((p shr 16) and 0xFF).toFloat()
                    val origG = ((p shr 8) and 0xFF).toFloat()
                    val origB = (p and 0xFF).toFloat()

                    val r = (m00 * origR + m01 * origG + m02 * origB + m04).coerceIn(0f, 255f)
                    val g = (m10 * origR + m11 * origG + m12 * origB + m14).coerceIn(0f, 255f)
                    val b = (m20 * origR + m21 * origG + m22 * origB + m24).coerceIn(0f, 255f)

                    byteBuf[i * 4 + 0] = r.toInt().toByte()
                    byteBuf[i * 4 + 1] = g.toInt().toByte()
                    byteBuf[i * 4 + 2] = b.toInt().toByte()
                    byteBuf[i * 4 + 3] = (0xFF).toByte()
                }

                val wavePixels = LightRumorNativeEngine.computeWaveform(
                    rgbaBytes = byteBuf,
                    width = sampleW,
                    height = sampleH,
                    mode = mode,
                    waveW = w,
                    waveH = h
                )

                val targetBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                targetBmp.setPixels(wavePixels, 0, w, 0, 0, w, h)
                withContext(Dispatchers.Main) {
                    waveformBitmap = targetBmp
                    renderTrigger++
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            waveformBitmap = null
        }
    }

    // Minimized mode: hidden completely so preview is unobstructed (toggled via header [波形] button)
    if (waveformSize == WaveformSize.MINIMIZED) {
        return
    }

    val isExpanded = waveformSize == WaveformSize.EXPANDED

    Box(
        modifier = modifier
            .background(colors.surface.copy(alpha = 0.92f), RoundedCornerShape(4.dp))
            .border(1.dp, colors.borderStrong, RoundedCornerShape(4.dp))
            .pointerInput(Unit) {
                detectTapGestures { /* consume tap event to prevent passing through to photo viewport */ }
            }
            .padding(6.dp)
    ) {
        Column {
            // Header Bar: Mode Toggles & Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WAVEFORM (${if (mode == 0) "OVR" else if (mode == 1) "PRD" else "HST"})",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = colors.accentAmber
                )

                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    ScopeModeButton("OVR", active = mode == 0, onClick = { mode = 0 })
                    ScopeModeButton("PRD", active = mode == 1, onClick = { mode = 1 })
                    ScopeModeButton("HST", active = mode == 2, onClick = { mode = 2 })
                    // Expand: NORMAL -> EXPANDED
                    ScopeModeButton(
                        text = if (isExpanded) "[-]" else "[+]",
                        active = false,
                        onClick = {
                            onSizeChange(if (isExpanded) WaveformSize.NORMAL else WaveformSize.EXPANDED)
                        }
                    )
                    // Minimize: -> MINIMIZED
                    ScopeModeButton(
                        text = "✕",
                        active = false,
                        onClick = { onSizeChange(WaveformSize.MINIMIZED) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Main Waveform Canvas / Image with IRE scale
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isExpanded) 200.dp else 110.dp)
                    .background(Color(0xFF0C0A0A), RoundedCornerShape(2.dp))
                    .clickable {
                        onSizeChange(if (isExpanded) WaveformSize.NORMAL else WaveformSize.EXPANDED)
                    }
            ) {
                val currentBmp = waveformBitmap
                if (currentBmp != null && !currentBmp.isRecycled) {
                    key(renderTrigger) {
                        Image(
                            bitmap = currentBmp.asImageBitmap(),
                            contentDescription = "RGB Waveform",
                            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // IRE Scale HUD Readouts (Left side, hidden in Histogram mode)
                if (mode != 2) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = 6.dp, top = 3.dp, bottom = 3.dp)
                    ) {
                        val usableH = (maxHeight - 12.dp).coerceAtLeast(0.dp)
                        val marks = listOf(
                            Triple("100%", 0.00f, colors.textTertiary),
                            Triple("70%", 0.30f, colors.accentAmber),
                            Triple("50%", 0.50f, colors.textTertiary),
                            Triple("18%", 0.82f, colors.textSecondary),
                            Triple("0%", 1.00f, colors.textTertiary)
                        )
                        marks.forEach { (label, fraction, tintColor) ->
                            Text(
                                text = label,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = tintColor,
                                modifier = Modifier.offset(y = usableH * fraction)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeModeButton(text: String, active: Boolean, onClick: () -> Unit) {
    val colors = LightRumorTheme.colors
    Box(
        modifier = Modifier
            .background(
                if (active) colors.accentAmber else colors.surfaceElevated,
                RoundedCornerShape(3.dp)
            )
            .border(
                1.dp,
                if (active) colors.accentAmber else colors.borderSubtle,
                RoundedCornerShape(3.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = if (active) Color.Black else colors.textPrimary
        )
    }
}

