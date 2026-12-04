package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-26 / ACC-007 回归单测：完整榜单 5 个非小说分类的本地 mock 榜单。
 *
 * 复测缺陷：5/6 分类只有「暂无 mock 数据」+ 点击无变化的「重新加载」。
 * 锁定：每分类 ≥8 条、条目覆盖真实书、不同分类/不同榜单类型排序不同、空书单不造数据。
 */
class RankCategoryCatalogTest {

    private fun books(): List<BookSummary> = (1..12).map { index ->
        BookSummary(
            bookId = "900000000000000000$index",
            name = "书$index",
            author = "作者$index",
            abstraction = "简介$index",
            category = "分类$index",
            tags = emptyList(),
            serialCount = 10,
            isFinish = 1,
            wordNumber = 10_000,
            score = "9.$index".take(3),
            readCount = 100,
            coverUrl = "mock://covers/$index.webp",
            colorDominate = "#333333",
            lastChapterTitle = "",
            lastChapterUpdateTime = 0L
        )
    }

    @Test
    fun `five non novel categories have specs with at least eight books`() {
        val categoryLabels = listOf("出版", "短剧", "漫剧", "听书", "短篇")
        categoryLabels.forEach { label ->
            assertTrue("$label 应有 mock 榜单配置", RankCategoryCatalog.hasCategory(label))
            val items = RankCategoryCatalog.rankFor(label, sidebarIndex = 0, books = books())
            assertTrue("$label 榜单应 ≥8 条，实际 ${items.size}", items.size >= 8)
            assertEquals((1..items.size).toList(), items.map { it.rank })
            assertTrue("$label 每条都应覆盖书籍投影", items.all { it.book != null })
            assertEquals("$label 书名不应重复", items.size, items.map { it.bookId }.toSet().size)
            assertTrue("$label 应有热度/二刷等展示字段", items.all { it.heat.isNotBlank() && it.reviewTag.isNotBlank() })
        }
    }

    @Test
    fun `categories and sidebar types produce different orderings`() {
        val all = books()
        val publish = RankCategoryCatalog.rankFor("出版", 0, all)
        val audio = RankCategoryCatalog.rankFor("听书", 0, all)
        assertFalse("出版与听书榜首不应相同", publish.first().bookId == audio.first().bookId)

        // 同一分类切换左侧榜单类型 → 确定性轮转，顺序变化。
        val recommend = RankCategoryCatalog.rankFor("出版", 0, all)
        val next = RankCategoryCatalog.rankFor("出版", 1, all)
        assertFalse("切换榜单类型后顺序应变化", recommend.map { it.bookId } == next.map { it.bookId })
        // 再次求值稳定（无随机性）。
        assertEquals(
            recommend.map { it.bookId },
            RankCategoryCatalog.rankFor("出版", 0, all).map { it.bookId }
        )
    }

    @Test
    fun `empty books and unknown categories return empty instead of fabricated data`() {
        assertTrue(RankCategoryCatalog.rankFor("出版", 0, emptyList()).isEmpty())
        assertTrue(RankCategoryCatalog.rankFor("未知分类", 0, books()).isEmpty())
        assertNull(RankCategoryCatalog.specFor("未知分类"))
        assertFalse(RankCategoryCatalog.hasCategory("小说"))
        assertNull(RankCategoryCatalog.specFor("小说"))
    }

    @Test
    fun `short book lists produce no duplicates and never exceed available books`() {
        val three = books().take(3)
        val items = RankCategoryCatalog.rankFor("短篇", 0, three)
        assertEquals(3, items.size)
        assertEquals(3, items.map { it.bookId }.toSet().size)
        assertTrue(items.all { it.rank in 1..3 })
    }

    @Test
    fun `category tab labels stay aligned with rank full page`() {
        assertEquals(
            listOf("小说", "出版", "短剧", "漫剧", "听书", "短篇"),
            RankCategoryCatalog.CATEGORY_LABELS
        )
        assertEquals(
            listOf("出版", "短剧", "漫剧", "听书", "短篇"),
            RankCategoryCatalog.SPECS.keys.toList()
        )
    }
}
