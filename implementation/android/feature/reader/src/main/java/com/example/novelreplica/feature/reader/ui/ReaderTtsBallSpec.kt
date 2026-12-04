package com.example.novelreplica.feature.reader.ui

/**
 * 阅读器「听书」悬浮球规格（纯 Kotlin，无 Android 依赖，JVM 单测覆盖）。
 *
 * 证据（设备截图像素实测，`research/screenshots/original/`）：
 * - **023-reader-menu**（菜单展开态）：圆形球 bbox `(891,1874)–(1037,2020)` = 147×147px（56dp @420dpi），
 *   填充 **深棕 `#715E40`**，中心「听」字 **暖白 `#FFF1E0`**（60×62px ≈ 23dp 视觉字高 → 26sp）；
 * - **022-reader-page**（菜单收起）与 **024-reader-catalog**（目录打开）同区域**均无暖白球**
 *   → 听书球只在**阅读菜单展开时**显示（不是常驻悬浮球）。
 *
 * 因此本规格把「可见性」与「几何/配色」收敛为可单测的纯逻辑；`ReaderTtsBallView` 与
 * `ReaderActivity` 只消费这些常量，避免三份实现漂移。
 */
object ReaderTtsBallSpec {

    /** 球直径 56dp（原版 147px @420dpi）。 */
    const val DIAMETER_DP: Int = 56

    /** 距右 16dp（原版 1080 − 1038 = 42px ≈ 16dp）。 */
    const val MARGIN_END_DP: Int = 16

    /** 距底 144dp（原版 2400 − 2021 = 379px ≈ 144dp；底栏之上、避让菜单底栏）。 */
    const val MARGIN_BOTTOM_DP: Int = 144

    /** 球底深棕（原版 023 实测 `#715E40`）。 */
    val BALL_COLOR: Int = 0xFF715E40.toInt()

    /** 图标「听」暖白（原版 023 实测 `#FFF1E0`）。 */
    val GLYPH_COLOR: Int = 0xFFFFF1E0.toInt()

    /** 图标字符（原版为「听」字，非耳机图形）。 */
    const val GLYPH: String = "听"

    /** 字符视觉字号 26sp（原版字高 62px ≈ 23.6dp）。 */
    const val GLYPH_SP: Float = 26f

    /** 播放态图标（暂停双竖条）宽度占比。 */
    const val PAUSE_BAR_WIDTH_RATIO: Float = 0.16f

    /** 播放态图标（暂停双竖条）高度占比。 */
    const val PAUSE_BAR_HEIGHT_RATIO: Float = 0.52f

    /**
     * 可见性策略：**仅当阅读菜单展开时显示**。
     *
     * 证据：原版 022（无菜单）无球、023（菜单展开）有球、024（目录）无球；复刻此前
     * 因 `LayoutParams.apply { visibility = GONE }` 误写到外层 View 导致球恒为 GONE
     * （`dumpsys activity top` 实证 `ReaderTtsBallView ... G.E...... 0,0-0,0`），P12 修正。
     */
    fun isVisible(menuOpen: Boolean): Boolean = menuOpen

    data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        /** 右/下为开区间（与 `View` 布局矩形一致）。 */
        val width: Int get() = right - left
        val height: Int get() = bottom - top
    }

    fun diameterPx(density: Float): Int = Math.round(DIAMETER_DP * density)

    fun marginEndPx(density: Float): Int = Math.round(MARGIN_END_DP * density)

    fun marginBottomPx(density: Float): Int = Math.round(MARGIN_BOTTOM_DP * density)

    /** 球在屏幕上的布局矩形（右下角停靠；右/下开区间）。 */
    fun bounds(screenWidthPx: Int, screenHeightPx: Int, density: Float): Bounds {
        val size = diameterPx(density)
        val right = screenWidthPx - marginEndPx(density)
        val bottom = screenHeightPx - marginBottomPx(density)
        return Bounds(left = right - size, top = bottom - size, right = right, bottom = bottom)
    }
}
