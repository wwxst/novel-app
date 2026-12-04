package com.example.novelreplica.feature.search

import com.example.novelreplica.core.model.SearchHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-29 / P11：搜索入口页「双列热榜」布局与点击单测（纯 JVM）。
 *
 * 验收口径（`issues/ACC-final-001-remaining-gaps.md` V-SEARCH-03）：
 * 原版 017 = 热搜榜 **13 条** + 漫剧榜 **8 条**、**双列异形卡**、**查看更多**；
 * 旧实现 = 10 + 6、单列、无查看更多。本测试锁住：
 * 1. 首屏条数（13/8）与可展开总数（20/12）；
 * 2. 列宽/列间距/裁切几何（px→dp 实测值）；
 * 3. 每个可点目标都有真实行为（搜索 / 展开），不存在假按钮；
 * 4. 行高（54.5dp / 89dp）与「查看更多」展开判定。
 */
class SearchEntryLayoutTest {

    private fun hotWords(count: Int): List<String> = (1..count).map { "热词$it" }

    // ------------------------------------------------------------------
    // 条数：13 / 8 首屏 + 查看更多展开
    // ------------------------------------------------------------------

    @Test
    fun `hot rank shows thirteen on entry and can expand`() {
        val words = hotWords(20)
        assertEquals(13, SearchHotRank.MAX_ITEMS)
        assertEquals(13, SearchHotRank.build(words).size)
        assertEquals(13, SearchEntryLayout.visibleHotCount(words.size))
        // 入口卡取全部 mock 热词（20 条），首屏只显示 13 条 → 查看更多必须存在且有真实展开动作。
        assertEquals(20, SearchHotRank.build(words, limit = words.size).size)
        // 本地 mock 多于首屏 → 查看更多必须存在且有真实展开动作。
        assertEquals(SearchEntryAction.ExpandHotRank, SearchEntryClicks.onHotFooter(false, words.size))
        // 已展开 / 没有更多时 footer 隐藏（不产生空动作）。
        assertNull(SearchEntryClicks.onHotFooter(true, words.size))
        assertNull(SearchEntryClicks.onHotFooter(false, 13))
        // 13 条行高 54.5dp（原版 143px/2.625）。
        assertEquals(13 * 54.5f, SearchEntryLayout.hotItemsHeightDp(words.size), 0.01f)
    }

    @Test
    fun `drama rank shows eight on entry and expands to twelve`() {
        assertEquals(SearchDramaRank.VISIBLE_ITEMS, SearchEntryLayout.DRAMA_VISIBLE_COUNT)
        assertEquals(8, SearchEntryLayout.visibleDramaCount(SearchDramaRank.ITEMS.size))
        assertTrue(SearchDramaRank.ITEMS.size > SearchEntryLayout.DRAMA_VISIBLE_COUNT)
        assertEquals(SearchEntryAction.ExpandDramaRank, SearchEntryClicks.onDramaFooter(false, SearchDramaRank.ITEMS.size))
        assertNull(SearchEntryClicks.onDramaFooter(true, SearchDramaRank.ITEMS.size))
        // 8 条行高 89dp（原版 234px/2.625）。
        assertEquals(8 * 89f, SearchEntryLayout.dramaItemsHeightDp(SearchDramaRank.ITEMS.size), 0.01f)
    }

    // ------------------------------------------------------------------
    // 几何：双列异形卡（017 实测 px→dp）
    // ------------------------------------------------------------------

    @Test
    fun `two column geometry matches original entry measurements`() {
        // 左卡 582px=222dp、列间距 22px=8dp、右卡 674px=257dp。
        assertEquals(222, SearchEntryLayout.LEFT_CARD_WIDTH_DP)
        assertEquals(8, SearchEntryLayout.COLUMN_GAP_DP)
        assertEquals(257, SearchEntryLayout.RIGHT_CARD_WIDTH_DP)
        assertEquals(16, SearchEntryLayout.COLUMNS_START_PADDING_DP)
        // 右列在屏幕内可见宽度：原版实测 435px/2.625 = 165.7dp → 复刻 165dp（±1dp）。
        assertEquals(165, SearchEntryLayout.visibleRightColumnWidthDp())
        assertTrue(SearchEntryLayout.visibleRightColumnWidthDp() in 164..167)
        // 两列合计溢出屏幕 92dp（16 + 222 + 8 + 257 − 411）：原版右列被裁切是实测形态，不是布局 bug。
        assertTrue(SearchEntryLayout.columnsOverflowDp() > 0)
        assertEquals(92, SearchEntryLayout.columnsOverflowDp())
        // 圆角 20px≈8dp、卡内边距 12dp、标题 16sp（原版「番茄」「热搜榜」墨迹实测）。
        assertEquals(8, SearchEntryLayout.CARD_RADIUS_DP)
        assertEquals(12, SearchEntryLayout.CARD_PADDING_H_DP)
        assertEquals(16, SearchEntryLayout.TITLE_SP)
        // 右榜封面 116×173px = 44×66dp（2:3）。
        assertEquals(44, SearchEntryLayout.DRAMA_COVER_WIDTH_DP)
        assertEquals(66, SearchEntryLayout.DRAMA_COVER_HEIGHT_DP)
    }

    // ------------------------------------------------------------------
    // 点击：每个可见目标都真实可用
    // ------------------------------------------------------------------

    @Test
    fun `every entry click target maps to a real action`() {
        // 单行热词条 / 热搜榜行 → 真实搜索（trim 后传关键词）。
        assertEquals(SearchEntryAction.Search("山海"), SearchEntryClicks.onStripWord(" 山海 "))
        assertEquals(SearchEntryAction.Search("山海"), SearchEntryClicks.onHotWord("山海"))
        // 漫剧榜行 → 用剧名真实搜索本项目同名 mock 书。
        val first = SearchDramaRank.ITEMS.first()
        assertEquals(SearchEntryAction.Search(first.title), SearchEntryClicks.onDramaItem(first))
        // 所有漫剧条目点击都落到非空关键词搜索（不会出现空动作）。
        SearchDramaRank.ITEMS.forEach { item ->
            val action = SearchEntryClicks.onDramaItem(item)
            assertTrue(action is SearchEntryAction.Search)
            assertTrue((action as SearchEntryAction.Search).keyword.isNotBlank())
        }
        // 空白热词不会产生空搜索（Activity 侧 submitSearch 会直接 return）。
        assertEquals(SearchEntryAction.Search(""), SearchEntryClicks.onHotWord("   "))
    }

    // ------------------------------------------------------------------
    // 数据与状态保持
    // ------------------------------------------------------------------

    @Test
    fun `entry state still exposes hot words and history without prefill`() {
        // 入口页仍消费同一份热词/历史数据（P10 保留下来的 mock 热词），但不写回输入框。
        val entry = SearchUiState.Entry(
            hotWords = SearchHotRank.build(hotWords(20)).map { it.word },
            history = listOf(SearchHistory("长夜", 1L))
        )
        assertEquals(13, entry.hotWords.size)
        assertEquals("热词1", entry.hotWords.first())
        assertEquals("长夜", entry.history.first().keyword)
        assertFalse(SearchInitialKeyword.resolve(null).isNotBlank())
    }
}
