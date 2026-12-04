package com.example.novelreplica.feature.reader.model

/**
 * 翻页模式（5 档，UI 顺序与存储值严格照抄实测）。
 *
 * 依据 `reader-spec.md §4.4` / `reader-mechanics.md §3.4`：
 * 存储键 `reader_lib_page_turn_mode`，默认 **2（覆盖）**，合法区间 1..5。
 */
enum class ReaderPageTurnMode(val id: Int, val label: String) {
    /** 1 仿真：书页卷曲（复刻首版为折角 + 阴影近似，参数集中在本模块）。 */
    CURL(1, "仿真"),

    /** 2 覆盖：新页从右向左盖在旧页上（默认）。 */
    COVER(2, "覆盖"),

    /** 3 平移：两页同速平移。 */
    SLIDE(3, "平移"),

    /** 4 上下：垂直方向滚动翻页。 */
    VERTICAL(4, "上下"),

    /** 5 无动画：直接切页。 */
    NONE(5, "无动画");

    companion object {
        val DEFAULT: ReaderPageTurnMode = COVER

        /** UI 顺序（按存储值 1..5）。 */
        val UI_ORDER: List<ReaderPageTurnMode> = entries.sortedBy { it.id }

        /** 存储值 → 模式；非法值回退默认（原版 `q16/o.g(I)` 校验 + 默认 2 语义）。 */
        fun fromId(id: Int): ReaderPageTurnMode = entries.firstOrNull { it.id == id } ?: DEFAULT

        fun isValid(modeId: Int): Boolean = entries.any { it.id == modeId }
    }
}
