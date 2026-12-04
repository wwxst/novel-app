package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.model.RankItem
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 完整榜单页的单行（`pages/09-rank-full.md §2`）。
 *
 * 实测：行高 **86.1dp**；左排名数字区宽 **54.9dp**；书封 **44.2×62.1dp（2:3）**；
 * 书名 **14sp**、元信息 12sp `#999`。1–3 名数字为彩色（金/橙/灰蓝，仅第 1 名实测）。
 */
class RankFullRowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var currentBook: com.example.novelreplica.core.model.BookSummary? = null
        private set

    private val rankText = TextView(context)
    private val cover = HomeCoverView(context)
    private val nameText = TextView(context)
    private val metaText = TextView(context)

    init {
        orientation = HORIZONTAL
        // task-34 / P15：原版 031 树里行内是**顶对齐**——书封 [320,592][436,755] 与行顶齐平，
        // 书名 [467,619][1038,672] 在行顶 +27px，元信息 [467,672][1038,728]。此前 CENTER_VERTICAL
        // 把整块内容压到行中（书名 +58px），且左 padding 16dp + 序号区 55dp 把书封推到 x396（原版 320）。
        gravity = Gravity.TOP
        setPadding(context.dpInt(8), 0, context.dpInt(16), 0)
        minimumHeight = context.dpInt(86)

        rankText.apply {
            gravity = Gravity.CENTER
            setTextSp(14f)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        }
        addView(rankText, LayoutParams(context.dpInt(34), context.dpInt(62)))
        addView(cover, LayoutParams(context.dpInt(44), context.dpInt(62)))

        val column = LinearLayout(context).apply {
            orientation = VERTICAL
            // 书名 ink 距行顶 38px ≈ 10dp（原版 031：书名 ink y630、行顶 592；14dp 时实测 ink 640）。
            setPadding(context.dpInt(12), context.dpInt(10), 0, 0)
        }
        nameText.apply {
            setTextSp(14f)
            setTextColor(AppSkin.primaryText())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }
        metaText.apply {
            setTextSp(12f)
            setTextColor(AppSkin.secondaryText())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }
        column.addView(nameText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        column.addView(metaText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = context.dpInt(4)
        })
        addView(column, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    }

    /** 绑定榜单行（点击 → 详情/扉页）。 */
    fun bind(item: RankItem) {
        val book = item.book
        currentBook = book
        rankText.text = item.rank.toString()
        rankText.setTextColor(rankColor(item.rank))
        cover.bind(book?.name ?: "", book?.colorDominate)
        nameText.text = book?.name ?: ""
        metaText.text = buildMeta(item, book)
        isClickable = book != null
    }

    private fun buildMeta(item: RankItem, book: com.example.novelreplica.core.model.BookSummary?): String {
        val parts = buildList {
            if (!book?.category.isNullOrEmpty()) add(book.category)
            add(if (book?.isFinished == true) "完结" else "连载")
            if (item.heat.isNotEmpty()) add(item.heat)
        }
        return parts.joinToString(" · ")
    }

    private fun rankColor(rank: Int): Int = when (rank) {
        1 -> Tokens.Colors.GOLD_NUMBER_1
        2 -> Tokens.Colors.BRAND_ORANGE
        3 -> 0xFF8FA6C8.toInt()
        else -> AppSkin.tertiaryText()
    }
}
