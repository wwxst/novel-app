package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankItem
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 首页状态机单测（T08-7）：加载 / 内容 / 空 / 错误 / 刷新 / 切榜 / 切频道。
 */
class HomeReducerTest {

    private val tabs = listOf(RankTab("recommend", "推荐榜"), RankTab("complete", "完本榜"))
    private val pages = listOf(RankPage(0, listOf(rankItem(1), rankItem(2))))
    private val feed = listOf(book("b1"), book("b2"))

    @Test
    fun `initial state is loading`() {
        val state = HomeUiState()
        assertEquals(HomePhase.LOADING, state.phase)
        assertFalse(state.hasContent)
    }

    @Test
    fun `load started clears error and enters loading`() {
        val error = HomeReducer.reduce(HomeUiState(), HomeAction.Failed("boom"))
        assertEquals(HomePhase.ERROR, error.phase)

        val loading = HomeReducer.reduce(error, HomeAction.LoadStarted)
        assertEquals(HomePhase.LOADING, loading.phase)
        assertEquals(null, loading.errorMessage)
    }

    @Test
    fun `loaded data enters content and clamps selected rank tab`() {
        val state = HomeReducer.reduce(
            HomeUiState().copy(selectedRankTab = 99),
            HomeAction.Loaded(tabs, pages, feed)
        )
        assertEquals(HomePhase.CONTENT, state.phase)
        assertTrue(state.hasContent)
        assertEquals(1, state.selectedRankTab)
        assertEquals(2, state.rankTabs.size)
        assertEquals(2, state.feed.size)
        assertFalse(state.refreshing)
    }

    @Test
    fun `empty payload enters empty state`() {
        val state = HomeReducer.reduce(HomeUiState(), HomeAction.Loaded(tabs, emptyList(), emptyList()))
        assertEquals(HomePhase.EMPTY, state.phase)
        assertFalse(state.refreshing)
    }

    @Test
    fun `failed first load enters error with default message`() {
        val state = HomeReducer.reduce(HomeUiState(), HomeAction.Failed(""))
        assertEquals(HomePhase.ERROR, state.phase)
        assertEquals(HomeReducer.DEFAULT_ERROR_MESSAGE, state.errorMessage)
    }

    @Test
    fun `failed refresh keeps existing content`() {
        val content = HomeReducer.reduce(HomeUiState(), HomeAction.Loaded(tabs, pages, feed))
        val refreshing = HomeReducer.reduce(content, HomeAction.RefreshStarted)
        assertTrue(refreshing.refreshing)

        val failed = HomeReducer.reduce(refreshing, HomeAction.Failed("网络出错，请点击重试"))
        assertEquals(HomePhase.CONTENT, failed.phase)
        assertFalse(failed.refreshing)
        assertEquals("网络出错，请点击重试", failed.errorMessage)
    }

    @Test
    fun `refresh keeps content then loaded replaces data`() {
        val content = HomeReducer.reduce(HomeUiState(), HomeAction.Loaded(tabs, pages, feed))
        val refreshing = HomeReducer.reduce(content, HomeAction.RefreshStarted)
        assertEquals(HomePhase.CONTENT, refreshing.phase)
        assertTrue(refreshing.refreshing)

        val newFeed = listOf(book("b9"))
        val refreshed = HomeReducer.reduce(refreshing, HomeAction.Loaded(tabs, pages, newFeed))
        assertEquals(HomePhase.CONTENT, refreshed.phase)
        assertFalse(refreshed.refreshing)
        assertEquals(listOf("b9"), refreshed.feed.map { it.bookId })
    }

    @Test
    fun `rank tab select clamps and clears pages`() {
        val content = HomeReducer.reduce(HomeUiState(), HomeAction.Loaded(tabs, pages, feed))
        val selected = HomeReducer.reduce(content, HomeAction.RankTabSelected(1))
        assertEquals(1, selected.selectedRankTab)
        assertTrue(selected.rankPages.isEmpty())
        // 越界下标回退到最后一个合法项，不崩溃。
        val outOfRange = HomeReducer.reduce(content, HomeAction.RankTabSelected(42))
        assertEquals(1, outOfRange.selectedRankTab)
    }

    @Test
    fun `rank loaded replaces pages only`() {
        val content = HomeReducer.reduce(HomeUiState(), HomeAction.Loaded(tabs, pages, feed))
        val newPages = listOf(RankPage(0, listOf(rankItem(9))))
        val loaded = HomeReducer.reduce(content, HomeAction.RankLoaded(newPages))
        assertEquals(newPages, loaded.rankPages)
        assertEquals(content.feed, loaded.feed)
        assertEquals(HomePhase.CONTENT, loaded.phase)
    }

    @Test
    fun `channel selection stays within bounds`() {
        val state = HomeReducer.reduce(HomeUiState(), HomeAction.ChannelSelected(3))
        assertEquals(3, state.selectedChannel)
        val clamped = HomeReducer.reduce(state, HomeAction.ChannelSelected(99))
        assertEquals(HomeChannelTab.ALL.lastIndex, clamped.selectedChannel)
        assertNotNull(HomeChannelTab.fromIndex(clamped.selectedChannel))
    }

    private fun book(id: String) = BookSummary(
        bookId = id,
        name = "书$id",
        author = "作者",
        abstraction = "简介",
        category = "悬疑",
        tags = listOf("悬疑"),
        serialCount = 10,
        isFinish = 0,
        wordNumber = 12000,
        score = "9.0",
        readCount = 100,
        coverUrl = "mock://covers/$id.webp",
        colorDominate = "#333333",
        lastChapterTitle = "第10章",
        lastChapterUpdateTime = 0L
    )

    private fun rankItem(rank: Int) = RankItem(rank = rank, bookId = "b$rank", heat = "100万热度", book = null)
}
