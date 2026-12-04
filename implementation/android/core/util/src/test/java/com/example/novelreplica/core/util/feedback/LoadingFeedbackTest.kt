package com.example.novelreplica.core.util.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-36 / ACC-010：重试 loading 最短展示时长的纯函数断言。
 *
 * 约束来自缺陷报告「点重试无 loading、无任何可见变化」：只要结果返回得过快，
 * 就补足到 [LoadingFeedback.MIN_VISIBLE_MS]；结果真实耗时超过下限时不额外延迟。
 */
class LoadingFeedbackTest {

    @Test
    fun immediateResult_waitsFullMinimum() {
        assertEquals(400L, LoadingFeedback.remainingVisibleMs(0L))
    }

    @Test
    fun partialElapsed_waitsOnlyTheRemainder() {
        assertEquals(250L, LoadingFeedback.remainingVisibleMs(150L))
    }

    @Test
    fun elapsedExactlyAtMinimum_doesNotWait() {
        assertEquals(0L, LoadingFeedback.remainingVisibleMs(400L))
    }

    @Test
    fun slowResult_neverAddsDelay() {
        assertEquals(0L, LoadingFeedback.remainingVisibleMs(12_000L))
    }

    @Test
    fun negativeElapsed_treatedAsZeroInsteadOfOverflow() {
        assertEquals(400L, LoadingFeedback.remainingVisibleMs(-50L))
        assertTrue("延迟必须是有限正数", LoadingFeedback.remainingVisibleMs(-50L) <= LoadingFeedback.MIN_VISIBLE_MS)
    }

    @Test
    fun customMinimum_isHonored() {
        assertEquals(700L, LoadingFeedback.remainingVisibleMs(300L, minVisibleMs = 1_000L))
    }
}
