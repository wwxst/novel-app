package com.example.novelreplica.feature.detail.ui

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import com.example.novelreplica.feature.detail.model.SwipeRelease
import com.example.novelreplica.feature.detail.model.SwipeToReadController

/**
 * 详情扉页「左滑开始阅读」手势容器（`gestures-and-transitions.md §1`）。
 *
 * 实测（D 组 60fps 逐帧）：
 * - 拖拽期间整屏内容 **1:1 水平跟手平移**（旧页向左退出、正文页从右侧进入，两页同向平移）；
 * - 松手后剩余位移以 **DecelerateInterpolator 缓出补齐**，松手→静止 **≈180–350ms**；
 * - 无回弹、无淡入淡出、无缩放/阴影。
 *
 * 复刻实现：只处理水平左滑（|dx| > |dy| 且 dx < -touchSlop）；
 * 达到左右位移阈值（默认 0.35W，原版 0.69W 成功用例）或快速轻扫 → 补齐到 -W 后回调 [onRead]。
 */
class SwipeToReadLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    /** 左滑补齐动画结束后触发（进入正文）。 */
    var onRead: (() -> Unit)? = null

    /**
     * 空白区域单击（未产生位移的抬手）。
     *
     * 阅读器封面态用它开合阅读菜单；不设置时保持原行为（`BookDetailActivity` 不设置）。
     * 只统计位移小于 touchSlop 的抬手，左滑/拖动不会误触发。
     */
    var onTap: (() -> Unit)? = null

    /** 是否允许左滑进入正文（加载/错误态可关闭）。 */
    var swipeEnabled: Boolean = true

    private var content: View? = null
    private var controller: SwipeToReadController? = null
    private var velocityTracker: VelocityTracker? = null
    private var startX = 0f
    private var startY = 0f
    private var dragging = false
    private var animating = false

    /** 按下时命中的可点击子控件（非空时本次手势不上报单击）。 */
    private var downTarget: View? = null

    private val touchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop

    /** 设置可平移的内容（整页）。 */
    fun setContent(view: View) {
        content?.let { removeView(it) }
        content = view
        addView(view, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!swipeEnabled || animating) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = ev.x
                startY = ev.y
                dragging = false
                // 记住按下的具体控件：按钮/链接上的抬手不能算「空白区域单击」，
                // 否则会同时触发按钮动作和菜单开合。
                downTarget = findClickableChild(this, ev)
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - startX
                val dy = ev.y - startY
                if (dx < -touchSlop && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.5f) {
                    dragging = true
                    controller = SwipeToReadController(width.coerceAtLeast(1))
                    obtainVelocityTracker()
                    return true
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = ev.x
                startY = ev.y
                if (downTarget == null) downTarget = findClickableChild(this, ev)
                controller = SwipeToReadController(width.coerceAtLeast(1))
                obtainVelocityTracker()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(ev)
                val c = controller ?: return true
                content?.translationX = c.onDrag(ev.x - startX)
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                velocityTracker?.addMovement(ev)
                val c = controller
                if (c == null) {
                    maybeNotifyTap(ev)
                    return true
                }
                velocityTracker?.computeCurrentVelocity(1000)
                val velocityX = velocityTracker?.xVelocity ?: 0f
                releaseVelocityTracker()
                val isTap = ev.actionMasked == MotionEvent.ACTION_UP &&
                    downTarget == null &&
                    kotlin.math.abs(ev.x - startX) <= touchSlop &&
                    kotlin.math.abs(ev.y - startY) <= touchSlop
                when (val release = c.onRelease(velocityX)) {
                    is SwipeRelease.Complete -> animateTo(-width.toFloat(), release.durationMs.toLong()) {
                        reset()
                        onRead?.invoke()
                    }

                    is SwipeRelease.Cancel -> {
                        // 几乎没有位移的抬手是单击（开合菜单），不当作回弹动画处理。
                        if (isTap) {
                            reset()
                            onTap?.invoke()
                        } else {
                            downTarget = null
                            animateTo(0f, release.durationMs.toLong()) { }
                        }
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(ev)
    }

    /** 未产生有效拖动的抬手 → 视为单击（[onTap] 为 null 时什么都不做）。 */
    private fun maybeNotifyTap(ev: MotionEvent) {
        if (ev.actionMasked != MotionEvent.ACTION_UP) return
        val dx = kotlin.math.abs(ev.x - startX)
        val dy = kotlin.math.abs(ev.y - startY)
        if (dx <= touchSlop && dy <= touchSlop) onTap?.invoke()
    }

    /**
     * 命中点上的可点击子控件（按钮/胶囊/链接）。命中时该次抬手归属子控件，
     * 不再上报 [onTap]，避免「点按钮同时开菜单」。
     */
    private fun findClickableChild(view: View, ev: MotionEvent): View? {
        if (view is android.view.ViewGroup) {
            for (index in view.childCount - 1 downTo 0) {
                val child = view.getChildAt(index)
                if (child.visibility != View.VISIBLE) continue
                val x = ev.x - child.left + view.scrollX
                val y = ev.y - child.top + view.scrollY
                if (x < 0 || y < 0 || x > child.width || y > child.height) continue
                findClickableChild(child, ev)?.let { return it }
                if (child.isClickable) return child
            }
        }
        return null
    }

    /** 从当前位置缓出补齐到 [targetX]。 */
    private fun animateTo(targetX: Float, durationMs: Long, end: () -> Unit) {
        val target = content ?: return
        animating = true
        target.animate()
            .translationX(targetX)
            .setDuration(durationMs)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                animating = false
                end()
            }
            .start()
    }

    /** 复位（Activity 仍在栈中，返回时保持原样）。 */
    private fun reset() {
        content?.translationX = 0f
        controller = null
        dragging = false
        downTarget = null
    }

    private fun obtainVelocityTracker() {
        releaseVelocityTracker()
        velocityTracker = VelocityTracker.obtain()
    }

    private fun releaseVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    override fun onDetachedFromWindow() {
        releaseVelocityTracker()
        super.onDetachedFromWindow()
    }
}
