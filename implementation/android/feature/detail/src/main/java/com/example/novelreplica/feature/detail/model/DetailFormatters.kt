package com.example.novelreplica.feature.detail.model

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.shell.nav.ReaderLaunchParams
import java.util.Locale

/**
 * 详情扉页三项指标格式化（`pages/07-book-detail.md §1/§2`）。
 *
 * 实测布局：评分（"9.5 分" + "3.3万人点评›"）/ 正在阅读（"33.1 万人"）/ 字数（"122.9 万字"）。
 *
 * 数据来源限制：mock `BookSummary` 只有 `score` / `readCount` / `wordNumber`，
 * **没有点评数**；复刻用 `readCount / 50_000` 作为点评数的代理值（推断，已在 STATUS 登记）。
 */
object DetailFormatters {

    /** 大于等于 1 万时输出一位小数（"173.9万"），否则原样。 */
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

    /** 「正在阅读」主数值（"173.9万"）。 */
    fun readersValue(readCount: Long): String = formatWan(readCount)

    /** 「正在阅读」单位（"人"）。 */
    val READERS_UNIT: String = "人"

    /** 「N人点评」（mock 无点评数，按 readCount/50000 推断，至少 1）。 */
    fun reviewsLabel(readCount: Long): String {
        val reviews = (readCount / 50_000L).coerceAtLeast(1L)
        return "${formatWan(reviews)}人点评 ›"
    }

    /** 字数主数值：万字以上返回去掉"万"的数值（"2.8"），否则返回原始整数。 */
    fun wordsValue(wordNumber: Long): String {
        if (wordNumber < 10_000L) return wordNumber.toString()
        val wan = wordNumber / 10_000.0
        val rounded = Math.round(wan * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else String.format(Locale.ROOT, "%.1f", rounded)
    }

    /** 字数单位：万字以上为 "万字"，否则 "字"。 */
    fun wordsUnit(wordNumber: Long): String = if (wordNumber < 10_000L) "字" else "万字"

    /** 字数说明行（"共30章"）。 */
    fun chapterLabel(totalChapters: Int): String = "共${totalChapters}章"

    /** 评分主数值（空串回退 "--"）。 */
    fun scoreValue(score: String): String = score.trim().ifEmpty { "--" }

    /** 评分单位（"分"）。 */
    val SCORE_UNIT: String = "分"

    /** 连载状态（"连载中" / "已完结"）。 */
    fun serialState(book: BookSummary): String = if (book.isFinished) "已完结" else "连载中"
}

/**
 * 详情扉页 → 阅读器导航参数（调用 `:app-shell` 的 `ReplicaNavigator.openReader`）。
 *
 * 实测入口链（`10-navigation-and-state.md §1`）：书卡点击 → **阅读器扉页（=详情）** →
 * 左滑 → 正文。复刻中扉页由 :feature:detail 承载，故进入正文时 `showCover=false`
 * （阅读器当前没有 MODE_COVER；待 T14-7 接入后由 reader 侧决定）。
 */
object DetailNavigation {

    /** 从详情页进入正文的参数（不指定章节 → 阅读器按进度/第一章恢复）。 */
    fun readerParams(book: BookSummary): ReaderLaunchParams = ReaderLaunchParams(
        bookId = book.bookId,
        bookName = book.name,
        bookCover = book.coverUrl,
        chapterId = null,
        chapterIndex = 0,
        pageIndex = 0,
        from = FROM,
        source = SOURCE,
        showCover = false,
        enterBookend = false,
        targetParagraph = -1
    )

    /** 来源标识（与 `ReplicaExtras.FROM` 一致）。 */
    const val FROM: String = "detail"

    /** 埋点来源页标识。 */
    const val SOURCE: String = "detail"
}
