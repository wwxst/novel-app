package com.example.novelreplica.feature.detail.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * 详情扉页加载动画：四点圆形橙红点（与首页一致的加载语言，`feedback-states.md §5.5`）。
 *
 * :feature:detail 与 :feature:home 之间不允许 feature→feature 依赖（T01 规则），
 * 故在此保留一份最小实现（同一视觉参数）。
 */
class DetailLoadingDots @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colors = intArrayOf(
        0xFFFF8347.toInt(),
        0xFFFA6725.toInt(),
        0xFFF64623.toInt(),
        0xFFFF9E5E.toInt()
    )
    private var phase = 0f
    private var animator: ValueAnimator? = null

    init {
        setWillNotDraw(false)
    }

    private val dotRadius: Float get() = resources.displayMetrics.density * 3.2f
    private val dotGap: Float get() = resources.displayMetrics.density * 4.6f

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = ((dotRadius * 2f) * 4 + dotGap * 3f).toInt()
        val desiredHeight = (dotRadius * 2f).toInt()
        setMeasuredDimension(
            resolveSize(desiredWidth, widthMeasureSpec),
            resolveSize(desiredHeight, heightMeasureSpec)
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val totalWidth = (dotRadius * 2f) * 4 + dotGap * 3f
        val startX = (width - totalWidth) / 2f + dotRadius
        val centerY = height / 2f
        for (i in 0 until 4) {
            val t = (phase + i * 0.25f) % 1f
            val scale = 0.55f + 0.45f * (1f - kotlin.math.abs(t * 2f - 1f))
            paint.color = colors[i]
            paint.alpha = (120 + 135 * scale).toInt().coerceIn(0, 255)
            canvas.drawCircle(startX + i * (dotRadius * 2f + dotGap), centerY, dotRadius * scale, paint)
        }
    }
}
