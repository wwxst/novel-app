package com.example.novelreplica.feature.reader.ui

import kotlin.math.roundToInt

/**
 * 阅读设置面板控件配色/几何规格（纯 Kotlin，JVM 单测覆盖）。
 *
 * 证据（原版 **025-reader-settings** 像素实测，1080×2400@420dpi）：
 * - 亮度滑杆轨道 `#DAD6C1` 胶囊；滑块 **`#EEE7D5`** 圆；复刻此前用平台默认 SeekBar
 *   → 品牌橙 `#FA6725` 轨道 + 橙滑块（VS-P2-16 / V-SET-03/04）；
 * - **控件尺寸（task-38 / P19 修 P13-D-02）**：原版 025 精确色掩码/竖切实测
 *   **轨道厚 63px（24dp）**、**滑块 77px（≈29.3dp）**（`tests/final-verdict-v2.md §1.3`、
 *   `comparison/measurements/p13-finalverify.txt`）；复刻旧实现渲染出轨道 41px、滑块 63px
 *   （平台 SeekBar 的 drawable 内缩/缩放进位导致，按 spec 值无法精确落位）。
 *   因此改为 [PaperBrightnessBar] 自绘：轨道高/滑块直径按 dp 直接换算，**像素级可控**；
 * - 翻页/字号未选中胶囊 `#DAD6C1`；**选中胶囊暖白 `#FAF2DE` 且无橙色描边**
 *   （覆盖 pill bbox `(329,1857)–(504,1930)` 填充 `#FAF2DE`）。
 * - 颜色色板：选中的第 2 个色板用**深色描边**（原版 025 实测黑描边），不是品牌橙。
 */
object ReaderSettingsControlSpec {

    /** 滑杆轨道（未选中控件底）。 */
    val SLIDER_TRACK: Int = 0xFFDAD6C1.toInt()

    /** 滑杆已选进度：原版轨道整条同色（只有滑块位置表达亮度），与轨道同值。 */
    val SLIDER_PROGRESS: Int = SLIDER_TRACK

    /** 滑杆滑块：原版实测暖白 `#EEE7D5`（比纸色更亮一档）。 */
    val SLIDER_THUMB: Int = 0xFFEEE7D5.toInt()

    /** 轨道高 **24dp**（原版 025 实测 63px @420dpi；P13-D-02 修复值）。 */
    const val SLIDER_TRACK_HEIGHT_DP: Int = 24

    /** 滑块直径 **29.3dp**（原版 025 实测 77px @420dpi；P13-D-02 修复值）。 */
    const val SLIDER_THUMB_SIZE_DP: Float = 29.3f

    /** 亮度行容器高 44dp（面板第一行）。 */
    const val SLIDER_ROW_HEIGHT_DP: Int = 44

    /** 选中胶囊/纸纹暖白 `#FAF2DE`（原版 025 实测）。 */
    val SELECTED_PILL: Int = 0xFFFAF2DE.toInt()

    /** 未选中胶囊 `#DAD6C1`。 */
    val UNSELECTED_PILL: Int = 0xFFDAD6C1.toInt()

    /** 色板选中描边宽 1.3dp（原版细描边）。 */
    const val SWATCH_SELECTED_STROKE_DP: Float = 1.3f

    /** 色板未选中描边宽 1dp（20% 黑）。 */
    const val SWATCH_UNSELECTED_STROKE_DP: Float = 1f

    /** 色板未选中描边色（20% 黑）。 */
    val SWATCH_UNSELECTED_STROKE: Int = 0x33000000

    /** 胶囊填充：选中暖白 / 未选中灰绿；[selectedColor]/[unselectedColor] 供主题化覆写。 */
    fun pillFill(
        selected: Boolean,
        selectedColor: Int = SELECTED_PILL,
        unselectedColor: Int = UNSELECTED_PILL
    ): Int = if (selected) selectedColor else unselectedColor

    /**
     * 胶囊描边：原版 025 实测**无描边**（选中只换暖白填充，不描橙色边）→ 恒返回 0。
     */
    fun pillStroke(): Int = 0

    /** 色板描边：选中用正文墨色（原版黑描边），未选中 20% 黑。 */
    fun swatchStroke(selected: Boolean, textColor: Int): Int =
        if (selected) textColor else SWATCH_UNSELECTED_STROKE

    /** 轨道高 px（420dpi → 63px）。 */
    fun trackHeightPx(density: Float): Int = (SLIDER_TRACK_HEIGHT_DP * density).roundToInt()

    /** 滑块直径 px（420dpi → 77px）。 */
    fun thumbSizePx(density: Float): Int = (SLIDER_THUMB_SIZE_DP * density).roundToInt()

    /**
     * 滑块圆心 x（相对 View 左缘）：progress=0 时圆心距左 = 滑块半径；
     * progress=max 时圆心距右 = 滑块半径；区间线性映射，保证滑块完整可见。
     */
    fun thumbCenterX(progress: Int, max: Int, widthPx: Int, thumbSizePx: Int): Float {
        val radius = thumbSizePx / 2f
        val travel = (widthPx - thumbSizePx).coerceAtLeast(0)
        val ratio = if (max <= 0) 0f else (progress.coerceIn(0, max).toFloat() / max)
        return radius + travel * ratio
    }

    /** 触点 x → 进度（0..[max]，四舍五入，便于拖动整数档）。 */
    fun progressAt(x: Float, max: Int, widthPx: Int, thumbSizePx: Int): Int {
        if (max <= 0) return 0
        val radius = thumbSizePx / 2f
        val travel = (widthPx - thumbSizePx).coerceAtLeast(0)
        if (travel == 0) return 0
        val ratio = ((x - radius) / travel).coerceIn(0f, 1f)
        return (ratio * max).roundToInt()
    }
}
