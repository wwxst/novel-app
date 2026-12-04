package com.example.novelreplica.core.net.mock

import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.RankList
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.model.SearchResult
import com.example.novelreplica.core.net.api.ApiError
import com.example.novelreplica.core.net.api.ApiException
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.net.api.MockScenario
import kotlinx.coroutines.delay
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * 读 `assets/mock/<file>.json` 的模拟后端（`data-schema.md §6`）。
 *
 * - 不发起任何真实网络请求；
 * - `delay(80..200ms)` 模拟网络延迟（JVM 单测可关闭）；
 * - [MockScenario] 由 `key_mock_scenario` 驱动（T06 提供 KvStore 后接线；Wave 0 由调用方传 lambda）。
 */
class AssetMockApi(
    private val assets: MockAssetSource,
    private val scenarioProvider: () -> MockScenario = { MockScenario.NORMAL },
    private val simulateLatency: Boolean = true,
    private val random: Random = Random.Default
) : MockApi {

    private val json = Json { ignoreUnknownKeys = true }

    private var cachedBookIndex: List<BookSummary>? = null
    private var cachedSearchIndex: SearchIndexDto? = null

    private fun scenario(): MockScenario = scenarioProvider()

    override suspend fun getBookList(kind: ListKind): List<BookSummary> {
        applyScenario()
        if (scenario() == MockScenario.EMPTY) return emptyList()
        val books = bookIndex()
        return when (kind) {
            ListKind.SHELF -> books.take(SHELF_MOCK_SIZE)
            ListKind.RECOMMEND, ListKind.SEARCH_RESULT -> books
        }
    }

    override suspend fun getBookDetail(bookId: String): BookDetail {
        applyScenario()
        return decode<BookDetailDto>("books/$bookId.json").toModel()
    }

    override suspend fun getCatalog(bookId: String): Catalog {
        applyScenario()
        return decode<CatalogDto>("chapters/$bookId/index.json").toModel()
    }

    override suspend fun getChapter(bookId: String, chapterId: String): ChapterContent {
        applyScenario()
        return decode<ChapterContentDto>("chapters/$bookId/$chapterId.json").toModel()
    }

    override suspend fun getRankTabs(): List<RankTab> {
        applyScenario()
        return decode<List<RankTabDto>>("ranks/tabs.json").map { it.toModel() }
    }

    override suspend fun getRank(tabId: String): RankList {
        applyScenario()
        if (scenario() == MockScenario.EMPTY) {
            return RankList(tabId = tabId, pageSize = 0, pages = emptyList())
        }
        val booksById = bookIndex().associateBy { it.bookId }
        return decode<RankListDto>("ranks/$tabId.json").toModel(booksById)
    }

    override suspend fun search(keyword: String): SearchResult {
        applyScenario()
        val trimmed = keyword.trim()
        if (trimmed.isEmpty() || scenario() == MockScenario.EMPTY) {
            return SearchResult(keyword = keyword, books = emptyList())
        }
        val books = bookIndex()
        val booksById = books.associateBy { it.bookId }
        val matchedIds = LinkedHashSet<String>()

        // 1) 书名/作者/标签倒排索引
        searchIndex().index.forEach { (key, ids) ->
            if (key.contains(trimmed, ignoreCase = true)) matchedIds += ids
        }
        // 2) 直接匹配投影字段（兜底，索引未覆盖时也能搜到）
        books.filter { book ->
            book.name.contains(trimmed, ignoreCase = true) ||
                book.author.contains(trimmed, ignoreCase = true) ||
                book.category.contains(trimmed, ignoreCase = true) ||
                book.tags.any { it.contains(trimmed, ignoreCase = true) }
        }.forEach { matchedIds += it.bookId }

        return SearchResult(
            keyword = keyword,
            books = matchedIds.mapNotNull { booksById[it] }
        )
    }

    override suspend fun getHotWords(): List<String> {
        applyScenario()
        if (scenario() == MockScenario.EMPTY) return emptyList()
        return decode<List<String>>("search/hot_words.json")
    }

    // ---------------------------------------------------------------------
    // mock 场景（normal/empty/error/slow）
    // ---------------------------------------------------------------------

    private suspend fun applyScenario() {
        when (scenario()) {
            MockScenario.SLOW -> delay(SLOW_LATENCY_MS)
            MockScenario.NORMAL ->
                if (simulateLatency) delay(NORMAL_LATENCY_MIN_MS + random.nextLong(NORMAL_LATENCY_JITTER_MS))
            MockScenario.EMPTY, MockScenario.ERROR ->
                if (simulateLatency) delay(NORMAL_LATENCY_MIN_MS + random.nextLong(NORMAL_LATENCY_JITTER_MS))
        }
        if (scenario() == MockScenario.ERROR) {
            throw ApiException(ApiError.Network())
        }
    }

    // ---------------------------------------------------------------------
    // assets 读取与解析
    // ---------------------------------------------------------------------

    private fun bookIndex(): List<BookSummary> = cachedBookIndex ?: decode<List<BookSummaryDto>>(
        "books/index.json"
    ).map { it.toModel() }.also { cachedBookIndex = it }

    private fun searchIndex(): SearchIndexDto = cachedSearchIndex ?: decode<SearchIndexDto>(
        "search/index.json"
    ).also { cachedSearchIndex = it }

    private fun readText(relativePath: String): String =
        try {
            assets.readText(relativePath)
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(ApiError.NotFound("mock 文件缺失: $relativePath"))
        }

    private inline fun <reified T> decode(relativePath: String): T {
        val raw = readText(relativePath)
        return try {
            json.decodeFromString<T>(raw)
        } catch (e: Exception) {
            throw ApiException(ApiError.Parse("mock 解析失败 $relativePath: ${e.message}"))
        }
    }

    companion object {
        /** 书架 mock 投影数量（书架页 Wave 1 有本地书架，mock 只做兜底数据）。 */
        const val SHELF_MOCK_SIZE: Int = 5

        /** normal 场景模拟延迟下限（ms）。 */
        const val NORMAL_LATENCY_MIN_MS: Long = 80L

        /** normal 场景延迟抖动范围（ms），总延迟落在 80..200ms。 */
        const val NORMAL_LATENCY_JITTER_MS: Long = 120L

        /** slow 场景固定延迟（ms）。 */
        const val SLOW_LATENCY_MS: Long = 1_500L
    }
}
