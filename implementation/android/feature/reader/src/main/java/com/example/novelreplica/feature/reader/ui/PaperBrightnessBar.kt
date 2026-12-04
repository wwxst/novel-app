package com.example.novelreplica.feature.reader.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.roundToInt

/**
 * 亮度滑杆（自绘；task-38 / P19 修 P13-D-02「亮度控件尺寸」）。
 *
 * 为什么不用平台 `SeekBar`：
 * - 平台 SeekBar 的 progressDrawable/thumb 会按自身 intrinsic 尺寸与内缩规则缩放，
 *   复刻旧实现按 `20dp 轨道 / 24dp 滑块` 配置，设备实测渲染成 **41px / 63px**，
 *   与 spec 值 52px / 63px 不一致（`tests/final-verdict-v2.md §1.3` 的 41/63 即此结果）；
 * - 本类直接按 [ReaderSettingsControlSpec] 的 dp→px 值绘制：轨道高 24dp（**63px**）、
 *   滑块直径 29.3dp（**77px**），几何可预期、可被设备像素测量复核。
 *
 * 交互等价 SeekBar：按下/拖动按 x 映射为 0..100 亮度，进度变化回调 [onProgressChange]；
 * 轨道整条同色 `#DAD6C1`（原版仅用滑块位置表达亮度，无橙/无进度填充）。
 */
@SuppressLint("ViewConstructor")
class PaperBrightnessBar(context: Context) : View(context) {

    /** 亮度回调（0..100）。 */
    var onProgressChange: ((Int) -> Unit)? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val density: Float = resources.displayMetrics.density

    /** 轨道厚 px（24dp → 63px @420dpi）。 */
    val trackHeightPx: Int = ReaderSettingsControlSpec.trackHeightPx(density)

    /** 滑块直径 px（29.3dp → 77px @420dpi）。 */
    val thumbSizePx: Int = ReaderSettingsControlSpec.thumbSizePx(density)

    private var progressValue: Int = MAX_PROGRESS

    init {
        isClickable = true
        contentDescription = "亮度"
    }

    /** 当前亮度（0..100；默认 100 与原实现 `progress = 100` 一致）。 */
    var progress: Int
        get() = progressValue
        set(value) {
            val clamped = value.coerceIn(0, MAX_PROGRESS)
            if (clamped == progressValue) return
            progressValue = clamped
            invalidate()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = dp(ReaderSettingsControlSpec.SLIDER_ROW_HEIGHT_DP)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0) return
        val centerY = height / 2f
        val radiusTrack = trackHeightPx / 2f
        // 轨道：整条同色胶囊（原版 025 实测 #DAD6C1，仅滑块位置表达亮度）。
        paint.color = ReaderSettingsControlSpec.SLIDER_TRACK
        canvas.drawRoundRect(
            0f,
            centerY - radiusTrack,
            width.toFloat(),
            centerY + radiusTrack,
            radiusTrack,
            radiusTrack,
            paint
        )
        // 滑块：圆心按进度在「左半径 ~ 右半径」之间线性移动。
        val centerX = ReaderSettingsControlSpec.thumbCenterX(
            progress = progressValue,
            max = MAX_PROGRESS,
            widthPx = width,
            thumbSizePx = thumbSizePx
        )
        paint.color = ReaderSettingsControlSpec.SLIDER_THUMB
        canvas.drawCircle(centerX, centerY, thumbSizePx / 2f, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                updateFromTouch(event.x)
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    // 保留平台无障碍「点击」语义（自绘控件需显式调用）。
                    performClick()
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                updateFromTouch(event.x)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun updateFromTouch(x: Float) {
        val next = ReaderSettingsControlSpec.progressAt(
            x = x,
            max = MAX_PROGRESS,
            widthPx = width,
            thumbSizePx = thumbSizePx
        )
        if (next == progressValue) return
        progressValue = next
        invalidate()
        onProgressChange?.invoke(next)
    }

    private fun dp(value: Number): Int = (value.toFloat() * density).roundToInt()

    companion object {
        /** 亮度满量程（与原 SeekBar `max = 100` 一致）。 */
        const val MAX_PROGRESS: Int = 100
    }
}
