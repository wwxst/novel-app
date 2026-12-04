package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary

/**
 * 书城其余 6 个频道（经典/知识/听书/看剧/视频/短篇）的**最小可用内容**映射。
 *
 * task-24 / ACC-003：验收报告指出这 6 个频道此前是整页占位（「暂无实测数据」），
 * 属一级导航 7/9 入口无内容。本轮不再显示占位空态，而是给"频道书单"最小页：
 * - **证据缺口**：原版这 6 个频道页无 C 组实测（`visual-spec.md §9`），复刻不臆造版式；
 * - 内容为本地 mock 书单（复用首页 feed），按频道关键词软匹配（命中 category/tags/名称），
 *   没有命中时兜底展示全部 mock 书（保证"点进去有内容"）；
 * - UI 顶部显式标注「推断实现」，不冒充实测还原。
 *
 * 依据与差异（task-26 / ACC-new-002）：
 * - 旧实现的关键词过宽（如「听书」含单字「看/听」）且 mock 书无频道标签，导致 6 频道
 *   **全部未命中 → 统一兜底全部 12 本**（复测判为「8 频道=同一书单」）；
 * - 本轮给 `mock/books/index.json` 的每本书补**频道/媒介标签**（与本文件 [SPECS] 关键词同源），
 *   并把关键词收紧到频道语义词；每个频道命中 ≥4 本且两两不同（[ChannelCatalogTest] 锁定）；
 * - UI 顶部仍显式标注「推断实现」，不冒充实测还原。
 *
 * 纯 Kotlin（无 Android 依赖），由 [ChannelCatalogTest] 覆盖映射/过滤/兜底。
 */
object ChannelCatalog {

    /** 一个频道的文本配置。 */
    data class ChannelSpec(
        /** 频道名（与 [HomeChannelTab.title] 一致）。 */
        val title: String,
        /** 书单匹配关键词（软匹配 category / tags / 书名）。 */
        val keywords: List<String>,
        /** 该频道列表页的说明（取 mock/推断口径）。 */
        val notice: String
    )

    /** 所有推断实现频道的说明前缀（UI 与文档共用同一口径）。 */
    const val INFERRED_NOTICE: String =
        "该频道页为推断实现：原版频道页无 C 组实测，内容为本地 mock 书单（按频道标签筛选）"

    /**
     * 6 个推断频道的匹配关键词。
     *
     * task-26 / ACC-new-002：关键词与 `mock/books/index.json` 里补的频道标签**同源且收紧**，
     * 使每个频道命中 ≥4 本且彼此不同（旧版含「看/听」等单字，反而扩大误命中/空命中）。
     */
    private val SPECS: Map<String, ChannelSpec> = listOf(
        ChannelSpec("经典", listOf("经典", "文学", "名著", "散文", "出版"), INFERRED_NOTICE),
        ChannelSpec("知识", listOf("知识", "社科", "历史", "纪实", "科普"), INFERRED_NOTICE),
        ChannelSpec("听书", listOf("听书", "有声", "演播", "广播"), INFERRED_NOTICE),
        ChannelSpec("看剧", listOf("看剧", "影视", "改编", "短剧"), INFERRED_NOTICE),
        ChannelSpec("视频", listOf("视频", "漫剧", "动画", "短片"), INFERRED_NOTICE),
        ChannelSpec("短篇", listOf("短篇", "短故事", "微小说", "故事"), INFERRED_NOTICE)
    ).associateBy { it.title }

    /** 频道名 → 配置（未知频道兜底为"全部 mock 书"）。 */
    fun specFor(title: String): ChannelSpec =
        SPECS[title] ?: ChannelSpec(title, emptyList(), INFERRED_NOTICE)

    /** 需要"最小可用内容页"的频道（即原占位 6 频道）。 */
    fun inferredChannels(): List<HomeChannelTab> =
        HomeChannelTab.ALL.filter { !it.implemented }

    /**
     * 按频道过滤书单：关键词命中 category / tags / 书名任一即保留；
     * 全部未命中时**兜底返回全部书**（mock 数据没有真实频道分类体系）。
     */
    fun filterBooks(books: List<BookSummary>, title: String): List<BookSummary> {
        if (books.isEmpty()) return emptyList()
        val keywords = specFor(title).keywords
        if (keywords.isEmpty()) return books
        val matched = books.filter { book ->
            keywords.any { keyword ->
                book.category.contains(keyword, ignoreCase = true) ||
                    book.tags.any { tag -> tag.contains(keyword, ignoreCase = true) } ||
                    book.name.contains(keyword, ignoreCase = true)
            }
        }
        return matched.ifEmpty { books }
    }
}
