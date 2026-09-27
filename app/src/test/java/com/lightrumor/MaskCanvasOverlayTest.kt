package com.lightrumor

import androidx.compose.ui.geometry.Offset
import com.lightrumor.ui.MaskDisplayMode
import com.lightrumor.ui.MaskDragTarget
import com.lightrumor.ui.MaskOverlayColor
import com.lightrumor.ui.hitTestLinearMask
import com.lightrumor.ui.hitTestRadialMask
import org.junit.Assert.*
import org.junit.Test

class MaskCanvasOverlayTest {

    @Test
    fun testMaskDisplayModeCycle() {
        var mode = MaskDisplayMode.APPLIED
        mode = when (mode) {
            MaskDisplayMode.APPLIED -> MaskDisplayMode.EXCLUDED
            MaskDisplayMode.EXCLUDED -> MaskDisplayMode.DUAL_COLOR
            MaskDisplayMode.DUAL_COLOR -> MaskDisplayMode.APPLIED
        }
        assertEquals(MaskDisplayMode.EXCLUDED, mode)

        mode = when (mode) {
            MaskDisplayMode.APPLIED -> MaskDisplayMode.EXCLUDED
            MaskDisplayMode.EXCLUDED -> MaskDisplayMode.DUAL_COLOR
            MaskDisplayMode.DUAL_COLOR -> MaskDisplayMode.APPLIED
        }
        assertEquals(MaskDisplayMode.DUAL_COLOR, mode)

        mode = when (mode) {
            MaskDisplayMode.APPLIED -> MaskDisplayMode.EXCLUDED
            MaskDisplayMode.EXCLUDED -> MaskDisplayMode.DUAL_COLOR
            MaskDisplayMode.DUAL_COLOR -> MaskDisplayMode.APPLIED
        }
        assertEquals(MaskDisplayMode.APPLIED, mode)
    }

    @Test
    fun testBrushRadiusCycle() {
        fun nextRadius(current: Float): Float = when (current.toInt()) {
            15 -> 28.0f
            28 -> 45.0f
            45 -> 70.0f
            else -> 15.0f
        }

        assertEquals(28.0f, nextRadius(15.0f), 0.01f)
        assertEquals(45.0f, nextRadius(28.0f), 0.01f)
        assertEquals(70.0f, nextRadius(45.0f), 0.01f)
        assertEquals(15.0f, nextRadius(70.0f), 0.01f)
    }

    @Test
    fun testBrushStrokeCapAt1200() {
        val existing = (1..1000).map { BrushStrokePoint(x = it * 0.001f, y = 0.5f, radius = 25f, isEraser = false) }
        val newStrokes = (1..500).map { BrushStrokePoint(x = it * 0.001f, y = 0.6f, radius = 25f, isEraser = false) }

        val combined = existing.toMutableList().apply { addAll(newStrokes) }
        val capped = if (combined.size > 1200) combined.takeLast(1200) else combined

        assertEquals(1200, capped.size)
        // 最新のストロークが保持されていること
        assertEquals(0.500f, capped.last().x, 0.001f)
    }

    @Test
    fun testRadialMaskTargetHitWithScale() {
        // center at (0.5, 0.5), radius = 0.25
        val center = Offset(0.5f, 0.5f)
        val edge = Offset(0.75f, 0.5f)
        val far = Offset(0.95f, 0.95f)

        assertEquals(
            MaskDragTarget.CENTER_OR_START,
            hitTestRadialMask(center, 0.5f, 0.5f, 0.25f, zoomScale = 1.0f)
        )
        assertEquals(
            MaskDragTarget.RADIUS_OR_END,
            hitTestRadialMask(edge, 0.5f, 0.5f, 0.25f, zoomScale = 1.0f)
        )
        assertEquals(
            MaskDragTarget.NONE,
            hitTestRadialMask(far, 0.5f, 0.5f, 0.25f, zoomScale = 1.0f)
        )
    }

    @Test
    fun testLinearMaskTargetHit() {
        val start = Offset(0.2f, 0.2f)
        val end = Offset(0.8f, 0.8f)
        val nearStart = Offset(0.22f, 0.21f)
        val nearEnd = Offset(0.79f, 0.81f)

        assertEquals(
            MaskDragTarget.CENTER_OR_START,
            hitTestLinearMask(nearStart, start.x, start.y, end.x, end.y)
        )
        assertEquals(
            MaskDragTarget.RADIUS_OR_END,
            hitTestLinearMask(nearEnd, start.x, start.y, end.x, end.y)
        )
    }
}
