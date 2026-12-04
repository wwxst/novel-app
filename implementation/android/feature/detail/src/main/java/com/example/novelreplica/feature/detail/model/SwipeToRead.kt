package com.example.novelreplica.feature.detail.model

/**
 * 详情扉页 → 正文的左滑手势决策（`gestures-and-transitions.md §1`，D 组帧级实测）。
 *
 * 实测：
 * - 起始于屏幕右侧 88%、垂直居中，注入 750px/900ms（0.69W）成功进入正文；
 * - 拖拽期间整屏内容 1:1 水平跟手平移（两页同向平移，旧页左出、新页右入）；
 * - 松手后剩余位移以**缓出**补齐，**松手→画面完全静止 ≈180–350ms**，无回弹/无淡入淡出；
 * - 阈值下限未实测，复刻取 0.35W（实测成功用例 0.69W）。
 *
 * 本类只做纯计算（位移/阈值/补齐时长），动画与触摸屏事件在 `SwipeToReadLayout` 中。
 */
sealed interface SwipeRelease {
    /** 达到阈值：动画到 -W 后进入正文；[durationMs] ∈ [180, 350]。 */
    data class Complete(val durationMs: Int) : SwipeRelease

    /** 未达阈值：回弹到 0。 */
    data class Cancel(val durationMs: Int) : SwipeRelease
}

class SwipeToReadController(
    private val widthPx: Int,
    /** 完成阈值（占屏宽比例；原版 0.69W 成功、下限未测 → 复刻 0.35）。 */
    private val completeThreshold: Float = 0.35f,
    /** 速度阈值（px/s）：快速轻扫也可进入正文。 */
    private val velocityThreshold: Float = 600f
) {
    /** 当前水平位移（≤0，向左为负）。 */
    var translationX: Float = 0f
        private set

    /** 拖拽进度 0..1（= -translationX / width）。 */
    val progress: Float
        get() = if (widthPx <= 0) 0f else (-translationX / widthPx).coerceIn(0f, 1f)

    /** 跟手：dx 为相对按下点的水平位移，只允许向左（负），并限制在 [-W, 0]。 */
    fun onDrag(dx: Float): Float {
        translationX = if (dx > 0f) 0f else dx.coerceAtLeast(-widthPx.toFloat())
        return translationX
    }

    /** 松手：按位移比例或速度决定完成/回弹，并给出缓出补齐时长。 */
    fun onRelease(velocityX: Float = 0f): SwipeRelease {
        val reachByDistance = progress >= completeThreshold
        val reachByVelocity = -velocityX >= velocityThreshold
        return if (reachByDistance || reachByVelocity) {
            SwipeRelease.Complete(settleDurationMs(progress))
        } else {
            SwipeRelease.Cancel(CANCEL_DURATION_MS)
        }
    }

    /** 松手补齐时长：180 + 170 × 进度，落在实测 180–350ms 区间。 */
    fun settleDurationMs(progress: Float): Int =
        (COMPLETE_MIN_MS + (COMPLETE_MAX_MS - COMPLETE_MIN_MS) * progress.coerceIn(0f, 1f)).toInt()
            .coerceIn(COMPLETE_MIN_MS, COMPLETE_MAX_MS)

    companion object {
        /** 松手补齐最短时长。 */
        const val COMPLETE_MIN_MS: Int = 180

        /** 松手补齐最长时长。 */
        const val COMPLETE_MAX_MS: Int = 350

        /** 未达阈值回弹时长。 */
        const val CANCEL_DURATION_MS: Int = 200
    }
}
