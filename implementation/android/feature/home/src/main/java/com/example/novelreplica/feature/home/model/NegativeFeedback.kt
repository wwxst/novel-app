package com.example.novelreplica.feature.home.model

/**
 * 首页书卡长按 → 负反馈理由层（`interaction-matrix.md §2.1`、`feedback-states.md §4`）。
 *
 * 实测：底部弹层标题「选择不喜欢的理由」，**8 个 2 列灰底圆角 chip**，蒙层黑 60%；
 * 外点 (540,400) 关闭，Activity 不变（弹层是独立窗口）。
 *
 * 选中态与提交后的服务端行为**无实测证据**（`feedback-states.md §6`），
 * 这里按「多选 + 提交」实现，选中 chip 用品牌橙 10% 底（视觉推断），选择逻辑由单测覆盖。
 */
data class NegativeReason(
    /** 内部反馈码（无服务端，仅本地记录/演示用）。 */
    val code: String,
    /** 实测文案（原样复刻，共 8 个）。 */
    val label: String
)

object NegativeFeedbackReasons {

    /** 8 个理由（顺序照实测：`interaction-matrix.md §2.1`）。 */
    val ALL: List<NegativeReason> = listOf(
        NegativeReason("blacklist_content", "拉黑该内容"),
        NegativeReason("blacklist_author", "拉黑该作者"),
        NegativeReason("dislike_category", "不喜欢这个分类"),
        NegativeReason("already_read", "已经看过了"),
        NegativeReason("too_short", "字数太短"),
        NegativeReason("too_many_recommend", "这类书推荐太多"),
        NegativeReason("poor_quality", "内容套路质量差"),
        NegativeReason("suspected_ai", "疑似AI水文")
    )

    const val TITLE: String = "选择不喜欢的理由"

    /** 底部辅助链接（实测存在于弹层，但不属于 8 个理由）。 */
    const val TUNE_LINK: String = "完善兴趣爱好，推荐更准 ›"

    fun byCode(code: String): NegativeReason? = ALL.firstOrNull { it.code == code }

    /** 2 列布局的行拆分（8 个理由 → 4 行）。 */
    fun rows(): List<List<NegativeReason>> = ALL.chunked(2)
}

/**
 * 负反馈选择状态（纯 Kotlin，便于单测）。
 */
data class NegativeFeedbackSelection(
    val selectedCodes: Set<String> = emptySet()
) {
    /** 点击 chip：已选则取消，未选则加入。 */
    fun toggle(code: String): NegativeFeedbackSelection {
        if (NegativeFeedbackReasons.byCode(code) == null) return this
        return copy(
            selectedCodes = if (code in selectedCodes) selectedCodes - code else selectedCodes + code
        )
    }

    fun isSelected(code: String): Boolean = code in selectedCodes

    /** 至少选 1 条才可提交。 */
    val canSubmit: Boolean get() = selectedCodes.isNotEmpty()

    /** 提交载荷：按 UI 定义顺序输出已选 code（避免顺序抖动）。 */
    fun payload(): List<String> =
        NegativeFeedbackReasons.ALL.map { it.code }.filter { it in selectedCodes }

    /** 便于展示/日志：已选文案。 */
    fun selectedLabels(): List<String> =
        NegativeFeedbackReasons.ALL.filter { it.code in selectedCodes }.map { it.label }

    companion object {
        fun none(): NegativeFeedbackSelection = NegativeFeedbackSelection()
    }
}
