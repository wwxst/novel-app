package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette
import com.example.novelreplica.core.ui.tokens.Tokens

/**
 * 阅读器非稳态覆盖层（reader-spec v2 §9）：
 * - loading：居中转圈 + "加载中"（进入/切章/取章时显示）；
 * - error：**手动重试**（对齐 `enableRefreshWhenNetworkBetter=false`：网络恢复不自动刷新），
 *   左上返回按钮 24dp（marginTop 11dp / marginStart 20dp），文案「网络出错，请点击重试」；
 * - 边界提示：「已到第一页」/「已到最后一页」（14sp，带两侧装饰线）。
 *
 * 加载/错误/提示均为覆盖式，不销毁正文布局（关闭后同排版参数无需重新分页）。
 *
 * D-01 根因（P14 修复）：本层 init `visibility=GONE`，而 `showBoundaryTip()` 旧实现只把
 * `tipView` 置 VISIBLE，从不恢复**父层**可见性；`View.GONE` 的父层会连带隐藏全部子 View，
 * 于是所有「边界 / 降级 / 操作反馈」提示（首末页、听书无引擎、加书架、护眼…）在设备上
 * 全部静默。现约定：**任何提示显示前先把本层置 VISIBLE**，提示淡出/被新状态顶替后由
 * [syncParentVisibility] 决定何时把本层收回 GONE（loading/error 仍在显示时不得收起）。
 */
class ReaderStatusOverlay(context: Context) : FrameLayout(context) {

    var onRetry: (() -> Unit)? = null
    var onBackClick: (() -> Unit)? = null

    private var palette: ReaderThemePalette = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID)

    private val loadingView: LinearLayout
    private val loadingLabel: TextView
    private val errorView: FrameLayout
    private val errorLabel: TextView
    private val retryButton: TextView
    private val errorBack: TextView
    private val tipView: TextView

    /** 提示自动淡出的定时器（主线程；不依赖 View attach 状态，便于 Robolectric 断言）。 */
    private val handler = Handler(Looper.getMainLooper())

    init {
        visibility = View.GONE
        setBackgroundColor(0x00000000)

        // ===== loading =====
        loadingLabel = context.textView("加载中", 14, palette.textSecondary)
        loadingView = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(
                ProgressBar(context),
                LinearLayout.LayoutParams(dp(32), dp(32)).apply { gravity = Gravity.CENTER_HORIZONTAL }
            )
            addView(loadingLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(10)
            })
            visibility = View.GONE
        }
        addView(loadingView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER })

        // ===== error =====
        errorView = FrameLayout(context).apply { visibility = View.GONE }
        errorBack = context.textView("←", 20, palette.textSecondary).apply {
            gravity = Gravity.CENTER
            onTap { onBackClick?.invoke() }
        }
        errorView.addView(
            errorBack,
            LayoutParams(dp(44), dp(44)).apply {
                gravity = Gravity.START or Gravity.TOP
                marginStart = dp(9)
                topMargin = dp(11)
            }
        )
        val errorColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            // ACC-010 修复：整宽容器 + 左右安全边距，文字不再依赖 wrap_content 测量
            // （旧实现在设备上把「网络出错，请点击重试」裁成「网络出错，请」）。
            setPadding(dp(ERROR_SIDE_PADDING_DP), 0, dp(ERROR_SIDE_PADDING_DP), 0)
        }
        errorLabel = context.textView("网络出错，请点击重试", 14, palette.textSecondary).apply {
            gravity = Gravity.CENTER
            maxLines = ERROR_MAX_LINES
            ellipsize = TextUtils.TruncateAt.END
        }
        // ACC-010（深色主题对比度）：重试按钮统一品牌橙底 + 白字，7 档主题都可读；
        // 旧实现用 palette.text 压在 controlBackground（夜间=浅豆沙）上，对比度极低。
        retryButton = context.textView("重试", 16, RETRY_TEXT_COLOR).apply {
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(8), dp(24), dp(8))
            background = context.roundedDrawable(Tokens.Colors.BRAND_ORANGE, 17)
            onTap { onRetry?.invoke() }
        }
        errorColumn.addView(
            errorLabel,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        errorColumn.addView(
            retryButton,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = dp(16)
            }
        )
        errorView.addView(
            errorColumn,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER }
        )
        addView(errorView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // ===== 首/末页提示 =====
        tipView = context.textView("", 14, palette.text).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = context.roundedDrawable(palette.controlBackground, 18)
            alpha = 0f
            visibility = View.GONE
        }
        addView(tipView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER })
    }

    fun applyTheme(newPalette: ReaderThemePalette) {
        palette = newPalette
        loadingLabel.setTextColor(newPalette.textSecondary)
        errorLabel.setTextColor(newPalette.textSecondary)
        errorBack.setTextColor(newPalette.textSecondary)
        // 重试按钮保持品牌橙底白字（ACC-010：夜间主题下不再用浅底浅字）。
        retryButton.setTextColor(RETRY_TEXT_COLOR)
        retryButton.background = context.roundedDrawable(Tokens.Colors.BRAND_ORANGE, 17)
        tipView.setTextColor(newPalette.text)
        tipView.background = context.roundedDrawable(newPalette.controlBackground, 18)
    }

    fun showLoading() {
        dismissTipNow()
        loadingView.visibility = View.VISIBLE
        errorView.visibility = View.GONE
        visibility = View.VISIBLE
    }

    fun showError(message: String = "网络出错，请点击重试") {
        dismissTipNow()
        loadingView.visibility = View.GONE
        errorLabel.text = message
        errorView.visibility = View.VISIBLE
        visibility = View.VISIBLE
    }

    fun hide() {
        loadingView.visibility = View.GONE
        errorView.visibility = View.GONE
        // 只收起 loading/error；若提示正在淡出，交给它自己的结束回调决定父层可见性。
        syncParentVisibility()
    }

    val isShowingLoading: Boolean get() = visibility == View.VISIBLE && loadingView.visibility == View.VISIBLE

    val isShowingError: Boolean get() = visibility == View.VISIBLE && errorView.visibility == View.VISIBLE

    /** 提示层（边界/降级/操作反馈）是否真实可见（D-01 回归断言用）。 */
    val isShowingTip: Boolean get() = visibility == View.VISIBLE && tipView.visibility == View.VISIBLE

    /** 当前提示文案（D-01 回归断言用）。 */
    val tipText: String get() = tipView.text?.toString().orEmpty()

    /** 错误态当前文案（ACC-010 回归断言用）。 */
    val errorText: String get() = errorLabel.text?.toString().orEmpty()

    /** 错误文案最大行数（ACC-010：≥2 行才可能完整显示 10 字文案）。 */
    val errorMaxLines: Int get() = errorLabel.maxLines

    /** 错误态左右安全边距 px（task-40 / P21：与首页错误态同口径 32dp 断言用）。 */
    val errorSidePaddingPx: Int
        get() = (errorView.getChildAt(1) as? LinearLayout)?.paddingStart ?: 0

    /** 重试按钮字号（sp，task-40 / P21：与首页 16sp 一致断言用）。 */
    val retryTextSizeSp: Float
        get() = retryButton.textSize / resources.displayMetrics.scaledDensity

    /** 重试按钮文字色（ACC-010 深色主题对比度断言用）。 */
    val retryTextColor: Int get() = retryButton.currentTextColor

    /**
     * 首/末页、降级、操作反馈等短提示：淡入 → 停留 1.4s → 淡出。
     *
     * 修复点（D-01）：先恢复父层 VISIBLE（否则 GONE 的父层会吞掉提示），并在淡出结束后
     * 按 [syncParentVisibility] 收回父层——loading/error 仍在显示时不收起。
     */
    fun showBoundaryTip(message: String) {
        dismissTipNow()
        tipView.text = message
        tipView.visibility = View.VISIBLE
        tipView.alpha = if (tipView.isAttachedToWindow) 0f else 1f
        visibility = View.VISIBLE
        if (tipView.isAttachedToWindow) {
            tipView.animate().alpha(1f).setDuration(FADE_IN_MS).start()
        }
        // 用 postDelayed 而非依赖淡入动画的 endAction 计时：动画被打断时提示仍能按时消失。
        handler.postDelayed(autoHideTip, FADE_IN_MS + TIP_DURATION_MS)
    }

    /** 立即隐藏提示（被 loading/error/hide 顶替时用），并取消待执行的淡出。 */
    private fun dismissTipNow() {
        handler.removeCallbacks(autoHideTip)
        tipView.animate().cancel()
        tipView.visibility = View.GONE
        tipView.alpha = 0f
    }

    private val autoHideTip = Runnable { fadeOutTip() }

    private fun fadeOutTip() {
        tipView.animate().cancel()
        if (!tipView.isAttachedToWindow) {
            // 未 attach（单测/极端时序）无动画帧可跑：直接收起，避免留下不可见的 VISIBLE 子层。
            tipView.visibility = View.GONE
            tipView.alpha = 0f
            syncParentVisibility()
            return
        }
        tipView.animate().alpha(0f).setDuration(FADE_OUT_MS).withEndAction {
            tipView.visibility = View.GONE
            tipView.alpha = 0f
            syncParentVisibility()
        }.start()
    }

    /** 父层可见性 = 任一子状态可见；全不可见时收回 GONE（不遮挡正文/不吞触摸）。 */
    private fun syncParentVisibility() {
        val anyChildVisible = loadingView.visibility == View.VISIBLE ||
            errorView.visibility == View.VISIBLE ||
            tipView.visibility == View.VISIBLE
        visibility = if (anyChildVisible) View.VISIBLE else View.GONE
    }

    companion object {
        const val TIP_DURATION_MS: Long = 1_400L
        const val FADE_IN_MS: Long = 120L
        const val FADE_OUT_MS: Long = 200L

        /** 错误文案最大行数（ACC-010：10 字文案 1 行足够，留 3 行给长降级文案/大字号）。 */
        const val ERROR_MAX_LINES: Int = 3

        /** 错误文案左右安全边距（dp/侧）。与首页错误态同口径（`HomeStateViews.MESSAGE_SIDE_PADDING_DP=32`）：411 − 2×32 = 347dp 可用宽，14sp 可容 ~24 汉字。 */
        const val ERROR_SIDE_PADDING_DP: Int = 32

        /** 重试按钮文字色：白（压在品牌橙 #FA6725 上，对比度 ≥3.2:1）。 */
        const val RETRY_TEXT_COLOR: Int = 0xFFFFFFFF.toInt()
    }
}
