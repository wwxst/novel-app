package com.example.novelreplica.feature.shelf

import com.example.novelreplica.core.model.BookshelfItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 书架筛选 chips 单测（task-28 / V-SHELF-03）。
 *
 * 原版 053 实测 chips 行：`全部 / 阅读 / 听书 / 短剧` + 右侧 `筛选 | 编辑`（y162–240px）。
 * 复刻此前整行缺失；本测试锁定「筛选真实生效」与头部尺寸常量，防止退化回纯装饰。
 */
class ShelfFilterTest {

    private fun item(id: String) = BookshelfItem(bookId = id, addType = 0, lastReadTime = 0L)

    private val books = listOf(item("a"), item("b"), item("c"))

    @Test
    fun `all and reading return the whole reading-domain shelf`() {
        assertEquals(books, ShelfFilterPolicy.apply(books, ShelfFilter.ALL))
        assertEquals(books, ShelfFilterPolicy.apply(books, ShelfFilter.READING))
    }

    @Test
    fun `audio and drama return empty because domains are out of scope`() {
        assertTrue(ShelfFilterPolicy.apply(books, ShelfFilter.AUDIO).isEmpty())
        assertTrue(ShelfFilterPolicy.apply(books, ShelfFilter.DRAMA).isEmpty())
        // 空态文案必须说明原因，不能让用户误以为书架被清空。
        assertTrue(ShelfFilterPolicy.emptyHint(ShelfFilter.AUDIO).contains("听书"))
        assertTrue(ShelfFilterPolicy.emptyHint(ShelfFilter.DRAMA).contains("短剧"))
        assertEquals(ShelfStrings.EMPTY_HINT, ShelfFilterPolicy.emptyHint(ShelfFilter.ALL))
    }

    @Test
    fun `chips keep measured order and labels`() {
        assertEquals(
            listOf("全部", "阅读", "听书", "短剧"),
            ShelfFilter.DISPLAY_ORDER.map { it.label }
        )
        assertEquals(ShelfFilter.ALL, ShelfFilter.DISPLAY_ORDER.first())
    }

    @Test
    fun `header and chip sizes follow measured 053 values`() {
        // 原版 053：标题行 ink y79–132px、chips y162–240px（≈30dp）、网格 y≈264px。
        assertEquals(79, ShelfMetrics.HEADER_HEIGHT_NORMAL_DP)
        assertEquals(30, ShelfMetrics.HEADER_TITLE_ROW_DP)
        assertEquals(49, ShelfMetrics.HEADER_CHIPS_ROW_DP)
        assertEquals(30, ShelfMetrics.CHIP_HEIGHT_DP)
        // 头部两行之和必须等于常规 header 高度（防止 chips 行被裁掉）。
        assertEquals(
            ShelfMetrics.HEADER_HEIGHT_NORMAL_DP,
            ShelfMetrics.HEADER_TITLE_ROW_DP + ShelfMetrics.HEADER_CHIPS_ROW_DP
        )
        assertNotEquals(ShelfMetrics.HEADER_HEIGHT_NORMAL_DP, ShelfMetrics.HEADER_HEIGHT_EDIT_DP)
    }
}
