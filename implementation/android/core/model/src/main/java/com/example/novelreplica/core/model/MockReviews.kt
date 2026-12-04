package com.example.novelreplica.core.model

import java.util.Locale

/**
 * 详情扉页「热门书评」单条评论（复刻自写的本地 mock）。
 *
 * **数据来源声明**：原版 028 截图里"热门书评"区块的三条长评属于原版用户 UGC，
 * 复刻**不复制原版文案**；本文件的评论文案、昵称、时长全部为项目自写 mock，
 * 只用于还原"区块结构 + 排版节奏"（`issues/VS-visual.md` VS-P1-01）。
 * 不接任何原版服务，不做网络请求。
 */
data class BookReview(
    /** 评论者昵称（自写 mock）。 */
    val reviewer: String,
    /** 头像占位底色（ARGB；复刻无头像图，用纯色圆 + 首字）。 */
    val avatarColor: Int,
    /** 正文（自写 mock，2–3 行）。 */
    val content: String,
    /** 星级 1..5（原版实测均为 ★5，复刻默认 5）。 */
    val stars: Int = 5,
    /** 阅读时长（分钟），用于「阅读 42 分钟」一行。 */
    val readMinutes: Int = 0
) {
    /** 头像占位文字：昵称首字。 */
    val avatarText: String get() = reviewer.trim().take(1)
}

/**
 * 「热门书评」mock 数据源（纯 Kotlin，无 Android 依赖，可直接 JVM 单测）。
 *
 * 设计原则：
 * - **确定性**：同一 `bookId` 永远返回同一份评论文案与追更人数（便于像素复测与断言）；
 * - **结构还原**：原版区块 = 标题行「热门书评 + N人追更」+ 3 条长评（头像/昵称/正文/★/时长）；
 * - **文案自写**：见 [BookReview] 的数据来源声明。
 */
object MockReviews {

    /** 详情/阅读器评论面板默认展示条数（原版 028 实测 3 条）。 */
    const val DEFAULT_COUNT: Int = 3

    /** 自写评论文案池（顺序固定，便于确定性取用）。 */
    private val POOL: List<BookReview> = listOf(
        BookReview(
            reviewer = "夜航的猫",
            avatarColor = 0xFF8C9E7B.toInt(),
            content = "开篇就把悬念立住了，主角在雾里找到那条不该存在的路时，我跟着紧张了一下。" +
                "节奏不拖，该收的地方收得干净，适合一口气读下去。",
            stars = 5,
            readMinutes = 42
        ),
        BookReview(
            reviewer = "半盏灯",
            avatarColor = 0xFFB08A6E.toInt(),
            content = "设定有意思，作者对细节的耐心很难得。中段几个配角写得比主线还鲜活，" +
                "希望后面别收得太急，毕竟伏笔埋得这么深。",
            stars = 5,
            readMinutes = 67
        ),
        BookReview(
            reviewer = "旧站台",
            avatarColor = 0xFF7E8CA0.toInt(),
            content = "熬夜看到凌晨，第二天顶着黑眼圈上班。文笔干净，没有多余的抒情，" +
                "故事往前推的时候心里一直悬着，很久没有这种感觉了。",
            stars = 5,
            readMinutes = 28
        )
    )

    /**
     * 取某本书的热门书评（确定性：以 `bookId` 的稳定哈希做起点轮转，保证不同书页内容不完全相同）。
     *
     * @param count 条数，默认 [DEFAULT_COUNT]；越界回退到 1..[POOL] 大小。
     */
    fun forBook(bookId: String, count: Int = DEFAULT_COUNT): List<BookReview> {
        val size = POOL.size
        val start = stableHash(bookId) % size
        val limited = count.coerceIn(1, size)
        return (0 until limited).map { POOL[(start + it) % size] }
    }

    /** 「N人追更」的人数（mock，确定性，180..1379）。 */
    fun followerCount(bookId: String): Int = stableHash(bookId) % 1200 + 180

    /** 标题行右侧指标文案：`730人追更` 的复刻等价物（数字自 mock）。 */
    fun followersLabel(bookId: String): String = "${followerCount(bookId)}人追更"

    /** 星级文案（实心/空心星，恒 5 位，便于等宽对齐）。 */
    fun starsLabel(stars: Int): String {
        val filled = stars.coerceIn(0, MAX_STARS)
        return buildString {
            repeat(filled) { append('★') }
            repeat(MAX_STARS - filled) { append('☆') }
        }
    }

    /** 阅读时长文案（分钟；0 表示不展示）。 */
    fun readDurationLabel(minutes: Int): String =
        if (minutes > 0) "阅读 ${minutes} 分钟" else ""

    /** 万级数字格式化（复用详情页口径，避免两份实现漂移）。 */
    fun formatWan(value: Long): String {
        if (value < 10_000L) return value.toString()
        val wan = value / 10_000.0
        val rounded = Math.round(wan * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toLong()}万"
        } else {
            String.format(Locale.ROOT, "%.1f万", rounded)
        }
    }

    /** 星级上限。 */
    const val MAX_STARS: Int = 5

    /**
     * 跨进程稳定的字符串哈希（不能用 `String.hashCode()`：它虽然稳定，但这里显式定义
     * 便于未来替换算法时保持确定性语义）。取 FNV-1a 32 位后去符号。
     */
    internal fun stableHash(value: String): Int {
        var hash = 0x811C9DC5.toInt()
        for (ch in value) {
            hash = hash xor ch.code
            hash *= 0x01000193
        }
        return hash and 0x7FFF_FFFF
    }
}
