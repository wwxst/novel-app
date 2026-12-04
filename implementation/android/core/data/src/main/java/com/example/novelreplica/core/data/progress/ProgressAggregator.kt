package com.example.novelreplica.core.data.progress

import com.example.novelreplica.core.model.ReadingProgress
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 阅读进度内存聚合器（`data-schema.md §3.5`）。
 *
 * 对齐原版实测写入时序（`research/reverse-engineering/data-flow.md §1/§2.3`）：
 * - 每次翻页**不写库**，只更新内存 + 置脏；
 * - ~20s 聚合窗口（原版实测 21.5s）后由 [com.example.novelreplica.core.data.api.ProgressRepository.flushIfDue] 落库；
 * - 切章/退出强制 flush。
 *
 * 纯 Kotlin（无 Android 依赖），单测可注入固定 [Clock] 精确断言窗口行为。
 */
class ProgressAggregator(
    private val clock: Clock = SystemWallClock,
    private val flushIntervalMs: Long = DEFAULT_FLUSH_INTERVAL_MS
) {

    private val _current = MutableStateFlow<ReadingProgress?>(null)

    /** 当前进度（内存态）；翻页后立即更新，落库前 `updateState` 保持 0。 */
    val current: StateFlow<ReadingProgress?> = _current.asStateFlow()

    /** 是否有未落库的脏进度。 */
    var isDirty: Boolean = false
        private set

    /** 上次落库时刻（epoch ms）；构造时以当前时刻为窗口起点（首个 20s 窗口从启动算起）。 */
    var lastFlushAtMs: Long = clock.nowMs()
        private set

    /** 翻页：只更新内存。 */
    fun update(progress: ReadingProgress) {
        _current.value = progress.copy(updateState = UPDATE_STATE_RAW)
        isDirty = true
    }

    /** 是否到了聚合落库窗口（脏 + 距上次落库 ≥ 间隔）。 */
    fun shouldFlush(nowMs: Long = clock.nowMs()): Boolean =
        isDirty && (nowMs - lastFlushAtMs >= flushIntervalMs)

    /** 落库成功后调用：清脏、记录时间，并把内存态标记为已加工（updateState=1）。 */
    fun markFlushed(nowMs: Long = clock.nowMs()) {
        isDirty = false
        lastFlushAtMs = nowMs
        _current.value = _current.value?.copy(updateState = UPDATE_STATE_AGGREGATED)
    }

    /** 重置（退出阅读器/切书时清理内存态）。 */
    fun reset() {
        _current.value = null
        isDirty = false
        lastFlushAtMs = clock.nowMs()
    }

    companion object {
        /** 聚合窗口：20s（原版实测 ~21.5s）。 */
        const val DEFAULT_FLUSH_INTERVAL_MS: Long = 20_000L

        /** 原始消费态（未聚合）。 */
        const val UPDATE_STATE_RAW: Int = 0

        /** 已加工态（已落库）。 */
        const val UPDATE_STATE_AGGREGATED: Int = 1
    }
}
