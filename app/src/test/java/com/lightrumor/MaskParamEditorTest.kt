package com.lightrumor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test

class MaskParamEditorTest {

    @Test
    fun testMaskLayerStateDeepCopy_isolation() {
        val original = MaskLayerState(
            name = "Radial Mask 1",
            type = MaskType.RADIAL_GRADIENT,
            adjustments = LocalAdjustmentState(
                exposureEV = 1.0f,
                contrast = 15.0f,
                highlights = -20.0f,
                shadows = 10.0f,
                saturation = 5.0f,
                clarity = 12.0f
            )
        )

        val copy = original.deepCopy()

        // インスタンスの参照が異なること
        assertNotSame(original, copy)
        assertNotSame(original.adjustments, copy.adjustments)

        // コピー側のパラメータを変更
        copy.adjustments.exposureEV = -2.5f
        copy.adjustments.contrast = -50.0f
        copy.adjustments.highlights = 30.0f
        copy.adjustments.shadows = -40.0f
        copy.adjustments.saturation = -80.0f
        copy.adjustments.clarity = -30.0f

        // オリジナルの値が影響を受けていないこと（ディープコピーの完全な独立性）
        assertEquals(1.0f, original.adjustments.exposureEV, 0.0001f)
        assertEquals(15.0f, original.adjustments.contrast, 0.0001f)
        assertEquals(-20.0f, original.adjustments.highlights, 0.0001f)
        assertEquals(10.0f, original.adjustments.shadows, 0.0001f)
        assertEquals(5.0f, original.adjustments.saturation, 0.0001f)
        assertEquals(12.0f, original.adjustments.clarity, 0.0001f)

        // コピー側の値が正しく更新されていること
        assertEquals(-2.5f, copy.adjustments.exposureEV, 0.0001f)
        assertEquals(-50.0f, copy.adjustments.contrast, 0.0001f)
        assertEquals(30.0f, copy.adjustments.highlights, 0.0001f)
        assertEquals(-40.0f, copy.adjustments.shadows, 0.0001f)
        assertEquals(-80.0f, copy.adjustments.saturation, 0.0001f)
        assertEquals(-30.0f, copy.adjustments.clarity, 0.0001f)
    }

    @Test
    fun testLocalToneAdjustments_updateConsistency() {
        val layer = MaskLayerState(name = "Brush Mask")
        val adj = layer.adjustments

        // 初期値がすべて0.0fであること
        assertEquals(0.0f, adj.exposureEV, 0.0001f)
        assertEquals(0.0f, adj.contrast, 0.0001f)
        assertEquals(0.0f, adj.highlights, 0.0001f)
        assertEquals(0.0f, adj.shadows, 0.0001f)
        assertEquals(0.0f, adj.saturation, 0.0001f)
        assertEquals(0.0f, adj.clarity, 0.0001f)

        // LocalAdjustmentsPanel のコールバックパターンに準じた更新
        val updatedExposure = layer.deepCopy().apply { adjustments.exposureEV = 2.0f }
        assertEquals(2.0f, updatedExposure.adjustments.exposureEV, 0.0001f)

        val updatedContrast = updatedExposure.deepCopy().apply { adjustments.contrast = 45.0f }
        assertEquals(45.0f, updatedContrast.adjustments.contrast, 0.0001f)
        assertEquals(2.0f, updatedContrast.adjustments.exposureEV, 0.0001f)

        val updatedHighlights = updatedContrast.deepCopy().apply { adjustments.highlights = -60.0f }
        assertEquals(-60.0f, updatedHighlights.adjustments.highlights, 0.0001f)

        val updatedShadows = updatedHighlights.deepCopy().apply { adjustments.shadows = 35.0f }
        assertEquals(35.0f, updatedShadows.adjustments.shadows, 0.0001f)

        val updatedSaturation = updatedShadows.deepCopy().apply { adjustments.saturation = -50.0f }
        assertEquals(-50.0f, updatedSaturation.adjustments.saturation, 0.0001f)

        val updatedClarity = updatedSaturation.deepCopy().apply { adjustments.clarity = 75.0f }
        assertEquals(75.0f, updatedClarity.adjustments.clarity, 0.0001f)

        // 中間状態が汚染されていないこと
        assertEquals(0.0f, layer.adjustments.exposureEV, 0.0001f)
    }

    @Test
    fun testSliderStepCalculation_exposureRange() {
        val range = -3.0f..3.0f
        val step = (range.endInclusive - range.start) * 0.05f

        // 全幅 6.0f の 5% = 0.30f
        assertEquals(0.30f, step, 0.0001f)

        // 中央値からのインクリメント・デクリメント
        val initial = 0.0f
        val incremented = (initial + step).coerceIn(range)
        val decremented = (initial - step).coerceIn(range)
        assertEquals(0.30f, incremented, 0.0001f)
        assertEquals(-0.30f, decremented, 0.0001f)

        // 上限クランプテスト
        val nearMax = 2.9f
        val clampedMax = (nearMax + step).coerceIn(range)
        assertEquals(3.0f, clampedMax, 0.0001f)

        val atMax = 3.0f
        val clampedOverMax = (atMax + step).coerceIn(range)
        assertEquals(3.0f, clampedOverMax, 0.0001f)

        // 下限クランプテスト
        val nearMin = -2.9f
        val clampedMin = (nearMin - step).coerceIn(range)
        assertEquals(-3.0f, clampedMin, 0.0001f)

        val atMin = -3.0f
        val clampedUnderMin = (atMin - step).coerceIn(range)
        assertEquals(-3.0f, clampedUnderMin, 0.0001f)
    }

    @Test
    fun testSliderStepCalculation_percentRange() {
        val range = -100.0f..100.0f
        val step = (range.endInclusive - range.start) * 0.05f

        // 全幅 200.0f の 5% = 10.0f
        assertEquals(10.0f, step, 0.0001f)

        // 中央値からのインクリメント・デクリメント
        val initial = 0.0f
        val incremented = (initial + step).coerceIn(range)
        val decremented = (initial - step).coerceIn(range)
        assertEquals(10.0f, incremented, 0.0001f)
        assertEquals(-10.0f, decremented, 0.0001f)

        // 上限クランプテスト
        val nearMax = 95.0f
        val clampedMax = (nearMax + step).coerceIn(range)
        assertEquals(100.0f, clampedMax, 0.0001f)

        val atMax = 100.0f
        val clampedOverMax = (atMax + step).coerceIn(range)
        assertEquals(100.0f, clampedOverMax, 0.0001f)

        // 下限クランプテスト
        val nearMin = -95.0f
        val clampedMin = (nearMin - step).coerceIn(range)
        assertEquals(-100.0f, clampedMin, 0.0001f)

        val atMin = -100.0f
        val clampedUnderMin = (atMin - step).coerceIn(range)
        assertEquals(-100.0f, clampedUnderMin, 0.0001f)
    }
}
