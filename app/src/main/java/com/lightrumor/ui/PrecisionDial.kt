package com.lightrumor.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlin.math.*

/**
 * PrecisionDial: Virtual Knurled Rotary Dial.
 * Inspired by the machined aluminum knurled dials of Sigma fp / I-series and Minolta alpha cameras.
 * Provides ±0.01 micro-adjustments with mechanical haptic detents.
 */
@Composable
fun PrecisionDial(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    unit: String = "",
    fineStep: Float = 0.01f,
    hapticManager: HapticManager? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    var accumulatedAngle by remember { mutableFloatStateOf(0f) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var hasValidAngle by remember { mutableStateOf(false) }
    var fractionalAngle by remember { mutableFloatStateOf(0f) }

    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = LightRumorMotionSpecs.MechanicalSpring,
        label = "DialValue"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .pointerInput(Unit) {
                    detectTapGestures { /* consume tap event without action to prevent dismissing */ }
                }
                .background(colors.surfaceElevated, LightRumorShapes.Panel)
                .border(1.dp, colors.borderStrong, LightRumorShapes.Panel)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Dial Title & Close
            Row(
                modifier = Modifier.width(260.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "微調整ダイヤル: $label",
                    style = LightRumorTheme.typography.Header,
                    color = colors.textPrimary,
                    fontSize = 12.sp
                )
                Text(
                    text = "完了",
                    style = LightRumorTheme.typography.Button,
                    color = colors.accentAmber,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Rotary Dial Visual Surface
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val dx = offset.x - center.x
                                val dy = offset.y - center.y
                                if (dx * dx + dy * dy >= 400f) {
                                    lastAngle = atan2(dy, dx)
                                    hasValidAngle = true
                                } else {
                                    hasValidAngle = false
                                }
                                fractionalAngle = 0f
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val dx = change.position.x - center.x
                                val dy = change.position.y - center.y
                                if (dx * dx + dy * dy >= 400f) {
                                    val currentAngle = atan2(dy, dx)
                                    if (!hasValidAngle) {
                                        lastAngle = currentAngle
                                        hasValidAngle = true
                                    } else {
                                        var deltaAngle = currentAngle - lastAngle
                                        if (deltaAngle > PI) deltaAngle -= (2 * PI).toFloat()
                                        if (deltaAngle < -PI) deltaAngle += (2 * PI).toFloat()
                                        lastAngle = currentAngle

                                        accumulatedAngle += deltaAngle
                                        fractionalAngle += deltaAngle
                                    }
                                } else {
                                    hasValidAngle = false
                                }

                                val radPerStep = 0.035f
                                val steps = (fractionalAngle / radPerStep).toInt()
                                if (steps != 0) {
                                    fractionalAngle -= steps * radPerStep
                                    val nextVal = (currentValue + steps * fineStep).coerceIn(range.start, range.endInclusive)
                                    if (nextVal != currentValue) {
                                        hapticManager?.evaluateMovement(currentValue, nextVal, range.start, range.endInclusive, zeroSnapTolerance = 0.01f)
                                        currentOnValueChange(nextVal)
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.width / 2f - 8.dp.toPx()

                    // Outer chassis ring (Minolta titanium bevel)
                    drawCircle(
                        color = colors.borderStrong,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Machined knurled detents (48 radial teeth)
                    val numTicks = 48
                    for (i in 0 until numTicks) {
                        val angle = (i * 2 * PI / numTicks) + accumulatedAngle
                        val tickLen = if (i % 4 == 0) 10.dp.toPx() else 5.dp.toPx()
                        val tickColor = if (i % 4 == 0) colors.textPrimary else colors.textTertiary
                        val start = Offset(
                            center.x + (radius - tickLen) * cos(angle).toFloat(),
                            center.y + (radius - tickLen) * sin(angle).toFloat()
                        )
                        val end = Offset(
                            center.x + (radius - 2.dp.toPx()) * cos(angle).toFloat(),
                            center.y + (radius - 2.dp.toPx()) * sin(angle).toFloat()
                        )
                        drawLine(
                            color = tickColor,
                            start = start,
                            end = end,
                            strokeWidth = if (i % 4 == 0) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Square
                        )
                    }

                    // Top indicator index needle (Sony Cine Amber)
                    val needleTop = Offset(center.x, center.y - radius - 4.dp.toPx())
                    val needleBottom = Offset(center.x, center.y - radius + 12.dp.toPx())
                    drawLine(
                        color = colors.accentAmber,
                        start = needleTop,
                        end = needleBottom,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Square
                    )
                }

                // Center readout display
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val sign = if (value > 0f) "+" else ""
                    val valueText = if (fineStep >= 1f) {
                        String.format("%s%d", sign, Math.round(animatedValue))
                    } else if (fineStep >= 0.1f) {
                        String.format("%s%.1f", sign, animatedValue)
                    } else {
                        String.format("%s%.2f", sign, animatedValue)
                    }
                    Text(
                        text = valueText,
                        style = LightRumorTheme.typography.ValueReadout,
                        fontSize = 24.sp,
                        color = colors.textPrimary
                    )
                    Text(
                        text = unit.uppercase(),
                        style = LightRumorTheme.typography.Badge,
                        color = colors.accentAmber
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val stepLabel = if (fineStep >= 1f) "±${fineStep.toInt()} 微調整" else String.format("±%.2f 微調整", fineStep)
                    Text(
                        text = stepLabel,
                        style = LightRumorTheme.typography.MicroIndex,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick Micro Steppers (+/- fineStep and +/- fineStep * 10 or 4)
            val smallStep = fineStep
            val largeMultiplier = if (fineStep >= 10f) 4f else 10f
            val largeStep = fineStep * largeMultiplier
            val formatStepText: (Float, Boolean) -> String = { stepVal, isPositive ->
                val p = if (isPositive) "+" else "-"
                if (stepVal >= 1f) {
                    "$p${stepVal.toInt()}"
                } else if (stepVal >= 0.1f) {
                    String.format("%s%.1f", p, stepVal)
                } else {
                    String.format("%s%.2f", p, stepVal)
                }
            }

            Row(
                modifier = Modifier.width(260.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FineStepButton(formatStepText(largeStep, false), onClick = {
                    val nv = (value - largeStep).coerceIn(range.start, range.endInclusive)
                    hapticManager?.performDialTick()
                    onValueChange(nv)
                })
                FineStepButton(formatStepText(smallStep, false), onClick = {
                    val nv = (value - smallStep).coerceIn(range.start, range.endInclusive)
                    hapticManager?.performDialTick()
                    onValueChange(nv)
                })
                FineStepButton(formatStepText(smallStep, true), onClick = {
                    val nv = (value + smallStep).coerceIn(range.start, range.endInclusive)
                    hapticManager?.performDialTick()
                    onValueChange(nv)
                })
                FineStepButton(formatStepText(largeStep, true), onClick = {
                    val nv = (value + largeStep).coerceIn(range.start, range.endInclusive)
                    hapticManager?.performDialTick()
                    onValueChange(nv)
                })
            }
        }
    }
}

@Composable
private fun FineStepButton(text: String, onClick: () -> Unit) {
    val colors = LightRumorTheme.colors
    Box(
        modifier = Modifier
            .background(colors.surfacePressed, LightRumorShapes.Button)
            .border(1.dp, colors.borderSubtle, LightRumorShapes.Button)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = LightRumorTheme.typography.ValueReadout,
            fontSize = 12.sp,
            color = colors.textPrimary
        )
    }
}

