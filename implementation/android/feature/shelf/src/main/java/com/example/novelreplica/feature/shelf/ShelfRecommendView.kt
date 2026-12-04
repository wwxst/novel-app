package com.example.novelreplica.feature.shelf

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.text.Spannable
import android.text.SpannableString
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.ui.tokens.Tokens
import kotlin.math.roundToInt

/**
 * 书架空态下方「为你推荐」区块（task-43 / P24，P23-N-05 / V-SHELF-04 最小实现）。
 *
 * 结构（原版 014 帧）：`—— 为你推荐 ——` 标题行（12sp `#999` + 两侧 49×3px 短线）
 * → 双列书卡 feed（卡片：封面 1.40 + `#F7F7F7` 信息区 + 榜单角标）。
 *
 * 范围：**最小真实实现**——标题/双列/卡片/点击进详情为真实交互；分页加载、埋点、
 * 负反馈、原版推荐排序均不复刻（见 [ShelfRecommendSpec] KDoc 的推断声明）。
 */
class ShelfRecommendView(context: Context) : LinearLayout(context) {

    private val feed = LinearLayout(context).apply {
        orientation = VERTICAL
    }

    init {
        orientation = VERTICAL
        setPadding(
            context.dp(ShelfRecommendSpec.PAGE_H_DP),
            0,
            context.dp(ShelfRecommendSpec.PAGE_H_DP),
            context.dp(Tokens.Dimens.SPACE_16)
        )
        addView(
            buildTitleRow(context),
            LayoutParams(LayoutParams.MATCH_PARENT, context.dp(ShelfRecommendSpec.TITLE_ROW_HEIGHT_DP))
        )
        addView(
            feed,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = context.dp(ShelfRecommendSpec.TITLE_TO_FEED_GAP_DP)
            }
        )
    }

    /** 标题行：左线 + 「为你推荐」+ 右线（原版 014 帧：线 49×3px、线-文 24px、12sp `#999`）。 */
    private fun buildTitleRow(context: Context): View {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        val ruleColor = AppSkin.divider()
        val ruleWidth = context.dp(ShelfRecommendSpec.RULE_WIDTH_DP)
        val ruleHeight = context.dp(ShelfRecommendSpec.RULE_HEIGHT_DP)
        val gap = context.dp(ShelfRecommendSpec.RULE_GAP_DP)
        row.addView(
            View(context).apply { setBackgroundColor(ruleColor) },
            LayoutParams(ruleWidth, ruleHeight).apply { marginEnd = gap }
        )
        row.addView(
            context.textView(
                ShelfRecommendSpec.TITLE,
                ShelfRecommendSpec.TITLE_SP,
                AppSkin.secondaryText()
            ).apply { gravity = Gravity.CENTER }
        )
        row.addView(
            View(context).apply { setBackgroundColor(ruleColor) },
            LayoutParams(ruleWidth, ruleHeight).apply { marginStart = gap }
        )
        return row
    }

    /**
     * 绑定推荐卡片（双列；每行 2 张，最后一行不足 2 张时补占位保持列宽）。
     *
     * @param cards 推荐书卡（[ShelfRecommendPolicy.cards]）
     * @param onBookClick 点击卡片进详情
     */
    fun bind(cards: List<ShelfRecommendCard>, onBookClick: (String) -> Unit) {
        feed.removeAllViews()
        if (cards.isEmpty()) return
        val context = context
        val gap = context.dp(ShelfRecommendSpec.COLUMN_GAP_DP)
        cards.chunked(COLUMNS).forEach { rowCards ->
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.TOP
            }
            rowCards.forEachIndexed { index, card ->
                val cardView = ShelfRecommendCardView(context).apply {
                    this.onBookClick = onBookClick
                    bind(card)
                }
                row.addView(
                    cardView,
                    LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (index < COLUMNS - 1) marginEnd = gap
                    }
                )
            }
            // 最后一行只有 1 张：补一个等宽占位，避免单卡被拉满整行（原版始终双列）。
            if (rowCards.size < COLUMNS) {
                row.addView(View(context), LayoutParams(0, 1, 1f))
            }
            feed.addView(
                row,
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                    if (feed.childCount > 0) topMargin = gap
                }
            )
        }
    }

    /** 当前渲染的卡片数（验收断言/Robolectric 用；最后一行占位 View 不计）。 */
    val renderedCardCount: Int
        get() {
            var cards = 0
            for (i in 0 until feed.childCount) {
                val row = feed.getChildAt(i) as? LinearLayout ?: continue
                for (j in 0 until row.childCount) {
                    if (row.getChildAt(j) is ShelfRecommendCardView) cards++
                }
            }
            return cards
        }

    private companion object {
        /** 双列（原版 014 首行两卡 x32–529 / 550–1047）。 */
        const val COLUMNS: Int = 2
    }
}

/**
 * 「为你推荐」书卡（原版 014：封面 498×697 + `#F7F7F7` 信息区 273px）。
 *
 * 封面为 `color_dominate` 色块占位（不复制原版封面素材，C-01 约束）；
 * 「爆款」角标 / 评分白字 / 书名 14sp / 简介 12sp 两行 / 榜单双色角标按原版帧结构绘制。
 */
internal class ShelfRecommendCardView(context: Context) : LinearLayout(context) {

    var onBookClick: ((String) -> Unit)? = null

    private val cover = RecommendCoverView(context)
    private val hotBadge = TextView(context).apply {
        text = ShelfRecommendSpec.HOT_BADGE
        setTextSp(12f)
        setTextColor(Tokens.Colors.BADGE_HOT_TEXT)
        gravity = Gravity.CENTER
        background = context.rounded(Tokens.Colors.BADGE_HOT, ShelfRecommendSpec.BADGE_RADIUS_DP)
        setPadding(context.dp(4), context.dp(1), context.dp(4), context.dp(1))
        includeFontPadding = false
    }
    private val scoreText = TextView(context).apply {
        setTextSp(16f)
        setTextColor(0xFFFFFFFF.toInt())
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        includeFontPadding = false
    }
    private val nameText = TextView(context).apply {
        setTextSp(Tokens.TypeSizes.SIZE_14.toFloat())
        setTextColor(AppSkin.primaryText())
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        includeFontPadding = false
    }
    private val descText = TextView(context).apply {
        setTextSp(12f)
        setTextColor(AppSkin.secondaryText())
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        setLineSpacing(0f, 1.15f)
        includeFontPadding = false
    }
    private val rankTag = TextView(context).apply {
        setTextSp(12f)
        gravity = Gravity.CENTER
        includeFontPadding = false
        setPadding(context.dp(6), context.dp(1), context.dp(6), context.dp(1))
        background = context.rounded(
            if (AppSkin.isDark()) AppSkin.cardBackground() else ShelfRecommendSpec.RANK_BG_LIGHT,
            ShelfRecommendSpec.BADGE_RADIUS_DP
        )
    }
    private var bookId: String = ""

    init {
        orientation = VERTICAL
        background = context.rounded(
            if (AppSkin.isDark()) AppSkin.cardBackground() else ShelfRecommendSpec.CARD_INFO_BG_LIGHT,
            ShelfRecommendSpec.CARD_RADIUS_DP
        )
        clipToOutline = true
        isClickable = true
        setOnClickListener { if (bookId.isNotEmpty()) onBookClick?.invoke(bookId) }

        val coverContainer = FrameLayout(context)
        coverContainer.addView(
            cover,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        coverContainer.addView(
            hotBadge,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply { setMargins(context.dp(10), context.dp(10), 0, 0) }
        )
        coverContainer.addView(
            scoreText,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.START
            ).apply { setMargins(context.dp(8), 0, 0, context.dp(8)) }
        )
        addView(coverContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val info = LinearLayout(context).apply {
            orientation = VERTICAL
            val pad = context.dp(ShelfRecommendSpec.CARD_PADDING_DP)
            setPadding(pad, pad, pad, pad)
        }
        info.addView(nameText, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        info.addView(
            descText,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = context.dp(6)
            }
        )
        info.addView(
            rankTag,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = context.dp(8)
            }
        )
        addView(info, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    /** 绑定卡片数据（所有文本/角标来自 mock 书；榜单名次为推断项）。 */
    fun bind(card: ShelfRecommendCard) {
        bookId = card.bookId
        cover.bind(card.name, card.coverHex)
        hotBadge.visibility = if (card.showHotBadge) VISIBLE else GONE
        scoreText.text = card.scoreText
        scoreText.visibility = if (card.scoreText.isNotEmpty()) VISIBLE else GONE
        nameText.text = card.name
        descText.text = card.description
        descText.visibility = if (card.description.isNotEmpty()) VISIBLE else GONE
        rankTag.text = rankSpannable(card.rankLabel)
        rankTag.visibility = if (card.rankLabel.isNotEmpty()) VISIBLE else GONE
    }

    /** 「巅峰榜」绿 + 「No.N」橙（原版 014 角标双色；最小实现不还原浅底渐变）。 */
    private fun rankSpannable(label: String): CharSequence {
        val split = label.indexOf("No.")
        if (split <= 0) return label
        val span = SpannableString(label)
        span.setSpan(
            ForegroundColorSpan(ShelfRecommendSpec.RANK_ORANGE),
            split,
            label.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        span.setSpan(
            ForegroundColorSpan(ShelfRecommendSpec.RANK_GREEN),
            0,
            split,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        return span
    }

    private fun TextView.setTextSp(sp: Float) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
    }
}

/**
 * 「为你推荐」封面占位（mock 无真实封面图，C-01）：主色块 + 底部黑色渐变 + 书名首二字。
 *
 * 尺寸按 1.40 高宽比由宽度反推（原版 014 首行封面 498×697px）。
 */
internal class RecommendCoverView(context: Context) : View(context) {

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
    }
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var label: String = ""
    private var coverColor: Int = 0xFFCCCCCC.toInt()
    private var shadeShader: Shader? = null

    /** 绑定书名与主色（主色缺省为浅灰占位）。 */
    fun bind(name: String, colorHex: String) {
        label = name.trim().take(2)
        coverColor = parseColor(colorHex)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val height = when {
            heightMode == MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            widthMode == MeasureSpec.EXACTLY || widthMode == MeasureSpec.AT_MOST ->
                (width * ShelfRecommendSpec.COVER_RATIO).toInt().coerceAtLeast(1)
            else -> (resources.displayMetrics.density * 90).toInt()
        }
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        labelPaint.textSize = (w * 0.20f).coerceIn(dp(12f), dp(40f))
        shadeShader = LinearGradient(
            0f, h * 0.60f, 0f, h.toFloat(),
            0x00000000, 0x66000000,
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        backgroundPaint.shader = null
        backgroundPaint.color = coverColor
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        shadeShader?.let {
            shadePaint.shader = it
            canvas.drawRect(0f, height * 0.60f, width.toFloat(), height.toFloat(), shadePaint)
        }
        if (label.isNotEmpty()) {
            val baseline = height * 0.5f - (labelPaint.descent() + labelPaint.ascent()) / 2f
            canvas.drawText(label, width / 2f, baseline, labelPaint)
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    /** 解析 `#RRGGBB`；非法/空值回退浅灰（不编造主色）。 */
    private fun parseColor(hex: String): Int {
        val normalized = hex.trim()
        if (!normalized.startsWith("#") || normalized.length != 7) return 0xFFCCCCCC.toInt()
        return try {
            val rgb = normalized.substring(1).toLong(16)
            0xFF000000.toInt() or rgb.toInt()
        } catch (_: NumberFormatException) {
            0xFFCCCCCC.toInt()
        }
    }
}
