package com.example.novelreplica.feature.home.ui

import android.content.Context
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 首页四态视图（加载 / 空 / 错误）。
 *
 * 依据 `pages/11-states.md §3`：空态视觉语言 = 灰字 14sp `#949494/#999` + 品牌橙胶囊按钮；
 * 加载态 = 四点圆形动画（无文案、无骨架屏）；错误态文案「网络出错，请点击重试」，**手动重试**。
 */
object HomeStateViews {

    /** 加载态：内容区中央四点动画（`feedback-states.md §5.5`）。 */
    fun loading(context: Context): View = FrameLayout(context).apply {
        setBackgroundColor(AppSkin.pageBackground())
        addView(
            FourDotLoadingView(context),
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
    }

    /** 错误态：灰字 + 品牌橙胶囊「重试」（手动重试，不自动刷新）。 */
    fun error(context: Context, message: String, onRetry: () -> Unit): View =
        stateView(context, message.ifBlank { "网络出错，请点击重试" }, "重试", onRetry)

    /** 空态：灰字 + 品牌橙胶囊「重新加载」。 */
    fun empty(context: Context, message: String = "暂无推荐内容", onRetry: () -> Unit): View =
        stateView(context, message, "重新加载", onRetry)

    /**
     * 状态文案最多行数。错误文案「网络出错，请点击重试」14sp 常规只需 1 行；
     * 放宽到 3 行是为了 1.3x 全局字号 / 更长的降级文案也能完整显示（ACC-010）。
     */
    private const val MESSAGE_MAX_LINES: Int = 3

    /**
     * 状态文案横向安全边距（dp/侧）。整宽容器 + 左右 32dp 内边距后，可用宽度
     * 411 − 64 = 347dp，14sp 下可容纳 24 个汉字，远大于错误文案的 10 个字。
     */
    private const val MESSAGE_SIDE_PADDING_DP: Int = 32

    private fun stateView(
        context: Context,
        message: String,
        buttonText: String,
        onAction: () -> Unit
    ): View = FrameLayout(context).apply {
        setBackgroundColor(AppSkin.pageBackground())
        // ACC-010 修复：旧实现用 WRAP_CONTENT 的 TextView 承载错误文案，设备实测被裁成
        // 「网络出」（`276-acceptance-mock-error-home`）。改为**整宽容器 + 整宽文字**：
        // 文字宽度由父容器决定（337dp 可用宽），不再依赖 wrap_content 测量结果。
        setPadding(context.dpInt(MESSAGE_SIDE_PADDING_DP), 0, context.dpInt(MESSAGE_SIDE_PADDING_DP), 0)
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(
                context.textView(message, 14f, AppSkin.secondaryText(), maxLines = MESSAGE_MAX_LINES).apply {
                    gravity = Gravity.CENTER
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            val button = TextView(context).apply {
                text = buttonText
                setTextSp(16f)
                setTextColor(0xFFFFFFFF.toInt())
                gravity = Gravity.CENTER
                background = context.roundRect(Tokens.Colors.BRAND_ORANGE, 17f)
                setPadding(context.dpInt(24), context.dpInt(8), context.dpInt(24), context.dpInt(8))
                setOnClickListener { onAction() }
            }
            addView(button, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpInt(16) })
        }
        addView(
            column,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
    }

    /** 生成 14sp 灰字（空态/错误态共用的文字规格）。 */
    fun hintText(context: Context, text: String): TextView =
        TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(AppSkin.secondaryText())
            includeFontPadding = false
        }
}
