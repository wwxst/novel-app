package com.example.novelreplica.feature.detail.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.BookReview
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.CategorySchema
import com.example.novelreplica.core.model.MockReviews
import com.example.novelreplica.core.ui.tokens.Tokens
import com.example.novelreplica.core.ui.tokens.AppSkin
import com.example.novelreplica.feature.detail.model.DetailListenPillSpec
import com.example.novelreplica.feature.detail.model.DetailReviewLayout
import com.example.novelreplica.feature.detail.model.DetailFollow
import com.example.novelreplica.feature.detail.model.DetailFormatters

/**
 * 详情扉页视图（`pages/07-book-detail.md`）：书封大图 / 书名 / 作者 + 关注 / 三项指标（评分·在读·字数）/
 * 简介（标签 + 2 行 + 更多）/ **热门书评区块** / 底部「← 左滑开始阅读」提示。
 *
 * 热门书评（task-23 / VS-P1-01）：原版 028 实测 y≈1190「热门书评 + N人追更」→ 3 条长评
 * （头像/昵称/正文/★5/阅读时长），复刻此前整块缺失。本类补齐该区块，数据来自
 * [MockReviews]（**项目自写的本地 mock，不复制原版 UGC，不接原服务**）。
 *
 * 实测约束：
 * - 整页 **不可滚动**（两次下滑后画面 SHA 不变），因此全部内容用固定高度的纵向布局；
 * - 底色为阅读器默认米黄纸 `#E8E3CE`，书封 **无投影**（R-02）、圆角 6dp；
 * - 唯一进入正文的入口是「左滑」手势（没有"开始阅读"按钮，刻意设计）；
 * - 左滑由 [SwipeToReadLayout] 处理：跟手平移 + 松手 180–350ms 缓出补齐。
 */
class DetailScreenView @JvmOverloads constructor(
    context: Context,
    attrs: android.util.AttributeSet? = null,
    /**
     * 页面纸色。默认 = 原版 028 米黄纸；阅读器封面态（`MODE_COVER`）传入当前阅读主题背景，
     * 使封面页与菜单背景一致（细线图标 + 同色纸面）。传入 null 时行为与改动前完全一致。
     */
    private val paperColor: Int = DetailColors.PAPER
) : FrameLayout(context, attrs) {

    /** 加载失败 → 重试。 */
    var onRetry: (() -> Unit)? = null

    /** 左滑补齐完成 → 进入正文。 */
    var onRead: (() -> Unit)? = null

    /**
     * 空白区域单击（阅读器封面态用来开合阅读菜单）。
     *
     * `BookDetailActivity` 不设置该回调 → 保持原行为（单击无反应）；
     * `ReaderActivity` 的 `MODE_COVER` 设置它，复用正文阅读器同一套菜单。
     */
    var onBlankTap: (() -> Unit)? = null

    /** 「听书」胶囊点击（进入阅读器并以听书模式启动；原版 028 右上入口，VS-P2-05）。 */
    var onListen: (() -> Unit)? = null

    /** 「更多书评」链接点击（原版 028 header 右侧蓝链；复刻无评论列表页 → 明确降级提示）。 */
    var onMoreReviews: (() -> Unit)? = null

    /** 「+ 关注」点击（task-36 / ACC-011：本机关注状态切换，由 Activity 持久化）。 */
    var onFollowClick: (() -> Unit)? = null

    /** 简介行末「更多」点击（task-36 / ACC-011：弹层展示完整简介 + 范围差异说明）。 */
    var onMoreIntro: (() -> Unit)? = null

    private val swipeLayout = SwipeToReadLayout(context)
    private val page = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(paperColor)
        setPadding(0, 0, 0, context.dpPx(16))
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
    }
    private val overlay = FrameLayout(context).apply {
        setBackgroundColor(paperColor)
    }

    /**
     * 右上「听书」胶囊（内容态显示，加载/错误态隐藏）。
     *
     * task-38 / P19（VS-P2-05 / B-07）：按原版 028 帧精确色掩码收敛为固定尺寸
     * 106×70px（40.4×26.7dp）+ 距顶 26.7dp / 距右 24dp；此前 WRAP_CONTENT + 14/5dp
     * 内边距渲染成 142×75px、位置偏上偏右（见 [DetailListenPillSpec]）。
     */
    private val listenPill: TextView = context.label("听书", DetailListenPillSpec.TEXT_SP, DetailColors.INK, maxLines = 1).apply {
        gravity = Gravity.CENTER
        background = context.roundRectBg(DetailColors.LISTEN_PILL_BG, DetailListenPillSpec.radiusDp())
        isClickable = true
        setOnClickListener { onListen?.invoke() }
        visibility = GONE
    }

    private val reviewViews = ArrayList<ReviewViews>()

    /** header 右侧「N人追更」暖白胶囊（task-31 / P12；原版 028 实测橙字胶囊）。 */
    private val reviewHeaderPill: TextView = context.label("", 12f, DetailReviewLayout.HEADER_PILL_TEXT, maxLines = 1).apply {
        gravity = Gravity.CENTER
        background = context.roundRectBg(DetailReviewLayout.HEADER_PILL_BG, 11f)
        setPadding(context.dpPx(8), context.dpPx(3), context.dpPx(8), context.dpPx(3))
    }

    /** header 最右「更多书评」蓝链（真实可点；无页面时由 Activity 给明确提示）。 */
    private val reviewMoreLink: TextView =
        context.label(DetailReviewLayout.MORE_LINK_LABEL, 13f, DetailReviewLayout.MORE_LINK_COLOR, maxLines = 1).apply {
            gravity = Gravity.CENTER
            isClickable = true
            setOnClickListener { onMoreReviews?.invoke() }
        }

    private val cover = DetailCoverView(context)
    private val titleText: TextView
    private val authorText: TextView
    private val followView: TextView
    private val moreView: TextView
    private val tagsRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val introText: TextView
    private val metrics = mutableListOf<MetricViews>()

    init {
        setBackgroundColor(paperColor)
        swipeLayout.setContent(page)
        swipeLayout.onRead = { onRead?.invoke() }
        swipeLayout.onTap = { onBlankTap?.invoke() }
        addView(swipeLayout, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        // ---- 书封（task-28 / V-DETAIL-04：原版 028 实测 364×484px = 138.7×184.4dp，3:4）----
        // 复刻此前 139×208dp（2:3），封面高出一截且整页版式下移；改为 3:4 并按原版 y=174px
        // （66.7dp）落位，下方各区块随之回到原版节奏。
        val coverWrap = FrameLayout(context)
        coverWrap.addView(
            cover,
            LayoutParams(
                context.dpPx(DetailCoverView.COVER_WIDTH_DP),
                context.dpPx(DetailCoverView.COVER_HEIGHT_DP),
                Gravity.CENTER
            )
        )
        page.addView(coverWrap, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            context.dpPx(DetailCoverView.COVER_HEIGHT_DP)
        ).apply { topMargin = context.dpPx(COVER_TOP_MARGIN_DP) })

        // ---- 书名（居中，最多 2 行，约 22sp Bold）----
        titleText = context.label("", 22f, AppSkin.primaryText(), bold = true, maxLines = 2).apply {
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.1f)
        }
        page.addView(titleText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            // 原版 028：书封底 657px → 书名顶 ≈700px（间距 ≈16dp）。
            topMargin = context.dpPx(16)
            leftMargin = context.dpPx(55)
            rightMargin = context.dpPx(55)
        })

        // ---- 作者行（头像 20dp + 作者名 + 「+ 关注」胶囊 42×22dp）----
        val authorRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL or Gravity.CENTER_HORIZONTAL
        }
        val avatar = android.view.View(context).apply {
            background = context.roundRectBg(0xFFB9B29A.toInt(), 100f)
        }
        authorRow.addView(avatar, LinearLayout.LayoutParams(context.dpPx(20), context.dpPx(20)))
        authorText = context.label("", 14f, AppSkin.primaryText(), maxLines = 1)
        authorRow.addView(authorText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = context.dpPx(6) })
        // task-36 / ACC-011：旧实现该胶囊无点击监听（静默假按钮）。现在点击切换本机关注态，
        // 文案由 setFollowing() 更新（"+ 关注" ↔ "已关注"），由 BookDetailActivity 写 FollowRepository。
        followView = context.label(DetailFollow.LABEL_FOLLOW, 12f, AppSkin.primaryText(), maxLines = 1).apply {
            gravity = Gravity.CENTER
            background = context.roundRectBg(DetailColors.PILL_BG, 11f)
            setPadding(context.dpPx(12), context.dpPx(4), context.dpPx(12), context.dpPx(4))
            isClickable = true
            setOnClickListener { onFollowClick?.invoke() }
        }
        authorRow.addView(followView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = context.dpPx(12) })
        page.addView(authorRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(10) })

        // ---- 三项指标（等分三栏）----
        val metricsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(context.dpPx(16), 0, context.dpPx(16), 0)
        }
        metrics.add(buildMetric(metricsRow, DetailFormatters.SCORE_UNIT, "人点评 ›", "score"))
        metrics.add(buildMetric(metricsRow, DetailFormatters.READERS_UNIT, "正在阅读", "readers"))
        metrics.add(buildMetric(metricsRow, "", "共0章", "words"))
        page.addView(metricsRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(22) })

        // ---- 简介：标题 + 标签 + 正文 2 行 + 更多 ----
        val introBlock = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dpPx(20), 0, context.dpPx(20), 0)
        }
        val introHeader = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        introHeader.addView(
            context.label("简介", 16f, AppSkin.primaryText(), bold = true, maxLines = 1),
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        val tagsScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
        }
        tagsScroll.addView(tagsRow, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ))
        introHeader.addView(tagsScroll, LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        ).apply { marginStart = context.dpPx(8) })
        introBlock.addView(introHeader, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        introText = context.label("", 14f, DetailColors.INK, maxLines = 2).apply {
            setLineSpacing(context.dpPx(4f), 1f)
        }
        introBlock.addView(introText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(8) })
        // task-36 / ACC-011 #2：旧实现「更多」无点击监听（无展开/无跳转）。现在点击打开
        // IntroMoreSheet（完整简介 + 范围差异说明），由 Activity 注入 onMoreIntro。
        moreView = context.label("更多", 14f, DetailColors.BLUE_LINK, maxLines = 1).apply {
            gravity = Gravity.END
            isClickable = true
            setOnClickListener { onMoreIntro?.invoke() }
        }
        introBlock.addView(moreView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(4) })
        page.addView(introBlock, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(20) })

        // ---- 热门书评（task-23 / VS-P1-01 区块；task-31 / P12 修版式：去卡片 + header 胶囊/蓝链）----
        val reviewBlock = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dpPx(20), 0, context.dpPx(20), 0)
        }
        val reviewHeader = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        reviewHeader.addView(
            context.label("热门书评", 16f, DetailColors.INK, bold = true, maxLines = 1)
        )
        reviewHeader.addView(reviewHeaderPill, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = context.dpPx(8) })
        reviewHeader.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        reviewHeader.addView(reviewMoreLink)
        reviewBlock.addView(reviewHeader, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        repeat(MockReviews.DEFAULT_COUNT) {
            val views = buildReviewRow()
            reviewViews += views
            reviewBlock.addView(views.row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpPx(DetailReviewLayout.ROW_GAP_DP) })
        }
        page.addView(reviewBlock, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(10) })

        // ---- 底部提示「← 左滑开始阅读」（浅色描边胶囊，唯一进入正文入口）----
        // task-28 / V-DETAIL-04：封面从 2:3 收到 3:4 后内容整体上移，这里用权重占位把提示
        // 重新钉到屏底（原版 028 实测 y2269–2357px，距底 16dp），不再随内容长短浮动。
        page.addView(View(context), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
        val hintWrap = FrameLayout(context)
        val hint = context.label("← 左滑开始阅读", 14f, DetailColors.INK_SECONDARY, maxLines = 1).apply {
            gravity = Gravity.CENTER
            background = context.strokePillBg(DetailColors.PILL_STROKE, 1f, 17f)
            setPadding(context.dpPx(18), context.dpPx(8), context.dpPx(18), context.dpPx(8))
        }
        hintWrap.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        page.addView(hintWrap, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(8) })

        // ---- 右上「听书」胶囊（原版 028 右上，VS-P2-05；内容态显示）----
        // task-38 / P19：固定 106×70px（40.4×26.7dp），距顶 26.7dp、距右 24dp（028 帧实测）。
        addView(
            listenPill,
            LayoutParams(
                context.dpPx(DetailListenPillSpec.WIDTH_DP).toInt(),
                context.dpPx(DetailListenPillSpec.HEIGHT_DP).toInt()
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = context.dpPx(DetailListenPillSpec.TOP_MARGIN_DP).toInt()
                marginEnd = context.dpPx(DetailListenPillSpec.END_MARGIN_DP).toInt()
            }
        )

        showLoading()
    }

    // ------------------------------------------------------------------
    // 状态
    // ------------------------------------------------------------------

    /** 加载态：四点动画（无骨架屏，`feedback-states.md §5.5`）。 */
    fun showLoading() {
        swipeLayout.swipeEnabled = false
        listenPill.visibility = GONE
        overlay.visibility = VISIBLE
        overlay.removeAllViews()
        overlay.addView(
            DetailLoadingDots(context),
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        )
    }

    /** 错误态：文案「网络出错，请点击重试」+ 品牌橙胶囊，**手动重试**。 */
    fun showError(message: String) {
        swipeLayout.swipeEnabled = false
        listenPill.visibility = GONE
        overlay.visibility = VISIBLE
        overlay.removeAllViews()
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            addView(context.label(message.ifBlank { "网络出错，请点击重试" }, 14f, AppSkin.secondaryText(), maxLines = 2).apply {
                gravity = Gravity.CENTER
            })
            val retry = context.label("重试", 16f, 0xFFFFFFFF.toInt(), maxLines = 1).apply {
                gravity = Gravity.CENTER
                background = context.roundRectBg(Tokens.Colors.BRAND_ORANGE, 17f)
                setPadding(context.dpPx(24), context.dpPx(8), context.dpPx(24), context.dpPx(8))
                isClickable = true
                setOnClickListener { onRetry?.invoke() }
            }
            addView(retry, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpPx(16) })
        }
        overlay.addView(
            column,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        )
    }

    /** 内容态：绑定书籍详情（数据来自 `BookRepository.getBookDetail`）。 */
    fun render(detail: BookDetail) {
        val book: BookSummary = detail.book
        overlay.visibility = GONE
        overlay.removeAllViews()
        swipeLayout.swipeEnabled = true
        listenPill.visibility = VISIBLE

        cover.render(book)
        titleText.text = book.name
        authorText.text = book.author

        bindTags(detail.categorySchema, book)
        introText.text = book.abstraction

        metrics.getOrNull(0)?.let { metric ->
            metric.value.text = DetailFormatters.scoreValue(book.score)
            metric.unit.text = DetailFormatters.SCORE_UNIT
            metric.label.text = DetailFormatters.reviewsLabel(book.readCount)
        }
        metrics.getOrNull(1)?.let { metric ->
            metric.value.text = DetailFormatters.readersValue(book.readCount)
            metric.unit.text = DetailFormatters.READERS_UNIT
            metric.label.text = "正在阅读"
        }
        metrics.getOrNull(2)?.let { metric ->
            metric.value.text = DetailFormatters.wordsValue(book.wordNumber)
            metric.unit.text = DetailFormatters.wordsUnit(book.wordNumber)
            metric.label.text = DetailFormatters.chapterLabel(detail.catalogSummary.totalChapters)
        }
        bindReviews(MockReviews.forBook(book.bookId))
        reviewHeaderPill.text = DetailReviewLayout.headerPillLabel(MockReviews.followersLabel(book.bookId))
    }

    /**
     * 更新「关注」胶囊文案（task-36 / ACC-011）。
     *
     * `following=true` → 「已关注」；否则「+ 关注」。状态由 Activity 从 `FollowRepository`
     * 读出后传入，UI 不自行持久化（便于 JVM 测试与重启恢复）。
     */
    fun setFollowing(following: Boolean) {
        followView.text = DetailFollow.label(following)
        followView.contentDescription = followView.text
    }

    /** 当前「关注」胶囊文案（设备/回归断言用）。 */
    fun followLabel(): String = followView.text?.toString().orEmpty()

    /** 热门书评：每条行的头像色/星级/时长/正文（版式见 [DetailReviewLayout]）。 */    private fun bindReviews(reviews: List<BookReview>) {
        reviewViews.forEachIndexed { index, views ->
            val review = reviews.getOrNull(index)
            if (review == null) {
                views.row.visibility = GONE
                return@forEachIndexed
            }
            views.row.visibility = VISIBLE
            views.avatar.text = review.avatarText
            views.avatar.background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(review.avatarColor)
            }
            views.stars.text = MockReviews.starsLabel(review.stars)
            views.duration.text = MockReviews.readDurationLabel(review.readMinutes)
            views.content.text = review.content
        }
    }

    /**
     * 单条书评行（原版 028 版式）：**纸面平铺、无卡片底色**；左 20dp 圆头像 + 右侧正文
     * （2 行 14sp）+ 星标/时长行（深灰星 + 灰时长）。
     *
     * 正文限 2 行：详情页实测**单屏不可滚动**，补书评后必须保证底部「← 左滑开始阅读」仍在屏内
     * （原版该按钮贴底 2269–2357）。3 行长评会把按钮挤出屏幕，故按单屏约束截断为 2 行。
     */
    private fun buildReviewRow(): ReviewViews {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            // 原版 028 评论行直接落在纸面上，没有暖白圆角卡片（P12 去掉旧卡片底）。
            setPadding(0, 0, 0, 0)
        }
        val avatar = context.label("", 11f, 0xFFFFFFFF.toInt(), maxLines = 1).apply {
            gravity = Gravity.CENTER
        }
        row.addView(avatar, LinearLayout.LayoutParams(
            context.dpPx(DetailReviewLayout.AVATAR_SIZE_DP),
            context.dpPx(DetailReviewLayout.AVATAR_SIZE_DP)
        ))
        val column = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val content = context.label("", DetailReviewLayout.CONTENT_SP, DetailColors.REVIEW_INK, maxLines = 2).apply {
            setLineSpacing(0f, DetailReviewLayout.CONTENT_LINE_SPACING)
        }
        column.addView(content, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        val metaRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val stars = context.label("", DetailReviewLayout.META_SP, DetailReviewLayout.STAR_COLOR, maxLines = 1)
        metaRow.addView(stars)
        val duration = context.label("", DetailReviewLayout.META_SP, DetailReviewLayout.META_COLOR, maxLines = 1)
        metaRow.addView(duration, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = context.dpPx(8) })
        column.addView(metaRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(DetailReviewLayout.META_GAP_DP) })
        row.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = context.dpPx(DetailReviewLayout.AVATAR_GAP_DP)
        })
        return ReviewViews(row, avatar, stars, duration, content)
    }

    private fun bindTags(schema: List<CategorySchema>, book: BookSummary) {
        tagsRow.removeAllViews()
        val names = if (schema.isNotEmpty()) schema.map { it.name } else book.tags
        names.take(4).forEachIndexed { index, name ->
            val tag = context.label(name, 12f, DetailColors.INK, maxLines = 1).apply {
                gravity = Gravity.CENTER
                background = context.roundRectBg(DetailColors.TAG_BG, 4f)
                setPadding(context.dpPx(6), context.dpPx(2), context.dpPx(6), context.dpPx(2))
            }
            tagsRow.addView(tag, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { if (index > 0) marginStart = context.dpPx(6) })
        }
    }

    /** 单栏指标：数值 24sp Bold + 单位 12sp + 说明 12sp `#999`。 */
    private fun buildMetric(
        row: LinearLayout,
        unit: String,
        label: String,
        tag: String
    ): MetricViews {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        val valueRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val value = context.label("--", 24f, DetailColors.INK, bold = true, maxLines = 1)
        val unitText = context.label(unit, 12f, DetailColors.INK, maxLines = 1)
        valueRow.addView(value, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        valueRow.addView(unitText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = context.dpPx(2) })
        column.addView(valueRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        val labelText = context.label(label, 12f, AppSkin.secondaryText(), maxLines = 1)
        column.addView(labelText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = context.dpPx(4) })
        column.tag = tag
        row.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        return MetricViews(value, unitText, labelText)
    }

    /** 指标三件套（render 时分别赋值）。 */
    private data class MetricViews(
        val value: TextView,
        val unit: TextView,
        val label: TextView
    )

    /** 单条书评行的可变部件（render 时分别赋值）。 */
    private data class ReviewViews(
        val row: LinearLayout,
        val avatar: TextView,
        val stars: TextView,
        val duration: TextView,
        val content: TextView
    )

    companion object {
        /** 书封距屏顶 66.7dp（原版 028 实测封面 y174px；@420dpi ÷2.625）。 */
        const val COVER_TOP_MARGIN_DP: Int = 67
    }
}
