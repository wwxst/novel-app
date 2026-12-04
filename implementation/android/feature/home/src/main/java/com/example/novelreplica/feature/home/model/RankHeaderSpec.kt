package com.example.novelreplica.feature.home.model

import kotlin.math.abs

/**
 * 完整榜单页顶部装饰规格（task-28 / V-RANK-01/02）。
 *
 * 原版 031（1080×2400 @420dpi）顶部 y0–410px（=156dp）实测：
 * - **横向多段渐变**：左粉白 → 中淡蓝白 → 右淡蓝（y=20 行采样：
 *   `(10,20)=#FFF9F9`、`(200,20)=#FEFCFD`、`(540,20)=#F0F9FE`、
 *   `(880,20)=#E7F3FF`、`(1070,20)=#DAEDF6`）；
 * - **暖桃色光晕/弧带**：右上区域 `(880,200)=#F5D5AD`（与淡蓝底叠加）；
 * - **桂冠**：标题「推荐榜」左右各一支金色桂枝（`#C9A063` 系），
 *   标题 ink bbox x395–684 / y231–297，桂冠紧贴标题两侧；
 * - **副标题**：「根据阅读热度排行」ink y324–353、x418–662；
 * - 顶部装饰在 y410（156dp）处收到白底，与分类 Tab 行拼接。
 *
 * 本对象只保存**纯数据/纯函数**（可 JVM 单测），绘制在
 * `feature/home/ui/RankHeaderDecorView`。数值均来自 031 截图实测，不复制原版素材。
 */
object RankHeaderSpec {

    /** 顶部标题区高度 156dp（原版 031 实测 y0–410px）。 */
    const val HEIGHT_DP: Int = 156

    /** 大标题字号 32sp（`visual-spec.md §2`）。 */
    const val TITLE_SP: Float = 32f

    /** 副标题字号 14sp。 */
    const val SUBTITLE_SP: Float = 14f

    /** 标题文字色 `#592D00`（`token_rank_title_ink`）。 */
    const val TITLE_INK: Int = 0xFF592D00.toInt()

    /**
     * 横向渐变停靠色（原版 031 y=20 行实测采样，从左到右 5 段）。
     * 用于 `LinearGradient` 的 colors 数组（positions 等距）。
     */
    val HORIZONTAL_STOPS: IntArray = intArrayOf(
        0xFFFFF9F9.toInt(), // (10,20)
        0xFFFEFCFD.toInt(), // (200,20)
        0xFFF0F9FE.toInt(), // (540,20)
        0xFFE7F3FF.toInt(), // (880,20)
        0xFFDAEDF6.toInt()  // (1070,20)
    )

    /** 暖桃色光晕（原版 031 `(880,200)=#F5D5AD`）。 */
    const val PEACH_GLOW: Int = 0xFFF5D5AD.toInt()

    /** 桂冠金色（原版 031 桂冠采样偏 `#C9A063`，与 `token_brand_gold #D7A461` 同系）。 */
    const val LAUREL_GOLD: Int = 0xFFC9A063.toInt()

    /** 每支桂冠的叶片数（左右各一半，原版目测 6 片/支）。 */
    const val LAUREL_LEAVES_PER_BRANCH: Int = 6

    /** 左桂冠中心 x 比例（原版 031 桂冠约在 x≈366px / 1080）。 */
    const val LAUREL_CENTER_X_FRACTION: Float = 0.339f

    /** 桂冠中心 y 比例（原版 031 桂冠约在 y≈246px / 410）。 */
    const val LAUREL_CENTER_Y_FRACTION: Float = 0.60f

    /** 白色弧线数量（原版顶部两条大弧：左侧白弧 + 右侧淡蓝弧）。 */
    const val WAVE_COUNT: Int = 2

    /** 左桂冠中心 x（px）。 */
    fun leftLaurelCenterX(widthPx: Int): Float = widthPx * LAUREL_CENTER_X_FRACTION

    /** 右桂冠中心 x（px，镜像对称）。 */
    fun rightLaurelCenterX(widthPx: Int): Float = widthPx * (1f - LAUREL_CENTER_X_FRACTION)

    /** 桂冠中心 y（px）。 */
    fun laurelCenterY(heightPx: Int): Float = heightPx * LAUREL_CENTER_Y_FRACTION

    /** 标题是否已按原版实测尺寸落位（防回归：3:4 头部 156dp + 32sp）。 */
    fun matchesMeasuredHeader(heightDp: Int, titleSp: Float): Boolean =
        heightDp == HEIGHT_DP && abs(titleSp - TITLE_SP) < 0.01f
}
