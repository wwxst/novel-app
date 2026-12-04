package com.example.novelreplica.feature.detail.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.widget.TextView
import kotlin.math.roundToInt

/** dp → px。 */
fun Context.dpPx(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

/** dp（Float）→ px。 */
fun Context.dpPx(value: Float): Float = value * resources.displayMetrics.density

/** 圆角矩形（无阴影）。 */
fun Context.roundRectBg(color: Int, radiusDp: Float): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = dpPx(radiusDp)
    }

/** 描边圆角胶囊（透明底）。 */
fun Context.strokePillBg(strokeColor: Int, strokeDp: Float, radiusDp: Float): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(0x00000000)
        setStroke(dpPx(strokeDp).roundToInt(), strokeColor)
        cornerRadius = dpPx(radiusDp)
    }

/** 统一 sp 字号。 */
fun TextView.setSp(sp: Float) {
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
}

/** 样式化 TextView。 */
fun Context.label(
    text: String,
    sp: Float,
    color: Int,
    bold: Boolean = false,
    maxLines: Int = 1
): TextView = TextView(this).apply {
    this.text = text
    setSp(sp)
    setTextColor(color)
    if (bold) setTypeface(typeface, Typeface.BOLD)
    this.maxLines = maxLines
    includeFontPadding = false
}

/** 详情扉页专用颜色（`core:ui` 未导出的实测值，仅本模块使用）。 */
object DetailColors {
    /** 阅读器米黄纸（默认主题，`E8E3CE`）。 */
    const val PAPER: Int = 0xFFE8E3CE.toInt()

    /** 简介/评论正文（`#141000`，`reader.text`）。 */
    const val INK: Int = 0xFF141000.toInt()

    /** 顶栏/页脚/提示次要文字（`#938E7C`，`reader.text.secondary`）。 */
    const val INK_SECONDARY: Int = 0xFF938E7C.toInt()

    /** 左滑提示胶囊描边（推断：纸上压深一档）。 */
    const val PILL_STROKE: Int = 0xFFB6AE93.toInt()

    /** 「更多」蓝字（`token_blue_link_light`，`core:ui` 未导出）。 */
    const val BLUE_LINK: Int = 0xFF1367C8.toInt()

    /** 简介标签胶囊底（`#DAD6C1`，`reader.track`）。 */
    const val TAG_BG: Int = 0xFFDAD6C1.toInt()

    /** 听书/关注胶囊底（`#FFFFFF`@60%）。 */
    const val PILL_BG: Int = 0x99FFFFFF.toInt()

    /** 「热门书评」卡片底（实测暖白胶囊 `#FAF2DE`，`reader.card.yellow`）。 */
    const val REVIEW_CARD_BG: Int = 0xFFFAF2DE.toInt()

    /** 星级金色（评论卡 ★5，实测 028 的暖金）。 */
    const val STAR_GOLD: Int = 0xFFC08A2E.toInt()

    /** 评论卡正文（`#141000` 纸色墨，与简介同色）。 */
    const val REVIEW_INK: Int = 0xFF141000.toInt()

    /** 「听书」胶囊底（原版 028 右上实测 `#FAF2DE`，VS-P2-05）。 */
    const val LISTEN_PILL_BG: Int = 0xFFFAF2DE.toInt()
}
