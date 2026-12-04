package com.example.novelreplica.feature.detail.model

/**
 * 详情扉页「简介 · 更多」弹层文案（task-36 / ACC-011 #2）。
 *
 * 依据：`design-spec/original/pages/07-book-detail.md` §1-6「简介：标签行 + 简介 2 行 + 更多蓝字」；
 * §8「『更多』展开完整简介（未采集展开态）」→ 原版行为是展开而非跳转，展开态视觉无证据，
 * 复刻用底部弹层承载完整简介，并在弹层内**显式登记**「简介全文独立页未复刻」的范围差异。
 */
object DetailIntroSheetCopy {

    /** 弹层标题（原版无实测标题；用页面内的区块名「简介」，不臆造品牌文案）。 */
    const val TITLE: String = "简介"

    /** 简介为空时的兜底文案。 */
    const val EMPTY_BODY: String = "本书暂无简介。"

    /** 范围差异登记：说明为什么这里是弹层而不是独立页。 */
    const val FOOTER_NOTE: String =
        "原版「更多」为就地展开完整简介；独立的简介全文页未采集、未复刻（范围外页面）。" +
            "此处展示本地 mock 简介全文。"

    /** 关闭按钮文案。 */
    const val CLOSE: String = "收起"
}
