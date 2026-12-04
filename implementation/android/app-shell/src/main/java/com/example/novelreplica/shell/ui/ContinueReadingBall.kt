package com.example.novelreplica.shell.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout

/**
 * 悬浮球（task-23 / VS-P2-03：首页 / 我的 / 书架三页共用的橙色圆形入口）。
 *
 * 原版 010 实测：116×116px（= **44dp**）橙色圆，bbox (933,2126)–(1048,2241)，
 * 即距右 12dp、圆心在底栏之上 44px。复刻此前三页均无（橙色像素 0）。
 *
 * 真实行为：点击「继续阅读」——读取最近阅读/书架第一本并直接打开阅读器；
 * 没有阅读记录时给明确提示（不是无响应假按钮）。
 */
class ContinueReadingBall @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    /** 点击悬浮球。 */
    var onTap: (() -> Unit)? = null

    private val ball = FrameLayout(context).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ORANGE)
        }
        setOnClickListener { onTap?.invoke() }
    }
    private val icon = BookIconView(context)

    init {
        addView(ball, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        val iconSize = dp(22)
        ball.addView(icon, LayoutParams(iconSize, iconSize, Gravity.CENTER))
        contentDescription = "继续阅读"
        isClickable = true
        setOnClickListener { onTap?.invoke() }
    }

    /**
     * 视觉尺寸 44dp（原版 116px @420dpi）。
     *
     * **必须走 `super.onMeasure`**：本轮（task-28）实测发现旧实现只调
     * `setMeasuredDimension` 而跳过 `FrameLayout` 的子 View 测量，导致内部圆球
     * FrameLayout 与书本图标一直是 `0,0-0,0`（`dumpsys activity top` 可复现），
     * 悬浮球因此「存在但不可见」——v2 截图里 (990,2183) 仍是白色。
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = dp(DIAMETER_DP)
        super.onMeasure(
            View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        )
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    /** 白色书本图标（自绘：翻开的两页 + 中缝）。 */
    private class BookIconView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val path = Path()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width <= 0 || height <= 0) return
            paint.strokeWidth = width * 0.09f
            val left = width * 0.12f
            val right = width * 0.88f
            val top = height * 0.2f
            val bottom = height * 0.82f
            path.reset()
            path.moveTo(width * 0.5f, top + height * 0.08f)
            path.cubicTo(width * 0.38f, top, width * 0.24f, top, left, top + height * 0.1f)
            path.lineTo(left, bottom)
            path.cubicTo(width * 0.24f, bottom - height * 0.08f, width * 0.38f, bottom - height * 0.08f, width * 0.5f, bottom - height * 0.06f)
            path.cubicTo(width * 0.62f, bottom - height * 0.08f, width * 0.76f, bottom - height * 0.08f, right, bottom)
            path.lineTo(right, top + height * 0.1f)
            path.cubicTo(width * 0.76f, top, width * 0.62f, top, width * 0.5f, top + height * 0.08f)
            canvas.drawPath(path, paint)
            path.reset()
            path.moveTo(width * 0.5f, top + height * 0.1f)
            path.lineTo(width * 0.5f, bottom - height * 0.06f)
            canvas.drawPath(path, paint)
        }
    }

    companion object {
        /** 球直径 44dp（原版 116px @420dpi）。 */
        const val DIAMETER_DP: Int = 44

        /** 距右 12dp（原版 1080−1048=32px）。 */
        const val MARGIN_END_DP: Int = 12

        /** 距底 = 底栏 44dp + 16dp（原版球底 2241，底栏上沿 2285 → 44px）。 */
        const val MARGIN_BOTTOM_DP: Int = 60

        /**
         * 悬浮球橙色（task-28 按证据修正）。
         *
         * 原版 010 实测球心 `(990,2183)=#FC7B3B`（`ACC-final-001` V-HOME-05 同值），
         * 比品牌纯色 `#FA6725` 更亮；旧实现用品牌橙导致球体像素也被判为差异。
         */
        val ORANGE: Int = 0xFFFC7B3B.toInt()
    }
}

/**
 * 悬浮球显示策略（纯 Kotlin，JVM 单测覆盖）。
 *
 * 原版实测：首页（010）/ 我的（015）/ 书架（053、014）三页有悬浮球；
 * 分类页与阅读器 / 搜索 / 榜单等二级页没有。
 */
object FloatingBallPolicy {

    /** 是否显示悬浮球（[tabName] 为 `ShellTab.name`）。 */
    fun isVisible(tabName: String): Boolean = when (tabName) {
        "HOME", "SHELF", "MINE" -> true
        else -> false
    }
}
