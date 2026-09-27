package com.lightrumor

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.lightrumor.ui.calculateFittedRect
import com.lightrumor.ui.clampOffset
import com.lightrumor.ui.normalizedPhotoToScreen
import com.lightrumor.ui.screenToNormalizedPhoto
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoGeometryTest {

    @Test
    fun testCalculateFittedRect_wideContainer() {
        val containerW = 1000f
        val containerH = 500f

        // imgAspect (4.0) > containerAspect (2.0) -> 上下に余白
        val fittedWideImg = calculateFittedRect(containerW, containerH, 800f, 200f)
        assertEquals(0f, fittedWideImg.left, 0.001f)
        assertEquals(1000f, fittedWideImg.right, 0.001f)
        assertEquals(125f, fittedWideImg.top, 0.001f)
        assertEquals(375f, fittedWideImg.bottom, 0.001f)
        assertEquals(250f, fittedWideImg.height, 0.001f)

        // imgAspect (0.5) <= containerAspect (2.0) -> 左右に余白
        val fittedTallImg = calculateFittedRect(containerW, containerH, 300f, 600f)
        assertEquals(375f, fittedTallImg.left, 0.001f)
        assertEquals(625f, fittedTallImg.right, 0.001f)
        assertEquals(0f, fittedTallImg.top, 0.001f)
        assertEquals(500f, fittedTallImg.bottom, 0.001f)
        assertEquals(250f, fittedTallImg.width, 0.001f)
    }

    @Test
    fun testCalculateFittedRect_tallContainer() {
        val containerW = 400f
        val containerH = 800f

        // imgAspect (1.0) > containerAspect (0.5) -> 上下に余白
        val fittedSquareImg = calculateFittedRect(containerW, containerH, 1000f, 1000f)
        assertEquals(0f, fittedSquareImg.left, 0.001f)
        assertEquals(400f, fittedSquareImg.right, 0.001f)
        assertEquals(200f, fittedSquareImg.top, 0.001f)
        assertEquals(600f, fittedSquareImg.bottom, 0.001f)

        // imgAspect (0.25) <= containerAspect (0.5) -> 左右に余白
        val fittedNarrowImg = calculateFittedRect(containerW, containerH, 100f, 400f)
        assertEquals(100f, fittedNarrowImg.left, 0.001f)
        assertEquals(300f, fittedNarrowImg.right, 0.001f)
        assertEquals(0f, fittedNarrowImg.top, 0.001f)
        assertEquals(800f, fittedNarrowImg.bottom, 0.001f)
    }

    @Test
    fun testCalculateFittedRect_zeroOrNegativeDimensions() {
        val rectZero = calculateFittedRect(0f, 500f, 800f, 600f)
        assertEquals(Rect(0f, 0f, 0f, 500f), rectZero)

        val rectZeroImg = calculateFittedRect(1000f, 500f, 0f, 0f)
        assertEquals(Rect(0f, 0f, 1000f, 500f), rectZeroImg)
    }

    @Test
    fun testClampOffset_unityScale() {
        // 等倍以下では常にOffset.Zero
        val offset1 = clampOffset(Offset(100f, 100f), 1.0f, 1000f, 1000f)
        assertEquals(Offset.Zero, offset1)

        val offsetSub = clampOffset(Offset(50f, -50f), 0.8f, 1000f, 1000f)
        assertEquals(Offset.Zero, offsetSub)
    }

    @Test
    fun testClampOffset_zoomed() {
        val containerW = 1000f
        val containerH = 800f
        val scale = 2.0f
        // maxOffsetX = 1000 * 1 / 2 = 500f
        // maxOffsetY = 800 * 1 / 2 = 400f

        // 範囲内
        val inBounds = clampOffset(Offset(200f, -150f), scale, containerW, containerH)
        assertEquals(Offset(200f, -150f), inBounds)

        // 範囲外クランプ
        val outBoundsPos = clampOffset(Offset(999f, 600f), scale, containerW, containerH)
        assertEquals(Offset(500f, 400f), outBoundsPos)

        val outBoundsNeg = clampOffset(Offset(-800f, -500f), scale, containerW, containerH)
        assertEquals(Offset(-500f, -400f), outBoundsNeg)
    }

    @Test
    fun testScreenAndNormalizedPhotoRoundTrip() {
        val totalW = 1080f
        val totalH = 1920f
        val fitted = Rect(left = 40f, top = 200f, right = 1040f, bottom = 1700f)

        val testScales = listOf(1.0f, 1.5f, 3.0f)
        val testOffsets = listOf(Offset.Zero, Offset(50f, -40f), Offset(-120f, 80f))
        val testNorms = listOf(
            Offset(0.0f, 0.0f),
            Offset(0.5f, 0.5f),
            Offset(0.25f, 0.75f),
            Offset(1.0f, 1.0f)
        )

        for (scale in testScales) {
            for (pan in testOffsets) {
                for (norm in testNorms) {
                    val screenPos = normalizedPhotoToScreen(norm, totalW, totalH, fitted, scale, pan)
                    val roundTripNorm = screenToNormalizedPhoto(screenPos, totalW, totalH, fitted, scale, pan)

                    assertEquals("Roundtrip norm.x mismatch at scale=$scale, pan=$pan", norm.x, roundTripNorm.x, 0.0001f)
                    assertEquals("Roundtrip norm.y mismatch at scale=$scale, pan=$pan", norm.y, roundTripNorm.y, 0.0001f)
                }
            }
        }
    }
}
