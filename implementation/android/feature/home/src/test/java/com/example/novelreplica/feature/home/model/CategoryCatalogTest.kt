package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 分类页 mock 分类树与映射单测（task-23 / VS-P1-06）。
 *
 * 覆盖：分类树规模/唯一 id、分组归属、总数（首页「N分类」入口）、书籍过滤（命中/兜底）、
 * 书数文案格式化。分类页结构本身是"推断实现"（原版无实测证据），但数据与映射必须确定。
 */
class CategoryCatalogTest {

    private fun book(
        id: String,
        name: String,
        category: String,
        tags: List<String> = emptyList()
    ) = BookSummary(
        bookId = id,
        name = name,
        author = "作者",
        abstraction = "简介",
        category = category,
        tags = tags,
        serialCount = 10,
        isFinish = 1,
        wordNumber = 1000,
        score = "9.0",
        readCount = 100,
        coverUrl = "",
        colorDominate = "#333333",
        lastChapterTitle = "",
        lastChapterUpdateTime = 0L
    )

    @Test
    fun catalog_hasThreeGroupsAndUniqueIds() {
        assertEquals(3, CategoryCatalog.GROUPS.size)
        assertEquals(listOf("男生", "女生", "出版"), CategoryCatalog.GROUPS.map { it.name })
        val ids = CategoryCatalog.allCategories().map { it.id }
        assertEquals("分类 id 必须唯一", ids.size, ids.toSet().size)
        assertTrue("分类数量应足够撑起宫格", ids.size >= 18)
    }

    @Test
    fun totalCategoryCount_matchesFlattenedList() {
        assertEquals(CategoryCatalog.allCategories().size, CategoryCatalog.totalCategoryCount())
        assertTrue(CategoryCatalog.totalCategoryCount() in 18..40)
    }

    @Test
    fun findCategory_andGroup_work() {
        val first = CategoryCatalog.GROUPS.first().categories.first()
        assertEquals(first, CategoryCatalog.findCategory(first.id))
        assertEquals("男生", CategoryCatalog.findGroupOf(first.id)?.name)
        assertNull(CategoryCatalog.findCategory("not-exist"))
        assertNull(CategoryCatalog.findGroupOf("not-exist"))
        CategoryCatalog.allCategories().forEach { item ->
            assertNotNull("每个分类都应能找回所属分组", CategoryCatalog.findGroupOf(item.id))
            assertTrue(item.name.isNotBlank())
            assertTrue(item.bookCount > 0)
            assertTrue(item.keywords.isNotEmpty())
        }
    }

    @Test
    fun filterBooks_matchesCategoryOrTags() {
        val books = listOf(
            book("1", "山海旧闻", "悬疑·寻宝", listOf("悬疑", "寻宝")),
            book("2", "长夜灯火", "都市·现实", listOf("都市", "现实")),
            book("3", "青崖行记", "玄幻·东方", listOf("玄幻", "东方"))
        )
        val xuanyi = CategoryCatalog.findCategory("xuanyi")!!
        val matched = CategoryCatalog.filterBooks(books, xuanyi)
        assertEquals(1, matched.size)
        assertEquals("1", matched.first().bookId)

        val dushi = CategoryCatalog.findCategory("dushi")!!
        assertEquals(listOf("2"), CategoryCatalog.filterBooks(books, dushi).map { it.bookId })
    }

    @Test
    fun filterBooks_fallsBackToAllWhenNoMatch() {
        val books = listOf(book("1", "无关书", "未知分类", listOf("标签")))
        val item = CategoryCatalog.findCategory("xuanhuan")!!
        // mock 数据不足时不返回空列表（分类页仍可浏览），这是显式的产品兜底。
        assertEquals(books.size, CategoryCatalog.filterBooks(books, item).size)
        // 空书单仍然是空（不臆造）
        assertTrue(CategoryCatalog.filterBooks(emptyList(), item).isEmpty())
    }

    @Test
    fun bookCountLabel_formatsWan() {
        assertEquals("420本", CategoryCatalog.bookCountLabel(420))
        assertEquals("1.2万本", CategoryCatalog.bookCountLabel(12_000))
        assertEquals("3万本", CategoryCatalog.bookCountLabel(30_000))
        assertFalse(CategoryCatalog.bookCountLabel(0).isBlank())
    }

    // ---------------------------------------------------------------
    // task-26 / ACC-new-005：一级书数 / 二级列表同源
    // ---------------------------------------------------------------

    @Test
    fun visibleCount_matchesFilteredListSize() {
        val books = listOf(
            book("1", "青崖行记", "玄幻·东方", listOf("玄幻", "东方")),
            book("2", "长夜灯火", "都市·现实", listOf("都市")),
            book("3", "山海旧闻", "悬疑·寻宝", listOf("悬疑"))
        )
        val xuanhuan = CategoryCatalog.findCategory("xuanhuan")!!
        val filtered = CategoryCatalog.filterBooks(books, xuanhuan)
        // 一级书数与二级列表条数必须同源（复测缺陷：1.2万本 vs 实际 1 本）。
        assertEquals(filtered.size, CategoryCatalog.visibleCount(books, xuanhuan))
        assertEquals(1, CategoryCatalog.visibleCount(books, xuanhuan))
        // 书单未加载时才回退 mock 统计常量（宫格首帧）。
        assertEquals(xuanhuan.bookCount, CategoryCatalog.visibleCount(emptyList(), xuanhuan))
        // 每个分类的展示数与过滤结果一致，且不会出现 1.2万本 这类市场统计。
        CategoryCatalog.allCategories().forEach { item ->
            val count = CategoryCatalog.visibleCount(books, item)
            assertEquals(CategoryCatalog.filterBooks(books, item).size, count)
            assertTrue("分类 ${item.name} 计数应为实际条数", count <= books.size)
        }
    }
}
