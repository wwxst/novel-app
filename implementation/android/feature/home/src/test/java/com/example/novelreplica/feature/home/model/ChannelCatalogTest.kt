package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ACC-003（P1）证据：6 个原占位频道现在有「最小可用内容」的本地书单映射。
 *
 * 旧行为：点经典/知识/听书/看剧/视频/短篇 → 整页「频道暂无实测数据」。
 * 新行为：每个频道给出书名/说明（本地 mock）+ 按关键词过滤书单（无命中兜底全部书），
 * 并在 UI 上标注「推断实现」。本测试锁定：频道全覆盖、过滤/兜底、文案口径。
 */
class ChannelCatalogTest {

    @Test
    fun `all six previously placeholder channels get a spec`() {
        val inferred = ChannelCatalog.inferredChannels()
        assertEquals(6, inferred.size)
        assertEquals(
            listOf("经典", "知识", "听书", "看剧", "视频", "短篇"),
            inferred.map { it.title }
        )
        inferred.forEach { tab ->
            val spec = ChannelCatalog.specFor(tab.title)
            assertEquals(tab.title, spec.title)
            assertTrue("${tab.title} 应有书单匹配关键词", spec.keywords.isNotEmpty())
            assertEquals(ChannelCatalog.INFERRED_NOTICE, spec.notice)
        }
    }

    @Test
    fun `filter matches category tags or name and falls back to all books`() {
        val books = listOf(
            book("1", "星海拾遗", category = "科幻", tags = listOf("星际")),
            book("2", "旧城故事", category = "都市", tags = listOf("现实")),
            book("3", "经典名著导读", category = "文学", tags = listOf("经典"))
        )
        // 命中 category / tags / 书名（仅「经典名著导读」命中，其余不命中）。
        assertEquals(listOf("3"), ChannelCatalog.filterBooks(books, "经典").map { it.bookId })
        // 无命中 → 兜底全部（保证点进频道有内容可看）。
        assertEquals(3, ChannelCatalog.filterBooks(books, "听书").size)
        // 空数据 → 空（不造书）。
        assertEquals(0, ChannelCatalog.filterBooks(emptyList(), "经典").size)
    }

    @Test
    fun `unknown channel and notice stay transparent as inferred implementation`() {
        val spec = ChannelCatalog.specFor("未知频道")
        assertEquals("未知频道", spec.title)
        assertTrue(ChannelCatalog.specFor("经典").notice.contains("推断实现"))
        assertTrue(ChannelCatalog.INFERRED_NOTICE.contains("mock"))
        assertFalse(ChannelCatalog.INFERRED_NOTICE.contains("暂无实测数据"))
    }

    // ---------------------------------------------------------------
    // task-26 / ACC-new-002：6 频道书单差异化（不得全部兜底到同一 12 本）
    // ---------------------------------------------------------------

    /** 与 `mock/books/index.json` 同源的 12 本书频道标签（assets 变更有 MockDataIntegrityTest 兜底）。 */
    private val assetLikeBooks: List<Triple<String, String, List<String>>> = listOf(
        Triple("山海旧闻", "悬疑·寻宝", listOf("悬疑", "经典", "历史", "听书")),
        Triple("长夜灯火", "都市·现实", listOf("都市", "看剧", "听书")),
        Triple("青崖行记", "玄幻·东方", listOf("玄幻", "经典", "漫剧")),
        Triple("北境列车", "悬疑·列车", listOf("悬疑", "听书", "短篇", "短剧")),
        Triple("拾光邮局", "都市·治愈", listOf("都市", "看剧", "短篇")),
        Triple("雾中灯塔", "悬疑·海岛", listOf("悬疑", "看剧", "听书", "短剧")),
        Triple("纸上江湖", "武侠·江湖", listOf("武侠", "经典", "漫剧")),
        Triple("星尘档案", "科幻·档案", listOf("科幻", "知识", "科普", "漫剧")),
        Triple("春山可望", "古言·山水", listOf("古言", "经典", "短篇")),
        Triple("深夜食堂手记", "都市·美食", listOf("都市", "知识", "纪实", "短篇")),
        Triple("旧巷回声", "悬疑·都市", listOf("悬疑", "知识", "社科", "短篇")),
        Triple("空白之书", "实验·留白", listOf("实验", "漫剧", "短篇"))
    )

    @Test
    fun `six channels return distinct non empty book lists with at least four books each`() {
        val books = assetLikeBooks.mapIndexed { index, (name, category, tags) ->
            book("20$index", name, category = category, tags = tags)
        }
        val channelTitles = listOf("经典", "知识", "听书", "看剧", "视频", "短篇")
        val sets = channelTitles.associateWith { title ->
            ChannelCatalog.filterBooks(books, title).map { it.bookId }.toSet()
        }
        // 每个频道至少 4 本，且不允许再是"全量兜底"（12 本）。
        channelTitles.forEach { title ->
            assertTrue("$title 命中数应 ≥4，实际 ${sets[title]?.size}", (sets[title]?.size ?: 0) >= 4)
            assertTrue("$title 不应再兜底为全部 12 本", (sets[title]?.size ?: 0) < books.size)
        }
        // 两两不完全相同（复测缺陷：6 个频道 100% 同一书单）。
        for (i in channelTitles.indices) {
            for (j in i + 1 until channelTitles.size) {
                assertTrue(
                    "${channelTitles[i]} 与 ${channelTitles[j]} 书单不应完全相同",
                    sets[channelTitles[i]] != sets[channelTitles[j]]
                )
            }
        }
        // 频道词应能直接命中（供验收断言：听书频道只出带听书标签的书）。
        assertTrue(
            "听书频道应全部带听书标签",
            ChannelCatalog.filterBooks(books, "听书").all { "听书" in it.tags }
        )
    }

    @Test
    fun `filter falls back only when no keyword matches any field`() {
        val books = listOf(book("1", "无关书", category = "未知", tags = listOf("标签")))
        // 所有频道关键词都命中不了 → 兜底（保证可浏览）；但这不是 6 频道真实 mock 的常态。
        assertEquals(1, ChannelCatalog.filterBooks(books, "短篇").size)
        assertEquals(0, ChannelCatalog.filterBooks(emptyList(), "短篇").size)
    }

    private fun book(id: String, name: String, category: String, tags: List<String>): BookSummary =
        BookSummary(
            bookId = id,
            name = name,
            author = "作者$id",
            abstraction = "简介$id",
            category = category,
            tags = tags,
            serialCount = 10,
            isFinish = 0,
            wordNumber = 10_000L,
            score = "9.0",
            readCount = 100L,
            coverUrl = "mock://covers/$id",
            colorDominate = "#CCCCCC",
            lastChapterTitle = "第10章",
            lastChapterUpdateTime = 0L
        )
}
