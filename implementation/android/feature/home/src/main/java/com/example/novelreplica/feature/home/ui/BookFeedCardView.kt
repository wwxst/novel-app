package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.text.TextUtils
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.feature.home.model.FeedCardModel

/**
 * 首页「爆款」feed 卡（`pages/01-home-recommend.md §2`、`visual-spec.md §8.8`）。
 *
 * 实测：卡宽 **189.7dp**（= (411.4 − 12×2 − 8) / 2）、2 列不等高瀑布、封面 **2:3** 裁切、
 * 白底文字区、左下「爆款」角标（`#F64623`）、图上评分 16sp Bold 白、书名 14sp、
 * 描述 12sp `#999` 2 行、榜单标签 No.x（金色 10% 底）。
 */
class BookFeedCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    /** 点击卡片 → 扉页/详情。 */
    var onBookClick: ((String) -> Unit)? = null

    /** 长按卡片 → 负反馈理由层。 */
    var onBookLongClick: ((String) -> Unit)? = null

    private val cover = HomeCoverView(context)
    private val hotBadge = TextView(context)
    private val scoreText = TextView(context)
    private val nameText = TextView(context)
    private val descText = TextView(context)
    private val rankTag = TextView(context)
    private var bookId: String = ""

    init {
        orientation = VERTICAL
        background = context.roundRect(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD.toFloat())
        clipToOutline = true
        isClickable = true
        isLongClickable = true
        setOnClickListener { if (bookId.isNotEmpty()) onBookClick?.invoke(bookId) }
        setOnLongClickListener {
            if (bookId.isNotEmpty()) {
                onBookLongClick?.invoke(bookId)
                true
            } else {
                false
            }
        }

        val coverContainer = FrameLayout(context)
        coverContainer.addView(
            cover,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        )

        hotBadge.apply {
            text = BADGE_HOT
            setTextSp(12f)
            setTextColor(Tokens.Colors.BADGE_HOT_TEXT)
            gravity = Gravity.CENTER
            background = context.roundRect(Tokens.Colors.BADGE_HOT, Tokens.Dimens.RADIUS_BADGE.toFloat())
            setPadding(context.dpInt(4), context.dpInt(1), context.dpInt(4), context.dpInt(1))
            includeFontPadding = false
        }
        coverContainer.addView(
            hotBadge,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply { setMargins(context.dpInt(10), context.dpInt(10), 0, 0) }
        )

        scoreText.apply {
            setTextSp(16f)
            setTextColor(0xFFFFFFFF.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            includeFontPadding = false
        }
        coverContainer.addView(
            scoreText,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.START
            ).apply { setMargins(context.dpInt(8), 0, 0, context.dpInt(8)) }
        )
        addView(coverContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val textArea = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(context.dpInt(8), context.dpInt(8), context.dpInt(8), context.dpInt(10))
        }
        nameText.apply {
            setTextSp(14f)
            setTextColor(AppSkin.primaryText())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }
        descText.apply {
            setTextSp(12f)
            setTextColor(AppSkin.secondaryText())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setLineSpacing(0f, 1.15f)
            includeFontPadding = false
        }
        rankTag.apply {
            setTextSp(12f)
            setTextColor(Tokens.Colors.BRAND_GOLD)
            gravity = Gravity.CENTER
            background = context.roundRect(Tokens.Colors.BRAND_ORANGE_10, 2f)
            setPadding(context.dpInt(6), context.dpInt(1), context.dpInt(6), context.dpInt(1))
            includeFontPadding = false
        }
        textArea.addView(nameText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        textArea.addView(descText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            topMargin = context.dpInt(4)
        })
        textArea.addView(rankTag, LayoutParams(LayoutParams.WRAP_CONTENT, context.dpInt(14)).apply {
            topMargin = context.dpInt(6)
        })
        addView(textArea, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    /** 绑定数据模型（首页爆款卡 / 频道双列卡共用；频道卡传 badgeHot=false）。 */
    fun bind(model: FeedCardModel) {
        bookId = model.bookId
        cover.bind(model.name, model.coverHex)
        hotBadge.visibility = if (model.badgeHot) VISIBLE else GONE
        scoreText.text = model.scoreText
        scoreText.visibility = if (model.scoreText.isNotEmpty()) VISIBLE else GONE
        nameText.text = model.name
        descText.text = model.description
        descText.visibility = if (model.description.isNotEmpty()) VISIBLE else GONE
        rankTag.text = model.rankLabel ?: ""
        rankTag.visibility = if (model.rankLabel != null) VISIBLE else GONE
    }

    companion object {
        /** 「爆款」角标文案（实测）。 */
        const val BADGE_HOT: String = "爆款"
    }
}
