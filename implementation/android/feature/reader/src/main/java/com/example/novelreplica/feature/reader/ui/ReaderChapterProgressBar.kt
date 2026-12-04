package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette

/**
 * 阅读菜单章节进度条（task-23 / VS-P2-08 / VS-P2-16）。
 *
 * 原版 023 实测：**52px 高胶囊轨道 `#DAD6C1` + 白色圆形滑块**（两侧"上一章/下一章"），
 * 菜单内**没有**"1/30 章"文本。复刻此前是 4–6px 细线 + 橙色圆点 + 多余文本，
 * 本类按实测重做：
 * - 轨道高 [TRACK_HEIGHT_DP]（52px @420dpi ≈ 19.8dp），胶囊两端全圆角；
 * - 滑块直径 [THUMB_DIAMETER_DP]（32dp，白色实心圆）；
 * - 触摸：按下/拖动实时更新（只重绘，不回调跳章），松手才回调 [onSeekFinished]（避免拖一次跳多章）；
 * - 无填充色（原版轨道整段同色），品牌橙不参与（VS-P2-16）。
 */
class ReaderChapterProgressBar(context: Context) : View(context) {

    /** 松手后回调目标进度 0..[max]。 */
    var onSeekFinished: ((progress: Int) -> Unit)? = null

    /** 拖动过程中的进度变化（用于外部提示；可空）。 */
    var onProgressChanged: ((progress: Int) -> Unit)? = null

    /** 拖动结束回调（含起止，供测试/日志）。 */
    var onTrackingEnded: (() -> Unit)? = null

    private var palette: ReaderThemePalette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFFFFF.toInt()
    }
    private val thumbStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(0.7f)
        color = 0x1A000000
    }
    private val trackRect = RectF()

    /** 当前进度 0..[max]。 */
    var progress: Int = 0
        private set

    var max: Int = DEFAULT_MAX
        private set

    private var tracking: Boolean = false

    init {
        isClickable = true
        setTint(palette)
    }

    /** 主题色：轨道 = 控件底（米黄主题 #DAD6C1），滑块固定白（原版实测）。 */
    fun setTint(newPalette: ReaderThemePalette) {
        palette = newPalette
        trackPaint.color = newPalette.controlBackground
        invalidate()
    }

    /** 绑定进度（外部数据驱动，不触发回调）。 */
    fun setProgress(newProgress: Int) {
        progress = newProgress.coerceIn(0, max)
        invalidate()
    }

    fun setMax(newMax: Int) {
        max = newMax.coerceAtLeast(1)
        progress = progress.coerceIn(0, max)
        invalidate()
    }

    val fraction: Float get() = progress.toFloat() / max.toFloat()

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                tracking = true
                updateFromX(event.x)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (tracking) updateFromX(event.x)
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (tracking) {
                    updateFromX(event.x)
                    tracking = false
                    parent?.requestDisallowInterceptTouchEvent(false)
                    onTrackingEnded?.invoke()
                    onSeekFinished?.invoke(progress)
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun updateFromX(x: Float) {
        val horizontalInset = thumbRadiusPx()
        val usable = (width - horizontalInset * 2f).coerceAtLeast(1f)
        val fraction = ((x - horizontalInset) / usable).coerceIn(0f, 1f)
        val newProgress = (fraction * max).toInt()
        if (newProgress != progress) {
            progress = newProgress
            onProgressChanged?.invoke(progress)
        }
        invalidate()
    }

    private fun thumbRadiusPx(): Float = dp(THUMB_DIAMETER_DP / 2f)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val trackHeight = dp(TRACK_HEIGHT_DP).coerceAtMost(h)
        val trackTop = (h - trackHeight) / 2f
        val radius = thumbRadiusPx()
        // 轨道左右各留出滑块半径，保证滑块圆心可到达 0%/100% 且不越界。
        val left = radius
        val right = w - radius
        trackRect.set(left, trackTop, right.coerceAtLeast(left + 1f), trackTop + trackHeight)
        canvas.drawRoundRect(trackRect, trackHeight / 2f, trackHeight / 2f, trackPaint)

        val centerX = left + (right - left) * fraction
        val centerY = h / 2f
        canvas.drawCircle(centerX, centerY, radius, thumbPaint)
        canvas.drawCircle(centerX, centerY, radius, thumbStrokePaint)
    }

    private fun dp(value: Number): Float = value.toFloat() * resources.displayMetrics.density

    companion object {
        /** 轨道高度（原版实测 52px @420dpi ≈ 19.8dp）。 */
        const val TRACK_HEIGHT_DP: Float = 19.8f

        /** 滑块直径（报告建议 32dp）。 */
        const val THUMB_DIAMETER_DP: Float = 32f

        /** 进度满量程（1000 等分，章节数无关）。 */
        const val DEFAULT_MAX: Int = 1000

        /** 纯函数：触摸 x → 进度（0..max），供 JVM 单测（不依赖 View 测量）。 */
        fun progressForTouch(x: Float, widthPx: Float, thumbRadiusPx: Float, max: Int): Int {
            if (widthPx <= 0f || max <= 0) return 0
            val usable = (widthPx - thumbRadiusPx * 2f).coerceAtLeast(1f)
            val fraction = ((x - thumbRadiusPx) / usable).coerceIn(0f, 1f)
            return (fraction * max).toInt()
        }
    }
}
