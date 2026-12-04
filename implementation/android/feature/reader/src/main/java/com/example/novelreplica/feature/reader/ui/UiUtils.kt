package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette
import kotlin.math.roundToInt

/** dp → px（避免每个 UI 类重复写 `resources.displayMetrics.density`）。 */
fun Context.dp(value: Number): Int = (value.toFloat() * resources.displayMetrics.density).roundToInt()

fun View.dp(value: Number): Int = context.dp(value)

/** 圆角纯色背景（胶囊/面板/色板共用）；`radiusDp` 建议传半个高度即可得到胶囊。 */
fun Context.roundedDrawable(
    color: Int,
    radiusDp: Number,
    strokeColor: Int? = null,
    strokeWidthDp: Number = 0f
): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    setColor(color)
    cornerRadius = dp(radiusDp).toFloat()
    if (strokeColor != null && strokeWidthDp.toFloat() > 0f) {
        setStroke(dp(strokeWidthDp), strokeColor)
    }
}

/** 面板底色 = 当前纸色（本 App 最显著差异化视觉，`reader-spec.md §3`）。 */
fun View.applyPaperBackground(palette: ReaderThemePalette) {
    setBackgroundColor(palette.menuBackground)
}

/** 统一的可点击绑定（无 ripple；原版按压态未实测，复刻保持静态）。 */
fun View.onTap(action: () -> Unit) {
    isClickable = true
    setOnClickListener { action() }
}

/** 文本控件快捷构造。 */
fun Context.textView(
    text: CharSequence,
    sp: Number,
    color: Int,
    bold: Boolean = false
): TextView = TextView(this).apply {
    this.text = text
    textSize = sp.toFloat()
    setTextColor(color)
    includeFontPadding = false
    if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
}

fun ViewGroup.MarginLayoutParams.setMarginsDp(
    context: Context,
    left: Number = 0,
    top: Number = 0,
    right: Number = 0,
    bottom: Number = 0
) {
    setMargins(context.dp(left), context.dp(top), context.dp(right), context.dp(bottom))
}

/** ARGB 颜色替换 alpha。 */
fun withAlpha(color: Int, alpha: Int): Int = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
