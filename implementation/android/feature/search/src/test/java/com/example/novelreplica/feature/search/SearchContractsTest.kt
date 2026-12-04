package com.example.novelreplica.feature.search

import com.example.novelreplica.core.data.api.SearchRepository
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.SearchHistory
import com.example.novelreplica.core.model.SearchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 搜索模块纯逻辑单测（T09 验收 4：历史上限/去重、联想、高亮、状态分流）。
 *
 * 只测不依赖 Android 的策略层；Activity 的视觉/交互由 W21 真机冒烟覆盖。
 */
class SearchContractsTest {

    private fun history(keyword: String, time: Long, hit: Int = 1) =
        SearchHistory(keyword = keyword, updateTime = time, hitCount = hit)

    private fun book(name: String = "山海旧闻") = BookSummary(
        bookId = "9000000000000000001",
        name = name,
        author = "林间客",
        abstraction = "旧地图上多出一条不存在的路。",
        category = "悬疑·寻宝",
        tags = listOf("悬疑", "寻宝"),
        serialCount = 30,
        isFinish = 1,
        wordNumber = 28415,
        score = "9.6",
        readCount = 1_739_125,
        coverUrl = "mock://covers/1.webp",
        colorDominate = "#383030",
        lastChapterTitle = "第30章 窄门",
        lastChapterUpdateTime = 1_795_419_628_816
    )

    // ---------------------------------------------------------------
    // 搜索历史：去重 / 上限 20 / 空白忽略
    // ---------------------------------------------------------------

    @Test
    fun `merge dedupes keyword bumps hit count and moves it to front`() {
        val existing = listOf(
            history("山海", 100),
            history("都市", 200),
            history("悬疑", 300)
        )
        val merged = SearchHistoryPolicy.merge(existing, "  都市 ", now = 400)

        assertEquals(3, merged.size)
        assertEquals("都市", merged.first().keyword)
        assertEquals(2, merged.first().hitCount)
        assertEquals(400L, merged.first().updateTime)
        // 未命中的项顺序保持
        assertEquals(listOf("都市", "山海", "悬疑"), merged.map { it.keyword })
    }

    @Test
    fun `merge caps history at 20 keeping the newest`() {
        val existing = (1..20).map { history("词$it", it.toLong()) }
        val merged = SearchHistoryPolicy.merge(existing, "新词", now = 999)

        assertEquals(SearchRepository.MAX_HISTORY, merged.size)
        assertEquals(20, merged.size)
        assertEquals("新词", merged.first().keyword)
        assertFalse(merged.any { it.keyword == "词20" })
    }

    @Test
    fun `merge ignores blank keyword and trims stored value`() {
        val existing = listOf(history("山海", 100))
        assertEquals(existing, SearchHistoryPolicy.merge(existing, "   ", now = 200))
        assertEquals(existing, SearchHistoryPolicy.merge(existing, "", now = 200))

        val trimmed = SearchHistoryPolicy.merge(existing, "  星尘  ", now = 200)
        assertEquals("星尘", trimmed.first().keyword)
    }

    @Test
    fun `remove deletes only the trimmed keyword and clear empties all`() {
        val existing = listOf(history("山海", 100), history("都市", 200))
        val removed = SearchHistoryPolicy.remove(existing, " 山海 ")
        assertEquals(listOf("都市"), removed.map { it.keyword })
        assertEquals(emptyList<SearchHistory>(), SearchHistoryPolicy.clear())
    }

    @Test
    fun `history max constant is single-sourced from SearchRepository`() {
        assertEquals(20, SearchRepository.MAX_HISTORY)
        assertEquals(SearchRepository.MAX_HISTORY, SearchHistoryPolicy.MAX_HISTORY)
    }

    // ---------------------------------------------------------------
    // 联想 / 高亮 / 状态分流
    // ---------------------------------------------------------------

    @Test
    fun `suggestions prefer history then hot words and dedupe`() {
        val hot = listOf("山海", "悬疑", "长夜")
        val history = listOf(history("山海旧闻", 300), history("长夜灯火", 200))
        val suggestions = SearchSuggestionPolicy.build("山", hot, history)

        assertEquals(listOf("山海旧闻", "山海"), suggestions.map { it.text })
        assertEquals(SearchSuggestionSource.HISTORY, suggestions.first().source)
        assertEquals(SearchSuggestionSource.HOT_WORD, suggestions.last().source)

        // 「长」同时命中历史词，不应重复出现
        val nights = SearchSuggestionPolicy.build("长", hot, history)
        assertEquals(listOf("长夜灯火", "长夜"), nights.map { it.text })
    }

    @Test
    fun `suggestions return empty for blank query and respect limit`() {
        assertTrue(SearchSuggestionPolicy.build("  ", listOf("山海"), emptyList()).isEmpty())

        val manyHistory = (1..10).map { history("山海$it", it.toLong()) }
        val limited = SearchSuggestionPolicy.build("山海", emptyList(), manyHistory, limit = 8)
        assertEquals(8, limited.size)
    }

    @Test
    fun `match split marks every occurrence case-insensitively`() {
        val spans = SearchMatch.split("1988 从1988开始", "1988")
        assertEquals("1988", spans.first().text)
        assertTrue(spans.first().matched)
        assertTrue(spans.any { it.text == "1988" && it.matched })
        assertEquals(2, spans.count { it.matched })
        assertEquals("1988 从1988开始", spans.joinToString("") { it.text })

        val noMatch = SearchMatch.split("山海旧闻", "都市")
        assertEquals(listOf(TextSpan("山海旧闻", false)), noMatch)
        assertEquals(listOf(TextSpan("山海旧闻", false)), SearchMatch.split("山海旧闻", "  "))
    }

    @Test
    fun `result factory routes empty list to empty state and non-empty to results`() {
        assertTrue(SearchStateFactory.fromResult(SearchResult("???", emptyList())) is SearchUiState.Empty)
        val state = SearchStateFactory.fromResult("山海", listOf(book()))
        assertTrue(state is SearchUiState.Results)
        assertEquals("山海", (state as SearchUiState.Results).keyword)
        assertEquals(1, state.books.size)

        // 同义重载与 SearchResult 版本行为一致
        assertEquals(SearchUiState.Empty("x"), SearchStateFactory.fromResult("x", emptyList()))
    }

    @Test
    fun `word count formatter uses wan units aligned with original copy`() {
        assertEquals("2842字", WordCountFormatter.format(2_842))
        assertEquals("66.6万字", WordCountFormatter.format(666_000))
        assertEquals("666万字", WordCountFormatter.format(6_660_000))
        assertEquals("0字", WordCountFormatter.format(-1))
    }

    @Test
    fun `search metrics keep frozen visual constants`() {
        assertEquals(68, SearchMetrics.RESULT_COVER_SIZE_DP)
        assertEquals(38, SearchMetrics.SEARCH_PILL_HEIGHT_DP)
        assertEquals(46, SearchMetrics.HEADER_HEIGHT_DP)
        assertEquals("没有找到相关书籍", SearchMetrics.EMPTY_RESULT)
        assertEquals("网络出错，请点击重试", SearchUiState.NETWORK_ERROR_MESSAGE)
    }
}
