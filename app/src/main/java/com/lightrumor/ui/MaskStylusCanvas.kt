package com.lightrumor.ui

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.BrushStrokePoint
import com.lightrumor.LightRumorTheme
import com.lightrumor.MaskLayerState

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StylusBrushCanvas(
    activeLayer: MaskLayerState?,
    onStrokeFinished: (List<BrushStrokePoint>) -> Unit,
    onClearStrokes: () -> Unit
) {
    val colors = LightRumorTheme.colors
    var isEraserMode by remember { mutableStateOf(false) }
    var currentPressure by remember { mutableStateOf(1.0f) }
    var currentRadius by remember { mutableStateOf(25.0f) }
    val currentStroke = remember { mutableStateListOf<BrushStrokePoint>() }

    Column(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "筆圧: ${"%.2f".format(currentPressure)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = colors.accentAmber
                )
                Text(
                    text = "半径: ${currentRadius.toInt()}px",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .background(if (isEraserMode) colors.statusReject else Color.Transparent, RoundedCornerShape(2.dp))
                        .border(1.dp, if (isEraserMode) colors.statusReject else colors.borderSubtle, RoundedCornerShape(2.dp))
                        .clickable { isEraserMode = !isEraserMode }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isEraserMode) "消しゴム [ON]" else "消しゴム [OFF]",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isEraserMode) colors.background else colors.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .background(colors.surface, RoundedCornerShape(2.dp))
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                        .clickable { onClearStrokes() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "全消去",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = colors.statusReject
                    )
                }
            }
        }

        var canvasSize by remember { mutableStateOf(IntSize.Zero) }
        Box(
            modifier = Modifier
                .weight(1.0f)
                .fillMaxWidth()
                .background(colors.background, RoundedCornerShape(2.dp))
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                .onGloballyPositioned { canvasSize = it.size }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInteropFilter { motionEvent ->
                        val p = motionEvent.pressure.coerceIn(0.05f, 1.0f)
                        currentPressure = p
                        val action = motionEvent.actionMasked

                        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                            if (action == MotionEvent.ACTION_DOWN) {
                                currentStroke.clear()
                            }
                            val cw = canvasSize.width.toFloat()
                            val ch = canvasSize.height.toFloat()
                            if (cw > 10f && ch > 10f) {
                                val nx = (motionEvent.x / cw).coerceIn(0f, 1f)
                                val ny = (motionEvent.y / ch).coerceIn(0f, 1f)
                                val stroke = BrushStrokePoint(
                                    x = nx,
                                    y = ny,
                                    pressure = p,
                                    radius = currentRadius,
                                    flow = 0.8f,
                                    isEraser = isEraserMode
                                )
                                currentStroke.add(stroke)
                            }
                        } else if (action == MotionEvent.ACTION_UP) {
                            if (currentStroke.isNotEmpty()) {
                                onStrokeFinished(currentStroke.toList())
                                currentStroke.clear()
                            }
                        } else if (action == MotionEvent.ACTION_CANCEL) {
                            currentStroke.clear()
                        }
                        true
                    }
            ) {
                val cw = size.width
                val ch = size.height
                val drawPoint: (BrushStrokePoint) -> Unit = { pt ->
                    val effRadius = pt.radius * pt.pressure
                    val effAlpha = (pt.flow * pt.pressure).coerceIn(0.1f, 1.0f)
                    drawCircle(
                        color = if (pt.isEraser) Color(0xFF101012) else Color(0xFFFF8800).copy(alpha = effAlpha),
                        radius = effRadius,
                        center = Offset(pt.x * cw, pt.y * ch)
                    )
                }
                activeLayer?.brushStrokes?.forEach(drawPoint)
                currentStroke.forEach(drawPoint)
            }
        }
    }
}
