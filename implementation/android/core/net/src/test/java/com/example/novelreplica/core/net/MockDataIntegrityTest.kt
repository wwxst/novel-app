package com.example.novelreplica.core.net

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.net.api.ListKind
import com.example.novelreplica.core.net.mock.AssetMockApi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T04 验收 2/3：assets 数据规模与"正文为自写/公版文本"约束的自动检查。
 *
 * 版权约束的可自动化部分：
 * - mock manifest 声明了自写文本策略；
 * - 正文不含原版书名/品牌词（防止误把截图里的原版文案抄进 mock）。
 */
class MockDataIntegrityTest {

    private val api = AssetMockApi(
        assets = FileMockAssetSource(mockAssetsDir()),
        simulateLatency = false
    )

    @Test
    fun assetsContainTwelveBooks_andRequiredChapterTiers() = runBlocking {
        val books = api.getBookList(ListKind.RECOMMEND)
        assertEquals(12, books.size)
        // ≥3 本书各 30 章
        assertTrue(books.count { it.serialCount >= 30 } >= 3)
        // 1 本 0 章空书（覆盖空态）
        assertEquals(1, books.count { it.serialCount == 0 })
        // 榜单至少 4 类
        assertTrue(api.getRankTabs().size >= 4)
    }

    @Test
    fun firstChapter_containsImageAndQuoteBlocks() = runBlocking {
        // Q2 P2-06：图片页/引言样式必须有 mock 数据可触发（修复前全仓 image 块 = 0）。
        val books = api.getBookList(ListKind.RECOMMEND)
        val first = books.first { it.bookId == "9000000000000000001" }
        val catalog = api.getCatalog(first.bookId)
        val content = api.getChapter(first.bookId, catalog.chapters.first().chapterId)
        assertTrue(
            "默认书首章应含 image 块（图片独占页可达）: ${first.name}",
            content.blocks.any { it is com.example.novelreplica.core.model.ContentBlock.Image }
        )
        assertTrue(
            "默认书首章应含 quote 块（引言样式可达）: ${first.name}",
            content.blocks.any { it is com.example.novelreplica.core.model.ContentBlock.Quote }
        )
    }

    @Test
    fun everyChapter_hasMatchingContentWithinWordCountRange() = runBlocking {
        val books = api.getBookList(ListKind.RECOMMEND)
        var chapterFileCount = 0
        for (book in books.filter { it.serialCount > 0 }) {
            val catalog = api.getCatalog(book.bookId)
            assertEquals(book.serialCount, catalog.totalChapters)
            for (meta in catalog.chapters) {
                val content = api.getChapter(book.bookId, meta.chapterId)
                chapterFileCount += 1
                assertTrue(
                    "${book.name}/${meta.title} 字数 ${content.charCount} 超出 800..2500",
                    content.charCount in 800..2500
                )
                assertEquals(
                    "${book.name}/${meta.title} word_count 与正文不一致",
                    meta.wordCount,
                    content.charCount
                )
            }
        }
        assertEquals(148, chapterFileCount)
    }

    @Test
    fun chapterText_doesNotContainOriginalWorkMarkers() = runBlocking {
        // 原版截图里出现的书名/品牌词，一律不得出现在 mock 正文中（合规底线）
        val forbidden = listOf("四合院", "傻柱", "番茄小说", "番茄")
        val books = api.getBookList(ListKind.RECOMMEND)
        for (book in books.filter { it.serialCount > 0 }) {
            val catalog = api.getCatalog(book.bookId)
            for (meta in catalog.chapters) {
                val content = api.getChapter(book.bookId, meta.chapterId)
                val text = content.blocks.joinToString("\n") { block ->
                    when (block) {
                        is com.example.novelreplica.core.model.ContentBlock.Title -> block.text
                        is com.example.novelreplica.core.model.ContentBlock.Paragraph -> block.text
                        is com.example.novelreplica.core.model.ContentBlock.Quote -> block.text
                        is com.example.novelreplica.core.model.ContentBlock.Image -> block.alt
                    }
                }
                for (marker in forbidden) {
                    assertFalse(
                        "mock 正文不得含原版文案标记 '$marker'：${book.name}/${meta.title}",
                        text.contains(marker)
                    )
                }
            }
        }
    }

    @Test
    fun `mockManifest_declaresSelfWrittenTextPolicy`() {
        val manifest = FileMockAssetSource(mockAssetsDir()).readText("manifest.json")
        assertTrue(manifest.contains("自写"))
        assertTrue(manifest.contains("\"book_count\": 12"))
    }

    /**
     * task-26 / ACC-new-002：6 个推断频道依赖书籍的频道/媒介标签做差异化过滤；
     * assets 侧必须保证每个频道有 ≥4 本可命中（否则 `ChannelCatalog.filterBooks` 会退化回
     * 「全部 12 本」的旧缺陷）。
     */
    @Test
    fun `books carry channel tags so inferred channels can differ`() = runBlocking {
        val books = api.getBookList(ListKind.RECOMMEND)
        val channelTags = mapOf(
            "经典" to listOf("经典"),
            "知识" to listOf("知识", "科普", "社科", "历史", "纪实"),
            "听书" to listOf("听书", "有声", "演播", "广播"),
            "看剧" to listOf("看剧", "影视", "短剧", "改编"),
            "视频" to listOf("视频", "漫剧", "动画", "短片"),
            "短篇" to listOf("短篇", "短故事", "微小说")
        )
        val matched = channelTags.mapValues { (_, tags) ->
            books.count { book -> book.tags.any { tag -> tags.any { it.equals(tag, true) } } }
        }
        matched.forEach { (channel, count) ->
            assertTrue("频道 $channel 的 mock 命中数应 ≥4，实际 $count", count >= 4)
        }
        // 至少两两不同（避免"6 频道同一书单"）。
        val sets = channelTags.mapValues { (_, tags) ->
            books.filter { book -> book.tags.any { tag -> tags.any { it.equals(tag, true) } } }
                .map { it.bookId }.toSet()
        }
        val values = sets.values.toList()
        for (i in values.indices) {
            for (j in i + 1 until values.size) {
                assertTrue("频道书单不应完全相同", values[i] != values[j])
            }
        }
    }

    private fun assertBookShape(book: BookSummary) {
        assertTrue(book.name.isNotBlank())
    }
}
