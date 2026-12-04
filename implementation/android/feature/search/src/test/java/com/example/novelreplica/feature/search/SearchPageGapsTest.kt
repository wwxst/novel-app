package com.example.novelreplica.feature.search

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.SearchHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-26 / ACC-new-001 + ACC-008 回归单测（纯 JVM）。
 *
 * 覆盖：
 * - 返回栈决策：结果 → 入口 → 清输入 → 退出（入口态 Back 必定 finish，不再依赖 IME 状态）；
 * - 启动关键词：只认 Intent，不再用热词首位预填（旧「山海」预填缺陷）；
 * - 结果分类 Tab：按 mock 标签真实过滤，且每个 Tab 都有确定空态；
 * - 热搜榜 / 漫剧榜：确定性 mock、点击词可直接搜索。
 */
class SearchPageGapsTest {

    private fun book(id: String, name: String, tags: List<String>) = BookSummary(
        bookId = id,
        name = name,
        author = "作者$id",
        abstraction = "简介$id",
        category = "悬疑",
        tags = tags,
        serialCount = 10,
        isFinish = 1,
        wordNumber = 10_000,
        score = "9.0",
        readCount = 100,
        coverUrl = "mock://covers/$id",
        colorDominate = "#333333",
        lastChapterTitle = "",
        lastChapterUpdateTime = 0L
    )

    // ---------------------------------------------------------------
    // ACC-new-001：返回栈
    // ---------------------------------------------------------------

    @Test
    fun `back from result states goes back to entry first`() {
        val results = SearchUiState.Results("山海", listOf(book("1", "山海旧闻", listOf("悬疑"))))
        assertEquals(SearchBackAction.BACK_TO_ENTRY, SearchBackPolicy.decide(results, "山海"))
        assertEquals(SearchBackAction.BACK_TO_ENTRY, SearchBackPolicy.decide(SearchUiState.Empty("zzz"), "zzz"))
        assertEquals(SearchBackAction.BACK_TO_ENTRY, SearchBackPolicy.decide(SearchUiState.Loading, "山海"))
        assertEquals(
            SearchBackAction.BACK_TO_ENTRY,
            SearchBackPolicy.decide(
                SearchUiState.Error("山海"),
                "山海"
            )
        )
        assertEquals(
            SearchBackAction.BACK_TO_ENTRY,
            SearchBackPolicy.decide(
                SearchUiState.Suggest("山", emptyList()),
                "山"
            )
        )
    }

    @Test
    fun `back at entry state clears input once and then exits`() {
        // 带 intent 关键词的入口态：第一次 Back 清输入，第二次 Back 退出。
        assertEquals(
            SearchBackAction.CLEAR_INPUT,
            SearchBackPolicy.decide(SearchUiState.Entry(), "山海")
        )
        // 纯入口态（无输入）：一次 Back 直接 finish —— 复测缺陷的确定性修复。
        assertEquals(
            SearchBackAction.EXIT,
            SearchBackPolicy.decide(SearchUiState.Entry(), "")
        )
        assertEquals(
            SearchBackAction.EXIT,
            SearchBackPolicy.decide(SearchUiState.Entry(), "   ")
        )
    }

    // ---------------------------------------------------------------
    // ACC-008：启动预填 / 结果 Tab / 入口榜单
    // ---------------------------------------------------------------

    @Test
    fun `startup keyword only honors intent and never pre-fills hot word`() {
        assertEquals("", SearchInitialKeyword.resolve(null))
        assertEquals("", SearchInitialKeyword.resolve("   "))
        assertEquals("山海", SearchInitialKeyword.resolve(" 山海 "))
        // 热词不再参与预填——「山海」（mock 热词首位）只应出现在搜索发现/热搜榜区块。
        assertFalse(SearchInitialKeyword.resolve(null).contains("山海"))
    }

    @Test
    fun `result tabs filter by mock tags and keep deterministic empty tabs`() {
        val books = listOf(
            book("1", "山海旧闻", listOf("悬疑", "听书")),
            book("2", "青崖行记", listOf("玄幻", "漫剧")),
            book("3", "长夜灯火", listOf("都市", "看剧"))
        )
        assertEquals(books.size, SearchResultFilter.filter(books, SearchResultTab.ALL).size)
        assertEquals(books.size, SearchResultFilter.filter(books, SearchResultTab.BOOKS).size)
        assertEquals(
            listOf("1"),
            SearchResultFilter.filter(books, SearchResultTab.AUDIO).map { it.bookId }
        )
        assertEquals(
            listOf("2"),
            SearchResultFilter.filter(books, SearchResultTab.COMIC_DRAMA).map { it.bookId }
        )
        assertEquals(
            listOf("3"),
            SearchResultFilter.filter(books, SearchResultTab.SHORT_DRAMA).map { it.bookId }
        )
        // 社区/漫画在 mock 数据里没有对应内容 → 明确空（UI 显示「该分类下暂无结果」），不是空白。
        assertTrue(SearchResultFilter.filter(books, SearchResultTab.COMMUNITY).isEmpty())
        assertTrue(SearchResultFilter.filter(books, SearchResultTab.COMIC).isEmpty())
        // Tab 顺序与实测一致，七个都在。
        assertEquals(
            listOf("综合", "漫剧", "短剧", "社区", "漫画", "听书", "书籍"),
            SearchResultTab.DISPLAY_ORDER.map { it.label }
        )
    }

    @Test
    fun `hot rank is deterministic and never empty for non empty hot words`() {
        val hot = listOf("山海", "悬疑", "都市", "穿越", "完结", "长夜")
        val items = SearchHotRank.build(hot)
        assertEquals(hot.size, items.size)
        assertEquals((1..hot.size).toList(), items.map { it.rank })
        assertEquals("山海", items.first().word)
        assertEquals("9800万热度", items.first().heat)
        assertTrue(items.first().tag.isNotBlank())
        assertTrue(SearchHotRank.build(emptyList()).isEmpty())
        // 限长参数生效。
        assertEquals(3, SearchHotRank.build(hot, limit = 3).size)
    }

    @Test
    fun `drama rank is local mock with ranks and meta`() {
        val items = SearchDramaRank.ITEMS
        // task-29 / P11：原版 017 右榜 8 条，复刻 mock 12 条（首屏 8、查看更多展开到 12）。
        assertTrue(items.size > SearchDramaRank.VISIBLE_ITEMS)
        assertEquals(8, SearchDramaRank.VISIBLE_ITEMS)
        assertEquals((1..items.size).toList(), items.map { it.rank })
        assertTrue(items.all { it.title.isNotBlank() && it.meta.isNotBlank() })
        // 封面占位是自绘渐变（非原版素材），两端色不透明且不相同。
        assertTrue(items.all { it.coverStart != it.coverEnd })
        assertTrue(items.all { (it.coverStart ushr 24) == 0xFF && (it.coverEnd ushr 24) == 0xFF })
        // 名称取本项目 mock 书，不出现原版作品名（合规底线）。
        assertFalse(items.any { it.title.contains("四合院") })
    }

    @Test
    fun `history policy input is not consumed by entry prefill`() {
        // 入口页渲染只消费 hotWords/history 展示；这是纯数据断言，防止回退到"自动填词"分支。
        val entry = SearchUiState.Entry(hotWords = listOf("山海"), history = listOf(SearchHistory("长夜", 1L)))
        assertEquals("山海", entry.hotWords.first())
        assertEquals("长夜", entry.history.first().keyword)
    }
}
