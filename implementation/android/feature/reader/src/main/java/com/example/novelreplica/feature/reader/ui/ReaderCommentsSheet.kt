package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.novelreplica.core.model.BookReview
import com.example.novelreplica.core.model.MockReviews
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette

/**
 * 阅读页「评论」面板（task-23 / VS-P1-02：菜单顶栏评论入口的真实落地页）。
 *
 * 原版评论图标点击后的页面无离线证据（G 组未采），复刻按"本地评论页"实现：
 * - 底部大面板（顶角 16dp）+ 当前纸色；标题「书评」+「共N条」+ 关闭；
 * - 复用 [MockReviews] 的**自写本地 mock**（不接原服务、不复制原版 UGC）；
 * - 面板底部明确标注「本地示例数据」，避免被误读为线上评论。
 *
 * 这是"评论可跳转本地评论页或展开"验收项的实现；不做无响应的占位按钮。
 */
class ReaderCommentsSheet(context: Context) : FrameLayout(context) {

    var onClose: (() -> Unit)? = null

    private var palette: ReaderThemePalette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)
    private var reviewCount: Int = 0

    private val scrim: View = View(context).apply {
        setBackgroundColor(0x66000000)
        onTap { close() }
    }
    private val sheet: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    private val titleView: TextView = context.textView("书评", 16, palette.text, bold = true)
    private val totalView: TextView = context.textView("", 12, palette.textSecondary)
    private val closeView: TextView = context.textView("×", 22, palette.text).apply {
        gravity = Gravity.CENTER
        onTap { close() }
    }
    private val list: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(4), dp(20), dp(12))
    }
    private val footer: TextView =
        context.textView("本地示例数据（mock），不接原版书评服务", 11, palette.textSecondary)

    init {
        visibility = View.GONE
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(18), dp(12), dp(8))
        }
        val titleColumn = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        titleColumn.addView(titleView)
        titleColumn.addView(totalView)
        header.addView(titleColumn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(closeView, LinearLayout.LayoutParams(dp(44), dp(44)))
        sheet.addView(
            header,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )

        val scroll = ScrollView(context).apply {
            addView(list, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        sheet.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        footer.setPadding(dp(20), dp(4), dp(20), dp(16))
        sheet.addView(
            footer,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )

        addView(
            sheet,
            LayoutParams(LayoutParams.MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.62f).toInt()).apply {
                gravity = Gravity.BOTTOM
            }
        )
        applyTheme(palette)
    }

    fun applyTheme(newPalette: ReaderThemePalette) {
        palette = newPalette
        titleView.setTextColor(newPalette.text)
        totalView.setTextColor(newPalette.textSecondary)
        closeView.setTextColor(newPalette.text)
        footer.setTextColor(newPalette.textSecondary)
        applySheetBackground()
        list.removeAllViews()
        renderReviews()
    }

    private fun applySheetBackground() {
        val radius = dp(16).toFloat()
        sheet.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(palette.menuBackground)
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }
        sheet.clipToOutline = true
    }

    /** 绑定书籍（mock 书评按 bookId 确定性取用）。 */
    fun bind(bookId: String, bookName: String) {
        titleView.text = if (bookName.isBlank()) "书评" else "${bookName}·书评"
        val reviews = MockReviews.forBook(bookId)
        reviewCount = reviews.size
        totalView.text = "共${reviews.size}条 · ${MockReviews.followersLabel(bookId)}"
        list.removeAllViews()
        reviews.forEach { list.addView(buildReviewCard(it)) }
    }

    private fun renderReviews() {
        if (reviewCount <= 0) {
            totalView.text = "暂无书评"
        }
    }

    private fun buildReviewCard(review: BookReview): View {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = context.roundedDrawable(palette.cardBackground, 10)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val avatar = context.textView(review.avatarText, 11, 0xFFFFFFFF.toInt()).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(review.avatarColor)
            }
        }
        header.addView(avatar, LinearLayout.LayoutParams(dp(26), dp(26)))
        header.addView(
            context.textView(review.reviewer, 13, palette.text),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
        )
        header.addView(
            context.textView(MockReviews.starsLabel(review.stars), 12, palette.highlight),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
        )
        header.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(context.textView(MockReviews.readDurationLabel(review.readMinutes), 10, palette.textSecondary))
        card.addView(header)
        val content = context.textView(review.content, 13, palette.text).apply {
            maxLines = 4
        }
        card.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        )
        return card
    }

    fun open() {
        if (visibility == View.VISIBLE) return
        visibility = View.VISIBLE
        val sheetHeight = sheet.height.toFloat().takeIf { it > 0f } ?: dp(560).toFloat()
        sheet.translationY = sheetHeight
        sheet.animate().translationY(0f).setDuration(200L).start()
    }

    fun close() {
        if (visibility != View.VISIBLE) return
        sheet.animate().translationY(sheet.height.toFloat()).setDuration(160L)
            .withEndAction { visibility = View.GONE }
            .start()
        onClose?.invoke()
    }

    fun isOpen(): Boolean = visibility == View.VISIBLE
}
