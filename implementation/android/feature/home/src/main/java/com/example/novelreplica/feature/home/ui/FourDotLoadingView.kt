package com.example.novelreplica.feature.home.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * 四点圆形加载动画（`feedback-states.md §5.5`、`gestures-and-transitions.md §4`）。
 *
 * 实测：冷启动/下拉刷新时内容区中央/顶部为**四点圆形 loading 动画**（橙红四色点，无文案、
 * 无骨架屏、无环形 ProgressBar）。本实现用于两种位置：整页加载居中 + 下拉刷新顶部。
 */
class FourDotLoadingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotColors = intArrayOf(
        0xFFFF8347.toInt(), // 橙
        0xFFFA6725.toInt(), // 品牌橙
        0xFFF64623.toInt(), // 爆款红
        0xFFFF9E5E.toInt() // 浅橙
    )
    private var phase: Float = 0f
    private var animator: ValueAnimator? = null

    init {
        setWillNotDraw(false)
    }

    private val dotRadius: Float get() = resources.displayMetrics.density * 3.2f
    private val dotGap: Float get() = resources.displayMetrics.density * 4.6f

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = ((dotRadius * 2f) * 4 + dotGap * 3f).toInt().coerceAtLeast(1) + paddingLeft + paddingRight
        val desiredHeight = (dotRadius * 2f).toInt().coerceAtLeast(1) + paddingTop + paddingBottom
        setMeasuredDimension(
            resolveSize(desiredWidth, widthMeasureSpec),
            resolveSize(desiredHeight, heightMeasureSpec)
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    /** 启动动画（attach 自动调用，也可手动控制）。 */
    fun start() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = DURATION_MS
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun stop() {
        animator?.cancel()
        animator = null
        phase = 0f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val totalWidth = (dotRadius * 2f) * 4 + dotGap * 3f
        val startX = (width - totalWidth) / 2f + dotRadius
        val centerY = height / 2f
        for (i in 0 until 4) {
            val t = (phase + i * 0.25f) % 1f
            // 呼吸式缩放 + 透明度：每个点错开 1/4 周期。
            val scale = 0.55f + 0.45f * (1f - kotlin.math.abs(t * 2f - 1f))
            dotPaint.color = dotColors[i]
            dotPaint.alpha = (120 + 135 * scale).toInt().coerceIn(0, 255)
            canvas.drawCircle(startX + i * (dotRadius * 2f + dotGap), centerY, dotRadius * scale, dotPaint)
        }
    }

    companion object {
        /** 一轮动画 900ms（无实测帧数据，取常见呼吸节奏）。 */
        const val DURATION_MS: Long = 900L
    }
}
