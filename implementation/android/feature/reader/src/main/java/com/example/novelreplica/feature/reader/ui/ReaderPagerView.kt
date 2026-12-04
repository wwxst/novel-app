package com.example.novelreplica.feature.reader.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import com.example.novelreplica.core.util.chapter.TurnDirection
import com.example.novelreplica.feature.reader.model.ReaderPageTurnMode
import com.example.novelreplica.feature.reader.model.ReaderTapZone
import com.example.novelreplica.feature.reader.model.ReaderTapZones
import kotlin.math.abs
import kotlin.math.min

/**
 * 翻页容器（T14 验收 3/4）：5 种模式 + 手势。
 *
 * 模式（存储值/顺序照抄实测 `reader-spec.md §4.4`）：
 * 1 仿真（折角近似）/ 2 覆盖（默认）/ 3 平移 / 4 上下 / 5 无动画。
 *
 * 手势（依据 `reader-interactions.md §2` + 本任务要求）：
 * - 中央单击 → [onTap]（Activity 用它 toggle 菜单）；
 * - 左右边缘单击 → 上一页/下一页（**原版实测左右点击不翻页**，本任务要求实现，见 STATUS 差异项）；
 * - 水平滑动（上下模式为垂直滑动）→ 翻页，阈值 = 位移 > 内容宽 18% 或速度 > 600px/s；
 * - 章边界 → [onBoundaryReached]（Activity 负责加载下一章/提示）。
 *
 * 动画只操作 Bitmap（每页由 Activity 通过 [pageProvider] 预渲染并缓存），不在动画帧里排版。
 *
 * Q2 P1-01 修复：`pageProvider` 必须**非阻塞**返回（命中缓存或 null），
 * 未命中由 Activity 在后台渲染后 `invalidate`；本类对 null 画纸色而不是黑屏。
 */
class ReaderPagerView(context: Context) : View(context) {

    /** 翻页模式（Activity 在设置变化时更新）。 */
    var mode: ReaderPageTurnMode = ReaderPageTurnMode.COVER
        set(value) {
            field = value
            if (value == ReaderPageTurnMode.NONE) cancelAnimation()
            invalidate()
        }

    /** 页 Bitmap 未就绪时铺的纸色（避免黑屏；主题切换由 Activity 更新）。 */
    var placeholderColor: Int = 0xFFFFFFFF.toInt()
        set(value) {
            field = value
            invalidate()
        }

    /** 中央单击（x 像素，便于将来做命中区细分）。 */
    var onTap: ((Float) -> Unit)? = null

    /** 页内翻页完成（Activity 更新页码/进度）。 */
    var onPageChanged: ((Int) -> Unit)? = null

    /** 章边界：需要 Activity 加载上一章/下一章或显示"已到第一页/最后一页"。 */
    var onBoundaryReached: ((TurnDirection) -> Unit)? = null

    private var pageCount: Int = 0
    private var currentPage: Int = 0
    private var pageProvider: ((Int) -> Bitmap?)? = null

    private var animator: ValueAnimator? = null
    private var animProgress: Float = 0f
    private var animDirection: TurnDirection = TurnDirection.NEXT
    private var animTargetPage: Int = -1

    private var dragging: Boolean = false
    private var dragProgress: Float = 0f
    private var dragDirection: TurnDirection = TurnDirection.NEXT

    private var downX: Float = 0f
    private var downY: Float = 0f
    private var velocityTracker: android.view.VelocityTracker? = null
    private val touchSlop: Int = ViewConfiguration.get(context).scaledTouchSlop

    private val foldShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val foldPath = Path()

    val currentPageIndex: Int get() = currentPage

    /** 设置章节分页数据并直接定位到某页（切章/重排后调用）。 */
    fun setPage(pageIndex: Int, pageCount: Int, pageProvider: (Int) -> Bitmap?) {
        cancelAnimation()
        this.pageCount = pageCount
        this.currentPage = pageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        this.pageProvider = pageProvider
        this.dragProgress = 0f
        this.dragging = false
        invalidate()
    }

    /** 主题/重排后重绘（Bitmap 由 Activity 失效并重渲染）。 */
    fun refresh() {
        cancelAnimation()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        cancelAnimation()
        rejectVelocityTracker()
        super.onDetachedFromWindow()
    }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val provider = pageProvider
        val current = provider?.invoke(currentPage)
        if (current == null) {
            // 预渲染未就绪：铺纸色（Q2 P1-01：不允许黑屏/直接 return 留白）。
            canvas.drawColor(placeholderColor)
            return
        }
        val hasAnimation = animator != null
        val progress = if (hasAnimation) animProgress else dragProgress
        val direction = if (hasAnimation) animDirection else dragDirection
        val targetPage = if (hasAnimation) {
            animTargetPage
        } else {
            currentPage + if (direction == TurnDirection.NEXT) 1 else -1
        }
        val target = if (progress > 0f && targetPage in 0 until pageCount) provider?.invoke(targetPage) else null

        if (progress <= 0f || target == null || mode == ReaderPageTurnMode.NONE) {
            canvas.drawBitmap(current, 0f, 0f, null)
            return
        }
        when (mode) {
            ReaderPageTurnMode.COVER -> drawCover(canvas, current, target, progress, direction)
            ReaderPageTurnMode.SLIDE -> drawSlide(canvas, current, target, progress, direction)
            ReaderPageTurnMode.CURL -> drawCurl(canvas, current, target, progress, direction)
            ReaderPageTurnMode.VERTICAL -> drawVertical(canvas, current, target, progress, direction)
            ReaderPageTurnMode.NONE -> canvas.drawBitmap(current, 0f, 0f, null)
        }
    }

    /** 覆盖：新页从翻页方向覆盖旧页，旧页不动（默认模式）。 */
    private fun drawCover(
        canvas: Canvas,
        current: Bitmap,
        target: Bitmap,
        progress: Float,
        direction: TurnDirection
    ) {
        canvas.drawBitmap(current, 0f, 0f, null)
        val dx = if (direction == TurnDirection.NEXT) {
            width * (1f - progress)
        } else {
            -width * (1f - progress)
        }
        canvas.drawBitmap(target, dx, 0f, null)
    }

    /** 平移：两页同速平移（旧页移出、新页移入）。 */
    private fun drawSlide(
        canvas: Canvas,
        current: Bitmap,
        target: Bitmap,
        progress: Float,
        direction: TurnDirection
    ) {
        val sign = if (direction == TurnDirection.NEXT) -1f else 1f
        canvas.drawBitmap(current, sign * width * progress, 0f, null)
        canvas.drawBitmap(target, sign * -width * (1f - progress), 0f, null)
    }

    /**
     * 仿真（简化）：折角近似 —— 目标页按折线裁剪露出，折线处画渐变阴影。
     * 原版为 native 引擎级卷曲，卷曲半径/阴影参数**待 D 组回填**
     * （`reader-engine-design.md §5`），本实现把所有参数集中在 [ReaderAnimConfig]。
     */
    private fun drawCurl(
        canvas: Canvas,
        current: Bitmap,
        target: Bitmap,
        progress: Float,
        direction: TurnDirection
    ) {
        canvas.drawBitmap(current, 0f, 0f, null)
        val foldX = if (direction == TurnDirection.NEXT) {
            width * (1f - progress)
        } else {
            width * progress
        }
        val foldSlant = height * ReaderAnimConfig.CURL_FOLD_SLANT * progress

        foldPath.reset()
        if (direction == TurnDirection.NEXT) {
            foldPath.moveTo(foldX, 0f)
            foldPath.lineTo(width.toFloat(), 0f)
            foldPath.lineTo(width.toFloat(), height.toFloat())
            foldPath.lineTo(foldX + foldSlant, height.toFloat())
        } else {
            foldPath.moveTo(foldX, 0f)
            foldPath.lineTo(0f, 0f)
            foldPath.lineTo(0f, height.toFloat())
            foldPath.lineTo(foldX - foldSlant, height.toFloat())
        }
        foldPath.close()

        canvas.save()
        canvas.clipPath(foldPath)
        canvas.drawBitmap(target, 0f, 0f, null)
        canvas.restore()

        // 折线阴影：宽度 = 内容宽 × 8%，alpha 随进度加深。
        val shadowWidth = (width * ReaderAnimConfig.CURL_SHADOW_WIDTH_RATIO).coerceAtLeast(1f)
        val shadowAlpha = (0x55 * progress).toInt().coerceIn(0, 0x88)
        val gradStart = if (direction == TurnDirection.NEXT) foldX - shadowWidth else foldX
        foldShadowPaint.shader = LinearGradient(
            gradStart,
            0f,
            gradStart + shadowWidth,
            0f,
            0x00000000,
            (shadowAlpha shl 24),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(gradStart, 0f, gradStart + shadowWidth, height.toFloat(), foldShadowPaint)
        foldShadowPaint.shader = null
    }

    /** 上下：垂直方向位移翻页（上下模式底栏隐藏提示属原版，复刻保留底栏）。 */
    private fun drawVertical(
        canvas: Canvas,
        current: Bitmap,
        target: Bitmap,
        progress: Float,
        direction: TurnDirection
    ) {
        val sign = if (direction == TurnDirection.NEXT) -1f else 1f
        canvas.drawBitmap(current, 0f, sign * height * progress, null)
        canvas.drawBitmap(target, 0f, sign * -height * (1f - progress), null)
    }

    // ------------------------------------------------------------------
    // 手势
    // ------------------------------------------------------------------

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (pageCount <= 0) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                downX = event.x
                downY = event.y
                dragging = false
                dragProgress = 0f
                cancelAnimation()
                velocityTracker = android.view.VelocityTracker.obtain().also { it.addMovement(event) }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(event)
                val dx = event.x - downX
                val dy = event.y - downY
                if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    dragging = true
                }
                if (dragging) {
                    updateDrag(dx, dy)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                velocityTracker?.addMovement(event)
                velocityTracker?.computeCurrentVelocity(1000)
                val velocity = if (isVerticalMode()) {
                    velocityTracker?.yVelocity ?: 0f
                } else {
                    velocityTracker?.xVelocity ?: 0f
                }
                if (!dragging) {
                    handleTap(event.x)
                    performClick()
                } else {
                    finishDrag(velocity)
                }
                resetTouch()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                resetTouch()
                snapBack()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun isVerticalMode(): Boolean = mode == ReaderPageTurnMode.VERTICAL

    private fun handleTap(x: Float) {
        val fraction = if (width > 0) x / width else 0.5f
        when (ReaderTapZones.zoneOf(fraction)) {
            ReaderTapZone.PREV_PAGE -> requestTurn(TurnDirection.PREV)
            ReaderTapZone.NEXT_PAGE -> requestTurn(TurnDirection.NEXT)
            ReaderTapZone.TOGGLE_MENU -> onTap?.invoke(x)
        }
    }

    private fun updateDrag(dx: Float, dy: Float) {
        val primary = if (isVerticalMode()) dy else dx
        if (primary == 0f) return
        val direction = if (primary < 0f) TurnDirection.NEXT else TurnDirection.PREV
        val size = if (isVerticalMode()) height else width
        val targetPage = currentPage + if (direction == TurnDirection.NEXT) 1 else -1
        val inRange = targetPage in 0 until pageCount
        val raw = abs(primary) / size.toFloat()
        // 越界时橡皮筋阻尼，避免"看起来能翻却没页"。
        dragProgress = if (inRange) min(1f, raw) else min(0.3f, raw * 0.35f)
        dragDirection = direction
    }

    private fun finishDrag(velocity: Float) {
        val direction = dragDirection
        val targetPage = currentPage + if (direction == TurnDirection.NEXT) 1 else -1
        val signedVelocity = when (direction) {
            TurnDirection.NEXT -> -velocity
            TurnDirection.PREV -> velocity
        }
        val shouldTurn = dragProgress > FLING_POSITION_THRESHOLD || signedVelocity > FLING_VELOCITY_THRESHOLD
        when {
            !shouldTurn -> snapBack()
            targetPage !in 0 until pageCount -> {
                onBoundaryReached?.invoke(direction)
                snapBack()
            }
            mode == ReaderPageTurnMode.NONE -> {
                commitTurn(targetPage)
            }
            else -> animateTurn(direction, targetPage, from = dragProgress)
        }
    }

    private fun requestTurn(direction: TurnDirection) {
        val targetPage = currentPage + if (direction == TurnDirection.NEXT) 1 else -1
        if (targetPage !in 0 until pageCount) {
            onBoundaryReached?.invoke(direction)
            return
        }
        if (mode == ReaderPageTurnMode.NONE) {
            commitTurn(targetPage)
            return
        }
        animateTurn(direction, targetPage, from = 0f)
    }

    private fun animateTurn(direction: TurnDirection, targetPage: Int, from: Float) {
        cancelAnimation()
        animDirection = direction
        animTargetPage = targetPage
        animProgress = from
        val remaining = (1f - from).coerceAtLeast(0.05f)
        val anim = ValueAnimator.ofFloat(from, 1f).apply {
            duration = (mode.durationMs * remaining).toLong().coerceAtLeast(80L)
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                animProgress = it.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (animator !== animation) return
                    animator = null
                    if (animProgress >= 1f) {
                        commitTurn(targetPage)
                    } else {
                        animProgress = 0f
                        invalidate()
                    }
                }
            })
        }
        animator = anim
        anim.start()
    }

    private fun snapBack() {
        cancelAnimation()
        if (dragProgress <= 0f) return
        val anim = ValueAnimator.ofFloat(dragProgress, 0f).apply {
            duration = SNAP_BACK_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                animProgress = it.animatedValue as Float
                dragProgress = animProgress
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (animator !== animation) return
                    animator = null
                    dragProgress = 0f
                    animProgress = 0f
                    invalidate()
                }
            })
        }
        animator = anim
        anim.start()
    }

    private fun commitTurn(targetPage: Int) {
        currentPage = targetPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        animProgress = 0f
        dragProgress = 0f
        dragging = false
        invalidate()
        onPageChanged?.invoke(currentPage)
    }

    private fun cancelAnimation() {
        animator?.cancel()
        animator = null
    }

    private fun resetTouch() {
        dragging = false
        dragProgress = 0f
        rejectVelocityTracker()
    }

    private fun rejectVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    /** 翻页动画参数（D 组实测回填前集中在这里，便于一处替换）。 */
    object ReaderAnimConfig {
        const val COVER_MS: Long = 250L
        const val SLIDE_MS: Long = 300L
        const val CURL_MS: Long = 350L
        const val VERTICAL_MS: Long = 280L

        /** 折角线在屏幕高度方向上的倾斜比例。 */
        const val CURL_FOLD_SLANT: Float = 0.08f

        /** 折线阴影宽度占屏宽比例。 */
        const val CURL_SHADOW_WIDTH_RATIO: Float = 0.08f
    }

    private val ReaderPageTurnMode.durationMs: Long
        get() = when (this) {
            ReaderPageTurnMode.CURL -> ReaderAnimConfig.CURL_MS
            ReaderPageTurnMode.COVER -> ReaderAnimConfig.COVER_MS
            ReaderPageTurnMode.SLIDE -> ReaderAnimConfig.SLIDE_MS
            ReaderPageTurnMode.VERTICAL -> ReaderAnimConfig.VERTICAL_MS
            ReaderPageTurnMode.NONE -> 0L
        }

    companion object {
        /** 左右边缘点击翻页的命中区（屏宽比例；决策与取舍见 [ReaderTapZones]）。 */
        const val EDGE_TAP_FRACTION: Float = ReaderTapZones.EDGE_FRACTION

        /** 滑动翻页位移阈值（内容宽比例；原版实测阈值很短，180ms 滑 750px 即翻页）。 */
        const val FLING_POSITION_THRESHOLD: Float = 0.18f

        /** 滑动翻页速度阈值（px/s）。 */
        const val FLING_VELOCITY_THRESHOLD: Float = 600f

        const val SNAP_BACK_DURATION_MS: Long = 160L
    }
}
