package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.model.RankItem
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 首页推荐榜卡的单条榜单行（`pages/01-home-recommend.md §2`）。
 *
 * 实测行高 **65.9dp ≈ 66dp**；书封 **44.2×65.9dp（2:3，r=6dp）**；
 * 顺序为「书封 → 排名序号（22dp 宽）→ 书名/元信息」；
 * 书名 14sp 最多 2 行，元信息 12sp（金色「11人二刷」+ 灰 `#999`「9288万热度」）。
 */
class RankRowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val cover = HomeCoverView(context)
    private val rankText = TextView(context)
    private val nameText = TextView(context)
    private val metaText = TextView(context)

    /** 当前行对应的书籍投影（点击/长按回调由 [RankCardView] 读取）。 */
    var currentBook: com.example.novelreplica.core.model.BookSummary? = null
        private set

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dpInt(Tokens.Dimens.HEIGHT_RANK_ROW)

        addView(cover, LayoutParams(context.dpInt(44), context.dpInt(66)))

        rankText.apply {
            gravity = Gravity.CENTER
            setTextSp(14f)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        }
        addView(rankText, LayoutParams(context.dpInt(22), LayoutParams.WRAP_CONTENT))

        val textColumn = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(context.dpInt(8), 0, 0, 0)
        }
        nameText.apply {
            setTextSp(14f)
            setTextColor(AppSkin.primaryText())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setLineSpacing(0f, 1.05f)
            includeFontPadding = false
        }
        metaText.apply {
            setTextSp(12f)
            setTextColor(AppSkin.secondaryText())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }
        textColumn.addView(nameText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        textColumn.addView(metaText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = context.dpInt(4)
        })
        addView(textColumn, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    }

    /** 绑定榜单行；点击/长按由 [RankCardView] 处理。 */
    fun bind(item: RankItem) {
        val book = item.book
        currentBook = book
        rankText.text = item.rank.toString()
        rankText.setTextColor(rankColor(item.rank))
        nameText.text = book?.name ?: ""
        metaText.text = buildMeta(item)
        cover.bind(book?.name ?: "", book?.colorDominate)
        isClickable = book != null
        isLongClickable = book != null
    }

    /** 当前行对应的书籍 id（点击回调用）。 */
    fun currentBookId(): String? = currentBook?.bookId

    private fun rankColor(rank: Int): Int = when (rank) {
        1 -> Tokens.Colors.GOLD_NUMBER_1
        2 -> Tokens.Colors.BRAND_ORANGE
        3 -> 0xFF8FA6C8.toInt() // 第 3 名色值未逐一采样（`09-rank-full.md §5`），取灰蓝推断
        else -> AppSkin.tertiaryText()
    }

    /** 元信息：金色 review_tag（"11人二刷"）+ " · " + 灰 heat（"9288万热度"）。 */
    private fun buildMeta(item: RankItem): CharSequence {
        val builder = SpannableStringBuilder()
        if (item.reviewTag.isNotEmpty()) {
            val start = builder.length
            builder.append(item.reviewTag)
            builder.setSpan(
                ForegroundColorSpan(Tokens.Colors.BRAND_GOLD),
                start,
                builder.length,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            if (item.heat.isNotEmpty()) {
                builder.append(" · ")
            }
        }
        builder.append(item.heat)
        return builder
    }

    companion object {
        /** 每列 4 条（实测 4+4 双列）。 */
        const val COLUMN_ROWS: Int = 4
    }
}
