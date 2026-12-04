package com.example.novelreplica.core.util.feedback

/**
 * 「重试 → loading → 结果」反馈的最短展示时长（task-36 / ACC-010）。
 *
 * 缺陷背景（`issues/ACC-010-error-state-truncated.md`）：
 * 首页/阅读器的错误态点「重试」后，若数据源在数毫秒内再次失败（mock error 场景即如此），
 * loading 态只存在 1–2 帧，肉眼等同「点了没反应」，用户会把重试当成死按钮。
 *
 * 复刻口径：**不伪造进度**，只保证「`重试` 点击后 loading 至少可见 [MIN_VISIBLE_MS]」；
 * 这是 UI 反馈约束，不改变任何数据/错误语义。判定为纯函数，JVM 单测覆盖。
 */
object LoadingFeedback {

    /** loading 至少可见时长（毫秒）。取 400ms：约 24 帧，低于 300ms 会感觉「一闪而过」。 */
    const val MIN_VISIBLE_MS: Long = 400L

    /**
     * 距离最短展示还差多少毫秒。
     *
     * @param elapsedMs 从 loading 显示到结果返回已经过去的毫秒数（负值按 0 处理）。
     * @return 仍需等待的毫秒数；已满足或超出时返回 0（调用方立即渲染结果）。
     */
    fun remainingVisibleMs(elapsedMs: Long, minVisibleMs: Long = MIN_VISIBLE_MS): Long {
        if (elapsedMs >= minVisibleMs) return 0L
        val elapsed = elapsedMs.coerceAtLeast(0L)
        return (minVisibleMs - elapsed).coerceAtLeast(0L)
    }
}
