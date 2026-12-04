package com.example.novelreplica.feature.detail.model

import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.CatalogSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 详情扉页状态机单测（加载 / 内容 / 错误 / 重试）。 */
class DetailReducerTest {

    @Test
    fun `initial state is loading`() {
        assertEquals(DetailPhase.LOADING, DetailUiState().phase)
    }

    @Test
    fun `loaded detail enters content`() {
        val detail = bookDetail()
        val state = DetailReducer.reduce(DetailUiState(), DetailAction.Loaded(detail))
        assertEquals(DetailPhase.CONTENT, state.phase)
        assertEquals(detail, state.detail)
        assertNull(state.errorMessage)
    }

    @Test
    fun `failed load enters error with default message`() {
        val state = DetailReducer.reduce(DetailUiState(), DetailAction.Failed(""))
        assertEquals(DetailPhase.ERROR, state.phase)
        assertEquals(DetailReducer.DEFAULT_ERROR_MESSAGE, state.errorMessage)
    }

    @Test
    fun `retry clears error and returns to loading`() {
        val error = DetailReducer.reduce(DetailUiState(), DetailAction.Failed("网络出错，请点击重试"))
        val retrying = DetailReducer.reduce(error, DetailAction.Retry)
        assertEquals(DetailPhase.LOADING, retrying.phase)
        assertNull(retrying.errorMessage)
        // 重试成功后保留 detail 以外只更新内容态
        val loaded = DetailReducer.reduce(retrying, DetailAction.Loaded(bookDetail()))
        assertEquals(DetailPhase.CONTENT, loaded.phase)
        assertTrue(loaded.detail != null)
    }

    private fun bookDetail(): BookDetail = BookDetail(
        book = BookSummary(
            bookId = "9000000000000000001",
            name = "山海旧闻",
            author = "林间客",
            abstraction = "旧地图上多出一条不存在的路",
            category = "悬疑·寻宝",
            tags = listOf("悬疑"),
            serialCount = 30,
            isFinish = 1,
            wordNumber = 28415,
            score = "9.6",
            readCount = 1739125,
            coverUrl = "mock://covers/1.webp",
            colorDominate = "#383030",
            lastChapterTitle = "第30章 窄门",
            lastChapterUpdateTime = 0L
        ),
        categorySchema = emptyList(),
        catalogSummary = CatalogSummary(totalChapters = 30, isFinish = 1)
    )
}

/** 三指标格式化单测（评分 / 在读 / 字数）。 */
class DetailFormattersTest {

    @Test
    fun `wan formatter keeps one decimal and trims whole numbers`() {
        assertEquals("173.9万", DetailFormatters.formatWan(1_739_125))
        assertEquals("33.1万", DetailFormatters.formatWan(331_000))
        assertEquals("20万", DetailFormatters.formatWan(200_000))
        assertEquals("9823", DetailFormatters.formatWan(9_823))
    }

    @Test
    fun `readers and reviews labels`() {
        assertEquals("173.9万", DetailFormatters.readersValue(1_739_125))
        assertEquals("人", DetailFormatters.READERS_UNIT)
        // mock 无点评数：按 readCount/50000 推断，至少 1 人。
        assertEquals("34人点评 ›", DetailFormatters.reviewsLabel(1_739_125))
        assertEquals("1人点评 ›", DetailFormatters.reviewsLabel(10))
    }

    @Test
    fun `words value and unit switch at ten thousand`() {
        assertEquals("2.8", DetailFormatters.wordsValue(28_415))
        assertEquals("万字", DetailFormatters.wordsUnit(28_415))
        assertEquals("1200", DetailFormatters.wordsValue(1_200))
        assertEquals("字", DetailFormatters.wordsUnit(1_200))
        assertEquals("共30章", DetailFormatters.chapterLabel(30))
    }

    @Test
    fun `score and serial state`() {
        assertEquals("9.6", DetailFormatters.scoreValue("9.6"))
        assertEquals("--", DetailFormatters.scoreValue(" "))
        assertEquals("已完结", DetailFormatters.serialState(book(isFinish = 1)))
        assertEquals("连载中", DetailFormatters.serialState(book(isFinish = 0)))
    }

    private fun book(isFinish: Int) = BookSummary(
        bookId = "b",
        name = "书名",
        author = "作者",
        abstraction = "",
        category = "",
        serialCount = 1,
        isFinish = isFinish,
        wordNumber = 1000,
        score = "9.0",
        readCount = 1,
        coverUrl = "",
        colorDominate = "#000000",
        lastChapterTitle = "",
        lastChapterUpdateTime = 0L
    )
}

/** 详情 → 阅读器导航参数单测（T12-2：进入正文、showCover=false、来源 detail）。 */
class DetailNavigationTest {

    @Test
    fun `reader params carry book info and no fixed chapter`() {
        val book = BookSummary(
            bookId = "9000000000000000001",
            name = "山海旧闻",
            author = "林间客",
            abstraction = "简介",
            category = "悬疑",
            serialCount = 30,
            isFinish = 1,
            wordNumber = 28415,
            score = "9.6",
            readCount = 1,
            coverUrl = "mock://covers/1.webp",
            colorDominate = "#383030",
            lastChapterTitle = "第30章",
            lastChapterUpdateTime = 0L
        )
        val params = DetailNavigation.readerParams(book)
        assertEquals("9000000000000000001", params.bookId)
        assertEquals("山海旧闻", params.bookName)
        assertEquals("mock://covers/1.webp", params.bookCover)
        assertNull(params.chapterId)
        assertEquals(0, params.chapterIndex)
        assertEquals("detail", params.from)
        assertEquals("detail", params.source)
        // 扉页已展示封面，进入正文不应再出书封页。
        assertEquals(false, params.showCover)
        assertEquals(-1, params.targetParagraph)
    }
}
