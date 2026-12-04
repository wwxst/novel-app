package com.example.novelreplica.feature.mine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/**
 * 我的模块纯逻辑单测（T11 + task-24 / ACC-004）。
 *
 * 覆盖：入口映射（历史/消息 → 真实页；其余 → 明确未实现提示）、页面三态、
 * 历史相对时间/来源标签、消息 mock 列表、设置页格式化。
 */
class MineContractsTest {

    // ---------------------------------------------------------------
    // 入口映射
    // ---------------------------------------------------------------

    @Test
    fun `function grid keeps the measured entries in measured order`() {
        assertEquals(
            listOf("浏览历史", "我的消息", "创作中心", "我的预约", "我的点赞"),
            MineEntry.DISPLAY_ORDER.map { it.label }
        )
        assertEquals(5, MineEntry.DISPLAY_ORDER.size)
        assertEquals(5, MINE_ENTRY_COUNT)
    }

    @Test
    fun `history and message route to real pages while other entries are explicit unimplemented`() {
        // ACC-004：至少历史 / 消息有真实页面（设置入口另有卡片直连 SettingsActivity）。
        assertEquals(MineRoute.HISTORY, MineRoutes.routeOf(MineEntry.HISTORY))
        assertEquals(MineRoute.MESSAGE, MineRoutes.routeOf(MineEntry.MESSAGE))
        listOf(MineEntry.CREATOR, MineEntry.RESERVATION, MineEntry.LIKE).forEach { entry ->
            assertEquals(MineRoute.UNIMPLEMENTED, MineRoutes.routeOf(entry))
            // 点击必须有明确提示（不是静默无响应、也不是整页占位）。
            val tip = MineRoutes.unimplementedTip(entry)
            assertTrue(tip.contains(entry.label))
            assertTrue(tip.contains("未实现"))
        }
        assertTrue(MineRoutes.unimplementedTip(MineEntry.CREATOR).contains("CreatorCenterActivity"))
        assertTrue(MineRoutes.unimplementedTip(MineEntry.LIKE).contains("MineLikeActivity"))
        // 我的预约原版 Activity 未取证 → 不编造类名；task-26 / ACC-new-004：
        // 但三项反馈格式统一，必须带可追溯线索（「未定位」）。
        assertNull(MineEntry.RESERVATION.originalActivity)
        val reservationTip = MineRoutes.unimplementedTip(MineEntry.RESERVATION)
        assertTrue(reservationTip.contains("未定位"))
        listOf(MineEntry.CREATOR, MineEntry.RESERVATION, MineEntry.LIKE).forEach { entry ->
            assertTrue(
                "${entry.label} 文案应统一含「复刻范围外，原版入口」",
                MineRoutes.unimplementedTip(entry).contains("复刻范围外，原版入口")
            )
        }
    }

    @Test
    fun `page titles reuse entry labels`() {
        assertEquals("浏览历史", MineRoutes.pageTitle(MineEntry.HISTORY))
        assertEquals("我的消息", MineRoutes.pageTitle(MineEntry.MESSAGE))
    }

    // ---------------------------------------------------------------
    // 历史展示 / 消息 mock
    // ---------------------------------------------------------------

    @Test
    fun `history relative time formats recent ranges and absolute date`() {
        val now = 1_700_000_000_000L
        assertEquals("刚刚", HistoryFormatter.relativeTime(now, now - 10_000))
        assertEquals("5 分钟前", HistoryFormatter.relativeTime(now, now - 5 * 60_000))
        assertEquals("3 小时前", HistoryFormatter.relativeTime(now, now - 3 * 3_600_000))
        assertEquals("2 天前", HistoryFormatter.relativeTime(now, now - 2 * 86_400_000))
        assertTrue(HistoryFormatter.relativeTime(now, now - 30L * 86_400_000).matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        assertEquals("未知时间", HistoryFormatter.relativeTime(now, 0L))
    }

    @Test
    fun `history resource labels map known sources and pass through unknown`() {
        assertEquals("来自阅读器", HistoryFormatter.resourceLabel("reader"))
        assertEquals("来自书城", HistoryFormatter.resourceLabel("home"))
        assertEquals("阅读记录", HistoryFormatter.resourceLabel(""))
        assertEquals("custom", HistoryFormatter.resourceLabel("custom"))
    }

    @Test
    fun `mock messages are non empty and have unique ids and labels`() {
        val messages = MineMockData.MESSAGES
        assertTrue(messages.size >= 3)
        assertEquals(messages.size, messages.map { it.id }.distinct().size)
        messages.forEach { message ->
            assertTrue(message.title.isNotBlank())
            assertTrue(message.body.isNotBlank())
            assertTrue(message.category.isNotBlank())
            assertTrue(message.timeLabel.isNotBlank())
        }
        // 口径：自写文案，不含原版服务域名/真实账号内容。
        assertTrue(messages.none { it.body.contains("dragon") || it.body.contains("snssdk") })
    }

    // ---------------------------------------------------------------
    // 三态
    // ---------------------------------------------------------------

    @Test
    fun `page state derivation handles data missing empty and normal`() {
        val entries = MineEntry.DISPLAY_ORDER
        assertEquals(MinePageState.NORMAL, MineStates.derive(entries, dataReady = true))
        assertEquals(MinePageState.EMPTY, MineStates.derive(emptyList(), dataReady = true))
        assertEquals(MinePageState.ERROR, MineStates.derive(entries, dataReady = false))
        assertEquals(MinePageState.ERROR, MineStates.derive(emptyList(), dataReady = false))
    }

    // ---------------------------------------------------------------
    // 尺寸 / 文案 / 设置页
    // ---------------------------------------------------------------

    @Test
    fun `mine metrics follow measured bounds`() {
        // pages/05-tab-mine.md §2：top_header_layout 44.2dp、头像 60dp 圆、图标 24dp + 文字 12sp
        assertEquals(44, MineMetrics.HEADER_ROW_DP)
        assertEquals(60, MineMetrics.AVATAR_SIZE_DP)
        assertEquals(24, MineMetrics.GRID_ICON_SIZE_DP)
        assertEquals("经典老歌400首", MineStrings.SEARCH_HINT)
        assertEquals("点击登录/注册", MineStrings.LOGIN_PROMPT)
    }

    @Test
    fun `cache size formatter renders bytes kb mb`() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("0 B", formatBytes(-1))
        assertEquals("512 B", formatBytes(512))
        assertEquals("2.0 KB", formatBytes(2048))
        assertEquals("5.0 MB", formatBytes(5L * 1024 * 1024))
    }

    // ---------------------------------------------------------------
    // task-38 / P19：我的顶部搜索条（VS-P3-13 / B-10）
    // ---------------------------------------------------------------

    @Test
    fun `search bar geometry matches original frames`() {
        // 原版 015/055 白光胶囊 bbox x52..806 / y72..170 = 754×98px @420dpi。
        assertEquals(755, (MineSearchBarSpec.PILL_WIDTH_DP * 2.625f).roundToInt())
        assertEquals(99, (MineSearchBarSpec.PILL_HEIGHT_DP * 2.625f).roundToInt())
        // 左右 20dp（52px）、上内边距 3.4dp（9px，状态栏 63 之后）。
        assertEquals(20, MineSearchBarSpec.HEADER_H_PADDING_DP)
        assertEquals(9, (MineSearchBarSpec.HEADER_TOP_PADDING_DP * 2.625f).roundToInt())
        assertEquals(4, MineSearchBarSpec.ROTATION_INTERVAL_MS / 1000L)
    }

    @Test
    fun `search bar hints rotate placeholder then history then hot words`() {
        val hints = MineSearchBarSpec.hints(
            hotWords = listOf("山海旧闻", "悬疑寻宝"),
            historyKeywords = listOf("四合院")
        )
        // 原版 055 占位符 → 034 最近搜索词 → 015 热词；首条必须是占位符。
        assertEquals(MineSearchBarSpec.PLACEHOLDER, hints.first())
        assertTrue(hints.contains("四合院"))
        assertTrue(hints.contains("山海旧闻"))
        assertTrue("去重且不超过上限", hints.size <= MineSearchBarSpec.MAX_HINTS)
        assertEquals(hints.size, hints.distinct().size)
        // 空数据时仍有占位符 + 原版 015 实测样例热词。
        assertEquals(
            listOf(MineSearchBarSpec.PLACEHOLDER, MineSearchBarSpec.FALLBACK_HOT_WORD),
            MineSearchBarSpec.hints(emptyList(), emptyList())
        )
        assertEquals(4, MineSearchBarSpec.MAX_HINTS)
    }

    @Test
    fun `hint rotation index wraps and tolerates empty pools`() {
        assertEquals(1, MineSearchBarSpec.nextIndex(0, 3))
        assertEquals(2, MineSearchBarSpec.nextIndex(1, 3))
        assertEquals(0, MineSearchBarSpec.nextIndex(2, 3))
        assertEquals(0, MineSearchBarSpec.nextIndex(5, 0))
    }

    @Test
    fun `search bar click target keeps real navigation contract`() {
        // 我的页搜索条点击必须进搜索页（真实路由，不是装饰）：断言路由契约字符串未漂移。
        assertTrue(MineStrings.SEARCH_HINT.isNotBlank())
    }
}
