package com.example.novelreplica.feature.reader.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * ACC-006（P1）证据：阅读器单击分区是**产品化增强**（原版单击=菜单，无点击翻页）。
 *
 * 验收报告旧结论「左右 1/3 点击无翻页」来自旧 APK；当前实现：
 * 左 28% 上一页、右 28% 下一页、中间 44% 呼出菜单。本测试锁定分区边界与"中间仍保留原版菜单语义"。
 */
class ReaderTapZonesTest {

    @Test
    fun `left edge turns previous page`() {
        assertEquals(ReaderTapZone.PREV_PAGE, ReaderTapZones.zoneOf(0f))
        assertEquals(ReaderTapZone.PREV_PAGE, ReaderTapZones.zoneOf(0.1f))
        assertEquals(ReaderTapZone.PREV_PAGE, ReaderTapZones.zoneOf(0.279f))
        // 验收复现坐标：1080 宽屏左 1/3 (100px) / 右 1/3 (900px) 必须能翻页。
        assertEquals(ReaderTapZone.PREV_PAGE, ReaderTapZones.zoneOf(100f / 1080f))
    }

    @Test
    fun `right edge turns next page`() {
        assertEquals(ReaderTapZone.NEXT_PAGE, ReaderTapZones.zoneOf(0.721f))
        assertEquals(ReaderTapZone.NEXT_PAGE, ReaderTapZones.zoneOf(0.9f))
        assertEquals(ReaderTapZone.NEXT_PAGE, ReaderTapZones.zoneOf(1f))
        assertEquals(ReaderTapZone.NEXT_PAGE, ReaderTapZones.zoneOf(900f / 1080f))
    }

    @Test
    fun `center tap keeps original toggle menu behavior`() {
        assertEquals(ReaderTapZone.TOGGLE_MENU, ReaderTapZones.zoneOf(0.5f))
        // 复现坐标：中部 (540,1200) 单击呼出菜单。
        assertEquals(ReaderTapZone.TOGGLE_MENU, ReaderTapZones.zoneOf(540f / 1080f))
    }

    @Test
    fun `boundary values are deterministic and out of range is clamped`() {
        assertEquals(ReaderTapZone.TOGGLE_MENU, ReaderTapZones.zoneOf(0.28f))
        assertEquals(ReaderTapZone.TOGGLE_MENU, ReaderTapZones.zoneOf(0.72f))
        assertEquals(ReaderTapZone.PREV_PAGE, ReaderTapZones.zoneOf(-1f))
        assertEquals(ReaderTapZone.NEXT_PAGE, ReaderTapZones.zoneOf(2f))
        assertEquals(0.28f, ReaderTapZones.EDGE_FRACTION, 0.0001f)
    }
}
