package com.example.novelreplica.feature.shelf

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.BookshelfItem
import com.example.novelreplica.core.model.ReadingHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/**
 * 书架模块纯逻辑单测（T10 验收：多选状态机 / 删除逻辑 / 三态 / 视觉常量）。
 *
 * 纯 JVM，不依赖 Android；删除确认文案断言来自 `interaction-matrix.md §2.3` 实测。
 */
class ShelfContractsTest {

    private fun item(id: String) = BookshelfItem(bookId = id, addType = 0, lastReadTime = 0L)

    // ---------------------------------------------------------------
    // 多选状态机
    // ---------------------------------------------------------------

    @Test
    fun `long press enters edit mode and selects the pressed book`() {
        val state = ShelfSelectionState()
        assertFalse(state.active)

        state.enter(initialId = "book-1")
        assertTrue(state.active)
        assertEquals(1, state.count)
        assertEquals(listOf("book-1"), state.selectedIds)
    }

    @Test
    fun `toggle adds and removes books only while active`() {
        val state = ShelfSelectionState()
        state.toggle("book-1")
        assertEquals(0, state.count) // 未进入编辑态，点击不切换

        state.enter()
        state.toggle("book-1")
        state.toggle("book-2")
        assertEquals(2, state.count)
        state.toggle("book-1")
        assertEquals(listOf("book-2"), state.selectedIds)
    }

    @Test
    fun `select all toggles label between 全选 and 取消全选`() {
        val state = ShelfSelectionState()
        val all = listOf("a", "b", "c")
        state.enter("a")

        assertEquals(ShelfStrings.SELECT_ALL, state.selectAllLabel(all))
        state.selectAll(all)
        assertTrue(state.isAllSelected(all))
        assertEquals(3, state.count)
        assertEquals(ShelfStrings.CANCEL_SELECT_ALL, state.selectAllLabel(all))

        state.clearSelection()
        assertEquals(ShelfStrings.SELECT_ALL, state.selectAllLabel(all))
        // 空列表不应被判定为"全选"（否则按钮文案会变成取消全选）
        assertFalse(state.isAllSelected(emptyList()))
    }

    @Test
    fun `exit clears selection and deactivates edit mode`() {
        val state = ShelfSelectionState()
        state.enter("a")
        state.toggle("b")
        state.exit()
        assertFalse(state.active)
        assertEquals(0, state.count)
        assertEquals(emptyList<String>(), state.selectedIds)
    }

    // ---------------------------------------------------------------
    // 删除 / 加入计划
    // ---------------------------------------------------------------

    @Test
    fun `deletion plan removes selected ids and keeps original order`() {
        val all = listOf("a", "b", "c", "d")
        val plan = ShelfBatchOps.deletionPlan(listOf("c", "a"), all)
        assertEquals(listOf("a", "c"), plan.removeIds)
        assertEquals(listOf("b", "d"), plan.remainingIds)
        assertFalse(plan.isEmpty)
    }

    @Test
    fun `deletion plan ignores unknown ids and empty selection stays no-op`() {
        val all = listOf("a", "b")
        val unknown = ShelfBatchOps.deletionPlan(listOf("zzz"), all)
        assertTrue(unknown.isEmpty)
        assertEquals(listOf("a", "b"), unknown.remainingIds)

        val empty = ShelfBatchOps.deletionPlan(emptyList(), all)
        assertTrue(empty.isEmpty)
        assertEquals(all, empty.remainingIds)
    }

    @Test
    fun `add plan filters books already on shelf`() {
        val selected = listOf("a", "b", "c")
        assertEquals(emptyList<String>(), ShelfBatchOps.addPlan(selected, listOf("a", "b", "c")))
        assertEquals(listOf("c"), ShelfBatchOps.addPlan(selected, listOf("a", "b")))
        // 重复选择不产生重复写库
        assertEquals(listOf("a"), ShelfBatchOps.addPlan(listOf("a", "a"), emptyList()))
    }

    // ---------------------------------------------------------------
    // 三态 / 视觉常量 / 文案
    // ---------------------------------------------------------------

    @Test
    fun `page state derivation prioritizes error then empty then content`() {
        val books = listOf(item("a"))
        assertEquals(ShelfPageState.LOADING, ShelfStates.derive(emptyList(), loading = true, hasError = false))
        assertEquals(ShelfPageState.EMPTY, ShelfStates.derive(emptyList(), loading = false, hasError = false))
        assertEquals(ShelfPageState.CONTENT, ShelfStates.derive(books, loading = true, hasError = false))
        assertEquals(ShelfPageState.ERROR, ShelfStates.derive(books, loading = true, hasError = true))
        assertEquals(ShelfPageState.ERROR, ShelfStates.derive(emptyList(), loading = false, hasError = true))
    }

    @Test
    fun `grid keeps 3 columns 2 by 3 cover and measured header heights`() {
        assertEquals(3, ShelfMetrics.GRID_COLUMNS)
        assertEquals(1.4f, ShelfMetrics.COVER_HEIGHT_RATIO, 0.0001f)
        // task-28 / V-SHELF-03：常规 header 由「标题行 40dp + 筛选 chips 行 36dp」组成 = 76dp
        // （原版 053 实测：标题 ink y79–132px、chips y162–240px、网格 y≈264px）。
        // 编辑态 header 205px ÷ 2.625 ≈ 78.1dp 不变（interaction-matrix §2.2）。
        assertEquals(79, ShelfMetrics.HEADER_HEIGHT_NORMAL_DP)
        assertEquals(78, ShelfMetrics.HEADER_HEIGHT_EDIT_DP)
        assertEquals(24, ShelfMetrics.CHECK_SIZE_DP)
    }

    @Test
    fun `delete dialog keeps the measured original wording`() {
        // 原版实测文案（原版缺陷：书架删除却问浏览历史），必须原样保留。
        // task-26 / ACC-new-003 已复核：该 P3 是原版缺陷（非复刻回归），按任务要求保留原文 + 注释，
        // 不改写成「确定删除所选书籍吗？」；见 FINAL-FIXES.md §P3。
        assertEquals("确定删除浏览历史吗？", ShelfStrings.DELETE_CONFIRM_TITLE)
        assertEquals("书架暂无书籍", ShelfStrings.EMPTY_HINT)
        assertEquals("去书城找书", ShelfStrings.GO_BOOKSTORE)
        assertEquals("已选择 1 个", ShelfStrings.selectedCount(1))
    }

    @Test
    fun `progress label formats unread reading and finished`() {
        assertEquals("未读", ShelfStrings.progressLabel(null))
        assertEquals("未读", ShelfStrings.progressLabel(0f))
        assertEquals("已读 42%", ShelfStrings.progressLabel(0.42f))
        assertEquals("已读完", ShelfStrings.progressLabel(1f))
    }

    // ---------------------------------------------------------------
    // task-38 / P19：子 Tab、登录条、今日已读（原版 014/053/054 实测）
    // ---------------------------------------------------------------

    @Test
    fun `sub tabs keep original order and labels`() {
        assertEquals(
            listOf("书架", "历史", "收藏", "圈子"),
            ShelfTab.DISPLAY_ORDER.map { it.label }
        )
    }

    @Test
    fun `login bar and today read only appear on the shelf sub tab`() {
        assertTrue(ShelfTabPolicy.showsLoginBar(ShelfTab.SHELF))
        assertTrue(ShelfTabPolicy.showsTodayRead(ShelfTab.SHELF))
        listOf(ShelfTab.HISTORY, ShelfTab.FAVORITE, ShelfTab.CIRCLE).forEach { tab ->
            assertFalse("$tab 不显示登录条", ShelfTabPolicy.showsLoginBar(tab))
            assertFalse("$tab 不显示今日已读", ShelfTabPolicy.showsTodayRead(tab))
        }
    }

    @Test
    fun `filter chips row follows measured frames`() {
        // 053（历史选中）实测仍有 chips 行；收藏/圈子未采集 → 不显示。
        assertTrue(ShelfTabPolicy.showsFilters(ShelfTab.SHELF))
        assertTrue(ShelfTabPolicy.showsFilters(ShelfTab.HISTORY))
        assertFalse(ShelfTabPolicy.showsFilters(ShelfTab.FAVORITE))
        assertFalse(ShelfTabPolicy.showsFilters(ShelfTab.CIRCLE))
        // header 高度随 chips 行显隐变化，编辑态恒 78dp。
        assertEquals(ShelfMetrics.HEADER_HEIGHT_NORMAL_DP, ShelfTabPolicy.headerHeightDp(ShelfTab.SHELF, false))
        assertEquals(ShelfMetrics.HEADER_TITLE_ROW_DP, ShelfTabPolicy.headerHeightDp(ShelfTab.CIRCLE, false))
        assertEquals(ShelfMetrics.HEADER_HEIGHT_EDIT_DP, ShelfTabPolicy.headerHeightDp(ShelfTab.SHELF, true))
    }

    @Test
    fun `today read label matches original wording`() {
        assertEquals("今日已读0分钟", ShelfTabPolicy.todayReadLabel(0))
        assertEquals("今日已读3分钟", ShelfTabPolicy.todayReadLabel(3))
        assertEquals("今日已读0分钟", ShelfTabPolicy.todayReadLabel(-5))
    }

    @Test
    fun `login placeholder explicitly states account system is out of scope`() {
        // 不假按钮：弹窗必须写明「未复刻 / 范围外」，且不能出现「登录成功」等虚假承诺。
        assertTrue(ShelfStrings.LOGIN_DIALOG_TITLE.contains("未复刻"))
        assertTrue(ShelfStrings.LOGIN_DIALOG_MESSAGE.contains("D-05"))
        assertTrue(ShelfStrings.LOGIN_DIALOG_MESSAGE.contains("本机"))
        assertFalse(ShelfStrings.LOGIN_DIALOG_MESSAGE.contains("登录成功"))
        assertEquals("登录即可永久保存书架和浏览历史", ShelfStrings.LOGIN_BAR_TEXT)
        assertEquals("去登录", ShelfStrings.LOGIN_ACTION)
    }

    @Test
    fun `circle sub tab explains scope instead of faking content`() {
        assertTrue(ShelfStrings.CIRCLE_NOTICE.contains("D-03"))
        assertTrue(ShelfStrings.CIRCLE_NOTICE.contains("范围外"))
        assertFalse(ShelfStrings.CIRCLE_NOTICE.contains("评论"))
        assertEquals(ShelfStrings.CIRCLE_NOTICE, ShelfTabPolicy.emptyHint(ShelfTab.CIRCLE, ShelfFilter.ALL))
        assertEquals(ShelfStrings.HISTORY_EMPTY_HINT, ShelfTabPolicy.emptyHint(ShelfTab.HISTORY, ShelfFilter.ALL))
        assertEquals(ShelfStrings.FAVORITE_EMPTY_HINT, ShelfTabPolicy.emptyHint(ShelfTab.FAVORITE, ShelfFilter.ALL))
    }

    @Test
    fun `error copy is a complete sentence shared with ACC-010 wording`() {
        assertEquals("书架加载失败，请点击重试", ShelfStrings.ERROR_HINT_FULL)
        assertTrue("重试按钮存在且文案完整", ShelfStrings.RETRY.isNotBlank())
    }

    @Test
    fun `history projection keeps order and falls back to measured fields`() {
        val history = listOf(
            ReadingHistory(
                bookId = "b2",
                bookName = "长夜灯火",
                authorName = "作者乙",
                coverUrl = "",
                resource = "home",
                readTime = 200L
            ),
            ReadingHistory(
                bookId = "b1",
                bookName = "山海旧闻",
                authorName = "作者甲",
                coverUrl = "",
                resource = "shelf",
                readTime = 100L
            )
        )
        val projected = ShelfTabItems.fromHistory(history, emptyMap())
        assertEquals(listOf("b2", "b1"), projected.map { it.bookId })
        assertEquals("长夜灯火", projected.first().book?.name)
        assertEquals("作者乙", projected.first().book?.author)
        assertEquals(200L, projected.first().lastReadTime)
        assertTrue(projected.first().book?.colorDominate.orEmpty().startsWith("#"))
        // 同一本书兜底色稳定（不同次渲染一致）。
        assertEquals(
            ShelfTabItems.fallbackCoverColor("b2"),
            ShelfTabItems.fromHistory(history.take(1), emptyMap()).first().book?.colorDominate
        )
    }

    @Test
    fun `history projection prefers cached book projection`() {
        val cached = BookSummary(
            bookId = "b1",
            name = "缓存书名",
            author = "缓存作者",
            abstraction = "",
            category = "",
            serialCount = 10,
            isFinish = 0,
            wordNumber = 1000L,
            score = "9.0",
            readCount = 10L,
            coverUrl = "",
            colorDominate = "#112233",
            lastChapterTitle = "",
            lastChapterUpdateTime = 0L
        )
        val projected = ShelfTabItems.fromHistory(
            listOf(ReadingHistory("b1", "历史书名", "历史作者", "", readTime = 1L)),
            mapOf("b1" to cached)
        )
        assertEquals("缓存书名", projected.first().book?.name)
        assertEquals("#112233", projected.first().book?.colorDominate)
    }

    @Test
    fun `favorites projection keeps follow order and labels uncached books honestly`() {
        val ids = linkedSetOf("b1", "b2")
        val projected = ShelfTabItems.fromFavorites(ids, emptyMap())
        assertEquals(listOf("b1", "b2"), projected.map { it.bookId })
        // 未缓存不编造书名：明示「书籍未缓存」并保留 id 后 4 位线索。
        assertTrue(projected.first().book?.name.orEmpty().contains("书籍未缓存"))
        assertTrue(projected.first().book?.name.orEmpty().contains("b1"))
    }
}

/**
 * task-40 / P21 回归：书架 header 图标/子 Tab 间距（B-08 / VS-P3-10 收口）
 * 与空态几何（B-09 / VS-P3-11）。
 *
 * 证据：原版 014 UI 树 `research/runtime/ui-014-tab-bookshelf.tree.txt`
 * （子 Tab bbox / iv_bookshelf_search / iv_bookshelf_more）；
 * 原版 014 帧空态 `pages/04-tab-bookshelf.md §2`（文字 y639、按钮 [244,733] 等）。
 */
class ShelfP21GeometryTest {

    private val density = 2.625f

    @Test
    fun `sub tab spacing matches original 014 pitch`() {
        assertEquals("起点 16dp = 原版 x42", 16, ShelfHeaderSpec.TAB_START_PADDING_DP)
        assertEquals("间隔 16dp = 原版 42px", 16, ShelfHeaderSpec.TAB_GAP_DP)
        assertEquals(
            "原版 4 个起点 42/178/304/430",
            listOf(42, 178, 304, 430),
            ShelfHeaderSpec.TAB_LEFT_PX
        )
        // 原版每个文本后固定 42px 间隔：书架 94 宽 → 42+94+42=178；其余 84 宽 → +126。
        assertEquals(136, ShelfHeaderSpec.TAB_LEFT_PX[1] - ShelfHeaderSpec.TAB_LEFT_PX[0])
        for (i in 2 until ShelfHeaderSpec.TAB_LEFT_PX.size) {
            assertEquals(
                "历史/收藏/圈子相邻起点差必须是 126px（84 宽 + 42 间隔）",
                126,
                ShelfHeaderSpec.TAB_LEFT_PX[i] - ShelfHeaderSpec.TAB_LEFT_PX[i - 1]
            )
        }
        assertEquals(178, ShelfHeaderSpec.nextTabLeftPx(42, 94, 42))
        assertEquals(304, ShelfHeaderSpec.nextTabLeftPx(178, 84, 42))
        assertEquals(430, ShelfHeaderSpec.nextTabLeftPx(304, 84, 42))
        // 16dp 在 420dpi 下 = 42px。
        assertEquals(42, (ShelfHeaderSpec.TAB_START_PADDING_DP * density).toInt())
    }

    @Test
    fun `header icons match original 014 bounds`() {
        assertEquals("图标 24dp = 原版 63px 槽", 24, ShelfHeaderSpec.ICON_SIZE_DP)
        assertEquals("图标间距 8dp = 原版 21px", 8, ShelfHeaderSpec.ICON_GAP_DP)
        assertEquals("⋮ 右缘距屏 20dp = 原版 53px", 20, ShelfHeaderSpec.ICON_RIGHT_MARGIN_DP)
        // 原版子 Tab 文本 ink 中心 y100，图标 ink 中心 y107.5（014 帧实测）→ 图标下沉 1.5dp。
        assertEquals(1.5f, ShelfHeaderSpec.ICON_TOP_OFFSET_DP, 0.01f)
        // 1080 − 53 − 63×2 − 21 = 880（原版搜索图标左缘）。
        assertEquals(880, ShelfHeaderSpec.iconLeftPx(1080, 63, 21, 53))
        assertEquals(ShelfHeaderSpec.SEARCH_ICON_LEFT_PX, 880)
        // 搜索 880+63 = 943 → +21 = 964（原版 ⋮ 左缘）。
        assertEquals(ShelfHeaderSpec.MORE_ICON_LEFT_PX, 880 + 63 + 21)
        // ⋮ 墨迹中心 1015.5 在槽 [964,1027] 内的比例。
        assertEquals(0.817f, ShelfHeaderSpec.MORE_DOTS_CENTER_X_FRACTION, 0.002f)
        assertEquals(47f / 63f, ShelfHeaderSpec.SEARCH_GLYPH_SIZE_FRACTION, 0.002f)
        // 点击行为：图标替换的是原来的「搜索 / 筛选∨」文字（字符串仍在，供无障碍/菜单用）。
        assertEquals("搜索", ShelfStrings.SEARCH)
        assertEquals("书架更多", ShelfStrings.MORE_MENU_TITLE)
        assertEquals("编辑（多选）", ShelfStrings.MORE_MENU_EDIT)
    }

    @Test
    fun `empty state matches original 014 geometry`() {
        assertEquals("浅灰按钮宽 102dp = 原版帧 268px", 102, ShelfEmptySpec.BUTTON_WIDTH_DP)
        assertEquals("橙按钮宽 107dp = 原版帧 281px（P23-N-04）", 107, ShelfEmptySpec.ORANGE_BUTTON_WIDTH_DP)
        assertEquals("按钮高 36dp = 原版 95px", 36, ShelfEmptySpec.BUTTON_HEIGHT_DP)
        assertEquals("按钮间距 16dp = 原版帧 42px", 16, ShelfEmptySpec.BUTTON_GAP_DP)
        // 原版帧：灰 244–511(268) + 间距 42 + 橙 554–834(281) = 591px，居中 → 起点 244px。
        val gray = (ShelfEmptySpec.BUTTON_WIDTH_DP * density).roundToInt()
        val orange = (ShelfEmptySpec.ORANGE_BUTTON_WIDTH_DP * density).roundToInt()
        val gap = (ShelfEmptySpec.BUTTON_GAP_DP * density).roundToInt()
        assertEquals(268, gray)
        assertEquals(281, orange)
        assertEquals(42, gap)
        assertEquals(244, (1080 - (gray + gap + orange)) / 2)
        assertEquals("橙按钮左缘 = 244+268+42 = 原版 554", 554, 244 + gray + gap)
        assertEquals("橙按钮右缘 - 1 = 原版 834", 834, 244 + gray + gap + orange - 1)
        assertEquals(95, (ShelfEmptySpec.BUTTON_HEIGHT_DP * density).roundToInt())
        // 空态两枚按钮：去书城（真实跳转）+ 从本机导入（明确 D-10 边界，不伪装可用）。
        assertEquals("从本机导入", ShelfStrings.IMPORT_LOCAL)
        assertTrue(ShelfStrings.IMPORT_LOCAL_UNIMPLEMENTED.contains("D-10"))
    }
}
