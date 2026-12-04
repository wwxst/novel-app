package com.example.novelreplica.feature.home.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.feature.home.R
import com.example.novelreplica.feature.home.model.NegativeFeedbackReasons
import com.example.novelreplica.feature.home.model.NegativeFeedbackSelection

/**
 * 首页书卡长按 → 负反馈理由层（`interaction-matrix.md §2.1`、`feedback-states.md §3/§4`）。
 *
 * 实测结构：底部弹层（蒙层黑 **60%**），拖动把手 95×11px，标题「选择不喜欢的理由」，
 * **8 个 2 列灰底圆角 chip**（底色 `#F7F7F7`），底部链接「完善兴趣爱好，推荐更准 ›」；
 * 外点关闭。选中态与"提交"行为无实测证据，按多选 + 提交实现并登记差异。
 */
class NegativeFeedbackSheet(context: Context) : Dialog(context, R.style.Theme_Replica_Home_BottomSheet) {

    /** 提交回调（已选理由 code 列表，按 UI 顺序）。 */
    var onSubmitted: ((List<String>) -> Unit)? = null

    private var selection: NegativeFeedbackSelection = NegativeFeedbackSelection.none()
    private val chipViews = mutableListOf<Pair<String, TextView>>()

    private val root: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = context.topRoundedRect(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_SHEET.toFloat())
        setPadding(context.dpInt(16), 0, context.dpInt(16), context.dpInt(24))
    }

    init {
        setCanceledOnTouchOutside(true)
        build()
        setContentView(root)
        window?.apply {
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            setGravity(Gravity.BOTTOM)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(SCRIM_ALPHA)
        }
    }

    private fun build() {
        val context = context
        root.addView(
            View(context).apply {
                background = context.roundRect(UiColors.HANDLE, 2f)
            },
            LinearLayout.LayoutParams(context.dpInt(36), context.dpInt(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = context.dpInt(8)
            }
        )
        root.addView(
            context.textView(NegativeFeedbackReasons.TITLE, 16f, AppSkin.primaryText(), bold = true).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpInt(16) }
        )

        // 8 个理由 → 2 列 × 4 行（实测 2 列布局）。
        NegativeFeedbackReasons.rows().forEach { rowReasons ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            rowReasons.forEachIndexed { index, reason ->
                val chip = TextView(context).apply {
                    text = reason.label
                    setTextSp(14f)
                    setTextColor(UiColors.TEXT_CHIP)
                    gravity = Gravity.CENTER
                    background = context.roundRect(UiColors.CHIP_BG, 8f)
                    isClickable = true
                    setOnClickListener {
                        selection = selection.toggle(reason.code)
                        renderSelection()
                    }
                }
                chipViews += reason.code to chip
                row.addView(chip, LinearLayout.LayoutParams(0, context.dpInt(42), 1f).apply {
                    if (index == 0) marginEnd = context.dpInt(8) else marginStart = context.dpInt(8)
                })
            }
            root.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpInt(8) })
        }

        val link = context.textView(NegativeFeedbackReasons.TUNE_LINK, 12f, AppSkin.secondaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { dismiss() }
        }
        root.addView(link, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpInt(16) })

        // 提交按钮：选中任意理由后可用（选中态/提交行为无实测证据，推断实现）。
        val submit = TextView(context).apply {
            text = "提交"
            setTextSp(16f)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = context.roundRect(Tokens.Colors.BRAND_ORANGE, 22f)
            isClickable = true
            setOnClickListener {
                val payload = selection.payload()
                if (payload.isNotEmpty()) {
                    onSubmitted?.invoke(payload)
                }
                dismiss()
            }
        }
        root.addView(submit, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            context.dpInt(44)
        ).apply { topMargin = context.dpInt(16) })
    }

    private fun renderSelection() {
        chipViews.forEach { (code, chip) ->
            val selected = selection.isSelected(code)
            chip.setTextColor(if (selected) Tokens.Colors.BRAND_ORANGE else UiColors.TEXT_CHIP)
            chip.background = context.roundRect(
                if (selected) Tokens.Colors.BRAND_ORANGE_10 else UiColors.CHIP_BG,
                8f
            )
        }
    }

    /** 供外部/测试读当前选择。 */
    fun selectionSnapshot(): NegativeFeedbackSelection = selection

    companion object {
        /** 蒙层黑 60%（实测：白底 255 → 102）。 */
        const val SCRIM_ALPHA: Float = 0.6f
    }
}
