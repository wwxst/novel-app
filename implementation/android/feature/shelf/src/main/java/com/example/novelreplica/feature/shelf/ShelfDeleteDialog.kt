package com.example.novelreplica.feature.shelf

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin

/**
 * 书架多选「删除」二次确认框（`interaction-matrix.md §2.3`，截图 040）。
 *
 * - 标题 = [ShelfStrings.DELETE_CONFIRM_TITLE]（原版实测「确定删除浏览历史吗？」，原版缺陷，保留）；
 * - 按钮 `取消` / `确认`（确认 = 品牌橙 `#FA6725`）；
 * - 蒙层 **黑 50%**（实测白 255→127，`interaction-matrix.md §9.3`）→ `setDimAmount(0.5f)`；
 * - 取消只关闭弹框、回到多选态（状态由 Fragment 持有，不清空）。
 */
internal class ShelfDeleteDialog(
    context: Context,
    private val onConfirm: () -> Unit
) : Dialog(context) {

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(24, 24, 24, 12)
            background = context.rounded(AppSkin.cardBackground(), Tokens.Dimens.RADIUS_CARD)
        }
        card.addView(
            context.textView(ShelfStrings.DELETE_CONFIRM_TITLE, 16, AppSkin.primaryText(), bold = true).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        )
        val buttons = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val cancel = context.textView(ShelfStrings.CANCEL, 16, AppSkin.secondaryText()).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { dismiss() }
        }
        val confirm = context.textView(ShelfStrings.CONFIRM, 16, Tokens.Colors.BRAND_ORANGE, bold = true).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener {
                dismiss()
                onConfirm()
            }
        }
        val buttonHeight = LinearLayout.LayoutParams(0, context.dp(44), 1f)
        buttons.addView(cancel, buttonHeight)
        buttons.addView(confirm, LinearLayout.LayoutParams(0, context.dp(44), 1f))
        card.addView(
            buttons,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = context.dp(20)
            }
        )
        setContentView(card)
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            // 50% 黑蒙层（实测值），不用默认 32% 以免与原版不一致。
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.5f)
        }
    }

    override fun show() {
        super.show()
        window?.setLayout(context.dp(300), ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}
