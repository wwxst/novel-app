package com.example.novelreplica.feature.reader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 下载队列状态机单测（task-23 / VS-P1-02 下载入口的真实行为）。
 *
 * 覆盖：空目录 / 正常完成 / 部分失败 / 失败后不再接受 mark / 字节统计 / 文案格式化。
 */
class ChapterDownloadQueueTest {

    @Test
    fun emptyCatalog_failsImmediately() {
        val queue = ChapterDownloadQueue(0)
        queue.start()
        assertEquals(ChapterDownloadState.FAILED, queue.snapshot().state)
        assertTrue(queue.snapshot().isFinished)
    }

    @Test
    fun allChaptersSucceed_completesWithBytes() {
        val queue = ChapterDownloadQueue(3)
        assertEquals(ChapterDownloadState.IDLE, queue.snapshot().state)
        queue.start()
        assertEquals(ChapterDownloadState.RUNNING, queue.snapshot().state)
        queue.markSuccess(1024)
        queue.markSuccess(2048)
        assertEquals(0, queue.snapshot().percent - 66)
        queue.markSuccess(512)
        val done = queue.snapshot()
        assertEquals(ChapterDownloadState.COMPLETED, done.state)
        assertEquals(3, done.completed)
        assertEquals(0, done.failed)
        assertEquals(3584L, done.bytes)
        assertEquals(100, done.percent)
    }

    @Test
    fun partialFailure_isFailedButKeepsProgress() {
        val queue = ChapterDownloadQueue(2)
        queue.start()
        queue.markSuccess(10)
        queue.markFail()
        val done = queue.snapshot()
        assertEquals(ChapterDownloadState.FAILED, done.state)
        assertEquals(1, done.completed)
        assertEquals(1, done.failed)
        assertTrue(done.isFinished)
    }

    @Test
    fun marksIgnoredWhenNotRunning() {
        val queue = ChapterDownloadQueue(1)
        // 未 start：mark 无效
        queue.markSuccess(100)
        assertEquals(0, queue.snapshot().completed)
        queue.start()
        queue.markSuccess(100)
        // 已完成后再 mark 无效（不越界）
        queue.markSuccess(100)
        assertEquals(1, queue.snapshot().completed)
        assertEquals(ChapterDownloadState.COMPLETED, queue.snapshot().state)
    }

    @Test
    fun startIsIdempotent() {
        val queue = ChapterDownloadQueue(2)
        queue.start()
        queue.start()
        assertEquals(ChapterDownloadState.RUNNING, queue.snapshot().state)
        queue.markSuccess(1)
        assertEquals(1, queue.snapshot().completed)
    }

    @Test
    fun labelsAreReadable() {
        val running = ChapterDownloadProgress(30, 3, 0, 0, ChapterDownloadState.RUNNING)
        assertEquals("正在缓存 3/30 章", ChapterDownloadQueue.progressLabel(running))
        val complete = ChapterDownloadProgress(30, 30, 0, 2048, ChapterDownloadState.COMPLETED)
        assertEquals("已缓存 30 章 · 2.0KB", ChapterDownloadQueue.completeLabel(complete))
        val failed = ChapterDownloadProgress(30, 20, 10, 0, ChapterDownloadState.FAILED)
        assertEquals("缓存完成 20/30 章（10 章失败）", ChapterDownloadQueue.failureLabel(failed))
    }

    @Test
    fun formatBytes_scales() {
        assertEquals("512B", ChapterDownloadQueue.formatBytes(512))
        assertEquals("1.0KB", ChapterDownloadQueue.formatBytes(1024))
        assertEquals("1.5MB", ChapterDownloadQueue.formatBytes(1024L * 1024L + 512L * 1024L))
        assertFalse(ChapterDownloadQueue.formatBytes(0).isBlank())
    }
}
