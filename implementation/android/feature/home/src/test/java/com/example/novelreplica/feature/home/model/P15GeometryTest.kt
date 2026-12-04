package com.example.novelreplica.feature.home.model

import com.example.novelreplica.feature.home.RankFullActivity
import com.example.novelreplica.feature.home.ui.HomeCoverView
import com.example.novelreplica.feature.home.ui.RankCardView
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * task-34 / P15 首页/完整榜单几何回归（纯常量断言，可 JVM 单测）。
 *
 * 数值来源：原版 010/031 UI 树 + 1080×2400@420dpi 截图实测（见
 * `implementation/android/VISUAL-P15.md` §2）。这些常量被 View 直接使用，
 * 改错会让首页榜单卡/爆款 feed/榜单行整体错位 10–60px，故用测试锁死。
 */
class P15GeometryTest {

    @Test
    fun `home rank card geometry matches original 010 tree`() {
        // 原版 010：卡片白底 y284–1334 = 1050px = 400dp；4 行行高 173px、行距 32–46px。
        assertEquals(400, RankCardView.CARD_HEIGHT_DP)
        assertEquals(312, RankCardView.PAGER_HEIGHT_DP)
        assertEquals(16, RankCardView.ROW_GAP_DP)
        // 原版：左列 [73,433][541,606]（列宽 468px=178.3dp）、右列从 x593 起（列距 52px=20dp）。
        assertEquals(178, RankCardView.COLUMN_WIDTH_DP)
        assertEquals(20, RankCardView.COLUMN_GAP_DP)
        // 原版右列在卡片内被裁切（书名到 x1038、卡右缘 1049），不再留「窥视下一页」白边。
        assertEquals(0, RankCardView.PEEK_DP)
    }

    @Test
    fun `cover ratio is 1_40 as measured on 010 031 053`() {
        // 010 爆款卡 498×697 / 031 榜单行 116×163 / 053 书架 284×398。
        assertEquals(1.4f, HomeCoverView.COVER_HEIGHT_RATIO, 0.0001f)
    }

    @Test
    fun `rank full page geometry matches original 031 tree`() {
        // 分类 Tab：原版 小说 [42,441][136,507] → 出版 [189,...] 起点间距 147px（间隙 53px=20dp）。
        assertEquals(20, RankFullActivity.CATEGORY_ITEM_GAP_DP)
        // 侧栏 11 项 ink 首行 610/741/872… → pitch 131px = 50dp；首项容器顶 560 = body 539 + 8dp。
        assertEquals(50, RankFullActivity.SIDEBAR_ITEM_HEIGHT_DP)
        assertEquals(8, RankFullActivity.SIDEBAR_TOP_PADDING_DP)
        // 列表首行 [210,592][1080,818]：body 539 + 53px（20dp）顶部空隙，行高 226px = 86dp。
        assertEquals(20, RankFullActivity.LIST_TOP_PADDING_DP)
        assertEquals(86, RankFullActivity.ROW_HEIGHT_DP)
    }
}
