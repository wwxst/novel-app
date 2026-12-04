package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 自定义下拉刷新容器（`feedback-states.md §5.5`、`interaction-matrix.md §5.2`）。
 *
 * 实测：页顶下拉时内容整体下移，页面顶部中央出现**四点圆形 loading 动画**（无文案），
 * 刷新完成后榜单与 feed 整体替换、页面保持顶部。
 *
 * 实现要点：
 * - 只有内容滚到顶部且纵向下拉距离超过 touchSlop 时拦截手势（不干扰外部纵向滚动）；
 * - 下拉阻力 0.5，最远 96dp；松手 ≥56dp 触发 [onRefresh]；
 * - 刷新中由外部调用 [finishRefreshing] 收起（对应数据回包）。
 */
class PullRefreshLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val indicator: FourDotLoadingView = FourDotLoadingView(context)
    private var content: View? = null

    /** 触发刷新回调（已到达阈值并松手）。 */
    var onRefresh: (() -> Unit)? = null

    private val touchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop
    private val maxDrag: Float = context.dpInt(96).toFloat()
    private val threshold: Float = context.dpInt(56).toFloat()

    private var downX = 0f
    private var downY = 0f
    private var dragOffset = 0f
    private var dragging = false
    private var refreshing = false

    init {
        setBackgroundColor(AppSkin.pageBackground())
        addView(
            indicator,
            LayoutParams(context.dpInt(40), context.dpInt(18), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
                topMargin = context.dpInt(10)
            }
        )
        indicator.visibility = GONE
    }

    /** 设置可下拉内容（放在底层，indicator 始终在上层）。 */
    fun setContent(view: View) {
        content?.let { removeView(it) }
        content = view
        addView(view, 0, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    /** 外部数据回包后收起刷新指示器。 */
    fun finishRefreshing() {
        if (!refreshing) return
        refreshing = false
        dragOffset = 0f
        content?.animate()?.translationY(0f)?.setDuration(200)?.withEndAction {
            if (!refreshing) indicator.visibility = GONE
        }?.start()
    }

    /** 由渲染层根据状态同步（true = 刷新中）。 */
    fun setRefreshing(show: Boolean) {
        if (show && !refreshing) {
            refreshing = true
            indicator.visibility = VISIBLE
            content?.animate()?.translationY(context.dpInt(28).toFloat())?.setDuration(160)?.start()
        } else if (!show) {
            finishRefreshing()
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (refreshing) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                dragging = false
            }

            MotionEvent.ACTION_MOVE -> {
                val dy = ev.y - downY
                val dx = ev.x - downX
                if (dy > touchSlop && dy > kotlin.math.abs(dx) * 1.5f && !canContentScrollUp()) {
                    dragging = true
                    // 以拦截点为新的起点，避免内容跳变。
                    downX = ev.x
                    downY = ev.y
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
                downX = ev.x
                downY = ev.y
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dy = (ev.y - downY).coerceAtLeast(0f)
                dragOffset = (dy * 0.5f).coerceIn(0f, maxDrag)
                indicator.visibility = if (dragOffset > context.dpInt(4)) VISIBLE else GONE
                indicator.translationY = 0f
                content?.translationY = dragOffset
                if (dragOffset > 0f) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragOffset >= threshold && !refreshing) {
                    startRefresh()
                } else {
                    cancelDrag()
                }
                return true
            }
        }
        return super.onTouchEvent(ev)
    }

    private fun startRefresh() {
        refreshing = true
        dragOffset = 0f
        indicator.visibility = VISIBLE
        content?.animate()?.translationY(context.dpInt(28).toFloat())?.setDuration(160)?.start()
        onRefresh?.invoke()
    }

    private fun cancelDrag() {
        dragOffset = 0f
        content?.animate()?.translationY(0f)?.setDuration(180)?.withEndAction {
            if (!refreshing) indicator.visibility = GONE
        }?.start()
        if (!refreshing) indicator.visibility = GONE
    }

    private fun canContentScrollUp(): Boolean = content?.canScrollVertically(-1) == true

    override fun onDetachedFromWindow() {
        indicator.stop()
        super.onDetachedFromWindow()
    }
}
