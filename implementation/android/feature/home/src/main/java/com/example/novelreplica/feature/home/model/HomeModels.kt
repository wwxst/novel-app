package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankItem

/**
 * 首页（T08）展示模型与纯函数映射。
 *
 * 依据：`design-spec/original/pages/01-home-recommend.md §2/§4`、
 * `design-spec/original/visual-spec.md §3/§8`、`research/interaction-records/interaction-matrix.md`。
 * 这里不放任何 Android 依赖，便于 JVM 单测直接覆盖"数据 → 卡片"的映射。
 */
data class FeedCardModel(
    val bookId: String,
    val name: String,
    val author: String,
    /** 简介（首页/频道卡 2 行截断）。 */
    val description: String,
    /** 原始评分字符串（mock 形如 "9.6"）。 */
    val score: String,
    /** 图上评分文案（原版实测 "9.9分"）。 */
    val scoreText: String,
    /** 封面占位主色（HEX，来自 `color_dominate`；mock 无真实 webp 图）。 */
    val coverHex: String,
    /** 是否显示「爆款」角标（首页爆款 feed 为 true，频道卡为 false）。 */
    val badgeHot: Boolean,
    /** 榜单标签（"No.1"），不在榜时为 null。 */
    val rankLabel: String?,
    val category: String
)

/** 书籍 → 卡片投影（Adapter 数据映射，单测覆盖）。 */
object HomeCardMapper {

    /** 首页爆款 feed：所有卡带「爆款」角标；若该书在榜则带 No.x 标签。 */
    fun toFeedCard(book: BookSummary, rank: Int? = null, hot: Boolean = true): FeedCardModel =
        FeedCardModel(
            bookId = book.bookId,
            name = book.name,
            author = book.author,
            description = book.abstraction,
            score = book.score,
            scoreText = scoreText(book.score),
            coverHex = book.colorDominate,
            badgeHot = hot,
            rankLabel = rank?.let { "No.$it" },
            category = book.category
        )

    /** 评分文案：原版图上为「9.9分」（数字 + 单位），空值不显示单位。 */
    fun scoreText(score: String): String = score.trim().takeIf { it.isNotEmpty() }?.let { "${it}分" } ?: ""

    /** 排名标签，不在榜返回 null。 */
    fun rankLabel(rank: Int?): String? = rank?.let { "No.$it" }

    /** 主色解析：支持 `#RRGGBB` / `#AARRGGBB`，非法值回退浅灰（封面占位）。 */
    fun parseCoverColor(hex: String?, fallback: Int = 0xFFCCCCCC.toInt()): Int {
        val raw = hex?.trim()?.removePrefix("#") ?: return fallback
        return runCatching {
            when (raw.length) {
                6 -> (0xFF000000L or raw.toLong(16)).toInt()
                8 -> raw.toLong(16).toInt()
                else -> fallback
            }
        }.getOrDefault(fallback)
    }
}

/**
 * 榜单卡分页规则（`01-home-recommend.md §1`：每页 **4+4 双列**、左右可翻页）。
 *
 * 服务端 `RankList.pages` 本身已按 8 条/页给出；本工具做两件事：
 * 1. 把"平坦 items"按 8 条切成页（mock 之外的兜底/测试用）；
 * 2. 把一页拆成左列前 4、右列后 4。
 */
object RankPageChunker {
    /** 每页 8 条（4+4）。 */
    const val PAGE_SIZE: Int = 8

    /** 每列 4 条。 */
    const val COLUMN_SIZE: Int = 4

    fun toPages(items: List<RankItem>, pageSize: Int = PAGE_SIZE): List<List<RankItem>> {
        if (items.isEmpty()) return emptyList()
        return items.chunked(pageSize.coerceAtLeast(1))
    }

    fun leftColumn(page: List<RankItem>): List<RankItem> = page.take(COLUMN_SIZE)

    fun rightColumn(page: List<RankItem>): List<RankItem> = page.drop(COLUMN_SIZE).take(COLUMN_SIZE)
}

/**
 * 首页频道（`01-home-recommend.md §1`：8 个文案，横向可滑）。
 *
 * 「推荐 / 小说」为有实测证据的频道（完整页面）；
 * task-24 / ACC-003 起其余 6 个（经典/知识/听书/看剧/视频/短篇）不再整页占位，
 * 改为 `ChannelFeedView` 的**频道书单最小页**（推断实现 + 本地 mock，见 `ChannelCatalog`）。
 */
enum class HomeChannelTab(val index: Int, val title: String) {
    RECOMMEND(0, "推荐"),
    NOVEL(1, "小说"),
    CLASSIC(2, "经典"),
    KNOWLEDGE(3, "知识"),
    AUDIO(4, "听书"),
    DRAMA(5, "看剧"),
    VIDEO(6, "视频"),
    SHORT(7, "短篇");

    /** 是否为「有实测证据的完整频道」；false = 推断实现的频道书单最小页。 */
    val implemented: Boolean
        get() = this == RECOMMEND || this == NOVEL

    companion object {
        val ALL: List<HomeChannelTab> = entries

        /** 越界/未知回退推荐（坏数据不崩溃）。 */
        fun fromIndex(index: Int): HomeChannelTab = entries.getOrElse(index) { RECOMMEND }
    }
}

/** 小说频道筛选 chip 文案（`02-channel-novel.md §1`：4 个 chip + 展开箭头；选中态无实测证据）。 */
object NovelFilters {
    val LABELS: List<String> = listOf("完结", "一年内上架", "200万字以上", "男生")
    const val EXPAND_LABEL: String = "∨"
    const val INITIAL_SELECTED: Int = -1
}
