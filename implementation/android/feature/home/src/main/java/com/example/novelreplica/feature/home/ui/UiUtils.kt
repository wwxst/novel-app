package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import kotlin.math.roundToInt

/** dp → px（以 420dpi/2.625 为基线时与实测一致；设备密度自适应）。 */
fun Context.dpInt(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

/** dp（Float）→ px。 */
fun Context.dpFloat(value: Float): Float = value * resources.displayMetrics.density

/** 圆角矩形背景（无阴影；原版首页卡片/胶囊均无投影）。 */
fun Context.roundRect(color: Int, radiusDp: Float): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = dpFloat(radiusDp)
    }

/** 仅顶部两角圆角（底部弹层，实测顶角 16.8dp ≈ 16dp）。 */
fun Context.topRoundedRect(color: Int, radiusDp: Float): GradientDrawable {
    val r = dpFloat(radiusDp)
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
    }
}

/** 统一设置字号（sp）。 */
fun TextView.setTextSp(sp: Float) {
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
}

/** 统一样式化 TextView 的简写。 */
fun Context.textView(
    text: String,
    sp: Float,
    color: Int,
    bold: Boolean = false,
    maxLines: Int = 1
): TextView = TextView(this).apply {
    this.text = text
    setTextSp(sp)
    setTextColor(color)
    if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    this.maxLines = maxLines
    includeFontPadding = false
}

/** 透明色常量（避免各处硬编码）。 */
object UiColors {
    val TRANSPARENT: Int = Color.TRANSPARENT
    /** 深链接/「更多」蓝字（`token_blue_link_light`，`core:ui` 未导出该 token，先落字面值）。 */
    val BLUE_LINK: Int = 0xFF1367C8.toInt()
    /** 负反馈 chip 底色（实测 `#F7F7F7`）。 */
    val CHIP_BG: Int = 0xFFF7F7F7.toInt()
    /** 频道筛选 chip 底色（实测 `#EEEEEE`）。 */
    val FILTER_CHIP_BG: Int = 0xFFEEEEEE.toInt()
    /** 深灰文字（chip 文案）。 */
    val TEXT_CHIP: Int = 0xFF333333.toInt()
    /** 弹层把手灰。 */
    val HANDLE: Int = 0xFFD8D8D8.toInt()
}

/** 设置透明点击背景（去 ripple，原版 tab/书卡均无按压态）。 */
fun View.clearFeedback() {
    isFocusable = true
    isClickable = true
    // 不使用 Material ripple：background 由调用方设置纯色/圆角。
    foreground = null
}
