package com.example.novelreplica.feature.detail.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 详情扉页「左滑开始阅读」手势决策单测。
 *
 * 实测基准（`gestures-and-transitions.md §1`）：750px/1080px（0.69W）左滑成功进入正文；
 * 松手→静止 ≈180–350ms 缓出补齐；阈值下限未测，复刻取 0.35W。
 */
class SwipeToReadControllerTest {

    private val width = 1080

    @Test
    fun `drag follows finger and clamps to screen width`() {
        val controller = SwipeToReadController(width)
        assertEquals(-200f, controller.onDrag(-200f), 0.01f)
        assertEquals(200f / width, controller.progress, 0.0001f)
        // 超出屏宽钳制到 -W
        assertEquals(-1080f, controller.onDrag(-5000f), 0.01f)
        assertEquals(1f, controller.progress, 0.0001f)
        // 向右拖拽不产生位移
        assertEquals(0f, controller.onDrag(300f), 0.01f)
        assertEquals(0f, controller.progress, 0.0001f)
    }

    @Test
    fun `measured 0_69w swipe completes`() {
        val controller = SwipeToReadController(width)
        controller.onDrag(-750f)
        val release = controller.onRelease(0f)
        assertTrue(release is SwipeRelease.Complete)
        val duration = (release as SwipeRelease.Complete).durationMs
        assertTrue("duration=$duration", duration in 180..350)
    }

    @Test
    fun `short slow drag cancels`() {
        val controller = SwipeToReadController(width)
        controller.onDrag(-100f)
        val release = controller.onRelease(0f)
        assertTrue(release is SwipeRelease.Cancel)
        assertEquals(SwipeToReadController.CANCEL_DURATION_MS, (release as SwipeRelease.Cancel).durationMs)
    }

    @Test
    fun `fast fling completes even below distance threshold`() {
        val controller = SwipeToReadController(width)
        controller.onDrag(-80f)
        // VelocityTracker 左滑为负速度。
        val release = controller.onRelease(-1500f)
        assertTrue(release is SwipeRelease.Complete)
    }

    @Test
    fun `threshold boundary is inclusive`() {
        val controller = SwipeToReadController(width)
        controller.onDrag(-width * 0.35f)
        assertTrue(controller.onRelease(0f) is SwipeRelease.Complete)

        val justBelow = SwipeToReadController(width)
        justBelow.onDrag(-width * 0.34f)
        assertTrue(justBelow.onRelease(0f) is SwipeRelease.Cancel)
    }

    @Test
    fun `settle duration grows with progress and stays in measured range`() {
        val controller = SwipeToReadController(width)
        assertEquals(180, controller.settleDurationMs(0f))
        assertEquals(350, controller.settleDurationMs(1f))
        val mid = controller.settleDurationMs(0.5f)
        assertTrue(mid in 180..350)
        assertTrue(mid > 180 && mid < 350)
        // 越界进度钳制
        assertEquals(180, controller.settleDurationMs(-1f))
        assertEquals(350, controller.settleDurationMs(9f))
    }

    @Test
    fun `zero width controller does not crash`() {
        val controller = SwipeToReadController(0)
        controller.onDrag(-100f)
        assertEquals(0f, controller.progress, 0.0001f)
        assertTrue(controller.onRelease(0f) is SwipeRelease.Cancel)
    }
}
