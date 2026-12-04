package com.example.novelreplica.feature.detail.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.feature.detail.R
import com.example.novelreplica.feature.detail.model.DetailIntroSheetCopy

/**
 * 详情扉页「简介 · 更多」弹层（task-36 / ACC-011 #2）。
 *
 * 缺陷现场：简介行末「更多」蓝字点击**无展开/无跳转**（静默假按钮）。
 *
 * 实现口径（不做假的"未实现"按钮）：
 * 1. 弹层真实展示**完整简介正文**（本地 mock 文案，来自 `BookDetail.book.abstraction`）与
 *    分类标签，内容可滚动；
 * 2. 底部明确登记范围差异：原版「更多」为展开完整简介、独立的简介全文页未采集，
 *    复刻未单列该页面 —— 用户点进来的每一处都有真实内容或明确说明。
 */
class IntroMoreSheet(
    context: Context,
    private val detail: BookDetail
) : Dialog(context, R.style.Theme_Replica_Detail_BottomSheet) {

    private val book = detail.book

    init {
        setCanceledOnTouchOutside(true)
        setContentView(build())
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

    private fun build(): View {
        val context = context
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = context.roundRectBg(DetailColors.PAPER, 16f)
            setPadding(context.dpPx(20), 0, context.dpPx(20), context.dpPx(24))
        }
        root.addView(
            View(context).apply { background = context.roundRectBg(DetailColors.PILL_STROKE, 2f) },
            LinearLayout.LayoutParams(context.dpPx(36), context.dpPx(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = context.dpPx(8)
            }
        )
        root.addView(
            context.label(DetailIntroSheetCopy.TITLE, 16f, DetailColors.INK, bold = true, maxLines = 1).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpPx(14) }
        )

        val body = context.label(book.abstraction.ifBlank { DetailIntroSheetCopy.EMPTY_BODY }, 14f, DetailColors.INK, maxLines = 40).apply {
            setLineSpacing(context.dpPx(5f), 1f)
        }
        val scroll = ScrollView(context).apply {
            isFillViewport = false
            addView(body, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(12) })

        val tags = detail.categorySchema.joinToString(" · ") { it.name }
            .ifBlank { book.tags.joinToString(" · ") }
        if (tags.isNotBlank()) {
            root.addView(
                context.label("分类：$tags", 12f, DetailColors.INK_SECONDARY, maxLines = 2),
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = context.dpPx(12) }
            )
        }

        // 范围差异登记（不是假按钮）：原版「更多」展开完整简介；简介全文独立页未复刻。
        root.addView(
            context.label(DetailIntroSheetCopy.FOOTER_NOTE, 12f, DetailColors.INK_SECONDARY, maxLines = 3),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpPx(16) }
        )

        val close = context.label(DetailIntroSheetCopy.CLOSE, 16f, 0xFFFFFFFF.toInt(), maxLines = 1).apply {
            gravity = Gravity.CENTER
            background = context.roundRectBg(Tokens.Colors.BRAND_ORANGE, 22f)
            isClickable = true
            setOnClickListener { dismiss() }
        }
        root.addView(close, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            context.dpPx(44)
        ).apply { topMargin = context.dpPx(16) })
        return root
    }

    /** 供设备/单测读取的当前简介正文（避免用截图文字猜测）。 */
    val introBody: String get() = book.abstraction

    companion object {
        /** 蒙层黑 60%（与首页负反馈层同值）。 */
        const val SCRIM_ALPHA: Float = 0.6f
    }
}
