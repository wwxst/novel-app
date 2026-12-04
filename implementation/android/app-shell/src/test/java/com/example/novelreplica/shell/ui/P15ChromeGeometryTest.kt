package com.example.novelreplica.shell.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-34 / P15 首页顶部三段几何回归。
 *
 * 原版 010 UI 树：`app_bar=[0,63][1080,273]`（210px=80dp）、
 * `new_search_area=[0,63][1080,187]`、`book_mall_tab_layout=[0,174][1080,273]`（110px=41.9dp）。
 * 复刻 搜索行 38dp(100px) + 频道行 42dp(110px) = 210px，内容区顶 273px 与原版逐行对齐。
 */
class P15ChromeGeometryTest {

    @Test
    fun `search row plus channel row equals original 210px app bar`() {
        assertEquals(38, HomeChromeLayout.SEARCH_ROW_HEIGHT_DP)
        assertEquals(42, HomeChromeLayout.CHANNEL_ROW_HEIGHT_DP)
        // 100px + 110px = 210px（80dp），原版 app_bar 高度。
        assertEquals(80, HomeChromeLayout.SEARCH_ROW_HEIGHT_DP + HomeChromeLayout.CHANNEL_ROW_HEIGHT_DP)
    }

    @Test
    fun `search pill category entry geometry matches original 010 tree`() {
        // 原版：搜索胶囊 [32,63][854,163]（822×100px）、分类入口 [880,63][1048,162]（168×99px）。
        assertEquals(38, HomeChromeLayout.SEARCH_PILL_HEIGHT_DP)
        assertEquals(64, HomeChromeLayout.CATEGORY_ENTRY_WIDTH_DP)
        assertEquals(10, HomeChromeLayout.CATEGORY_GAP_DP)
        assertEquals(24, HomeChromeLayout.STATUS_BAR_HEIGHT_DP)
    }

    /**
     * task-43 / P24（P23-N-03）：「分类」胶囊在 1.30x 字号下不得把「22分类」压成两行。
     *
     * 口径：胶囊 = `WRAP_CONTENT` + `minimumWidth = 64dp`，宽度 = max(内容宽, 64dp)。
     * - 1.0x：label「22分类」12sp≈98px → 内容 155px < 168px → 仍 64dp（原版几何不变）；
     * - 1.30x：label≈127px → 内容 184px > 168px → 自适应加宽，标签保持单行。
     */
    @Test
    fun `category entry widens instead of wrapping at 1_30x`() {
        val density = 2.625f // 420dpi
        val baseLabelPx = 98f
        val scaledLabelPx = baseLabelPx * 1.3f
        assertEquals("1.0x 保持原版 64dp 胶囊", 168, HomeChromeLayout.categoryEntryPillWidthPx(density, baseLabelPx))
        val wide = HomeChromeLayout.categoryEntryPillWidthPx(density, scaledLabelPx)
        assertTrue("1.30x 胶囊必须加宽（不换行）", wide > 168)
        assertTrue("加宽幅度只需容纳标签", wide < 220)
        // 加宽后标签仍有完整可用宽度（图标 + 间距 + 标签 ≤ 胶囊宽），即不会折行。
        val needed = (HomeChromeLayout.CATEGORY_ICON_DP + HomeChromeLayout.CATEGORY_LABEL_GAP_DP) * density + scaledLabelPx
        assertTrue("标签可用宽度必须 ≥ 实测宽（$wide vs $needed）", wide >= needed - 1f)
    }
}
