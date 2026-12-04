package com.example.novelreplica.feature.home.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 首页长按负反馈「选择不喜欢的理由」选择逻辑单测。
 *
 * 依据 `interaction-matrix.md §2.1`：8 个理由、2 列布局、60% 蒙层、外点关闭；
 * 选中态/提交行为无实测证据，按多选实现。
 */
class NegativeFeedbackTest {

    @Test
    fun `eight reasons in measured order`() {
        assertEquals(8, NegativeFeedbackReasons.ALL.size)
        assertEquals(
            listOf("拉黑该内容", "拉黑该作者", "不喜欢这个分类", "已经看过了"),
            NegativeFeedbackReasons.ALL.take(4).map { it.label }
        )
        assertEquals("疑似AI水文", NegativeFeedbackReasons.ALL.last().label)
        assertEquals(NegativeFeedbackReasons.TITLE, "选择不喜欢的理由")
    }

    @Test
    fun `reasons are laid out in two columns`() {
        val rows = NegativeFeedbackReasons.rows()
        assertEquals(4, rows.size)
        assertTrue(rows.all { it.size == 2 })
    }

    @Test
    fun `toggle adds and removes selection`() {
        var selection = NegativeFeedbackSelection.none()
        assertFalse(selection.canSubmit)

        selection = selection.toggle("blacklist_content")
        assertTrue(selection.isSelected("blacklist_content"))
        assertTrue(selection.canSubmit)

        selection = selection.toggle("blacklist_content")
        assertFalse(selection.isSelected("blacklist_content"))
        assertFalse(selection.canSubmit)
    }

    @Test
    fun `payload is stable in ui order regardless of click order`() {
        var selection = NegativeFeedbackSelection.none()
        selection = selection.toggle("suspected_ai")
        selection = selection.toggle("blacklist_content")
        selection = selection.toggle("too_short")

        assertEquals(
            listOf("blacklist_content", "too_short", "suspected_ai"),
            selection.payload()
        )
        assertEquals(listOf("拉黑该内容", "字数太短", "疑似AI水文"), selection.selectedLabels())
    }

    @Test
    fun `unknown reason code is ignored`() {
        val selection = NegativeFeedbackSelection.none().toggle("not_a_reason")
        assertTrue(selection.selectedCodes.isEmpty())
    }
}

/** 首页频道枚举单测（8 个文案，仅推荐/小说有实现）。 */
class HomeChannelsTest {

    @Test
    fun `eight channel titles match measured copy`() {
        assertEquals(
            listOf("推荐", "小说", "经典", "知识", "听书", "看剧", "视频", "短篇"),
            HomeChannelTab.ALL.map { it.title }
        )
        assertEquals(8, HomeChannelTab.ALL.size)
    }

    @Test
    fun `only recommend and novel are implemented`() {
        assertTrue(HomeChannelTab.RECOMMEND.implemented)
        assertTrue(HomeChannelTab.NOVEL.implemented)
        assertFalse(HomeChannelTab.CLASSIC.implemented)
        assertFalse(HomeChannelTab.SHORT.implemented)
    }

    @Test
    fun `index maps to channel and falls back safely`() {
        assertEquals(HomeChannelTab.NOVEL, HomeChannelTab.fromIndex(1))
        assertEquals(HomeChannelTab.RECOMMEND, HomeChannelTab.fromIndex(-5))
        assertEquals(HomeChannelTab.RECOMMEND, HomeChannelTab.fromIndex(99))
    }
}
