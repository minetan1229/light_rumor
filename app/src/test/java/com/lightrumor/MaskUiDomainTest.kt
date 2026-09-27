package com.lightrumor

import androidx.compose.ui.geometry.Offset
import com.lightrumor.ui.MaskDragTarget
import com.lightrumor.ui.hitTestLinearMask
import com.lightrumor.ui.hitTestRadialMask
import com.lightrumor.ui.interpolateBrushStrokePoints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MaskUiDomainTest {

    @Test
    fun testHitTestRadialMask_centerHit() {
        val centerX = 0.5f
        val centerY = 0.5f
        val radiusX = 0.3f
        val zoomScale = 1.0f

        // 中心から十分に近く tolCenter (0.14f) 以内
        val touchNearCenter = Offset(0.55f, 0.52f)
        val target = hitTestRadialMask(touchNearCenter, centerX, centerY, radiusX, zoomScale)
        assertEquals(MaskDragTarget.CENTER_OR_START, target)
    }

    @Test
    fun testHitTestRadialMask_radiusEdgeHit() {
        val centerX = 0.5f
        val centerY = 0.5f
        val radiusX = 0.3f
        val zoomScale = 1.0f

        // 半径エッジ (0.8, 0.5) 付近。中心からの距離 0.3f は tolCenter (0.14f) 以上、かつ tolEdge (0.12f) 以内
        val touchNearEdge = Offset(0.79f, 0.5f)
        val target = hitTestRadialMask(touchNearEdge, centerX, centerY, radiusX, zoomScale)
        assertEquals(MaskDragTarget.RADIUS_OR_END, target)
    }

    @Test
    fun testHitTestRadialMask_outOfBounds() {
        val centerX = 0.5f
        val centerY = 0.5f
        val radiusX = 0.3f
        val zoomScale = 1.0f

        // マスクから大きく外れた座標 (中心からもエッジからも離れている)
        val touchFar = Offset(0.05f, 0.05f)
        val target = hitTestRadialMask(touchFar, centerX, centerY, radiusX, zoomScale)
        assertEquals(MaskDragTarget.NONE, target)
    }

    @Test
    fun testHitTestRadialMask_withZoomScaleTolerance() {
        val centerX = 0.5f
        val centerY = 0.5f
        val radiusX = 0.3f
        val zoomScale = 2.0f // tolCenter = 0.07f, tolEdge = 0.06f

        // 距離 0.09f: zoomScale=1f なら tolCenter(0.14) 内だが、zoomScale=2f なら tolCenter(0.07) 外
        // かつエッジ |0.09 - 0.3| = 0.21 > 0.06 なので NONE
        val touch = Offset(0.59f, 0.5f)
        val target = hitTestRadialMask(touch, centerX, centerY, radiusX, zoomScale)
        assertEquals(MaskDragTarget.NONE, target)
    }

    @Test
    fun testHitTestLinearMask() {
        val startX = 0.2f
        val startY = 0.2f
        val endX = 0.8f
        val endY = 0.8f

        // 始点に近い位置
        val nearStart = Offset(0.25f, 0.22f)
        val targetStart = hitTestLinearMask(nearStart, startX, startY, endX, endY)
        assertEquals(MaskDragTarget.CENTER_OR_START, targetStart)

        // 終点に近い位置
        val nearEnd = Offset(0.78f, 0.75f)
        val targetEnd = hitTestLinearMask(nearEnd, startX, startY, endX, endY)
        assertEquals(MaskDragTarget.RADIUS_OR_END, targetEnd)
    }

    @Test
    fun testInterpolateBrushStrokePoints_shortDistanceNoInterpolation() {
        val lastPt = BrushStrokePoint(x = 0.5f, y = 0.5f, radius = 0.05f, isEraser = false)
        // 距離 約 0.005f (step 0.008f より小さい)
        val newPt = Offset(0.503f, 0.504f)

        val points = interpolateBrushStrokePoints(
            lastPt = lastPt,
            newPt = newPt,
            brushRadius = 0.05f,
            isEraser = false,
            zoomScale = 1.0f
        )

        // 中間補間なし、最後の点のみ
        assertEquals(1, points.size)
        assertEquals(newPt.x, points[0].x, 0.0001f)
        assertEquals(newPt.y, points[0].y, 0.0001f)
        assertEquals(0.05f, points[0].radius, 0.0001f)
        assertEquals(false, points[0].isEraser)
    }

    @Test
    fun testInterpolateBrushStrokePoints_longDistanceStepInterpolation() {
        val lastPt = BrushStrokePoint(x = 0.1f, y = 0.1f, radius = 0.04f, isEraser = true)
        // 距離 0.1f (step 0.008f より十分大きい)
        val newPt = Offset(0.2f, 0.1f)

        val points = interpolateBrushStrokePoints(
            lastPt = lastPt,
            newPt = newPt,
            brushRadius = 0.04f,
            isEraser = true,
            zoomScale = 1.0f
        )

        // 0.1 / 0.008 = 12 steps -> 11 intermediate points + 1 final point = 12 points
        assertTrue("Points list should contain multiple interpolated steps", points.size > 1)
        assertEquals(12, points.size)

        // 最後の点が newPt と完全に一致すること
        val finalPt = points.last()
        assertEquals(newPt.x, finalPt.x, 0.0001f)
        assertEquals(newPt.y, finalPt.y, 0.0001f)
        assertEquals(true, finalPt.isEraser)

        // 単調増加していること
        for (i in 0 until points.size - 1) {
            assertTrue(points[i].x < points[i + 1].x)
        }
    }
}
