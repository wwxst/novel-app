package com.example.novelreplica.feature.reader.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 翻页模式存储值/顺序/默认值（reader-spec §4.4）。 */
class ReaderPageTurnModeTest {

    @Test
    fun uiOrder_followsStoredIdsOneToFive() {
        val labels = ReaderPageTurnMode.UI_ORDER.map { it.label }
        assertEquals(listOf("仿真", "覆盖", "平移", "上下", "无动画"), labels)
        assertEquals(listOf(1, 2, 3, 4, 5), ReaderPageTurnMode.UI_ORDER.map { it.id })
    }

    @Test
    fun defaultIsCover() {
        assertEquals(ReaderPageTurnMode.COVER, ReaderPageTurnMode.fromId(2))
        assertEquals(2, ReaderPageTurnMode.DEFAULT.id)
    }

    @Test
    fun invalidIdsFallBackToCover_andValidRangeIs1to5() {
        assertEquals(ReaderPageTurnMode.COVER, ReaderPageTurnMode.fromId(0))
        assertEquals(ReaderPageTurnMode.COVER, ReaderPageTurnMode.fromId(6))
        assertTrue(ReaderPageTurnMode.isValid(1))
        assertTrue(ReaderPageTurnMode.isValid(5))
        assertFalse(ReaderPageTurnMode.isValid(0))
    }
}
