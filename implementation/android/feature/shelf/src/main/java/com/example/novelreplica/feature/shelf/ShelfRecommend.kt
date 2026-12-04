package com.example.novelreplica.feature.shelf

import com.example.novelreplica.core.model.BookSummary

/**
 * 书架空态下方「为你推荐」双列 feed（task-43 / P24，P23-N-05 / V-SHELF-04）。
 *
 * 证据（原版 014 帧，1080×2400 @420dpi）：
 * - 空态按钮行底 827 → 区块标题「为你推荐」ink `y1048–1078`（12sp 灰 `#999`），
 *   两侧各一条 **49×3px** 浅灰分隔线（`#EBEBEB`，线-文间距 23–24px）；
 * - 标题之下为**双列**书卡：首行封面 `y1158–1855`（498×697px，高宽比 1.40）、
 *   卡 x `32–529` / `550–1047`（页边 32px、列间距 21px）；
 * - 卡片：封面（左上「爆款」角标、左下「N.N分」白字）+ `#F7F7F7` 信息区（书名 14sp、
 *   简介 12sp 两行 `#949494`、底部「巅峰榜No.N」双色胶囊），信息区 `y1855–2127`（273px）。
 *
 * **范围与推断声明（重要）**：
 * - 本实现只做「最小真实实现」：区块标题 + 双列卡片 + 点击进详情；不做原版的：
 *   分页/下拉加载更多、曝光埋点、负反馈、跨服务推荐排序（`comparison/visual-comparison.md`
 *   的 V-SHELF-04 仍按「最小实现已补、非完整复刻」口径引用）。
 * - 推荐书单来自**本机 mock 书库**（`core:net` 的 12 本 assets 书，经
 *   `BookRepository.getBookList(RECOMMEND)`），不接原服务、不复制原版封面素材（封面为
 *   `color_dominate` 色块占位，属既定 C-01 约束）。
 * - 卡片上的「爆款」角标、`N.N分`、简介文案均来自 mock 数据；「巅峰榜No.N」的**排名数字**
 *   原版只有两张可见卡（No.5 / No.2）有像素证据，其余位次为**自写 mock（推断）**。
 */
data class ShelfRecommendCard(
    /** 书籍 id（点击进详情）。 */
    val bookId: String,
    /** 书名（原版 14sp 单行）。 */
    val name: String,
    /** 简介（原版 12sp 两行、灰 `#949494`）。 */
    val description: String,
    /** 评分文案（原版封面左下「9.6分」16sp Bold 白）。 */
    val scoreText: String,
    /** 榜单角标（原版「巅峰榜No.5」，前段绿 `#2E8067` / 后段橙 `#FA6725`）。 */
    val rankLabel: String,
    /** 封面主色（mock 色块占位）。 */
    val coverHex: String,
    /** 是否显示「爆款」角标（原版 014 两张可见卡均有）。 */
    val showHotBadge: Boolean
)

/**
 * 「为你推荐」几何/文案常量 + mock 映射策略（纯 Kotlin，JVM 单测覆盖）。
 *
 * 所有 px 值均以原版 014 帧量取为准，再按 420dpi（2.625 px/dp）取整为 dp。
 */
object ShelfRecommendSpec {

    /** 区块标题文案（原版 014 帧实测）。 */
    const val TITLE: String = "为你推荐"

    /** 标题字号 12sp（原版 ink 高 31px ≈ 11.8sp）。 */
    const val TITLE_SP: Int = 12

    /** 标题两侧分隔线：宽 49px ≈ 19dp。 */
    const val RULE_WIDTH_DP: Int = 19

    /** 分隔线高 1dp（原版 3px）。 */
    const val RULE_HEIGHT_DP: Int = 1

    /** 分隔线与标题间距 9dp（原版 478−454 = 24px）。 */
    const val RULE_GAP_DP: Int = 9

    /** 标题行高 20dp（容纳 12sp 文本 + 上下留白）。 */
    const val TITLE_ROW_HEIGHT_DP: Int = 20

    /**
     * 空态按钮行底（827）→ 标题行顶的间距 80dp。
     *
     * 原版帧：按钮底 827、标题 ink 顶 1048；标题行 52px 内文本 ink 居中（上下各 10.5px）
     * → 标题行顶 ≈1037.5，间距 210.5px ≈ 80dp。
     */
    const val SECTION_TOP_GAP_DP: Int = 80

    /** 标题行底 → 首行卡片顶 26dp（原版 1158−1089.5 ≈ 68.5px）。 */
    const val TITLE_TO_FEED_GAP_DP: Int = 26

    /** feed 左右页边 12dp（原版 32px）。 */
    const val PAGE_H_DP: Int = 12

    /** 双列列间距 8dp（原版 550−529 = 21px）。 */
    const val COLUMN_GAP_DP: Int = 8

    /** 封面高/宽 = 1.40（首行封面 498×697px，与首页/书架网格 P15 同口径）。 */
    const val COVER_RATIO: Float = 1.4f

    /** 卡内边距 12dp（原版书名 ink x62，卡左缘 32 → 30px）。 */
    const val CARD_PADDING_DP: Int = 12

    /** 信息区底色 `#F7F7F7`（原版 014 y1855–2127 实测 247/247/247）。 */
    const val CARD_INFO_BG_LIGHT: Int = 0xFFF7F7F7.toInt()

    /** 头像/角标圆角 2dp（原版角标为小圆角矩形）。 */
    const val BADGE_RADIUS_DP: Int = 2

    /** 卡片圆角 8dp（原版封面四角圆角 ≈8px）。 */
    const val CARD_RADIUS_DP: Int = 8

    /** 本轮最小实现展示条数：6 本 = 3 行（原版 014 可见 2 列 × ≥2 行且可滚动）。 */
    const val MAX_CARDS: Int = 6

    /** 「爆款」角标文案（原版 014 帧实测）。 */
    const val HOT_BADGE: String = "爆款"

    /** 「巅峰榜」角标前缀（原版帧实测，绿字部分）。 */
    const val RANK_PREFIX: String = "巅峰榜"

    /** 角标绿色（原版 014「巅峰榜」三字取样 (46,128,103) ≈ `#2E8067`）。 */
    const val RANK_GREEN: Int = 0xFF2E8067.toInt()

    /** 角标橙色（原版「No.5」取样 = 品牌橙 `#FA6725`）。 */
    const val RANK_ORANGE: Int = 0xFFFA6725.toInt()

    /** 角标浅底（原版角标底为浅青绿→浅橙渐变，最小实现取浅青绿 `#E6F6F1`，渐变不还原）。 */
    const val RANK_BG_LIGHT: Int = 0xFFE6F6F1.toInt()

    /**
     * 榜单排名数字（**自写 mock**）。
     *
     * 前两位 5 / 2 取自原版 014 两张可见卡（「巅峰榜No.5」「巅峰榜No.2」像素证据）；
     * 其余位次无原版对照，按确定性轮转给出，避免同一屏出现重复名次（推断项）。
     */
    val RANK_NUMBERS: List<Int> = listOf(5, 2, 7, 1, 9, 3)
}

/**
 * 「为你推荐」卡片映射策略（纯函数，JVM 单测覆盖）。
 *
 * mock 书库 → 卡片模型；不编造原版数据：书名/简介/评分/主色全部来自 mock 书，
 * 榜单名次与「爆款」角标为推断项（见 [ShelfRecommendCard] KDoc）。
 */
object ShelfRecommendPolicy {

    /**
     * 映射推荐卡片。
     *
     * @param books mock 书库（`BookRepository.getBookList(RECOMMEND)`）
     * @param limit 最多条数；默认 [ShelfRecommendSpec.MAX_CARDS]
     */
    fun cards(
        books: List<BookSummary>,
        limit: Int = ShelfRecommendSpec.MAX_CARDS
    ): List<ShelfRecommendCard> {
        if (limit <= 0) return emptyList()
        return books.take(limit).mapIndexed { index, book ->
            ShelfRecommendCard(
                bookId = book.bookId,
                name = book.name,
                description = book.abstraction,
                scoreText = scoreText(book.score),
                rankLabel = rankLabel(index),
                coverHex = book.colorDominate,
                showHotBadge = true
            )
        }
    }

    /** 评分文案：「9.6」→「9.6分」；空评分返回空串（不编造分数）。 */
    fun scoreText(score: String): String {
        val trimmed = score.trim()
        return if (trimmed.isEmpty()) "" else "${trimmed}分"
    }

    /** 榜单角标文案：「巅峰榜No.5」（确定性轮转；同屏不重复名次）。 */
    fun rankLabel(index: Int): String {
        val numbers = ShelfRecommendSpec.RANK_NUMBERS
        val rank = numbers[((index % numbers.size) + numbers.size) % numbers.size]
        return "${ShelfRecommendSpec.RANK_PREFIX}No.$rank"
    }
}
