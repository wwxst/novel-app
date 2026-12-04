package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View

/**
 * 阅读器线性图标种类（task-23 / VS-P1-02 / VS-P3-07 / VS-P3-08）。
 *
 * 原版阅读菜单使用资源图标（`fqreader_img_reader_back`、下载/评论/⋮、底栏三图标 63px），
 * 复刻此前用文字字形（`←` / `☰` / `☾` / `⚙`）导致"带尾箭头"与"通用图标"偏差。
 * 本类用 `Canvas` 自绘 24dp 线性图标，不引入图片资源、不加依赖（约束：不引 Compose/WebView）。
 */
enum class ReaderIcon {
    /** 返回：细 chevron（原版 14×26px，无尾箭）。 */
    BACK,

    /** 下载：向下箭头 + 托盘。 */
    DOWNLOAD,

    /** 评论：对话气泡。 */
    COMMENT,

    /** 更多：竖排三点。 */
    MORE_VERTICAL,

    /** 目录：三条带项目符号的行。 */
    CATALOG,

    /** 夜间：月牙。 */
    NIGHT,

    /** 设置：齿轮。 */
    SETTINGS,

    /** 听书：耳机（悬浮球用）。 */
    HEADPHONES,

    /** 搜索：放大镜（封面态顶栏）。 */
    SEARCH,

    /** 发讨论：对话气泡 + 笔尖（封面态底栏）。 */
    DISCUSS,

    /** 圈子：双人（封面态底栏）。 */
    CIRCLE,

    /** 许愿改编：星芒 + 圆环（封面态底栏）。 */
    WISH
}

/**
 * 线性图标 View：按自身尺寸等比缩放绘制（默认 24dp），颜色随主题切换。
 *
 * 绘制完全确定性（无动画/无资源），可在夜间主题下用浅色、日间主题下用墨色。
 */
class ReaderIconView @JvmOverloads constructor(
    context: Context,
    val icon: ReaderIcon,
    attrs: android.util.AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = DEFAULT_COLOR
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = DEFAULT_COLOR
    }
    private val path = Path()
    private val oval = RectF()

    /** 当前颜色（验收/调试可观测）。 */
    var tintColor: Int = DEFAULT_COLOR
        private set

    fun setTint(color: Int) {
        tintColor = color
        paint.color = color
        fillPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        if (size <= 0f) return
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        // 图标安全区：四周留 22%，线宽按尺寸比例。
        val inset = size * SAFE_INSET
        val w = size - inset * 2f
        paint.strokeWidth = (size * STROKE_RATIO).coerceAtLeast(1f)
        canvas.save()
        canvas.translate(left + inset, top + inset)
        when (icon) {
            ReaderIcon.BACK -> drawBack(canvas, w)
            ReaderIcon.DOWNLOAD -> drawDownload(canvas, w)
            ReaderIcon.COMMENT -> drawComment(canvas, w)
            ReaderIcon.MORE_VERTICAL -> drawMore(canvas, w)
            ReaderIcon.CATALOG -> drawCatalog(canvas, w)
            ReaderIcon.NIGHT -> drawNight(canvas, w)
            ReaderIcon.SETTINGS -> drawSettings(canvas, w)
            ReaderIcon.HEADPHONES -> drawHeadphones(canvas, w)
            ReaderIcon.SEARCH -> drawSearch(canvas, w)
            ReaderIcon.DISCUSS -> drawDiscuss(canvas, w)
            ReaderIcon.CIRCLE -> drawCircleIcon(canvas, w)
            ReaderIcon.WISH -> drawWish(canvas, w)
        }
        canvas.restore()
    }

    private fun drawBack(canvas: Canvas, w: Float) {
        path.reset()
        path.moveTo(w * 0.62f, w * 0.14f)
        path.lineTo(w * 0.28f, w * 0.5f)
        path.lineTo(w * 0.62f, w * 0.86f)
        canvas.drawPath(path, paint)
    }

    private fun drawDownload(canvas: Canvas, w: Float) {
        path.reset()
        path.moveTo(w * 0.5f, w * 0.12f)
        path.lineTo(w * 0.5f, w * 0.6f)
        path.moveTo(w * 0.3f, w * 0.42f)
        path.lineTo(w * 0.5f, w * 0.62f)
        path.lineTo(w * 0.7f, w * 0.42f)
        canvas.drawPath(path, paint)
        path.reset()
        path.moveTo(w * 0.18f, w * 0.82f)
        path.lineTo(w * 0.82f, w * 0.82f)
        canvas.drawPath(path, paint)
    }

    private fun drawComment(canvas: Canvas, w: Float) {
        oval.set(w * 0.08f, w * 0.12f, w * 0.92f, w * 0.7f)
        canvas.drawRoundRect(oval, w * 0.16f, w * 0.16f, paint)
        path.reset()
        path.moveTo(w * 0.26f, w * 0.68f)
        path.lineTo(w * 0.26f, w * 0.9f)
        path.lineTo(w * 0.46f, w * 0.68f)
        canvas.drawPath(path, paint)
    }

    private fun drawMore(canvas: Canvas, w: Float) {
        val radius = w * 0.09f
        for (fraction in floatArrayOf(0.16f, 0.5f, 0.84f)) {
            canvas.drawCircle(w * 0.5f, w * fraction, radius, fillPaint)
        }
    }

    private fun drawCatalog(canvas: Canvas, w: Float) {
        val ys = floatArrayOf(0.22f, 0.5f, 0.78f)
        ys.forEach { y ->
            canvas.drawCircle(w * 0.14f, w * y, w * 0.07f, fillPaint)
            path.reset()
            path.moveTo(w * 0.32f, w * y)
            path.lineTo(w * 0.88f, w * y)
            canvas.drawPath(path, paint)
        }
    }

    private fun drawNight(canvas: Canvas, w: Float) {
        // 月牙 = 大圆 − 右上偏移圆（Path.Op 在 API 19+ 可用）。
        val outer = Path().apply { addCircle(w * 0.5f, w * 0.5f, w * 0.38f, Path.Direction.CW) }
        val cut = Path().apply { addCircle(w * 0.66f, w * 0.34f, w * 0.32f, Path.Direction.CW) }
        path.reset()
        path.op(outer, cut, Path.Op.DIFFERENCE)
        canvas.drawPath(path, fillPaint)
    }

    private fun drawSettings(canvas: Canvas, w: Float) {
        canvas.drawCircle(w * 0.5f, w * 0.5f, w * 0.2f, paint)
        val inner = w * 0.28f
        val outer = w * 0.42f
        for (step in 0 until 8) {
            val angle = Math.PI * step / 4.0
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            path.reset()
            path.moveTo(w * 0.5f + inner * cos, w * 0.5f + inner * sin)
            path.lineTo(w * 0.5f + outer * cos, w * 0.5f + outer * sin)
            canvas.drawPath(path, paint)
        }
    }

    private fun drawHeadphones(canvas: Canvas, w: Float) {
        oval.set(w * 0.14f, w * 0.14f, w * 0.86f, w * 0.86f)
        path.reset()
        path.addArc(oval, 200f, 140f)
        canvas.drawPath(path, paint)
        val cup = RectF(w * 0.14f, w * 0.5f, w * 0.32f, w * 0.8f)
        canvas.drawRoundRect(cup, w * 0.06f, w * 0.06f, paint)
        val cup2 = RectF(w * 0.68f, w * 0.5f, w * 0.86f, w * 0.8f)
        canvas.drawRoundRect(cup2, w * 0.06f, w * 0.06f, paint)
    }

    /** 放大镜：圆 + 斜柄（细线，与顶栏其他图标同线宽）。 */
    private fun drawSearch(canvas: Canvas, w: Float) {
        canvas.drawCircle(w * 0.44f, w * 0.42f, w * 0.28f, paint)
        path.reset()
        path.moveTo(w * 0.64f, w * 0.62f)
        path.lineTo(w * 0.86f, w * 0.84f)
        canvas.drawPath(path, paint)
    }

    /** 发讨论：气泡轮廓 + 内部两行文字。 */
    private fun drawDiscuss(canvas: Canvas, w: Float) {
        oval.set(w * 0.08f, w * 0.16f, w * 0.92f, w * 0.74f)
        canvas.drawRoundRect(oval, w * 0.16f, w * 0.16f, paint)
        path.reset()
        path.moveTo(w * 0.28f, w * 0.72f)
        path.lineTo(w * 0.28f, w * 0.92f)
        path.lineTo(w * 0.48f, w * 0.72f)
        canvas.drawPath(path, paint)
        path.reset()
        path.moveTo(w * 0.26f, w * 0.36f)
        path.lineTo(w * 0.74f, w * 0.36f)
        path.moveTo(w * 0.26f, w * 0.54f)
        path.lineTo(w * 0.6f, w * 0.54f)
        canvas.drawPath(path, paint)
    }

    /** 圈子：两个圆头 + 肩线（细线）。 */
    private fun drawCircleIcon(canvas: Canvas, w: Float) {
        canvas.drawCircle(w * 0.36f, w * 0.34f, w * 0.16f, paint)
        canvas.drawCircle(w * 0.68f, w * 0.4f, w * 0.12f, paint)
        path.reset()
        path.addArc(RectF(w * 0.1f, w * 0.54f, w * 0.62f, w * 0.92f), 180f, 180f)
        canvas.drawPath(path, paint)
        path.reset()
        path.addArc(RectF(w * 0.54f, w * 0.6f, w * 0.92f, w * 0.9f), 180f, 180f)
        canvas.drawPath(path, paint)
    }

    /** 许愿改编：四角星芒 + 小星。 */
    private fun drawWish(canvas: Canvas, w: Float) {
        path.reset()
        path.moveTo(w * 0.38f, w * 0.1f)
        path.lineTo(w * 0.48f, w * 0.36f)
        path.lineTo(w * 0.74f, w * 0.46f)
        path.lineTo(w * 0.48f, w * 0.56f)
        path.lineTo(w * 0.38f, w * 0.82f)
        path.lineTo(w * 0.28f, w * 0.56f)
        path.lineTo(w * 0.02f, w * 0.46f)
        path.lineTo(w * 0.28f, w * 0.36f)
        path.close()
        canvas.drawPath(path, paint)
        path.reset()
        path.moveTo(w * 0.76f, w * 0.6f)
        path.lineTo(w * 0.82f, w * 0.74f)
        path.lineTo(w * 0.96f, w * 0.8f)
        path.lineTo(w * 0.82f, w * 0.86f)
        path.lineTo(w * 0.76f, w * 0.98f)
        path.lineTo(w * 0.7f, w * 0.86f)
        path.lineTo(w * 0.56f, w * 0.8f)
        path.lineTo(w * 0.7f, w * 0.74f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private companion object {
        /** 默认色（未绑定主题时；实际由 `applyTheme` 覆盖）。 */
        const val DEFAULT_COLOR: Int = 0xFF141000.toInt()

        /** 图标内容四周安全区比例。 */
        const val SAFE_INSET: Float = 0.22f

        /** 线宽 / 图标边长。 */
        const val STROKE_RATIO: Float = 0.075f
    }
}
