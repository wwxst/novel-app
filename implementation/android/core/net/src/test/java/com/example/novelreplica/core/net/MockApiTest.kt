package com.example.novelreplica.core.net

import com.example.novelreplica.core.model.ContentBlock
import com.example.novelreplica.core.net.api.ApiError
import com.example.novelreplica.core.net.api.ApiException
import com.example.novelreplica.core.net.api.ApiResult
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.net.api.MockScenario
import com.example.novelreplica.core.net.api.safeMockCall
import com.example.novelreplica.core.net.mock.AssetMockApi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * T04 验收 5：MockApi 8 个接口解析成功；empty 返回空、error 抛 ApiError。
 * 注意：正常场景 [AssetMockApi] 会模拟 80–200ms 延迟，单测统一关闭。
 */
class MockApiTest {

    private val api = AssetMockApi(
        assets = FileMockAssetSource(mockAssetsDir()),
        simulateLatency = false
    )

    private fun emptyApi() = AssetMockApi(
        assets = FileMockAssetSource(mockAssetsDir()),
        scenarioProvider = { MockScenario.EMPTY },
        simulateLatency = false
    )

    private fun errorApi() = AssetMockApi(
        assets = FileMockAssetSource(mockAssetsDir()),
        scenarioProvider = { MockScenario.ERROR },
        simulateLatency = false
    )

    @Test
    fun bookList_returns12Books() = runBlocking {
        val books = api.getBookList(ListKind.RECOMMEND)
        assertEquals(12, books.size)
        assertEquals("山海旧闻", books[0].name)
        assertTrue(books.all { it.bookId.isNotBlank() && it.name.isNotBlank() && it.author.isNotBlank() })
        assertTrue(books.all { it.colorDominate.startsWith("#") })
    }

    @Test
    fun shelfList_isMockSubset() = runBlocking {
        val shelf = api.getBookList(ListKind.SHELF)
        assertEquals(AssetMockApi.SHELF_MOCK_SIZE, shelf.size)
    }

    @Test
    fun bookDetail_matchesBookIndex() = runBlocking {
        val detail = api.getBookDetail("9000000000000000001")
        assertEquals("山海旧闻", detail.book.name)
        assertEquals(30, detail.catalogSummary.totalChapters)
        assertTrue(detail.categorySchema.isNotEmpty())
    }

    @Test
    fun catalog_has30ChaptersForBook1() = runBlocking {
        val catalog = api.getCatalog("9000000000000000001")
        assertEquals(30, catalog.totalChapters)
        assertEquals(30, catalog.chapters.size)
        assertEquals(0, catalog.chapters.first().chapterIndex)
        assertEquals(29, catalog.chapters.last().chapterIndex)
        assertTrue(catalog.chapters.first().title.startsWith("第1章"))
    }

    @Test
    fun chapterContent_hasBlocksAndEnoughText() = runBlocking {
        val catalog = api.getCatalog("9000000000000000001")
        val meta = catalog.chapters.first()
        val content = api.getChapter("9000000000000000001", meta.chapterId)
        assertEquals(meta.chapterId, content.chapterId)
        assertTrue(content.blocks.isNotEmpty())
        assertTrue(content.blocks.any { it is ContentBlock.Paragraph })
        assertTrue("单章正文应 ≥800 字（data-schema §6.1），实际 ${content.charCount}", content.charCount >= 800)
    }

    @Test
    fun rankTabs_andRankPages() = runBlocking {
        val tabs = api.getRankTabs()
        assertEquals(5, tabs.size)
        assertEquals("推荐榜", tabs.first().name)
        val recommend = api.getRank("recommend")
        assertEquals("recommend", recommend.tabId)
        assertEquals(8, recommend.pageSize)
        assertEquals(2, recommend.pages.size)
        assertTrue(recommend.pages.all { it.items.size == 8 })
        assertNotNull(recommend.pages.first().items.first().book)
    }

    @Test
    fun search_matchesNameAuthorAndTag() = runBlocking {
        assertEquals("9000000000000000001", api.search("山海").books.first().bookId)
        assertTrue(api.search("林间客").books.any { it.bookId == "9000000000000000001" })
        assertTrue(api.search("穿越").books.any { it.bookId == "9000000000000000003" })
        assertTrue(api.search("不存在的关键词").isEmpty)
        assertTrue(api.search("  ").isEmpty)
    }

    @Test
    fun hotWords_areReturned() = runBlocking {
        val words = api.getHotWords()
        assertTrue(words.size >= 5)
        assertTrue(words.contains("悬疑"))
    }

    @Test
    fun emptyScenario_returnsEmptyCollections() = runBlocking {
        assertTrue(emptyApi().getBookList(ListKind.RECOMMEND).isEmpty())
        val rank = emptyApi().getRank("recommend")
        assertTrue(rank.pages.isEmpty())
        assertTrue(emptyApi().search("山海").isEmpty)
        assertTrue(emptyApi().getHotWords().isEmpty())
    }

    @Test
    fun errorScenario_throwsApiException() = runBlocking {
        try {
            errorApi().getBookList(ListKind.RECOMMEND)
            fail("error 场景应抛 ApiException")
        } catch (e: ApiException) {
            assertTrue(e.error is ApiError.Network)
            assertEquals("网络出错，请点击重试", e.error.message)
        }
    }

    @Test
    fun safeMockCall_wrapsFailureIntoApiResult() = runBlocking {
        val result = safeMockCall { errorApi().getBookList(ListKind.SHELF) }
        assertTrue(result is ApiResult.Failure)
        assertTrue((result as ApiResult.Failure).error is ApiError.Network)
    }
}
