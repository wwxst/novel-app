package com.example.novelreplica.feature.search

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import kotlin.math.roundToInt

/** dp → px。 */
internal fun Context.dp(value: Number): Int = (value.toFloat() * resources.displayMetrics.density).roundToInt()

/** View 内直接调用（FlowLayout 等自绘 ViewGroup 的 onMeasure/onLayout 里用）。 */
internal fun View.dp(value: Number): Int = context.dp(value)

internal fun Context.textView(
    text: CharSequence,
    sp: Number,
    color: Int,
    bold: Boolean = false
): TextView = TextView(this).apply {
    this.text = text
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp.toFloat())
    setTextColor(color)
    includeFontPadding = false
    if (bold) setTypeface(typeface, Typeface.BOLD)
}

/** 圆角纯色背景（卡片半径 8dp / 书封 6dp / 胶囊 = 高的一半）。 */
internal fun Context.rounded(color: Int, radiusDp: Number, strokeColor: Int? = null, strokeDp: Number = 0): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
    }

/**
 * 品牌渐变胶囊（`visual-spec.md §1`：主 CTA 用横向 `#FE8546 → #FA6B29`，
 * 实测 `020` 空态「去书城逛逛」；纯色 `#FA6725` 只用于文字链接/小标签）。
 */
internal fun Context.brandGradientPill(radiusDp: Number): GradientDrawable = GradientDrawable(
    GradientDrawable.Orientation.LEFT_RIGHT,
    intArrayOf(0xFFFE8546.toInt(), 0xFFFA6B29.toInt())
).apply {
    shape = GradientDrawable.RECTANGLE
    cornerRadius = dp(radiusDp).toFloat()
}

/** 关键词高亮：[SpannableString] 中匹配片段染品牌橙（`pages/06-search.md §3`）。 */
internal fun highlightKeyword(text: String, query: String): CharSequence {
    if (query.isBlank() || text.isEmpty()) return text
    val spans = SearchMatch.split(text, query)
    if (spans.none { it.matched }) return text
    val spannable = SpannableString(text)
    var offset = 0
    spans.forEach { span ->
        if (span.matched) {
            spannable.setSpan(
                ForegroundColorSpan(Tokens.Colors.BRAND_ORANGE),
                offset,
                offset + span.text.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        offset += span.text.length
    }
    return spannable
}

/** `color_dominate`（如 `#383030`）解析；非法值回退页面灰色，坏数据不崩溃。 */
internal fun parseColorOrNull(value: String?): Int? {
    val text = value?.trim().orEmpty()
    if (text.isEmpty()) return null
    return runCatching { Color.parseColor(text) }.getOrNull()
}

/** 结果卡元信息：分类 · 连载/完结 · 字数（`visual-spec.md §2` 列表元信息 12sp `#999`）。 */
internal fun metaLine(book: com.example.novelreplica.core.model.BookSummary): String = buildString {
    if (book.category.isNotBlank()) append(book.category).append(" · ")
    append(if (book.isFinished) "已完结" else "连载中")
    append(" · ").append(WordCountFormatter.format(book.wordNumber))
}

/**
 * 自动换行的标签容器（搜索发现 chip / 热词）。
 *
 * 原版搜索页 chip 用 Compose 流式布局，复刻用最小自绘 ViewGroup 实现同样的换行行为；
 * chip 无边框、浅底圆角（`visual-spec.md §4` 筛选 chip 无边框）。
 */
internal class FlowLayout(context: Context) : ViewGroup(context) {

    private val horizontalGap: Int = dp(8)
    private val verticalGap: Int = dp(8)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val availableWidth = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        var lineWidth = 0
        var lineHeight = 0
        var totalHeight = paddingTop + paddingBottom
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == GONE) continue
            child.measure(
                MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            )
            val childWidth = child.measuredWidth.coerceAtMost(availableWidth)
            val childHeight = child.measuredHeight
            if (lineWidth > 0 && lineWidth + horizontalGap + childWidth > availableWidth) {
                totalHeight += lineHeight + verticalGap
                lineWidth = childWidth
                lineHeight = childHeight
            } else {
                lineWidth = if (lineWidth == 0) childWidth else lineWidth + horizontalGap + childWidth
                lineHeight = lineHeight.coerceAtLeast(childHeight)
            }
        }
        if (childCount > 0) totalHeight += lineHeight
        setMeasuredDimension(
            MeasureSpec.getSize(widthMeasureSpec),
            resolveSize(totalHeight, heightMeasureSpec)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val availableWidth = r - l - paddingLeft - paddingRight
        var x = paddingLeft
        var y = paddingTop
        var lineHeight = 0
        for (index in 0 until childCount) {
            val child = getChildAt(index)
            if (child.visibility == GONE) continue
            val childWidth = child.measuredWidth
            val childHeight = child.measuredHeight
            if (x > paddingLeft && x + childWidth > paddingLeft + availableWidth) {
                x = paddingLeft
                y += lineHeight + verticalGap
                lineHeight = 0
            }
            child.layout(x, y, x + childWidth, y + childHeight)
            x += childWidth + horizontalGap
            lineHeight = lineHeight.coerceAtLeast(childHeight)
        }
    }
}

/** 搜索页 chip（浅底圆角、14sp 黑字、无边框）。 */
internal fun Context.discoveryChip(label: String, onClick: (String) -> Unit): TextView =
    textView(label, Tokens.TypeSizes.SIZE_14, AppSkin.primaryText()).apply {
        setPadding(dp(14), dp(8), dp(14), dp(8))
        background = rounded(0xFFF2F2F2.toInt(), 8)
        isClickable = true
        setOnClickListener { onClick(label) }
    }

/** 空态/错误态的主 CTA：品牌渐变胶囊 + 白字（`visual-spec.md §8.9`）。 */
internal fun Context.brandPillButton(label: String, heightDp: Int = 40, onClick: () -> Unit): TextView =
    textView(label, Tokens.TypeSizes.SIZE_14, Tokens.Colors.BADGE_HOT_TEXT, bold = true).apply {
        gravity = android.view.Gravity.CENTER
        setPadding(dp(24), 0, dp(24), 0)
        background = brandGradientPill(heightDp / 2)
        isClickable = true
        setOnClickListener { onClick() }
        minimumHeight = dp(heightDp)
    }

/** 通用不可见 padding（避免外部直接调 setPadding 时单位混淆）。 */
internal fun View.setPaddingDp(left: Number = 0, top: Number = 0, right: Number = 0, bottom: Number = 0) {
    setPadding(context.dp(left), context.dp(top), context.dp(right), context.dp(bottom))
}

/**
 * 漫剧榜占位封面（task-29 / P11）：44×66dp（原版实测 116×173px，2:3）圆角 8dp 渐变色块
 * + 居中播放三角。
 *
 * 原版是剧照缩略图（受版权保护，不复用）；复刻用确定性渐变色 + 自绘三角占位，
 * 让右榜条目具备与原版一致的「封面 + 剧名 + 类型·集数」结构，而不是假图/空白。
 */
internal class DramaCoverView(
    context: Context,
    startColor: Int,
    endColor: Int
) : View(context) {

    private val card = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(startColor, endColor)
    ).apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = context.dp(SearchEntryLayout.DRAMA_COVER_RADIUS_DP).toFloat()
    }

    private val trianglePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xE6FFFFFF.toInt()
        style = Paint.Style.FILL
    }

    private val triangle = Path()

    override fun onDraw(canvas: Canvas) {
        card.setBounds(0, 0, width, height)
        card.draw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = width * 0.16f
        triangle.reset()
        triangle.moveTo(cx - radius * 0.6f, cy - radius)
        triangle.lineTo(cx - radius * 0.6f, cy + radius)
        triangle.lineTo(cx + radius * 0.95f, cy)
        triangle.close()
        canvas.drawPath(triangle, trianglePaint)
    }
}
