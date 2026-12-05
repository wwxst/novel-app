package com.example.novel.feature.detail.model

/**
 * 详情扉页「+ 关注」的纯逻辑。
 *
 * 缺陷现场（#1）：扉页「+ 关注」点击无任何变化。
 * 本实现口径：设计稿关注需要登录，
 * 账号体系属范围外（` D-05`），因此实现为**本机关注标记**
 * （`FollowRepository`，`book_follow.xml` 持久化）+ 文案切换，不冒充账号级关注。
 */
object DetailFollow {

    /** 未关注文案（设计稿量取 028：`+ 关注`，41.9×22.1dp 胶囊）。 */
    const val LABEL_FOLLOW: String = "+ 关注"

    /** 已关注文案（本机状态切换后的可见结果）。 */
    const val LABEL_FOLLOWING: String = "已关注"

    /** 关注成功提示（明确「本机状态」，不声称账号已关注）。 */
    const val TOAST_FOLLOWED: String = "已关注（本机状态已保存）"

    /** 取消关注提示。 */
    const val TOAST_UNFOLLOWED: String = "已取消关注"

    /** 当前状态对应的按钮文案。 */
    fun label(following: Boolean): String = if (following) LABEL_FOLLOWING else LABEL_FOLLOW

    /** 点击后的目标状态（纯函数：关注 ↔ 取消）。 */
    fun toggle(following: Boolean): Boolean = !following

    /** 点击后的提示文案。 */
    fun toast(following: Boolean): String = if (following) TOAST_FOLLOWED else TOAST_UNFOLLOWED
}
