package com.example.novelreplica.feature.mine

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView
import android.widget.Toast
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.core.ui.tokens.Tokens
import kotlin.math.roundToInt

/** dp → px。 */
internal fun Context.dp(value: Number): Int = (value.toFloat() * resources.displayMetrics.density).roundToInt()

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

/** 圆角纯色背景（卡 8dp / 胶囊=高的一半）。 */
internal fun Context.rounded(color: Int, radiusDp: Number, strokeColor: Int? = null, strokeDp: Number = 0): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
    }

/** 圆形背景（头像/图标占位，胶囊半径 = 尺寸/2）。 */
internal fun Context.circle(color: Int): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
}

/**
 * 顶部渐变（日间按 `pages/05-tab-mine.md §3` 实测 `#F4F7F4 → #EDF7EB`；
 * 夜间由 [AppSkin] 给深色板，task-24 / ACC-005）。
 */
internal fun Context.mineHeaderGradient(): GradientDrawable = GradientDrawable(
    GradientDrawable.Orientation.TOP_BOTTOM,
    intArrayOf(AppSkin.mineTopColor(top = true), AppSkin.mineTopColor(top = false))
)

/** 实心品牌橙胶囊按钮（设置页/占位页 CTA）。 */
internal fun Context.orangePill(label: String, heightDp: Int = 40, onClick: () -> Unit): TextView =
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

/** 缓存大小格式化（设置页「清理缓存」）。 */
internal fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "0 B"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(java.util.Locale.ROOT, "%.1f KB", bytes / 1024.0)
    else -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
}

/**
 * 我的页搜索条内的放大镜图标（task-38 / P19，B-10）。
 *
 * 原版 055 帧搜索条左侧为线条放大镜；复刻此前**完全没有图标**。
 * 这里用 Canvas 自绘（圆环 + 手柄），不复制原版 drawable 资源，颜色随皮肤。
 */
internal class MineSearchGlyphView(context: android.content.Context) : View(context) {

    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = context.dp(1.6f).toFloat()
        strokeCap = android.graphics.Paint.Cap.ROUND
        color = AppSkin.tertiaryText()
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        // 圆环：占 68% 边长，圆心略偏左上，给右下手柄留位置。
        val radius = size * 0.30f
        val cx = width / 2f - size * 0.07f
        val cy = height / 2f - size * 0.07f
        canvas.drawCircle(cx, cy, radius, paint)
        val startX = cx + radius * 0.70f
        val startY = cy + radius * 0.70f
        canvas.drawLine(startX, startY, width - size * 0.06f, height - size * 0.06f, paint)
    }
}

