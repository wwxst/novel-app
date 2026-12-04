package com.example.novelreplica.feature.search

/**
 * 搜索入口页「双列热榜」布局规格（task-29 / P11，原版 017 逐像素实测）。
 *
 * 口径：原版参考帧 1080×2400 @420dpi（`research/screenshots/original/017-search-entry/screen.png`，
 * sha256 `04f22d39…c044d3`）；px→dp 统一 /2.625，取整到 dp。所有数值都是**截图实测**，
 * 不是凭感觉估的，取整误差 ≤1dp（见 `comparison/measurements/p11-v4-search.txt`）。
 *
 * 实测要点（详见 `implementation/android/SEARCH-FIX.md §1`）：
 * 1. 页面左右外边距 42px=16dp；左榜卡 x 42–623（宽 582px=**222dp**），列间距 22px=8dp；
 *    右榜卡 x 645 起、宽 **257dp**（674px）→ 两列合计 487dp > 内容区 379dp，
 *    因此右列在屏幕右缘**被裁切**（原版即如此：右列标题/文案在 x=1080 处截断）。
 * 2. 榜单卡圆角 20px=8dp；左卡底 `#FFF8F5`、右卡底 `#F8F6FB`（页边仍纯白 `#FFFFFF`）。
 * 3. 左榜 13 条、行距 143px=54.5dp；右榜 8 条、行距 234px=89dp（封面 116×173px=44×66dp，2:3）。
 * 4. 两列底部都有「查看更多 ›」（12sp `#999`），本轮实现为**真实展开**（本地 mock 条目多于首屏）。
 */
object SearchEntryLayout {

    /** 参考帧逻辑宽度（1080px / 2.625）。 */
    const val SCREEN_WIDTH_DP: Int = 411

    // ---- 顶部单行热词条（017 实测：header 下 y183–300 的单行热词，区域高 117px≈44dp）----
    const val STRIP_HEIGHT_DP: Int = 44
    const val STRIP_START_PADDING_DP: Int = 14
    const val STRIP_ITEM_SPACING_DP: Int = 22
    const val STRIP_TEXT_SP: Int = 14

    // ---- 双列榜卡 ----
    const val COLUMNS_START_PADDING_DP: Int = 16
    const val COLUMN_GAP_DP: Int = 8
    const val LEFT_CARD_WIDTH_DP: Int = 222
    const val RIGHT_CARD_WIDTH_DP: Int = 257
    const val CARD_RADIUS_DP: Int = 8
    const val CARD_PADDING_H_DP: Int = 12
    const val CARD_PADDING_TOP_DP: Int = 20
    const val TITLE_MARGIN_BOTTOM_DP: Int = 9
    const val TITLE_SP: Int = 16

    // ---- 左榜（热搜榜）行 ----
    const val RANK_NUMBER_WIDTH_DP: Int = 22
    /** 左榜行上下内边距：实测行距 143px=54.5dp，扣掉两行文本后上下各约 8dp。 */
    const val HOT_ITEM_PADDING_TOP_DP: Int = 8
    const val HOT_ITEM_PADDING_BOTTOM_DP: Int = 8
    const val HOT_ITEM_PADDING_V_DP: Int = 8
    const val HOT_ITEM_PITCH_DP: Int = 54
    const val HOT_WORD_SP: Int = 14
    const val HOT_HEAT_SP: Int = 12
    const val HOT_TAG_SP: Int = 10
    const val HOT_TAG_RADIUS_DP: Int = 4
    const val HOT_WORD_MAX_WIDTH_DP: Int = 138
    const val HOT_VISIBLE_COUNT: Int = 13

    // ---- 右榜（漫剧榜）行 ----
    /** 右榜行上下内边距（非对称）：封面顶 459px、行距 234px，下方留白比上方多约 7dp。 */
    const val DRAMA_ITEM_PADDING_TOP_DP: Int = 8
    const val DRAMA_ITEM_PADDING_BOTTOM_DP: Int = 15
    const val DRAMA_ITEM_PADDING_V_DP: Int = 11
    const val DRAMA_ITEM_PITCH_DP: Int = 89
    const val DRAMA_COVER_WIDTH_DP: Int = 44
    const val DRAMA_COVER_HEIGHT_DP: Int = 66
    const val DRAMA_COVER_RADIUS_DP: Int = 8
    const val DRAMA_TITLE_SP: Int = 16
    const val DRAMA_META_SP: Int = 12
    const val DRAMA_TEXT_GAP_DP: Int = 10
    const val DRAMA_VISIBLE_COUNT: Int = 8

    // ---- 底部「查看更多」 ----
    const val FOOTER_SP: Int = 12
    const val FOOTER_HEIGHT_DP: Int = 20
    const val FOOTER_MARGIN_TOP_DP: Int = 3
    const val FOOTER_PADDING_BOTTOM_DP: Int = 16

    /** 左列首屏可见条数。 */
    fun visibleHotCount(total: Int): Int = total.coerceIn(0, HOT_VISIBLE_COUNT)

    /** 右列首屏可见条数。 */
    fun visibleDramaCount(total: Int): Int = total.coerceIn(0, DRAMA_VISIBLE_COUNT)

    /** 右列在屏幕内可见宽度（dp）：411 − 16 − 222 − 8 = 165dp ≈ 原版实测 435px/2.625=165.7dp。 */
    fun visibleRightColumnWidthDp(): Int =
        SCREEN_WIDTH_DP - COLUMNS_START_PADDING_DP - LEFT_CARD_WIDTH_DP - COLUMN_GAP_DP

    /** 双列合计溢出屏幕的宽度（dp）＞0 即「异形双列」按原版被裁切，不是布局 bug。 */
    fun columnsOverflowDp(): Int =
        COLUMNS_START_PADDING_DP + LEFT_CARD_WIDTH_DP + COLUMN_GAP_DP + RIGHT_CARD_WIDTH_DP - SCREEN_WIDTH_DP

    /** 左列 13 条内容高度（dp，不含标题）＝13×54.5，与原版 13×143px 对齐。 */
    fun hotItemsHeightDp(count: Int): Float = visibleHotCount(count) * 54.5f

    /** 右列 8 条内容高度（dp，不含标题）＝8×89，与原版 8×234px 对齐。 */
    fun dramaItemsHeightDp(count: Int): Float = visibleDramaCount(count) * 89f
}

/**
 * 入口页可点击目标 → 行为（纯逻辑，JVM 单测覆盖：热词 / 漫剧 / 查看更多 都不是假按钮）。
 *
 * - 热词（单行条、热搜榜行、空态热词）→ [SearchEntryAction.Search]，真实发起搜索；
 * - 漫剧榜条目 → 用剧名真实发起搜索（复刻无漫剧播放域，属 `feature-map.md` 范围裁剪；
 *   原版点漫剧进播放页，复刻以「搜索同名 mock 书」作为可验证的真实行为，不造假按钮）；
 * - 底部「查看更多 ›」→ 在本地 mock 条目内展开（[SearchEntryAction.ExpandHotRank] /
 *   [SearchEntryAction.ExpandDramaRank]），全部展开后 footer 隐藏（无空动作）。
 */
sealed interface SearchEntryAction {
    data class Search(val keyword: String) : SearchEntryAction
    data object ExpandHotRank : SearchEntryAction
    data object ExpandDramaRank : SearchEntryAction
}

object SearchEntryClicks {

    fun onHotWord(word: String): SearchEntryAction = SearchEntryAction.Search(word.trim())

    fun onStripWord(word: String): SearchEntryAction = SearchEntryAction.Search(word.trim())

    fun onDramaItem(item: DramaRankItem): SearchEntryAction = SearchEntryAction.Search(item.title.trim())

    /** 左列 footer：已展开或没有更多条目时返回 null（footer 应隐藏）；否则展开。 */
    fun onHotFooter(expanded: Boolean, total: Int): SearchEntryAction? =
        if (expanded || total <= SearchEntryLayout.HOT_VISIBLE_COUNT) null else SearchEntryAction.ExpandHotRank

    /** 右列 footer：同上。 */
    fun onDramaFooter(expanded: Boolean, total: Int): SearchEntryAction? =
        if (expanded || total <= SearchEntryLayout.DRAMA_VISIBLE_COUNT) null else SearchEntryAction.ExpandDramaRank
}
