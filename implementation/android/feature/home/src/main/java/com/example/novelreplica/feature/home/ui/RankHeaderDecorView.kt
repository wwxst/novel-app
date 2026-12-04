package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.feature.home.model.RankHeaderSpec

/**
 * 完整榜单顶部装饰（task-28 / V-RANK-01/02）。
 *
 * 按原版 031 截图实测**自绘**（不复制原版素材）：
 * 1. 横向多段渐变（[RankHeaderSpec.HORIZONTAL_STOPS]）；
 * 2. 右上暖桃色光晕（[RankHeaderSpec.PEACH_GLOW]，与原版 `(880,200)=#F5D5AD` 同值）；
 * 3. 两条白色/淡蓝大弧（[RankHeaderSpec.WAVE_COUNT]）；
 * 4. 标题两侧金色桂冠（[RankHeaderSpec.LAUREL_GOLD]，左右镜像，各 6 片叶）。
 *
 * 绘制尺寸全部由 View 实际宽高按比例换算，适配不同分辨率；夜间使用
 * [AppSkin.rankTop] 单色 + 无桂冠金（保持 ACC-005 夜间基线，原版夜间未采样）。
 */
class RankHeaderDecorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val laurelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val laurelStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val leafRect = RectF()
    private val stemPath = Path()
    private var shaderWidth: Int = -1

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        if (AppSkin.isDark()) {
            // 夜间：保持深色基底，不做高饱和装饰（原版夜间未取样）。
            basePaint.shader = null
            basePaint.color = AppSkin.rankTop()
            canvas.drawRect(0f, 0f, w, h, basePaint)
            return
        }

        // 1) 横向多段渐变
        if (shaderWidth != width) {
            shaderWidth = width
            basePaint.shader = LinearGradient(
                0f, 0f, w, 0f,
                RankHeaderSpec.HORIZONTAL_STOPS,
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, basePaint)

        // 2) 右上暖桃色光晕（原版 031 实测 (880,200)=#F5D5AD）
        glowPaint.shader = RadialGradient(
            w * 0.82f, h * 0.10f, w * 0.46f,
            intArrayOf(
                RankHeaderSpec.PEACH_GLOW,
                withAlpha(RankHeaderSpec.PEACH_GLOW, 96),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h * 0.95f, glowPaint)
        glowPaint.shader = null

        // 3) 白色 / 淡蓝大弧（原版顶部两层波纹）
        wavePaint.color = withAlpha(0xFFFFFFFF.toInt(), 150)
        wavePaint.strokeWidth = w * 0.085f
        canvas.drawArc(
            RectF(-w * 0.12f, h * 0.30f, w * 0.86f, h * 1.26f),
            190f, 95f, false, wavePaint
        )
        wavePaint.color = withAlpha(0xFFE7F3FF.toInt(), 120)
        wavePaint.strokeWidth = w * 0.11f
        canvas.drawArc(
            RectF(w * 0.34f, -h * 0.10f, w * 1.18f, h * 0.86f),
            30f, 105f, false, wavePaint
        )

        // 4) 金色桂冠（左右镜像）
        drawLaurel(canvas, RankHeaderSpec.leftLaurelCenterX(width), RankHeaderSpec.laurelCenterY(height), mirror = false)
        drawLaurel(canvas, RankHeaderSpec.rightLaurelCenterX(width), RankHeaderSpec.laurelCenterY(height), mirror = true)
    }

    /**
     * 单支桂冠：主茎 + 沿茎排列的叶片。
     *
     * @param mirror true = 右侧桂冠（水平镜像），使两枝对称环抱标题。
     */
    private fun drawLaurel(canvas: Canvas, cx: Float, cy: Float, mirror: Boolean) {
        val unit = height / 410f // 以原版 031 的 410px 头部为基准
        val stemHeight = 92f * unit
        val stemWidth = 26f * unit
        val sign = if (mirror) -1f else 1f

        laurelStroke.color = RankHeaderSpec.LAUREL_GOLD
        laurelStroke.strokeWidth = 4.5f * unit
        stemPath.reset()
        // 茎：从下向上弯向标题
        stemPath.moveTo(cx - sign * stemWidth * 0.55f, cy + stemHeight * 0.5f)
        stemPath.cubicTo(
            cx - sign * stemWidth * 0.95f, cy + stemHeight * 0.12f,
            cx - sign * stemWidth * 0.55f, cy - stemHeight * 0.34f,
            cx + sign * stemWidth * 0.10f, cy - stemHeight * 0.5f
        )
        canvas.drawPath(stemPath, laurelStroke)

        laurelPaint.color = RankHeaderSpec.LAUREL_GOLD
        val leaves = RankHeaderSpec.LAUREL_LEAVES_PER_BRANCH
        val leafW = 20f * unit
        val leafH = 9f * unit
        for (i in 0 until leaves) {
            val t = (i + 1).toFloat() / (leaves + 1)
            // 沿茎近似取点（茎为从下到上的三次曲线，简化用线性插值 + 弯曲偏移）
            val px = cx - sign * stemWidth * (0.62f - 0.75f * t) - sign * (stemWidth * 0.30f * (1f - t) * t * 4f)
            val py = cy + stemHeight * (0.5f - t)
            // 叶片斜向上，交替左右（与茎同侧）
            val angle = sign * (28f + 18f * t) + 180f
            leafRect.set(-leafW / 2f, -leafH / 2f, leafW / 2f, leafH / 2f)
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(angle)
            canvas.drawOval(leafRect, laurelPaint)
            canvas.restore()
            // 对称的第二片叶（靠茎的另一侧）
            val angle2 = angle + sign * 42f
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(angle2)
            canvas.drawOval(leafRect, laurelPaint)
            canvas.restore()
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (color and 0x00FFFFFF) or ((alpha and 0xFF) shl 24)
}
