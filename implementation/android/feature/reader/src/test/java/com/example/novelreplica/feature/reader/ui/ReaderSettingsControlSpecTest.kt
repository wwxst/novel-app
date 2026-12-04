package com.example.novelreplica.feature.reader.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P12 / task-31：阅读设置控件配色规格回归（纯 JVM）。
 *
 * 证据：原版 025 实测亮度轨道 `#DAD6C1`、滑块 `#EEE7D5`、选中胶囊 `#FAF2DE` 无橙描边；
 * 复刻旧实现用平台 SeekBar → 品牌橙 `#FA6725` 轨道/滑块（VS-P2-16）。
 */
class ReaderSettingsControlSpecTest {

    private val brandOrange = 0xFFFA6725.toInt()

    @Test
    fun sliderColors_matchOriginal025() {
        assertEquals("#DAD6C1 轨道", 0xFFDAD6C1.toInt(), ReaderSettingsControlSpec.SLIDER_TRACK)
        assertEquals("轨道整条同色（只有滑块位置表达亮度）", ReaderSettingsControlSpec.SLIDER_TRACK, ReaderSettingsControlSpec.SLIDER_PROGRESS)
        assertEquals("#EEE7D5 滑块", 0xFFEEE7D5.toInt(), ReaderSettingsControlSpec.SLIDER_THUMB)
        assertEquals("轨道高 24dp（原版 025 实测 63px）", 24, ReaderSettingsControlSpec.SLIDER_TRACK_HEIGHT_DP)
        assertEquals("滑块 29.3dp（原版 025 实测 77px）", 29.3f, ReaderSettingsControlSpec.SLIDER_THUMB_SIZE_DP, 0.001f)
    }

    @Test
    fun sliderAndSelectionContainNoBrandOrange() {
        assertNotEquals(brandOrange, ReaderSettingsControlSpec.SLIDER_TRACK)
        assertNotEquals(brandOrange, ReaderSettingsControlSpec.SLIDER_THUMB)
        assertNotEquals("选中胶囊是暖白不是品牌橙", brandOrange, ReaderSettingsControlSpec.SELECTED_PILL)
        assertEquals(0xFFFAF2DE.toInt(), ReaderSettingsControlSpec.SELECTED_PILL)
        assertEquals("#DAD6C1 未选中胶囊", 0xFFDAD6C1.toInt(), ReaderSettingsControlSpec.UNSELECTED_PILL)
    }

    @Test
    fun pillSelection_hasNoOrangeStroke() {
        assertEquals("选中胶囊无描边", 0, ReaderSettingsControlSpec.pillStroke())
        for (selected in listOf(true, false)) {
            val fill = ReaderSettingsControlSpec.pillFill(selected)
            assertNotEquals("胶囊填充不得出现品牌橙", brandOrange, fill)
        }
        assertEquals(
            "选中 = 暖白",
            ReaderSettingsControlSpec.SELECTED_PILL,
            ReaderSettingsControlSpec.pillFill(true)
        )
        assertEquals(
            "未选中 = 灰绿",
            ReaderSettingsControlSpec.UNSELECTED_PILL,
            ReaderSettingsControlSpec.pillFill(false)
        )
    }

    @Test
    fun pillFill_isThemeOverridable() {
        assertEquals(0xFF123456.toInt(), ReaderSettingsControlSpec.pillFill(true, selectedColor = 0xFF123456.toInt()))
        assertEquals(
            ReaderSettingsControlSpec.UNSELECTED_PILL,
            ReaderSettingsControlSpec.pillFill(false, selectedColor = 0xFF123456.toInt())
        )
    }

    @Test
    fun swatchSelection_usesInkStrokeNotOrange() {
        val ink = 0xFF141000.toInt()
        assertEquals("选中色板用正文墨色描边", ink, ReaderSettingsControlSpec.swatchStroke(true, ink))
        assertEquals(
            "未选中 20% 黑",
            ReaderSettingsControlSpec.SWATCH_UNSELECTED_STROKE,
            ReaderSettingsControlSpec.swatchStroke(false, ink)
        )
        assertNotEquals(brandOrange, ReaderSettingsControlSpec.swatchStroke(true, ink))
    }

    @Test
    fun geometry_pixelMatchesOriginal025At420Dpi() {
        // P13-D-02 修复判据：轨道 63px、滑块 77px（1080×2400@420dpi，density 2.625）。
        assertEquals("轨道 24dp @2.625 = 63px", 63, ReaderSettingsControlSpec.trackHeightPx(2.625f))
        assertEquals("滑块 29.3dp @2.625 ≈ 77px", 77, ReaderSettingsControlSpec.thumbSizePx(2.625f))
        assertEquals("20dp 密度下同比例", 48, ReaderSettingsControlSpec.trackHeightPx(2f))
        assertTrue(ReaderSettingsControlSpec.thumbSizePx(2.625f) > ReaderSettingsControlSpec.trackHeightPx(2.625f))
    }

    @Test
    fun thumbCenterX_keepsThumbInsideTrack() {
        val width = 1000
        val thumb = 77
        val radius = thumb / 2f
        assertEquals("progress=0 → 圆心在左半径处", radius, ReaderSettingsControlSpec.thumbCenterX(0, 100, width, thumb), 0.01f)
        assertEquals(
            "progress=max → 圆心在右半径处",
            width - radius,
            ReaderSettingsControlSpec.thumbCenterX(100, 100, width, thumb),
            0.01f
        )
        assertEquals(
            "中间值线性映射",
            radius + (width - 2 * radius) / 2f,
            ReaderSettingsControlSpec.thumbCenterX(50, 100, width, thumb),
            0.01f
        )
        // 越界进度被 clamp，不把滑块画出轨道。
        assertEquals(width - radius, ReaderSettingsControlSpec.thumbCenterX(150, 100, width, thumb), 0.01f)
        assertEquals(radius, ReaderSettingsControlSpec.thumbCenterX(-20, 100, width, thumb), 0.01f)
    }

    @Test
    fun progressAt_roundTripsThumbCenterX() {
        val width = 900
        val thumb = 77
        for (progress in listOf(0, 1, 25, 50, 75, 99, 100)) {
            val x = ReaderSettingsControlSpec.thumbCenterX(progress, 100, width, thumb)
            assertEquals("progress $progress 往返", progress, ReaderSettingsControlSpec.progressAt(x, 100, width, thumb))
        }
        // 触点超出左右边界时夹到 0/100。
        assertEquals(0, ReaderSettingsControlSpec.progressAt(-500f, 100, width, thumb))
        assertEquals(100, ReaderSettingsControlSpec.progressAt(5000f, 100, width, thumb))
        // 无行程（宽度=滑块）时不崩溃、返回 0。
        assertEquals(0, ReaderSettingsControlSpec.progressAt(10f, 100, thumb, thumb))
    }
}
