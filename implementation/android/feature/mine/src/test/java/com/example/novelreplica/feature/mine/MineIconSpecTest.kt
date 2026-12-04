package com.example.novelreplica.feature.mine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * P12 / task-31：我的页宫格线性图标规格回归（纯 JVM）。
 *
 * 证据：原版 015 实测白卡内 5 个**细线描边图标**（无灰色圆角底板），图标 ink ≈55px（≈21dp，
 * 24dp 槽内），描边纯黑，标签 12sp；复刻旧实现是「灰色圆角底板 + 单字（史/消/创/约/赞）」。
 */
class MineIconSpecTest {

    @Test
    fun fiveEntriesUseFiveDistinctLineIcons() {
        val entries = MineEntry.DISPLAY_ORDER
        assertEquals("原版 015 可见 5 项", 5, entries.size)
        assertEquals(MineIconSpec.ICON_COUNT, entries.size)
        val icons = entries.map { it.icon }
        assertEquals("5 个入口图标必须互不相同（不再用单字占位）", 5, icons.toSet().size)
        assertEquals(
            listOf(MineIcon.CLOCK, MineIcon.CHAT, MineIcon.CREATOR, MineIcon.CALENDAR, MineIcon.HEART),
            icons
        )
        entries.forEach { entry ->
            assertNotNull("入口 ${entry.label} 必须有线性图标", entry.icon)
        }
    }

    @Test
    fun iconGeometry_matchesOriginal015() {
        assertEquals("图标 24dp", 24, MineIconSpec.SIZE_DP)
        assertEquals(MineEntry.DISPLAY_ORDER.size, MineIconSpec.ICON_COUNT)
        assertEquals("原版 015 图标 ink ≈55px，落在 24dp 槽内", 24, MineIconSpec.SIZE_DP)
        assertEquals("描边 1.6dp（细线）", 1.6f, MineIconSpec.STROKE_DP, 0.01f)
        assertEquals("原版描边纯黑", 0xFF000000.toInt(), MineIconSpec.COLOR)
        assertEquals("标签 12sp", 12, MineIconSpec.LABEL_SP)
        assertEquals("图标与标签间距 6dp", 6, MineIconSpec.LABEL_GAP_DP)
        assertEquals("5 项等分屏宽", 1.0f, MineIconSpec.COLUMN_FRACTION * 5, 0.0001f)
    }

    @Test
    fun strokePx_scalesWithDensity() {
        assertEquals(1.6f, MineIconSpec.strokePx(1f), 0.001f)
        assertEquals(4.2f, MineIconSpec.strokePx(2.625f), 0.01f)
        assertTrue("420dpi 下细线应 > 4px（与原版 ink 宽度一致量级）", MineIconSpec.strokePx(2.625f) > 4f)
    }

    @Test
    fun labelsKeepOriginalWording() {
        assertEquals(
            listOf("浏览历史", "我的消息", "创作中心", "我的预约", "我的点赞"),
            MineEntry.DISPLAY_ORDER.map { it.label }
        )
        // P12 / V-MINE-04：原版 015 登录区无副标题，文案常量不应再暴露该误导项（已删除）。
        assertTrue(
            "登录副标题常量应已删除（原版无该行）",
            MineStrings::class.java.fields.none { it.name == "LOGIN_SUBTITLE" }
        )
    }

    /**
     * task-40 / P21：顶部「月亮 / 汉堡」图标从字符改为 24dp 自绘（BFIX2 §8-6 遗留收口）。
     * task-43 / P24：P23-N-01 更正月亮为原版 015 **帧像素** 46×47（P21 记 45×47），
     * 并把月亮从「EVEN_ODD 双圆填充」（实测 54×54、带直角外溢）改为描边月牙。
     *
     * 证据：原版 015 UI 树 `iv_skin_btn [859,90][922,153]`、`iv_side_bar [975,90][1038,153]`
     * 均 63×63px 槽；帧像素墨迹 bbox 月亮 (867,97)-(912,143)=46×47px、
     * 汉堡 (988,103)-(1027,138)=40×36px（3 线厚 5px、中心间距 15.5px）。
     */
    @Test
    fun topIcons_matchOriginal015Bounds() {
        assertEquals("顶部图标槽 24dp = 63px", 24, MineIconSpec.TOP_SLOT_DP)
        assertEquals("两槽间距 20dp = 53px", 20, MineIconSpec.TOP_ICON_GAP_DP)
        assertEquals("顶部行右内边距 16dp = 42px", 16, MineIconSpec.HEADER_RIGHT_PADDING_DP)
        assertEquals("月亮墨迹宽 46px/63px（P23-N-01 帧像素）", 46f / 63f, MineIconSpec.MOON_GLYPH_W_FRACTION, 0.002f)
        assertEquals("月亮墨迹高 47px/63px", 47f / 63f, MineIconSpec.MOON_GLYPH_H_FRACTION, 0.002f)
        assertEquals("汉堡墨迹宽 40px/63px", 40f / 63f, MineIconSpec.MENU_GLYPH_W_FRACTION, 0.002f)
        assertEquals("汉堡墨迹高 36px/63px", 36f / 63f, MineIconSpec.MENU_GLYPH_H_FRACTION, 0.002f)
        // 槽位复算：右缘 1080−42=1038（原版 iv_side_bar 右缘）→ 左缘 975；间隔 53 →
        // 月亮槽左缘 859（原版 iv_skin_btn 左缘）。
        val rightEdge = 1080 - 42
        assertEquals(1038, rightEdge)
        assertEquals(975, rightEdge - 63)
        assertEquals(859, rightEdge - 63 - 53 - 63)
    }

    /**
     * task-43 / P24（N-01）：月亮描边月牙的墨迹 bbox 必须回到原版 46×47px。
     *
     * 几何参数由原版 015 帧中心线圆拟合（残差 <1.3px），本测试用与 onDraw 完全相同的
     * 参数采样路径并外扩半个描边宽，锁死「不再 54×54 外溢」。
     */
    @Test
    fun moonInkBounds_matchOriginalFrame46x47() {
        assertEquals("描边宽 4.6px/63px（原版帧单线 4–5px）", 4.6f / 63f, MineIconSpec.MOON_STROKE_FRACTION, 0.0005f)
        val bounds = MineIconSpec.moonInkBoundsPx(63f)
        val width = bounds[2] - bounds[0]
        val height = bounds[3] - bounds[1]
        assertEquals("月亮墨迹宽 46px（帧像素）", 46f, width, 0.6f)
        assertEquals("月亮墨迹高 47px（帧像素）", 47f, height, 0.6f)
        // 槽 63px 内居中放置：墨迹不越出槽（P21 的 EVEN_ODD 实现会超出到 54×54）。
        assertTrue("墨迹左缘不得出槽", bounds[0] >= -0.5f)
        assertTrue("墨迹右缘不得出槽", bounds[2] <= 63.5f)
        assertTrue("墨迹上缘不得出槽", bounds[1] >= -0.5f)
        assertTrue("墨迹下缘不得出槽", bounds[3] <= 63.5f)
        // 原版墨迹相对槽中心偏左 1.5px、偏上 1.5px（槽 859..922 / 90..153）。
        assertEquals("墨迹水平中心 = 槽中心 −1.5px", 63f / 2f - 1.5f, (bounds[0] + bounds[2]) / 2f, 0.8f)
        assertEquals("墨迹垂直中心 = 槽中心 −1.5px", 63f / 2f - 1.5f, (bounds[1] + bounds[3]) / 2f, 0.8f)
    }
}
