package com.example.novelreplica.feature.reader.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.ReaderTheme
import com.example.novelreplica.core.ui.tokens.ReaderThemePalette

/**
 * 阅读页顶栏（reader-spec §1）：高 44.2dp、**无背景色**（纸色透出）、
 * 返回箭头 + 书名/章名 14sp 次要色（40% 文字色）。
 *
 * 颜色**不硬编码**（Q2 P1-03 修复）：初始值取默认主题的 `textSecondary`，主题切换走
 * [applyTheme]；启动首屏由 `ReaderActivity.buildContentView()` 末尾 `applyPalette()` 保证。
 *
 * task-23（VS-P3-07）：返回箭头改为 [ReaderIconView] 自绘**细 chevron**（原版
 * `fqreader_img_reader_back` 实测 14×26px，无尾箭），标题起点按原版 x101px 回调。
 */
class ReaderTopBarView(context: Context) : FrameLayout(context) {

    private val backView: ReaderIconView
    private val titleView: TextView
    var onBackClick: (() -> Unit)? = null

    /** 启动态默认色：与默认主题次要文字色一致（不是硬编码灰）。 */
    private val defaultSecondary: Int
        get() = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID).textSecondary

    init {
        setBackgroundColor(0x00000000)
        backView = ReaderIconView(context, ReaderIcon.BACK).apply {
            contentDescription = "返回"
            setTint(defaultSecondary)
            onTap { onBackClick?.invoke() }
        }
        titleView = context.textView("", 14, defaultSecondary).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        addView(
            backView,
            LayoutParams(dp(24), dp(24)).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                marginStart = dp(20)
            }
        )
        addView(
            titleView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                marginStart = dp(40)
                marginEnd = dp(20)
            }
        )
    }

    fun setTitle(title: String) {
        titleView.text = title
    }

    fun applyTheme(palette: ReaderThemePalette) {
        backView.setTint(palette.textSecondary)
        titleView.setTextColor(palette.textSecondary)
    }

    /** 当前标题文字色（Robolectric/验收断言用；也是启动态颜色的唯一可观测出口）。 */
    val titleTextColor: Int get() = titleView.currentTextColor

    /** 当前返回箭头颜色（自绘图标无 currentTextColor，取 tintColor）。 */
    val backTextColor: Int get() = backView.tintColor
}

/**
 * 阅读页底栏（reader-spec §1）：高 37dp、无背景色、页码 14sp 左 24dp 边距，
 * 右侧时间 + 电量图标（实测 14sp 档 / 22.9×11.8dp 电池）。
 */
class ReaderBottomBarView(context: Context) : FrameLayout(context) {

    private val pageView: TextView
    private val timeView: TextView
    private val batteryView: BatteryIndicatorView

    /** 启动态默认色：与默认主题次要文字色一致（不是硬编码灰）。 */
    private val defaultSecondary: Int
        get() = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID).textSecondary

    init {
        setBackgroundColor(0x00000000)
        pageView = context.textView("", 14, defaultSecondary).apply { maxLines = 1 }
        timeView = context.textView("", 14, defaultSecondary).apply { maxLines = 1 }
        batteryView = BatteryIndicatorView(context)

        addView(
            pageView,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                marginStart = dp(24)
            }
        )

        val right = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        right.addView(
            timeView,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        right.addView(
            batteryView,
            LinearLayout.LayoutParams(dp(22.9f), dp(11.8f)).apply { marginStart = dp(10) }
        )
        addView(
            right,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                marginEnd = dp(24)
            }
        )
    }

    fun setPageText(text: String) {
        pageView.text = text
    }

    fun setTimeText(text: String) {
        timeView.text = text
    }

    fun setBatteryPercent(percent: Int) {
        batteryView.setLevel(percent)
    }

    fun applyTheme(palette: ReaderThemePalette) {
        pageView.setTextColor(palette.textSecondary)
        timeView.setTextColor(palette.textSecondary)
        batteryView.setTint(palette.textSecondary)
    }

    /** 当前页码文字色（验收断言用）。 */
    val pageTextColor: Int get() = pageView.currentTextColor

    /** 当前时间文字色（验收断言用）。 */
    val timeTextColor: Int get() = timeView.currentTextColor

    /** 页脚字号（px，14sp × scaledDensity）；验收断言 14sp。 */
    val pageTextSizePx: Float get() = pageView.textSize
}

/** 电量图标（22.9×11.8dp，实测 60×31px）：外框 + 正极触点 + 按电量填充。 */
class BatteryIndicatorView(context: Context) : android.view.View(context) {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f).toFloat()
        // 默认用主题次要色，避免硬编码灰色（Q2 P1-03）。
        color = ReaderTheme.palette(ReaderTheme.DEFAULT_THEME_ID).textSecondary
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bodyRect = RectF()
    private val capRect = RectF()
    private var level: Int = 100

    fun setLevel(percent: Int) {
        level = percent.coerceIn(0, 100)
        invalidate()
    }

    fun setTint(color: Int) {
        strokePaint.color = color
        fillPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val stroke = strokePaint.strokeWidth
        val capWidth = width * 0.12f
        bodyRect.set(stroke / 2f, stroke / 2f, width - capWidth - stroke / 2f, height - stroke / 2f)
        val radius = dp(2f).toFloat()
        canvas.drawRoundRect(bodyRect, radius, radius, strokePaint)
        capRect.set(width - capWidth, height * 0.3f, width.toFloat(), height * 0.7f)
        canvas.drawRoundRect(capRect, radius, radius, fillPaint)
        if (level > 0) {
            val inset = stroke * 2f
            val maxInnerWidth = bodyRect.width() - inset * 2f
            val fillWidth = maxInnerWidth * (level / 100f)
            val inner = RectF(
                bodyRect.left + inset,
                bodyRect.top + inset,
                bodyRect.left + inset + fillWidth,
                bodyRect.bottom - inset
            )
            canvas.drawRoundRect(inner, radius / 2f, radius / 2f, fillPaint)
        }
    }
}
