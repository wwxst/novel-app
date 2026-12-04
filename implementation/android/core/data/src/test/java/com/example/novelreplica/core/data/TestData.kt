package com.example.novelreplica.core.data

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ChapterMeta
import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.model.RankItem
import com.example.novelreplica.core.model.RankList
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.model.ReadingProgress
import com.example.novelreplica.core.net.api.ApiError
import com.example.novelreplica.core.net.api.ApiException
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.CatalogSummary
import com.example.novelreplica.core.model.SearchResult

/** 单测测试数据构造（自写虚构数据，不含任何版权正文）。 */
object TestData {

    const val BOOK_ID: String = "9000000000000000001"
    const val BOOK_ID_2: String = "9000000000000000002"
    const val CHAPTER_ID: String = "9100000000000000001"

    fun book(
        bookId: String = BOOK_ID,
        name: String = "测试书$bookId",
        author: String = "测试作者",
        score: String = "9.9",
        readCount: Long = 1000L
    ): BookSummary = BookSummary(
        bookId = bookId,
        name = name,
        author = author,
        abstraction = "一句话简介",
        category = "都市高武",
        tags = listOf("都市", "穿越"),
        serialCount = 3,
        isFinish = 1,
        wordNumber = 18_420L,
        score = score,
        readCount = readCount,
        coverUrl = "mock://covers/1.webp",
        colorDominate = "#383030",
        lastChapterTitle = "第3章 尾声",
        lastChapterUpdateTime = 1_795_417_888_816L
    )

    fun catalog(bookId: String = BOOK_ID, chapterCount: Int = 3): Catalog = Catalog(
        bookId = bookId,
        totalChapters = chapterCount,
        chapters = (0 until chapterCount).map { index ->
            ChapterMeta(
                chapterId = chapterId(index),
                chapterIndex = index,
                title = "第${index + 1}章 测试",
                wordCount = 800,
                updateTime = 1_795_417_888_816L
            )
        }
    )

    fun chapterId(index: Int): String = "9100000000000000${100 + index}"

    fun chapter(
        bookId: String = BOOK_ID,
        chapterId: String = CHAPTER_ID,
        chapterIndex: Int = 0
    ): ChapterContent = ChapterContent(
        chapterId = chapterId,
        bookId = bookId,
        chapterIndex = chapterIndex,
        title = "第1章 测试",
        blocks = listOf(
            ContentBlock.Title("第1章 测试"),
            ContentBlock.Paragraph("这是用于单元测试的自写正文段落一。"),
            ContentBlock.Paragraph("这是用于单元测试的自写正文段落二。"),
            ContentBlock.Quote("公版古文引用"),
            ContentBlock.Image(src = "mock://images/1.webp", alt = "插图")
        )
    )

    fun progress(
        bookId: String = BOOK_ID,
        chapterId: String = CHAPTER_ID,
        chapterIndex: Int = 0,
        pageIndex: Int = 3,
        chapterProgressRate: Float = 0.5f
    ): ReadingProgress = ReadingProgress(
        bookId = bookId,
        chapterId = chapterId,
        chapterIndex = chapterIndex,
        pageIndex = pageIndex,
        paragraphIndex = 2,
        charOffsetInParagraph = 5,
        charOffsetInChapter = 50,
        bookPageProgress = 0.5f,
        chapterProgressRate = chapterProgressRate,
        totalChapterProgressRate = 0.1f,
        layoutFingerprint = "fp-test",
        msTimestamp = 1_000L,
        createTimestampMs = 0L,
        updateState = 0
    )

    fun rankTab(tabId: String = "recommend"): RankTab = RankTab(tabId = tabId, name = "推荐榜")

    fun rankList(
        tabId: String = "recommend",
        books: List<BookSummary> = listOf(book(), book(BOOK_ID_2))
    ): RankList = RankList(
        tabId = tabId,
        pageSize = 8,
        pages = listOf(
            RankPage(
                page = 0,
                items = books.mapIndexed { index, summary ->
                    RankItem(
                        rank = index + 1,
                        bookId = summary.bookId,
                        heat = "9288万热度",
                        reviewTag = "11人二刷",
                        score = summary.score,
                        historyTag = "·历史上榜",
                        book = summary
                    )
                }
            )
        )
    )
}

/**
 * [MockApi] 内存替身：可统计调用次数、可注入错误。
 * 不读 assets，不模拟延迟（JVM 单测需要确定性）。
 */
class FakeMockApi(
    var books: List<BookSummary> = listOf(TestData.book(), TestData.book(TestData.BOOK_ID_2)),
    var catalog: Catalog = TestData.catalog(),
    var chapters: MutableMap<Pair<String, String>, ChapterContent> = mutableMapOf(
        (TestData.BOOK_ID to TestData.CHAPTER_ID) to TestData.chapter()
    ),
    var rankTabs: List<RankTab> = listOf(TestData.rankTab()),
    var rankList: RankList = TestData.rankList(),
    var hotWords: List<String> = listOf("都市", "穿越"),
    var onSearch: (String) -> SearchResult = { keyword ->
        SearchResult(keyword = keyword, books = books.filter { it.name.contains(keyword) || it.author.contains(keyword) })
    }
) : MockApi {

    var getBookListCalls: Int = 0
    var getBookDetailCalls: Int = 0
    var getCatalogCalls: Int = 0
    var getChapterCalls: Int = 0
    var getRankCalls: Int = 0
    var searchCalls: Int = 0

    /** 非 null 时 getChapter 抛错（验证失败路径）。 */
    var chapterError: ApiError? = null

    /** 非 null 时 getCatalog 抛错。 */
    var catalogError: ApiError? = null

    override suspend fun getBookList(kind: ListKind): List<BookSummary> {
        getBookListCalls++
        return books
    }

    override suspend fun getBookDetail(bookId: String): BookDetail {
        getBookDetailCalls++
        val summary = books.firstOrNull { it.bookId == bookId }
            ?: throw ApiException(ApiError.NotFound("book $bookId"))
        return BookDetail(
            book = summary,
            categorySchema = emptyList(),
            catalogSummary = CatalogSummary(totalChapters = catalog.totalChapters, isFinish = 1)
        )
    }

    override suspend fun getCatalog(bookId: String): Catalog {
        getCatalogCalls++
        catalogError?.let { throw ApiException(it) }
        return catalog
    }

    override suspend fun getChapter(bookId: String, chapterId: String): ChapterContent {
        getChapterCalls++
        chapterError?.let { throw ApiException(it) }
        return chapters[bookId to chapterId]
            ?: throw ApiException(ApiError.NotFound("chapter $chapterId"))
    }

    override suspend fun getRankTabs(): List<RankTab> = rankTabs

    override suspend fun getRank(tabId: String): RankList {
        getRankCalls++
        return rankList
    }

    override suspend fun search(keyword: String): SearchResult {
        searchCalls++
        return onSearch(keyword)
    }

    override suspend fun getHotWords(): List<String> = hotWords
}
