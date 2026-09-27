package com.lightrumor.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.lightrumor.BrushStrokePoint
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

enum class MaskOverlayColor(val label: String, val color: Color) {
    RUBY_RED("赤", Color(0xE6E53935)),
    EMERALD_GREEN("緑", Color(0xE643A047)),
    OCEAN_CYAN("シアン", Color(0xE600ACC1)),
    POLAR_WHITE("白", Color(0xE6ECEFF1))
}

enum class MaskDisplayMode(val label: String) {
    APPLIED("適用部"),       // マスク内をルビ色表示
    EXCLUDED("欠けた部"),     // マスク外（非対象）をルビ色表示
    DUAL_COLOR("両方色分け")  // 適用＝赤、欠けた部＝シアンで2色同時表示
}

enum class MaskDragTarget {
    NONE,
    CENTER_OR_START,
    RADIUS_OR_END
}

fun hitTestRadialMask(
    norm: Offset,
    centerX: Float,
    centerY: Float,
    radiusX: Float,
    zoomScale: Float
): MaskDragTarget {
    val distCenter = sqrt((norm.x - centerX).pow(2) + (norm.y - centerY).pow(2))
    val distEdge = abs(distCenter - radiusX)
    val tolCenter = 0.14f / zoomScale.coerceAtLeast(1f)
    val tolEdge = 0.12f / zoomScale.coerceAtLeast(1f)
    return when {
        distCenter < tolCenter -> MaskDragTarget.CENTER_OR_START
        distEdge < tolEdge -> MaskDragTarget.RADIUS_OR_END
        else -> MaskDragTarget.NONE
    }
}

fun hitTestLinearMask(
    norm: Offset,
    startX: Float,
    startY: Float,
    endX: Float,
    endY: Float
): MaskDragTarget {
    val distStart = sqrt((norm.x - startX).pow(2) + (norm.y - startY).pow(2))
    val distEnd = sqrt((norm.x - endX).pow(2) + (norm.y - endY).pow(2))
    return if (distStart < distEnd) MaskDragTarget.CENTER_OR_START else MaskDragTarget.RADIUS_OR_END
}

fun interpolateBrushStrokePoints(
    lastPt: BrushStrokePoint,
    newPt: Offset,
    brushRadius: Float,
    isEraser: Boolean,
    zoomScale: Float
): List<BrushStrokePoint> {
    val result = mutableListOf<BrushStrokePoint>()
    val dist = sqrt((newPt.x - lastPt.x).pow(2) + (newPt.y - lastPt.y).pow(2))
    val step = 0.008f / zoomScale.coerceAtLeast(1f)
    if (dist > step) {
        val steps = (dist / step).toInt().coerceAtMost(25)
        for (s in 1 until steps) {
            val t = s.toFloat() / steps
            result.add(
                BrushStrokePoint(
                    x = lastPt.x + (newPt.x - lastPt.x) * t,
                    y = lastPt.y + (newPt.y - lastPt.y) * t,
                    radius = brushRadius,
                    isEraser = isEraser
                )
            )
        }
    }
    result.add(
        BrushStrokePoint(
            x = newPt.x,
            y = newPt.y,
            radius = brushRadius,
            isEraser = isEraser
        )
    )
    return result
}
