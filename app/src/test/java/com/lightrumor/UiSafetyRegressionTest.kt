package com.lightrumor

import com.lightrumor.ui.nextMaskBooleanOp
import com.lightrumor.ui.safeCopyHslBands
import org.junit.Assert.assertEquals
import org.junit.Test

class UiSafetyRegressionTest {

    @Test
    fun testMaskBooleanOpCyclesBackToReplace() {
        assertEquals(BooleanOp.UNION, nextMaskBooleanOp(BooleanOp.REPLACE))
        assertEquals(BooleanOp.SUBTRACT, nextMaskBooleanOp(BooleanOp.UNION))
        assertEquals(BooleanOp.INTERSECT, nextMaskBooleanOp(BooleanOp.SUBTRACT))
        assertEquals(BooleanOp.REPLACE, nextMaskBooleanOp(BooleanOp.INTERSECT))
    }

    @Test
    fun testSafeCopyHslBandsAlwaysReturnsSize8() {
        val shortBands = arrayOf(HSLBandAdjust(hueShift = 10f))
        val copied = safeCopyHslBands(shortBands)
        assertEquals(8, copied.size)
        assertEquals(10f, copied[0].hueShift, 0.001f)
        assertEquals(0f, copied[7].hueShift, 0.001f)
    }
}
