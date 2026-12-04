package com.example.novelreplica.feature.shelf

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import com.example.novelreplica.core.ui.tokens.Tokens
import kotlin.math.roundToInt

/** dp → px。 */
internal fun Context.dp(value: Number): Int = (value.toFloat() * resources.displayMetrics.density).roundToInt()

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

/** 圆角纯色背景（卡 8dp / 书封 6dp / 胶囊=高的一半）。 */
internal fun Context.rounded(color: Int, radiusDp: Number, strokeColor: Int? = null, strokeDp: Number = 0): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
    }

/**
 * 实心品牌橙胶囊按钮（书架空态「去书城找书」实测为**纯色** `#FA6725`，
 * 与搜索空态的品牌渐变不同，见 `visual-spec.md §3`）。
 */
internal fun Context.solidOrangePill(label: String, heightDp: Int = 40, onClick: () -> Unit): TextView =
    textView(label, Tokens.TypeSizes.SIZE_14, Tokens.Colors.BADGE_HOT_TEXT, bold = true).apply {
        gravity = Gravity.CENTER
        setPadding(dp(24), 0, dp(24), 0)
        background = rounded(Tokens.Colors.BRAND_ORANGE, heightDp / 2)
        isClickable = true
        setOnClickListener { onClick() }
        minimumHeight = dp(heightDp)
    }

internal fun View.setPaddingDp(left: Number = 0, top: Number = 0, right: Number = 0, bottom: Number = 0) {
    setPadding(context.dp(left), context.dp(top), context.dp(right), context.dp(bottom))
}

internal fun Context.toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

/**
 * 固定宽高比的封面容器：宽 = 网格列宽，高 = 宽 × [ratio]（`COVER_HEIGHT_RATIO = 1.5` → 2:3）。
 * 网格 3 列时列宽由 `GridLayoutManager` 决定，因此不能在布局里写死 dp。
 */
internal class AspectRatioFrameLayout(
    context: Context,
    private val ratio: Float = ShelfMetrics.COVER_HEIGHT_RATIO
) : FrameLayout(context) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = (width * ratio).roundToInt() + paddingTop + paddingBottom
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
        )
    }
}

/**
 * 登录条人像图标（task-38 / P19，原版 014 登录条左侧人像）。
 *
 * Canvas 自绘（头 + 肩弧），不复制原版 drawable 资源；颜色取主文字色。
 */
internal class ShelfPersonIconView(context: Context) : View(context) {

    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = context.dp(1.6f).toFloat()
        strokeCap = android.graphics.Paint.Cap.ROUND
        color = com.example.novelreplica.core.ui.tokens.AppSkin.secondaryText()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        val cx = width / 2f
        // 头：圆
        canvas.drawCircle(cx, height * 0.34f, size * 0.18f, paint)
        // 肩：下半圆弧
        val rect = android.graphics.RectF(
            cx - size * 0.32f,
            height * 0.62f,
            cx + size * 0.32f,
            height * 0.62f + size * 0.62f
        )
        canvas.drawArc(rect, 200f, 140f, false, paint)
    }
}

/**
 * 书架 header 放大镜图标（task-40 / P21，B-08 / VS-P3-10 收口）。
 *
 * 原版 014 `iv_bookshelf_search [880,79][943,142]`（63×63px=24dp 槽），
 * 墨迹 bbox **x888–934 / y84–131（47×47px）** → 圆环 + 手柄自绘，不复制原版 drawable。
 */
internal class ShelfSearchIconView(context: Context) : View(context) {

    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = context.dp(ShelfHeaderSpec.ICON_STROKE_DP).toFloat()
        strokeCap = android.graphics.Paint.Cap.ROUND
        color = com.example.novelreplica.core.ui.tokens.AppSkin.primaryText()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val glyph = minOf(width, height) * ShelfHeaderSpec.SEARCH_GLYPH_SIZE_FRACTION
        if (glyph <= 0f) return
        val cx = width / 2f - glyph * 0.06f
        val cy = height / 2f - glyph * 0.06f
        val radius = glyph * 0.34f
        canvas.drawCircle(cx, cy, radius, paint)
        val startX = cx + radius * 0.72f
        val startY = cy + radius * 0.72f
        canvas.drawLine(startX, startY, width / 2f + glyph * 0.44f, height / 2f + glyph * 0.44f, paint)
    }
}

/**
 * 书架 header「⋮」溢出图标（task-40 / P21，B-08 / VS-P3-10 收口）。
 *
 * 原版 014 `iv_bookshelf_more [964,79][1027,142]`；墨迹为 3 个实心圆点
 * **x1011–1020（直径 10px）/ y86–94、105–114、125–133**，即点列中心在槽内偏右
 * （中心 x1015.5，槽中心 995.5，偏 +20px → [ShelfHeaderSpec.MORE_DOTS_CENTER_X_FRACTION]）。
 * 点击行为见 `ShelfFragment.buildNormalHeader`（弹出真实编辑/筛选菜单，非静默）。
 */
internal class ShelfMoreIconView(context: Context) : View(context) {

    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.FILL
        color = com.example.novelreplica.core.ui.tokens.AppSkin.primaryText()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        val cx = width * ShelfHeaderSpec.MORE_DOTS_CENTER_X_FRACTION
        val cy = height / 2f
        val radius = size * ShelfHeaderSpec.MORE_DOT_RADIUS_FRACTION
        val pitch = size * ShelfHeaderSpec.MORE_DOT_PITCH_FRACTION
        canvas.drawCircle(cx, cy - pitch, radius, paint)
        canvas.drawCircle(cx, cy, radius, paint)
        canvas.drawCircle(cx, cy + pitch, radius, paint)
    }
}
