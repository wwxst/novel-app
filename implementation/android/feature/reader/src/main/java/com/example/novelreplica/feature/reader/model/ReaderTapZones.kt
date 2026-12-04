package com.example.novelreplica.feature.reader.model

/**
 * 阅读器单击分区（task-24 / ACC-006）。
 *
 * 取舍（见 `ACCEPT-FIXES.md`）：原版实测「单击 = 呼出菜单」，**没有**左右点击翻页；
 * 但任务书 §2 明确要求「翻页（左右滑/点击）」，本次按**产品化增强**保留：
 * 左 28% = 上一页、右 28% = 下一页、中间 44% = 呼出/收起菜单（保留原版单击语义）。
 *
 * 纯函数便于单测（边界 0.28 / 0.72 的归属明确）。
 */
enum class ReaderTapZone {
    PREV_PAGE,
    TOGGLE_MENU,
    NEXT_PAGE
}

object ReaderTapZones {

    /** 左右翻页命中的屏宽比例（0.28 = 原 `ReaderPagerView.EDGE_TAP_FRACTION`）。 */
    const val EDGE_FRACTION: Float = 0.28f

    /** 屏幕横向比例 → 单击分区（越界值按夹紧处理，不崩溃）。 */
    fun zoneOf(fraction: Float): ReaderTapZone {
        val value = fraction.coerceIn(0f, 1f)
        return when {
            value < EDGE_FRACTION -> ReaderTapZone.PREV_PAGE
            value > 1f - EDGE_FRACTION -> ReaderTapZone.NEXT_PAGE
            else -> ReaderTapZone.TOGGLE_MENU
        }
    }
}
