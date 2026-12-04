package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette

/**
 * 阅读页「听书」悬浮球（task-31 / P12 闭环 VS-P1-03 / V-MENU-02）。
 *
 * 原版 023（菜单展开态）实测：147×147px（= **56dp** @420dpi）圆形，bbox
 * `(891,1874)–(1037,2020)`，**深棕底 `#715E40`** + **暖白「听」字 `#FFF1E0`**。
 * 原版 022（菜单收起）/ 024（目录）同区域无球 → 本控件只在菜单展开时可见
 * （由 `ReaderActivity` 经 [ReaderTtsBallSpec.isVisible] 控制）。
 *
 * P12 根因修复：旧实现把 `visibility = View.GONE` 写进了
 * `LayoutParams(...).apply { ... }` 的 lambda —— 该 lambda 内没有 `visibility` 属性，
 * Kotlin 解析到**外层 `ReaderTtsBallView.visibility`**，于是整个球恒为 GONE
 * （设备 `dumpsys activity top` 实证 `G.E...... 0,0-0,0`）。本轮把暂停图标可见性
 * 显式写到 `pauseIcon` 上，并补 `onMeasure` 保证 56dp 视觉尺寸。
 *
 * 行为（不允许无响应假按钮）：点击 → 由 `ReaderActivity.toggleTts()` 播放/暂停当前页；
 * 引擎不可用时由控制器回调弹明确降级提示。
 */
class ReaderTtsBallView(context: Context) : FrameLayout(context) {

    /** 点击悬浮球（播放/暂停切换）。 */
    var onTap: (() -> Unit)? = null

    private var playing: Boolean = false
    private var palette: ReaderThemePalette? = null

    /** 「听」字（idle 态）。 */
    private val glyph: TextView = TextView(context).apply {
        text = ReaderTtsBallSpec.GLYPH
        setTextSize(TypedValue.COMPLEX_UNIT_SP, ReaderTtsBallSpec.GLYPH_SP)
        setTextColor(ReaderTtsBallSpec.GLYPH_COLOR)
        includeFontPadding = false
        gravity = Gravity.CENTER
    }

    /** 播放态：暂停双竖条（暖白，与「听」字同色）。 */
    private val pauseIcon: View = object : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width <= 0 || height <= 0) return
            val barWidth = width * ReaderTtsBallSpec.PAUSE_BAR_WIDTH_RATIO
            val barHeight = height * ReaderTtsBallSpec.PAUSE_BAR_HEIGHT_RATIO
            val top = (height - barHeight) / 2f
            paint.color = ReaderTtsBallSpec.GLYPH_COLOR
            canvas.drawRoundRect(
                width * 0.32f, top, width * 0.32f + barWidth, top + barHeight,
                barWidth / 2f, barWidth / 2f, paint
            )
            canvas.drawRoundRect(
                width * 0.62f, top, width * 0.62f + barWidth, top + barHeight,
                barWidth / 2f, barWidth / 2f, paint
            )
        }
    }

    init {
        contentDescription = "听书"
        isClickable = true
        setOnClickListener { onTap?.invoke() }
        background = ballBackground()
        addView(glyph, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(pauseIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        // P12 根因修复：可见性必须写在 pauseIcon 自己身上（旧代码误设到外层球 → 球恒 GONE）。
        pauseIcon.visibility = View.GONE
        glyph.visibility = View.VISIBLE
    }

    /** 视觉尺寸 56dp（原版 147px @420dpi）；走 `super.onMeasure` 保证子 View 也被测量。 */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = dp(ReaderTtsBallSpec.DIAMETER_DP)
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
        )
    }

    /**
     * 主题：球底固定深棕 `#715E40`、字/图标固定暖白 `#FFF1E0`（原版实测，不随纸色主题变化），
     * 因此这里只记录主题，保证外部调用契约不变。
     */
    fun setTint(newPalette: ReaderThemePalette) {
        palette = newPalette
        if (pauseIcon.visibility == View.VISIBLE) pauseIcon.invalidate()
    }

    /** 播放态：暖白「听」⇄ 暂停双竖条。 */
    fun setPlaying(value: Boolean) {
        playing = value
        glyph.visibility = if (value) View.GONE else View.VISIBLE
        pauseIcon.visibility = if (value) View.VISIBLE else View.GONE
        pauseIcon.invalidate()
    }

    val isPlaying: Boolean get() = playing

    /** 当前可见性（验收/单测断言用）。 */
    val isBallVisible: Boolean get() = visibility == View.VISIBLE

    private fun ballBackground(): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(ReaderTtsBallSpec.BALL_COLOR)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        /** 球底色（原版 023 实测 `#715E40`）。 */
        val DEFAULT_BG: Int = ReaderTtsBallSpec.BALL_COLOR

        /** 球直径 56dp（原版 147×147px @420dpi）。 */
        const val DIAMETER_DP: Int = ReaderTtsBallSpec.DIAMETER_DP

        /** 距右 16dp（原版 bbox 右缘 1038 / 1080×2400）。 */
        const val MARGIN_END_DP: Int = ReaderTtsBallSpec.MARGIN_END_DP

        /** 距底 144dp（原版 bbox 下缘 2021 / 2400）。 */
        const val MARGIN_BOTTOM_DP: Int = ReaderTtsBallSpec.MARGIN_BOTTOM_DP
    }
}
