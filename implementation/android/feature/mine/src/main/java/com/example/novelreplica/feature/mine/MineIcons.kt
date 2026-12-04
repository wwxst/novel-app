package com.example.novelreplica.feature.mine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/**
 * 我的页功能宫格「线性图标」（task-31 / P12 修 VS-P2-12 / V-MINE-01）。
 *
 * 原版 015 实测：白卡内 5 个**细线描边图标**（时钟 / 对话气泡 / 创作者 / 日历勾 / 心形），
 * 图标 ink 约 55×55px（≈21dp，落在 24dp 槽内），描边纯黑 `#000000`，**没有灰色圆角底板**；
 * 下方 12sp 标签。复刻此前用「浅灰圆角底板 + 单字（史/消/创/约/赞）」占位，是 VS-P2-12 的
 * 主要观感差。
 *
 * 图标全部**自绘矢量近似**（不复制原版 drawable 资源），只还原「线性图标 + 尺寸/描边」结构。
 */
enum class MineIcon {
    /** 浏览历史：表盘 + 时针分针。 */
    CLOCK,

    /** 我的消息：对话气泡 + 三点。 */
    CHAT,

    /** 创作中心：人像 + 星芒（原版为人+火花）。 */
    CREATOR,

    /** 我的预约：日历 + 勾。 */
    CALENDAR,

    /** 我的点赞：心形描边。 */
    HEART
}

/** 宫格线性图标规格（纯 Kotlin，JVM 单测覆盖）。 */
object MineIconSpec {

    /** 图标视觉尺寸 24dp。 */
    const val SIZE_DP: Int = 24

    /** 描边宽 1.6dp（原版细线，≈4px @420dpi）。 */
    const val STROKE_DP: Float = 1.6f

    /** 描边色：原版 015 实测纯黑。 */
    val COLOR: Int = 0xFF000000.toInt()

    /** 标签字号 12sp（原版 015 实测 ink 高 30px）。 */
    const val LABEL_SP: Int = 12

    /** 图标与标签间距 6dp。 */
    const val LABEL_GAP_DP: Int = 6

    /** 宫格项数（原版 015 可见 5 项，第 5 项被渐隐截断）。 */
    const val ICON_COUNT: Int = 5

    /** 每项占宽 = 1/5 屏宽（等分）。 */
    const val COLUMN_FRACTION: Float = 0.2f

    // ------------------------------------------------------------------
    // task-40 / P21 + task-43 / P24：我的页顶部「月亮 / 汉堡」图标（原版 015 UI 树实测）
    // ------------------------------------------------------------------

    /** 顶部图标槽 24dp（原版 `iv_skin_btn [859,90][922,153]`、`iv_side_bar [975,90][1038,153]` 均 63×63px）。 */
    const val TOP_SLOT_DP: Int = 24

    /** 两枚顶部图标槽间距 20dp（原版 922→975 = 53px≈20.2dp）。 */
    const val TOP_ICON_GAP_DP: Int = 20

    /** 顶部行右内边距 16dp（原版 ⋮ 槽右缘 1038，距屏 42px=16dp；左侧搜索条仍 20dp）。 */
    const val HEADER_RIGHT_PADDING_DP: Int = 16

    /**
     * 月亮墨迹宽/槽宽（原版 015 **帧像素** bbox x867–912 = 46px / 63px = 0.730）。
     *
     * P23-N-01 更正：P21 记录为「45×47」（UI 树 + 阈值差异）；本轮按 015 帧同口径
     * （min channel < 140）实测为 **46×47**，见 `NFIX.md §2`。
     */
    const val MOON_GLYPH_W_FRACTION: Float = 0.730f

    /** 月亮墨迹高/槽高（原版墨迹 y97–143 = 47px / 63px = 0.746）。 */
    const val MOON_GLYPH_H_FRACTION: Float = 0.746f

    /** 汉堡墨迹宽/槽宽（原版墨迹 x988–1027 = 40px / 63px = 0.635）。 */
    const val MENU_GLYPH_W_FRACTION: Float = 0.635f

    /** 汉堡墨迹高/槽高（原版墨迹 y103–138 = 36px / 63px = 0.571）。 */
    const val MENU_GLYPH_H_FRACTION: Float = 0.571f

    /** 汉堡线宽/槽（原版单线 5px / 63px = 0.079）。 */
    const val MENU_BAR_THICKNESS_FRACTION: Float = 0.079f

    /** 汉堡三线中心间距/槽（原版 15.5px / 63px = 0.246）。 */
    const val MENU_BAR_PITCH_FRACTION: Float = 0.246f

    // ------------------------------------------------------------------
    // task-43 / P24（P23-N-01）：月亮改为「原版 015 帧拟合」的描边月牙
    //
    // 原版 015 帧墨迹是一条 4.6px 描边的月牙曲线（上/左弧 + 下/右弧 + 顶部小钩），
    // 不是「实心圆 − 偏移圆」的填充月牙；P21 的 EVEN_ODD 双圆实现会把偏移圆的
    // 槽外部分也填黑，墨迹因此外溢成 54×54（P23-N-01 实测）。
    // 下列参数由原版帧中心线圆拟合得出（`tools/moon_sim.py` 仿真：
    // 拟合残差 <1.3px，仿真墨迹 bbox = 原版 (867,97)-(912,143) = 46×47），
    // 全部以「槽 px」为基准归一化，保持矢量自绘、不复制原版 drawable。
    // ------------------------------------------------------------------

    /** 月牙描边宽/槽（原版单像素级 4.6px / 63px）。 */
    const val MOON_STROKE_FRACTION: Float = 0.0730f

    /** 上/左弧圆心相对槽中心的 x 偏移（-18.1px / 63px）。 */
    const val MOON_UPPER_CENTER_DX_FRACTION: Float = -0.28730f

    /** 上/左弧圆心相对槽中心的 y 偏移（-17.6px / 63px）。 */
    const val MOON_UPPER_CENTER_DY_FRACTION: Float = -0.27937f

    /** 上/左弧半径/槽（19.92px / 63px）。 */
    const val MOON_UPPER_R_FRACTION: Float = 0.31619f

    /** 下/右弧圆心相对槽中心的 x 偏移（+0.6px / 63px）。 */
    const val MOON_LOWER_CENTER_DX_FRACTION: Float = 0.00952f

    /** 下/右弧圆心相对槽中心的 y 偏移（+0.9px / 63px）。 */
    const val MOON_LOWER_CENTER_DY_FRACTION: Float = 0.01429f

    /** 下/右弧半径/槽（18.98px / 63px）。 */
    const val MOON_LOWER_R_FRACTION: Float = 0.30127f

    /** 顶部小钩开口端（原版墨迹 (906,107)）相对槽中心 x 偏移。 */
    const val MOON_HOOK_END_DX_FRACTION: Float = 0.23810f

    /** 顶部小钩开口端相对槽中心 y 偏移。 */
    const val MOON_HOOK_END_DY_FRACTION: Float = -0.23016f

    /** 顶部小钩二次贝塞尔控制点 x 偏移（原版帧 (899,100)）。 */
    const val MOON_HOOK_CTRL_DX_FRACTION: Float = 0.12698f

    /** 顶部小钩二次贝塞尔控制点 y 偏移。 */
    const val MOON_HOOK_CTRL_DY_FRACTION: Float = -0.34127f

    /** 上/左弧起点（= 顶部小钩终点，原版 (893,99)）相对槽中心 x 偏移。 */
    const val MOON_CUSP_DX_FRACTION: Float = 0.03175f

    /** 上/左弧起点相对槽中心 y 偏移。 */
    const val MOON_CUSP_DY_FRACTION: Float = -0.35714f

    /** 上/左弧起止角（Canvas 角度：3 点钟为 0°，正扫=顺时针）。 */
    const val MOON_UPPER_START_ANGLE: Float = -13.7f
    const val MOON_UPPER_SWEEP_ANGLE: Float = 115.7f

    /** 下/右弧起止角。 */
    const val MOON_LOWER_START_ANGLE: Float = 185f
    const val MOON_LOWER_SWEEP_ANGLE: Float = -210f

    /** 描边宽 px。 */
    fun strokePx(density: Float): Float = STROKE_DP * density

    /**
     * 月亮墨迹 bbox（含描边），与 [MineMoonGlyphView.onDraw] 同一组几何参数（纯 JVM 可测）。
     *
     * 采样「顶部小钩 + 上/左弧 + 下/右弧」三条曲线，外扩半个描边宽。
     *
     * @param slotPx 图标槽边长 px（420dpi 下 24dp = 63px）
     * @return floatArrayOf(left, top, right, bottom)
     */
    fun moonInkBoundsPx(slotPx: Float): FloatArray {
        val center = slotPx / 2f
        val stroke = slotPx * MOON_STROKE_FRACTION
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        fun include(x: Float, y: Float) {
            if (x < left) left = x
            if (x > right) right = x
            if (y < top) top = y
            if (y > bottom) bottom = y
        }
        // 顶部小钩（二次贝塞尔）
        val hx = center + slotPx * MOON_HOOK_END_DX_FRACTION
        val hy = center + slotPx * MOON_HOOK_END_DY_FRACTION
        val mx = center + slotPx * MOON_HOOK_CTRL_DX_FRACTION
        val my = center + slotPx * MOON_HOOK_CTRL_DY_FRACTION
        val cx = center + slotPx * MOON_CUSP_DX_FRACTION
        val cy = center + slotPx * MOON_CUSP_DY_FRACTION
        for (i in 0..64) {
            val t = i / 64f
            val u = 1f - t
            include(
                u * u * hx + 2f * u * t * mx + t * t * cx,
                u * u * hy + 2f * u * t * my + t * t * cy
            )
        }
        // 上/左弧 + 下/右弧
        arcBounds(
            center + slotPx * MOON_UPPER_CENTER_DX_FRACTION,
            center + slotPx * MOON_UPPER_CENTER_DY_FRACTION,
            slotPx * MOON_UPPER_R_FRACTION,
            MOON_UPPER_START_ANGLE,
            MOON_UPPER_SWEEP_ANGLE
        ).let { include(it[0], it[1]); include(it[2], it[3]) }
        arcBounds(
            center + slotPx * MOON_LOWER_CENTER_DX_FRACTION,
            center + slotPx * MOON_LOWER_CENTER_DY_FRACTION,
            slotPx * MOON_LOWER_R_FRACTION,
            MOON_LOWER_START_ANGLE,
            MOON_LOWER_SWEEP_ANGLE
        ).let { include(it[0], it[1]); include(it[2], it[3]) }
        val half = stroke / 2f
        return floatArrayOf(left - half, top - half, right + half, bottom + half)
    }

    /** 圆弧采样 bbox（[left, top, right, bottom]）。 */
    private fun arcBounds(
        cx: Float,
        cy: Float,
        r: Float,
        startDeg: Float,
        sweepDeg: Float
    ): FloatArray {
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        for (i in 0..180) {
            val th = Math.toRadians((startDeg + sweepDeg * i / 180f).toDouble())
            val x = cx + r * kotlin.math.cos(th).toFloat()
            val y = cy + r * kotlin.math.sin(th).toFloat()
            if (x < left) left = x
            if (x > right) right = x
            if (y < top) top = y
            if (y > bottom) bottom = y
        }
        return floatArrayOf(left, top, right, bottom)
    }
}

/**
 * 我的页顶部「月亮」图标（task-40 / P21 自绘；task-43 / P24 按原版 015 帧重做）。
 *
 * 原版 015 `iv_skin_btn` 槽 [859,90][922,153]=63×63px，墨迹 bbox **46×47px**
 * （帧像素 bbox (867,97)-(912,143)，P23-N-01 实测）。
 *
 * 形态是一条 **4.6px 描边的月牙曲线**：顶部小钩 → 上/左弧（圆心/半径由原版帧中心线拟合，
 * 残差 <1px）→ 下/右弧。P21 的「外圆 − 偏移圆 + EVEN_ODD」会把偏移圆伸出槽外的部分也填黑，
 * 墨迹外溢为 54×54 且带直角缺口（P23-N-01）；本轮改为描边路径，
 * 仿真墨迹 bbox 与原版逐值相同（`MineIconSpec.moonInkBoundsPx` 单测锁定）。
 *
 * 不复制原版 drawable，全部矢量自绘。
 */
class MineMoonGlyphView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = MineIconSpec.COLOR
    }
    private val path = Path()
    private val oval = android.graphics.RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val slot = minOf(width, height).toFloat()
        if (slot <= 0f) return
        val cx = width / 2f
        val cy = height / 2f
        paint.strokeWidth = slot * MineIconSpec.MOON_STROKE_FRACTION
        path.reset()
        // 1) 顶部小钩：开口端（原版 (906,107)）→ 上弧起点（原版 (893,99)）。
        path.moveTo(
            cx + slot * MineIconSpec.MOON_HOOK_END_DX_FRACTION,
            cy + slot * MineIconSpec.MOON_HOOK_END_DY_FRACTION
        )
        path.quadTo(
            cx + slot * MineIconSpec.MOON_HOOK_CTRL_DX_FRACTION,
            cy + slot * MineIconSpec.MOON_HOOK_CTRL_DY_FRACTION,
            cx + slot * MineIconSpec.MOON_CUSP_DX_FRACTION,
            cy + slot * MineIconSpec.MOON_CUSP_DY_FRACTION
        )
        // 2) 上/左弧（月牙上缘，扫过顶部与左侧）。
        setArcOval(
            oval, cx + slot * MineIconSpec.MOON_UPPER_CENTER_DX_FRACTION,
            cy + slot * MineIconSpec.MOON_UPPER_CENTER_DY_FRACTION,
            slot * MineIconSpec.MOON_UPPER_R_FRACTION
        )
        path.arcTo(
            oval,
            MineIconSpec.MOON_UPPER_START_ANGLE,
            MineIconSpec.MOON_UPPER_SWEEP_ANGLE,
            false
        )
        // 3) 下/右弧（月牙下缘 + 右侧，收在右上方开口处）。
        setArcOval(
            oval, cx + slot * MineIconSpec.MOON_LOWER_CENTER_DX_FRACTION,
            cy + slot * MineIconSpec.MOON_LOWER_CENTER_DY_FRACTION,
            slot * MineIconSpec.MOON_LOWER_R_FRACTION
        )
        path.arcTo(
            oval,
            MineIconSpec.MOON_LOWER_START_ANGLE,
            MineIconSpec.MOON_LOWER_SWEEP_ANGLE,
            false
        )
        canvas.drawPath(path, paint)
    }

    private fun setArcOval(rect: android.graphics.RectF, cx: Float, cy: Float, r: Float) {
        rect.set(cx - r, cy - r, cx + r, cy + r)
    }
}

/**
 * 我的页顶部「汉堡」图标（task-40 / P21，同上）。
 *
 * 原版 015 `iv_side_bar` 槽 63×63px，墨迹为 3 条**圆角横线**：宽 40px、单线厚 5px、
 * 线中心间距 15.5px（y103–107 / 119–123 / 134–138）。复刻此前用文本「≡」（墨迹 37×25、
 * 横线偏细、整体偏左 21px）。
 */
class MineMenuGlyphView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = MineIconSpec.COLOR
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val slot = minOf(width, height).toFloat()
        if (slot <= 0f) return
        val barWidth = slot * MineIconSpec.MENU_GLYPH_W_FRACTION
        val thickness = slot * MineIconSpec.MENU_BAR_THICKNESS_FRACTION
        val pitch = slot * MineIconSpec.MENU_BAR_PITCH_FRACTION
        val cx = width / 2f
        val cy = height / 2f
        val left = cx - barWidth / 2f
        val right = cx + barWidth / 2f
        val radius = thickness / 2f
        for (offset in listOf(-pitch, 0f, pitch)) {
            canvas.drawRoundRect(
                left, cy + offset - thickness / 2f,
                right, cy + offset + thickness / 2f,
                radius, radius, paint
            )
        }
    }
}

/** 自绘线性图标（细线描边，无填充，颜色/线宽见 [MineIconSpec]）。 */
class MineLineIconView(
    context: Context,
    private val icon: MineIcon
) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MineIconSpec.COLOR
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = MineIconSpec.strokePx(resources.displayMetrics.density)
    }
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        paint.strokeWidth = MineIconSpec.strokePx(resources.displayMetrics.density)
        when (icon) {
            MineIcon.CLOCK -> drawClock(canvas, w, h)
            MineIcon.CHAT -> drawChat(canvas, w, h)
            MineIcon.CREATOR -> drawCreator(canvas, w, h)
            MineIcon.CALENDAR -> drawCalendar(canvas, w, h)
            MineIcon.HEART -> drawHeart(canvas, w, h)
        }
    }

    private fun drawClock(canvas: Canvas, w: Float, h: Float) {
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.38f
        canvas.drawCircle(cx, cy, r, paint)
        canvas.drawLine(cx, cy, cx, cy - r * 0.52f, paint)
        canvas.drawLine(cx, cy, cx + r * 0.44f, cy, paint)
    }

    private fun drawChat(canvas: Canvas, w: Float, h: Float) {
        val radius = minOf(w, h) * 0.21f
        val left = w * 0.1f
        val top = h * 0.16f
        val right = w * 0.9f
        val bottom = h * 0.64f
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint)
        path.reset()
        path.moveTo(w * 0.28f, bottom)
        path.lineTo(w * 0.24f, h * 0.86f)
        path.lineTo(w * 0.48f, bottom)
        path.close()
        canvas.drawPath(path, paint)
        val dotR = minOf(w, h) * 0.035f
        val dotY = (top + bottom) / 2f
        canvas.drawCircle(w * 0.34f, dotY, dotR, filled)
        canvas.drawCircle(w * 0.5f, dotY, dotR, filled)
        canvas.drawCircle(w * 0.66f, dotY, dotR, filled)
    }

    private fun drawCreator(canvas: Canvas, w: Float, h: Float) {
        val headR = minOf(w, h) * 0.14f
        val headCx = w * 0.42f
        val headCy = h * 0.34f
        canvas.drawCircle(headCx, headCy, headR, paint)
        path.reset()
        path.moveTo(w * 0.18f, h * 0.82f)
        path.cubicTo(w * 0.20f, h * 0.56f, w * 0.64f, h * 0.56f, w * 0.66f, h * 0.82f)
        canvas.drawPath(path, paint)
        // 星芒：右上一颗四角星（自绘近似，不复制原版 sparkle 资源）。
        val sx = w * 0.78f
        val sy = h * 0.24f
        val arm = minOf(w, h) * 0.12f
        canvas.drawLine(sx - arm, sy, sx + arm, sy, paint)
        canvas.drawLine(sx, sy - arm, sx, sy + arm, paint)
    }

    private fun drawCalendar(canvas: Canvas, w: Float, h: Float) {
        val radius = minOf(w, h) * 0.12f
        val left = w * 0.13f
        val top = h * 0.24f
        val right = w * 0.87f
        val bottom = h * 0.9f
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint)
        canvas.drawLine(w * 0.3f, h * 0.14f, w * 0.3f, h * 0.34f, paint)
        canvas.drawLine(w * 0.7f, h * 0.14f, w * 0.7f, h * 0.34f, paint)
        path.reset()
        path.moveTo(w * 0.32f, h * 0.6f)
        path.lineTo(w * 0.45f, h * 0.73f)
        path.lineTo(w * 0.68f, h * 0.45f)
        canvas.drawPath(path, paint)
    }

    private fun drawHeart(canvas: Canvas, w: Float, h: Float) {
        path.reset()
        path.moveTo(w * 0.5f, h * 0.84f)
        path.cubicTo(w * 0.16f, h * 0.62f, w * 0.08f, h * 0.42f, w * 0.22f, h * 0.28f)
        path.cubicTo(w * 0.33f, h * 0.16f, w * 0.46f, h * 0.22f, w * 0.5f, h * 0.33f)
        path.cubicTo(w * 0.54f, h * 0.22f, w * 0.67f, h * 0.16f, w * 0.78f, h * 0.28f)
        path.cubicTo(w * 0.92f, h * 0.42f, w * 0.84f, h * 0.62f, w * 0.5f, h * 0.84f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private val filled = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MineIconSpec.COLOR
        style = Paint.Style.FILL
    }
}
