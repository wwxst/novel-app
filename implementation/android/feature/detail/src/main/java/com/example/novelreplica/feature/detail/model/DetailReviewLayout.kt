package com.example.novelreplica.feature.detail.model

/**
 * 详情扉页「热门书评」版式规格（纯 Kotlin，JVM 单测覆盖）。
 *
 * 证据（原版 **028-detail-top** 像素实测，1080×2400@420dpi）：
 * - 区块 header：「热门书评」16sp Bold + 右侧**暖白胶囊 `#FAF2DE` 橙字**的「N人追更到最新章并热议」
 *   + 最右**蓝色「更多书评」**链接；复刻此前只有标题+灰字「N人追更」；
 * - 每条评论是**纸面平铺行**（无卡片底色）：20dp 圆形头像在左，正文 2 行（14sp），
 *   下方一行**深灰星标 + 灰色「阅读35小时后点评」**（原版星标 `#544E3E`，不是金色）；
 *   复刻此前用暖白**圆角卡片**包裹，整块区域 changed_gt8 62.67% → 去掉卡片可收敛约 17pp。
 */
object DetailReviewLayout {

    /** 头像直径 20dp（原版 ≈52px @420dpi）。 */
    const val AVATAR_SIZE_DP: Int = 20

    /** 头像与正文间距 8dp。 */
    const val AVATAR_GAP_DP: Int = 8

    /** 正文 14sp（原版行距 ≈64px）。 */
    const val CONTENT_SP: Float = 14f

    /** 正文行高倍数 1.55（原版两行 64px pitch）。 */
    const val CONTENT_LINE_SPACING: Float = 1.55f

    /** 星标/时长行 12sp、距正文 4dp。 */
    const val META_SP: Float = 12f
    const val META_GAP_DP: Int = 4

    /** 评论行间距 14dp（原版行与行之间留白，无卡片）。 */
    const val ROW_GAP_DP: Int = 14

    /** 星标色：原版 028 实测深灰 `#544E3E`（非金色）。 */
    val STAR_COLOR: Int = 0xFF544E3E.toInt()

    /** 阅读时长文字（原版灰 `#938E7C`）。 */
    val META_COLOR: Int = 0xFF938E7C.toInt()

    /** header 追更胶囊底（暖白）。 */
    val HEADER_PILL_BG: Int = 0xFFFAF2DE.toInt()

    /** header 追更胶囊文字（品牌橙）。 */
    val HEADER_PILL_TEXT: Int = 0xFFFA6725.toInt()

    /** header 蓝色链接（`更多书评`）。 */
    val MORE_LINK_COLOR: Int = 0xFF1367C8.toInt()

    /** 「更多书评」链接文案（原版 028 header 右侧实测）。 */
    const val MORE_LINK_LABEL: String = "更多书评"

    /** header 追更胶囊文案（mock：人数沿用 [com.example.novelreplica.core.model.MockReviews]）。 */
    fun headerPillLabel(followersLabel: String): String = followersLabel

    /** 评论行是否有卡片底色：原版无（平铺在纸面上）。 */
    fun usesCardBackground(): Boolean = false
}
