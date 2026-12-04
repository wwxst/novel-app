package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.example.novelreplica.feature.home.model.HomeCardMapper

/**
 * 书封占位视图（mock 无真实封面图：`books/index.json` 只给 `color_dominate`）。
 *
 * - 默认按 **7:5** 比例测量（task-34：原版 010 爆款卡封面 498×697px、031 榜单行封面
 *   116×163px、053 书架封面 284×398px 均为高/宽 = **1.40**，不是 2:3；此前 1.5 使
 *   爆款封面高 747px、比原版多 50px，把下方书名/描述整体推低）；
 * - 固定宽高（如 44×62dp）时使用给定尺寸；
 * - 绘制主色 + 居中书名首字 + 底部黑色渐变（供评分白字可读）。
 *
 * 依据：`visual-spec.md §5`（书封比例 2:3）、`pages/01-home-recommend.md §4`（封面未加载为浅灰占位）。
 */
class HomeCoverView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
    }
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var bannerText: String = ""
    private var coverColor: Int = 0xFFCCCCCC.toInt()
    private var shadeShader: Shader? = null

    init {
        setWillNotDraw(false)
    }

    /** 绑定书名与主色。 */
    fun bind(name: String, colorHex: String?) {
        bannerText = name.trim().take(2)
        coverColor = HomeCardMapper.parseCoverColor(colorHex)
        shadeShader = null
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val height = when {
            heightMode == MeasureSpec.EXACTLY -> MeasureSpec.getSize(heightMeasureSpec)
            widthMode == MeasureSpec.EXACTLY || widthMode == MeasureSpec.AT_MOST ->
                (width * COVER_HEIGHT_RATIO).toInt().coerceAtLeast(1)
            else -> (resources.displayMetrics.density * 90).toInt()
        }
        val finalWidth = if (widthMode == MeasureSpec.UNSPECIFIED) {
            (height / COVER_HEIGHT_RATIO).toInt()
        } else {
            width
        }
        setMeasuredDimension(finalWidth, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        labelPaint.textSize = (w * 0.20f).coerceIn(dp(12f), dp(40f))
        shadeShader = LinearGradient(
            0f, h * 0.60f, 0f, h.toFloat(),
            0x00000000, 0x66000000,
            Shader.TileMode.CLAMP
        )
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    companion object {
        /**
         * 封面高/宽比 = 1.40（task-34 / P15 实测）。
         *
         * 证据：原版 010 爆款卡封面 `[32,1356][530,2053]` = 498×697px（1.400）；
         * 031 榜单行封面 `[320,592][436,755]` = 116×163px（1.405）；053 书架封面
         * 284×398px（1.401）。此前按 2:3（1.5）渲染，爆款封面高出 50px。
         */
        const val COVER_HEIGHT_RATIO: Float = 1.4f
    }

    override fun onDraw(canvas: Canvas) {
        backgroundPaint.shader = null
        backgroundPaint.color = coverColor
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        // 底部渐变：让「9.9分」白字在任意主色上可读。
        shadeShader?.let {
            shadePaint.shader = it
            canvas.drawRect(0f, height * 0.60f, width.toFloat(), height.toFloat(), shadePaint)
        }

        if (bannerText.isNotEmpty()) {
            val baseline = height * 0.5f - (labelPaint.descent() + labelPaint.ascent()) / 2f
            canvas.drawText(bannerText, width / 2f, baseline, labelPaint)
        }
    }
}
