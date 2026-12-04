package com.example.novelreplica.feature.reader.model

import com.example.novelreplica.core.model.ChapterMeta

/** 目录面板的三个 Tab（`reader-spec.md §5`：详情 / 目录 / 笔记，默认选中「目录」）。 */
enum class CatalogTab(val label: String) {
    DETAIL("详情"),
    CATALOG("目录"),
    NOTES("笔记")
}

/**
 * 目录面板显示选项（task-23 / VS-P1-04：「精简」「倒序」两个工具按钮的真实行为）。
 *
 * 原版「精简」= 只显示部分章节（约每 N 章一条线索），「倒序」= 列表从后往前。
 * 原始实测只给了按钮位置（`title_tv_mode` / `title_tv_chapter_sort`），未给精简步长，
 * 复刻取 [COMPACT_STEP] = 10（推断实现，见 WAVE2-STATUS.md）。
 */
data class CatalogDisplayOptions(
    val compact: Boolean = false,
    val reversed: Boolean = false
)

/** 目录列表构建（纯函数，JVM 单测覆盖）。 */
object CatalogListBuilder {

    /** 精简模式下每 N 章保留 1 章（第 1 章必保留）。 */
    const val COMPACT_STEP: Int = 10

    /**
     * 按显示选项变换章节列表。
     *
     * 顺序：先精简（下标基于原顺序，保证"每 10 章一条"稳定），再倒序。
     * 空列表返回空；不修改入参（`List` 只读）。
     */
    fun build(chapters: List<ChapterMeta>, options: CatalogDisplayOptions): List<ChapterMeta> {
        if (chapters.isEmpty()) return emptyList()
        val compacted = if (options.compact) {
            chapters.filterIndexed { index, _ ->
                index == 0 || (index + 1) % COMPACT_STEP == 0 || index == chapters.lastIndex
            }
        } else {
            chapters
        }
        return if (options.reversed) compacted.reversed() else compacted
    }

    /** 工具行文案：「精简」/「原文」的切换标签。 */
    fun compactLabel(compact: Boolean): String = if (compact) "原文" else "精简"

    /** 工具行文案：「倒序」/「正序」的切换标签。 */
    fun sortLabel(reversed: Boolean): String = if (reversed) "正序" else "倒序"
}
