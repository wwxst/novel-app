package com.example.novelreplica.feature.detail.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.example.novelreplica.core.model.BookSummary

/** 封面渲染状态（供阅读器书封页复用；T12-4 冻结 API）。 */
data class DetailCoverState(
    /** true = 显示浅灰占位（封面未加载）；复刻封面为纯色占位，暂无异步加载。 */
    val placeholder: Boolean = false
) {
    companion object {
        val DEFAULT: DetailCoverState = DetailCoverState()
    }
}

/**
 * 详情扉页书封（T12-4 冻结公开 API：`DetailCoverView.render(book, state)`）。
 *
 * 实测（`pages/07-book-detail.md`、**task-28 / V-DETAIL-04 复核 028**）：
 * 书封 bbox x358–721 / y175–657 = **364×484px ≈ 138.7×184.4dp = 3:4**、圆角 6dp、无投影
 * （028 边缘扫描为硬跳变）。注意：原 2:3 口径（208dp 高）为本轮修正前的错误值，
 * `visual-comparison-v2.md` 实测复刻 361×541（2:3）与 `ACC-final-001` V-DETAIL-04 一致。
 * mock 无真实 webp，故用 `color_dominate` 纯色 + 书名首字占位（与 :feature:home 的封面占位同源）。
 *
 * 该 View 只负责绘制，不持有业务数据；`render` 可在阅读器书封页直接复用。
 */
class DetailCoverView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    private var coverColor: Int = DEFAULT_COLOR
    private var label: String = ""
    private var placeholder: Boolean = false

    init {
        setWillNotDraw(false)
    }

    /** 冻结公开 API：渲染书封。 */
    fun render(book: BookSummary, state: DetailCoverState = DetailCoverState.DEFAULT) {
        coverColor = parseColor(book.colorDominate)
        label = book.name.trim().take(2)
        placeholder = state.placeholder
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        textPaint.textSize = (w * 0.22f).coerceIn(dp(14f), dp(44f))
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        // 3:4（原版 028 实测 364×484）；不再按 2:3。
        val height = when {
            heightMode == MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            widthMode == MeasureSpec.EXACTLY || widthMode == MeasureSpec.AT_MOST -> (width * 4f / 3f).toInt()
            else -> dp(COVER_HEIGHT_DP.toFloat()).toInt()
        }
        val finalWidth = if (widthMode == MeasureSpec.UNSPECIFIED) (height * 3f / 4f).toInt() else width
        setMeasuredDimension(finalWidth, height)
    }

    override fun onDraw(canvas: Canvas) {
        if (placeholder) {
            fillPaint.color = 0xFFE5E5E5.toInt()
            canvas.drawRoundRect(rect, dp(RADIUS_DP), dp(RADIUS_DP), fillPaint)
            return
        }
        fillPaint.color = coverColor
        canvas.drawRoundRect(rect, dp(RADIUS_DP), dp(RADIUS_DP), fillPaint)
        if (label.isNotEmpty()) {
            val baseline = height / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(label, width / 2f, baseline, textPaint)
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private fun parseColor(hex: String?): Int {
        val raw = hex?.trim()?.removePrefix("#") ?: return DEFAULT_COLOR
        return runCatching {
            when (raw.length) {
                6 -> (0xFF000000L or raw.toLong(16)).toInt()
                8 -> raw.toLong(16).toInt()
                else -> DEFAULT_COLOR
            }
        }.getOrDefault(DEFAULT_COLOR)
    }

    companion object {
        /** 书封圆角 6dp（`common_book_cover_corners_radius`）。 */
        const val RADIUS_DP: Float = 6f

        /** 书封宽 139dp（原版 028 实测 364px @420dpi）。 */
        const val COVER_WIDTH_DP: Int = 139

        /** 书封高 185dp（原版 028 实测 484px @420dpi；139×185 ≈ 3:4）。 */
        const val COVER_HEIGHT_DP: Int = 185

        /** 占位默认浅灰。 */
        const val DEFAULT_COLOR: Int = 0xFFCCCCCC.toInt()
    }
}
