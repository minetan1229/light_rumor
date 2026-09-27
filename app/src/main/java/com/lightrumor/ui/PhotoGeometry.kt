package com.lightrumor.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

fun calculateFittedRect(containerW: Float, containerH: Float, imgW: Float, imgH: Float): Rect {
    if (containerW <= 0f || containerH <= 0f || imgW <= 0f || imgH <= 0f) {
        return Rect(0f, 0f, containerW, containerH)
    }
    val containerAspect = containerW / containerH
    val imgAspect = imgW / imgH
    return if (imgAspect > containerAspect) {
        val fh = containerW / imgAspect
        val top = (containerH - fh) / 2f
        Rect(0f, top, containerW, top + fh)
    } else {
        val fw = containerH * imgAspect
        val left = (containerW - fw) / 2f
        Rect(left, 0f, left + fw, containerH)
    }
}

fun clampOffset(offset: Offset, scale: Float, containerW: Float, containerH: Float): Offset {
    if (scale <= 1.0f) return Offset.Zero
    val maxOffsetX = (containerW * (scale - 1f)) / 2f
    val maxOffsetY = (containerH * (scale - 1f)) / 2f
    return Offset(
        x = offset.x.coerceIn(-maxOffsetX, maxOffsetX),
        y = offset.y.coerceIn(-maxOffsetY, maxOffsetY)
    )
}

fun screenToNormalizedPhoto(
    pos: Offset,
    totalW: Float,
    totalH: Float,
    fitted: Rect,
    zoomScale: Float,
    panOffset: Offset
): Offset {
    val cx = totalW / 2f
    val cy = totalH / 2f
    val lx = (pos.x - cx - panOffset.x) / zoomScale + cx
    val ly = (pos.y - cy - panOffset.y) / zoomScale + cy
    val nx = if (fitted.width > 0f) ((lx - fitted.left) / fitted.width).coerceIn(0f, 1f) else 0.5f
    val ny = if (fitted.height > 0f) ((ly - fitted.top) / fitted.height).coerceIn(0f, 1f) else 0.5f
    return Offset(nx, ny)
}

fun normalizedPhotoToScreen(
    norm: Offset,
    totalW: Float,
    totalH: Float,
    fitted: Rect,
    zoomScale: Float,
    panOffset: Offset
): Offset {
    val cx = totalW / 2f
    val cy = totalH / 2f
    val lx = fitted.left + norm.x * fitted.width
    val ly = fitted.top + norm.y * fitted.height
    val screenX = (lx - cx) * zoomScale + cx + panOffset.x
    val screenY = (ly - cy) * zoomScale + cy + panOffset.y
    return Offset(screenX, screenY)
}

data class FractionalRectShape(
    val leftFraction: Float = 0f,
    val topFraction: Float = 0f,
    val rightFraction: Float = 1f,
    val bottomFraction: Float = 1f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return Outline.Rectangle(
            Rect(
                left = size.width * leftFraction,
                top = size.height * topFraction,
                right = size.width * rightFraction,
                bottom = size.height * bottomFraction
            )
        )
    }
}

data class CropNormalizedShape(
    val cropX: Float,
    val cropY: Float,
    val cropW: Float,
    val cropH: Float,
    val imgW: Float,
    val imgH: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val fitted = calculateFittedRect(size.width, size.height, imgW, imgH)
        val left = fitted.left + cropX * fitted.width
        val top = fitted.top + cropY * fitted.height
        val right = left + cropW * fitted.width
        val bottom = top + cropH * fitted.height
        return Outline.Rectangle(
            Rect(
                left = left.coerceIn(0f, size.width),
                top = top.coerceIn(0f, size.height),
                right = right.coerceIn(0f, size.width),
                bottom = bottom.coerceIn(0f, size.height)
            )
        )
    }
}
