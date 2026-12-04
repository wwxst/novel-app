package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankItem

/**
 * 完整榜单「分类」维度的 mock 数据（task-26 / ACC-007）。
 *
 * 复测缺陷：`RankFullActivity` 只接了「小说」分类；点「出版/短剧/漫剧/听书/短篇」只有
 * 「『X』分类暂无 mock 数据（未采集）」+「重新加载」（点了仍空，被判死按钮）。
 *
 * 本轮补齐 5 个分类的本地 mock 榜单：
 * - 每分类 ≥ [MIN_ITEMS] 条，用本项目 12 本 mock 书按**频道/媒介语义**排序（`ORDER` 表）；
 * - 左侧 11 种榜单类型在同一分类下用**确定性轮转**给出不同排序（不新增 55 份 assets）；
 * - 热度/二刷数等展示字段由确定性公式生成（本项目自算，不冒充服务端数据）；
 * - 书单为空时返回空列表，由 UI 显示**明确空态 + 可用重载**（不是空白）。
 *
 * 纯 Kotlin，可 JVM 单测（[RankCategoryCatalogTest]）。
 */
object RankCategoryCatalog {

    /** 每个分类最少条数（验收要求 ≥8）。 */
    const val MIN_ITEMS: Int = 8

    /** 分类 Tab 文案（与 `RankFullActivity.CATEGORY_TABS` 同源）。 */
    val CATEGORY_LABELS: List<String> = listOf("小说", "出版", "短剧", "漫剧", "听书", "短篇")

    /**
     * 一个分类的 mock 榜单配置。
     *
     * @param order 以 1 基下标指向 `getBookList()` 返回的 12 本 mock 书（第 1 本 = 1），
     *   顺序即该分类的默认榜单顺序；书数不足时按下标取存在的书。
     */
    data class Spec(
        val label: String,
        val order: List<Int>
    )

    /**
     * 5 个非小说分类的排序表（索引来自 `mock/books/index.json` 的 12 本）。
     *
     * 语义对应：出版→公版/文学向；短剧/看剧→有影视感的长篇；漫剧→玄幻/科幻/实验；
     * 听书→对白/场景强的书；短篇→章节少的故事集。
     */
    val SPECS: Map<String, Spec> = listOf(
        Spec("出版", listOf(1, 9, 7, 3, 10, 5, 11, 2, 8, 12)),
        Spec("短剧", listOf(5, 2, 6, 11, 4, 1, 3, 9, 8, 10)),
        Spec("漫剧", listOf(3, 7, 8, 12, 1, 4, 9, 10, 2, 5)),
        Spec("听书", listOf(2, 6, 4, 1, 9, 5, 10, 3, 7, 11)),
        Spec("短篇", listOf(10, 11, 4, 5, 9, 12, 7, 6, 8, 2))
    ).associateBy { it.label }

    /** 该分类是否有 mock 榜单数据（小说分类走 assets 榜单，不在此表）。 */
    fun hasCategory(label: String): Boolean = SPECS.containsKey(label)

    /** 分类 → 配置；未知分类返回 null。 */
    fun specFor(label: String): Spec? = SPECS[label]

    /**
     * 生成某分类 + 某榜单类型的 mock 榜单。
     *
     * @param sidebarIndex 左侧榜单类型下标（0=推荐榜）；同一分类下轮转排序，
     *   保证切换榜单类型时列表顺序变化（不是同一份静态列表）。
     * @return 覆盖到书的 RankItem 列表；[books] 为空或分类未知时为空列表。
     */
    fun rankFor(label: String, sidebarIndex: Int, books: List<BookSummary>): List<RankItem> {
        if (books.isEmpty()) return emptyList()
        val spec = SPECS[label] ?: return emptyList()
        val preferred = spec.order
            .mapNotNull { position -> books.getOrNull(position - 1) }
            .distinctBy { it.bookId }
        // 分类排序表可能引用到当前书单不存在的书（书单变短/preview 数据）：剩余书按原顺序补足，
        // 保证「不重复、不超过现有书数、空书单不造书」。
        val extras = books.filterNot { book -> preferred.any { it.bookId == book.bookId } }
        val available = (preferred + extras).take(MAX_ITEMS)
        if (available.isEmpty()) return emptyList()
        val shift = if (available.size <= 1) 0 else ((sidebarIndex % available.size) + available.size) % available.size
        val rotated = available.drop(shift) + available.take(shift)
        return rotated.mapIndexed { index, book ->
            val rank = index + 1
            RankItem(
                rank = rank,
                bookId = book.bookId,
                heat = "${9_600 - rank * 137}万热度",
                reviewTag = "${(rank * 7 + 3) % 30 + 1}人二刷",
                score = book.score,
                historyTag = if (rank % 5 == 0) "·历史上榜" else "",
                book = book
            )
        }
    }

    /** 单分类最多展示条数（12 本 mock 书的上限，避免重复条目）。 */
    const val MAX_ITEMS: Int = 10
}
