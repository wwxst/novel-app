package com.example.novelreplica.feature.shelf

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.BookshelfItem
import com.example.novelreplica.core.model.ReadingHistory

/**
 * 书架纯逻辑层（无 Android 依赖，可单测）：
 * 网格/头部尺寸常量、多选状态机、批量删除计划、页面三态推导。
 *
 * 证据：
 * - 3 列网格 + 封面 2:3：`pages/04-tab-bookshelf.md §1/§2`、`interaction-matrix.md §2.2`（3 列 GridView）；
 * - 长按多选 header 157→205px：`interaction-matrix.md §2.2` → 59.8dp / 78.1dp，取整 60/78dp；
 * - 橙色对勾 `#FA6725`：同 §2.2「选中=品牌橙实心勾」；
 * - 删除确认文案「确定删除浏览历史吗？」：§2.3 实测（**原版文案缺陷：书架删除却问浏览器历史，保留原样并注释**）。
 */
object ShelfMetrics {

    /** 3 列封面网格（`interaction-matrix.md §2.2`：3 列 GridView）。 */
    const val GRID_COLUMNS: Int = 3

    /**
     * 封面高/宽比 = **1.40**（task-34 / P15 实测）。
     *
     * 原版 053 书架封面列 `x49–332`（284px）、首行封面 y282–680（398px）→ 398/284 = 1.40；
     * 与首页爆款卡（498×697）、完整榜单行（116×163）一致。此前按 2:3（1.5）渲染，
     * 封面高出约 28px，把书名/进度整体推低。
     */
    const val COVER_HEIGHT_RATIO: Float = 1.4f

    /**
     * 常规 header 79dp（task-34 / P15）。
     *
     * 原版 053：状态栏底 63 → 网格顶 271.5px（首行封面 y282 − 网格/卡内边距 10.5），
     * 即 header = 208.5px ≈ 79.4dp。内部标题行 30dp（标题 ink 中心 105.5 → 63+42.5）、
     * chips 行 49dp（chips y162–240）。此前 76dp（40+36）使 chips 行低 14px、
     * 网格整体高 8px。
     */
    const val HEADER_HEIGHT_NORMAL_DP: Int = 79

    /** 标题行高 30dp（原版 053 标题 ink y78–133，中心 105.5）。 */
    const val HEADER_TITLE_ROW_DP: Int = 30

    /** 筛选 chips 行高 49dp（原版 053 chips y162–240 位于 142–271 行内）。 */
    const val HEADER_CHIPS_ROW_DP: Int = 49

    /**
     * 登录条高 50dp（task-38 / P19；原版 014 帧 y≈160–290 = 130px ≈ 49.5dp，
     * `design-spec/original/pages/04-tab-bookshelf.md §2`）。
     */
    const val LOGIN_BAR_HEIGHT_DP: Int = 50

    /** 登录条与上一行间距 10dp（014 帧标题区底 131 → 登录条顶 160 的空隙）。 */
    const val LOGIN_BAR_TOP_GAP_DP: Int = 10

    /** 今日已读胶囊高 24dp（原版 014 实测 `#F0F0F0` 胶囊 y333–396 = 63px）。 */
    const val TODAY_READ_HEIGHT_DP: Int = 24

    /** 今日已读行高 34dp（014 帧 y≈300–390）。 */
    const val TODAY_READ_ROW_DP: Int = 34

    /** 筛选 chip 高 30dp（原版 053 实测 y162–240px = 62–91dp → 29.7dp）。 */
    const val CHIP_HEIGHT_DP: Int = 30

    /** 多选编辑态 header 78dp（实测 205px ÷ 2.625 ≈ 78.1dp）。 */
    const val HEADER_HEIGHT_EDIT_DP: Int = 78

    /** 封面选中对勾直径 24dp。 */
    const val CHECK_SIZE_DP: Int = 24

    /** 编辑态底部操作栏高 44dp（与底部主 Tab 同高，`visual-spec.md §5`）。 */
    const val BOTTOM_BAR_HEIGHT_DP: Int = 44

    /** 页面左右边距 16dp（列表页口径，`visual-spec.md §3`）。 */
    const val PAGE_H_DP: Int = 16

    /** 网格间隙（单侧 4dp，相邻卡间距 8dp）。 */
    const val ITEM_GAP_DP: Int = 4

    /**
     * 网格横向页边距 9dp（task-34 / P15）。
     *
     * 原版 053 三列封面：`x49–332 / 393–676 / 737–1020` → 列 pitch 344px、页边 ≈24px、
     * 列间空隙 61px。取网格 padding 9dp（24px）+ 卡内边距 11dp（29px）：
     * 列宽 (1080−48)/3 = 344px、封面 344−58 = 286px（原版 284px）、左缘 ≈53px（原版 49px）。
     */
    const val GRID_PAGE_H_DP: Int = 9

    /** 网格卡内边距 11dp（见 [GRID_PAGE_H_DP] 推导；封面左右各留 29px）。 */
    const val GRID_ITEM_PADDING_DP: Int = 11
}

/**
 * 书架 header 几何（task-40 / P21，VS-P3-10 / B-08 收口；原版 014 UI 树 + 053 帧实测）。
 *
 * 原版 `ui-014-tab-bookshelf.tree.txt`：
 * - 子 Tab 文本 bbox：书架 `[42,63][136,131]`、历史 `[178,70][262,131]`、
 *   收藏 `[304,70][388,131]`、圈子 `[430,70][514,131]` → 起点 42px(16dp)，
 *   每段文本后固定 **42px(16dp) 间隔**（书架文本 94px 宽，故 42→178 差 136px；
 *   其余 84px 宽，相邻起点差 126px）；文本自身没有内边距。
 * - 右侧图标：搜索 `iv_bookshelf_search [880,79][943,142]`、⋮ `iv_bookshelf_more [964,79][1027,142]`
 *   → 各 **63×63px（24dp）**，两图标间距 21px(8dp)，⋮ 右缘距屏 53px(20.2dp)。
 *
 * 复刻此前：每个 Tab 文本左右各 12dp 内边距（首项文本被推到 x75，pitch 152px），
 * 右侧用「搜索 / 筛选∨」**文字**占位（VS-P3-10 记录的未收敛项）。
 */
object ShelfHeaderSpec {

    /** 子 Tab 文本起点 = 页面左内边距 16dp（原版 x42）。 */
    const val TAB_START_PADDING_DP: Int = 16

    /** 子 Tab 文本间隔 16dp（原版 136→178 / 262→304 / 388→430 均为 42px）。 */
    const val TAB_GAP_DP: Int = 16

    /** 右侧图标边长 24dp（原版 63×63px）。 */
    const val ICON_SIZE_DP: Int = 24

    /** 两枚图标间距 8dp（原版 943→964 = 21px）。 */
    const val ICON_GAP_DP: Int = 8

    /** ⋮ 右缘距屏 20dp（原版 1080−1027 = 53px ≈ 20.2dp）。 */
    const val ICON_RIGHT_MARGIN_DP: Int = 20

    /**
     * 图标下沉 1.5dp（原版 014 实测：子 Tab 文本 ink 中心 y100，搜索/⋮ 图标 ink 中心 y107.5，
     * 图标比文本低 7.5px）。设备实测该行内 `topMargin` 的垂直位移≈margin 本身（非一半），
     * 故取 1.5dp（≈4px）使图标 ink 落在 y84–131 附近。
     */
    const val ICON_TOP_OFFSET_DP: Float = 1.5f

    /** 原版搜索图标左缘 px（014 UI 树）。 */
    const val SEARCH_ICON_LEFT_PX: Int = 880

    /** 原版 ⋮ 左缘 px（014 UI 树）。 */
    const val MORE_ICON_LEFT_PX: Int = 964

    /** 图标描边 1.8dp（原版放大镜 47px 墨迹 ≈ 5px 线宽）。 */
    const val ICON_STROKE_DP: Float = 1.8f

    /** 放大镜墨迹占槽比例（原版 47px / 63px = 0.746）。 */
    const val SEARCH_GLYPH_SIZE_FRACTION: Float = 0.746f

    /** ⋮ 点列中心在槽内的横向比例（原版中心 x1015.5，槽 964–1027 → (1015.5−964)/63 = 0.817）。 */
    const val MORE_DOTS_CENTER_X_FRACTION: Float = 0.817f

    /** ⋮ 单点半径比例（原版直径 10px / 63px = 0.159 → 半径 0.079）。 */
    const val MORE_DOT_RADIUS_FRACTION: Float = 0.079f

    /** ⋮ 点间距比例（原版相邻点中心 19.5px / 63px = 0.310）。 */
    const val MORE_DOT_PITCH_FRACTION: Float = 0.310f

    /** 原版子 Tab 起点 px（014 UI 树）：书架 / 历史 / 收藏 / 圈子。 */
    val TAB_LEFT_PX: List<Int> = listOf(42, 178, 304, 430)

    /** 原版子 Tab 文本宽 px（014 UI 树：书架 94 / 历史 84 / 收藏 84 / 圈子 84）。 */
    val TAB_TEXT_WIDTH_PX: List<Int> = listOf(94, 84, 84, 84)

    /**
     * 由屏宽反推图标左缘（与 [SEARCH_ICON_LEFT_PX] / [MORE_ICON_LEFT_PX] 对照校验）。
     *
     * @param screenWidthPx 屏宽 px（1080）
     * @param iconSizePx 图标边长 px（63）
     * @param gapPx 两图标间距 px（21）
     * @param rightMarginPx 右边距 px（53）
     */
    fun iconLeftPx(screenWidthPx: Int, iconSizePx: Int, gapPx: Int, rightMarginPx: Int): Int =
        screenWidthPx - rightMarginPx - iconSizePx * 2 - gapPx

    /** 下一枚子 Tab 文本起点 px（原版 = 上一项起点 + 文本宽 + 42px 间隔）。 */
    fun nextTabLeftPx(leftPx: Int, textWidthPx: Int, gapPx: Int): Int =
        leftPx + textWidthPx + gapPx
}

/**
 * 书架空态几何（task-40 / P21，VS-P3-11 / B-09；原版 014 实测 + `pages/04-tab-bookshelf.md §2`）。
 *
 * 原版 014（**帧像素**口径，task-43 / P24 复核）：
 * - 空态容器 `empty_layout [0,439][1080,985]`（内容区顶 = 登录条/今日已读之后）；
 * - 文字「书架暂无书籍」ink `y639–673`（14sp `#999`）；
 * - 两枚胶囊按钮：浅灰 `[244,733][511,827]` = **268×95px = 102×36.2dp**，
 *   品牌橙 `[554,733][834,827]` = **281×95px = 107×36.2dp**，间距 **511→554 = 42px(16dp)**，
 *   两枚合计 591px 居中（行左缘 244，即 `(1080 − 591) / 2`）。
 *
 * **口径更正（P23-N-04）**：P21 引用的 UI 树值 `[568,733][836,828]` 把橙按钮记成 268px，
 * 与帧像素 281px 差 14px——树节点 bbox 与实绘背景不一致；本轮以帧像素为准，
 * 复刻橙按钮 567–834(268px) → 554–834(281px)，间距 21dp → 16dp。
 *
 * 复刻此前：空态整块垂直居中 → 文字落在 y1158（原版 639，下移 519px），且只有一个按钮、
 * 高 40dp。本轮按原版把空态锚定到内容区顶（P19 新增登录条/今日已读使其比原版下移，
 * 绝对 y 差如实登记在 BFIX3 §2，不伪造 014 逐像素）。
 */
object ShelfEmptySpec {

    /** 空态列距内容区顶偏移（使文字/按钮贴近原版绝对 y；设备 A02 量取后定值，见 BFIX3 §2）。 */
    const val CONTENT_TOP_OFFSET_DP: Float = 42.5f

    /** 浅灰胶囊按钮宽 102dp（原版帧 268px）。 */
    const val BUTTON_WIDTH_DP: Int = 102

    /** 品牌橙胶囊按钮宽 107dp（原版帧 281px；P23-N-04：树值 268px 与像素差 14px）。 */
    const val ORANGE_BUTTON_WIDTH_DP: Int = 107

    /** 胶囊按钮高 36dp（原版 95px≈36.2dp，两枚同高）。 */
    const val BUTTON_HEIGHT_DP: Int = 36

    /** 两按钮间距 16dp（原版帧 511→554 = 42px≈16dp；P21 的 56px 系 UI 树口径）。 */
    const val BUTTON_GAP_DP: Int = 16

    /** 文字与按钮行间距 20dp（原版 673→733 = 60px；设备 A02 量取后由 23dp 回调）。 */
    const val TEXT_BUTTON_GAP_DP: Float = 20f
}

/** 书架页文案（单点配置；删除确认文案为原版实测原文）。 */
object ShelfStrings {

    const val EMPTY_HINT: String = "书架暂无书籍"
    const val GO_BOOKSTORE: String = "去书城找书"

    /** 空态第二枚按钮（原版 014 实测左按钮「从本机导入」）。 */
    const val IMPORT_LOCAL: String = "从本机导入"

    /**
     * 「从本机导入」点击说明：原版支持 text/plain / epub 文件打开（属范围外 D-10，
     * 未做文件选择/导入），点击给明确边界说明，不伪装成可用导入。
     */
    const val IMPORT_LOCAL_UNIMPLEMENTED: String =
        "文件导入未复刻（原版支持 text/plain、epub；属范围外 D-10）；当前书架数据来自本机 mock 书库。"

    /** 标题行右侧「⋮」溢出菜单标题。 */
    const val MORE_MENU_TITLE: String = "书架更多"

    /** ⋮ 菜单项：进入多选编辑（真实可用）。 */
    const val MORE_MENU_EDIT: String = "编辑（多选）"

    /** ⋮ 菜单项：筛选（展开态原版未采集，与 chips 行「筛选」同一说明）。 */
    const val MORE_MENU_FILTER: String = "筛选"
    const val ERROR_HINT: String = "书架加载失败"
    const val RETRY: String = "重试"
    const val LOADING: String = "加载中…"
    const val TITLE: String = "书架"
    const val SEARCH: String = "搜索"
    const val FILTER: String = "筛选 ∨"
    const val SELECT_ALL: String = "全选"
    const val CANCEL_SELECT_ALL: String = "取消全选"
    const val DONE: String = "完成"
    const val ADD_TO_SHELF: String = "加入书架"
    const val DELETE: String = "删除"
    const val CANCEL: String = "取消"
    const val CONFIRM: String = "确认"
    const val ALREADY_ON_SHELF: String = "所选书籍已在书架"
    const val PICK_FIRST: String = "请先选择书籍"
    const val SUB_TAB_UNIMPLEMENTED: String = "历史/收藏/圈子 子 Tab 未在本次复刻范围"
    const val FILTER_UNIMPLEMENTED: String = "筛选面板展开态未采集，本次不复刻"

    // ---- task-38 / P19：登录条 + 子 Tab（原版 014/053/054 实测） ----

    /** 登录条文案（原版 014 实测原文）。 */
    const val LOGIN_BAR_TEXT: String = "登录即可永久保存书架和浏览历史"

    /** 登录条右侧链接（原版 014 实测品牌橙 16sp「去登录 ›」）。 */
    const val LOGIN_ACTION: String = "去登录"

    /** 登录占位弹窗标题：明确「未复刻」，不假装可登录。 */
    const val LOGIN_DIALOG_TITLE: String = "登录（未复刻）"

    /**
     * 登录占位弹窗正文。
     *
     * 原版登录需服务端账号（范围外 D-05），复刻**没有**任何账号能力；此处把边界写清楚：
     * 本机书架/历史/关注照常可用，登录条只对齐原版未登录态视觉。
     */
    const val LOGIN_DIALOG_MESSAGE: String =
        "本复刻未实现账号体系（原版登录需服务端账号，属范围外 D-05），因此无法真正登录。\n\n" +
            "书架、阅读历史与关注标记都保存在本机，不随账号同步；下方登录条用于对齐原版未登录态视觉。"

    const val LOGIN_DIALOG_CONFIRM: String = "知道了"

    /** 历史子 Tab 空态（本机暂时没有阅读记录）。 */
    const val HISTORY_EMPTY_HINT: String = "暂无浏览记录"

    /** 收藏子 Tab 空态（本机暂时没有关注的书）。 */
    const val FAVORITE_EMPTY_HINT: String = "暂无收藏书籍"

    /** 圈子子 Tab 范围说明（原版社区需服务端数据，范围外 D-03）。 */
    const val CIRCLE_NOTICE: String =
        "「圈子」（书荒广场/社区）未复刻：原版内容来自服务端社区数据，属复刻范围外（D-03）。\n" +
            "本机的书架 / 历史 / 收藏子 Tab 可正常使用。"

    /** 错误态完整文案（与 ACC-010 首页/阅读器口径一致：完整句 + 整宽多行）。 */
    const val ERROR_HINT_FULL: String = "书架加载失败，请点击重试"

    /** mock 故障注入口径说明（仅验收期使用；正常数据源是本地 Room）。 */
    const val MOCK_ERROR_TIP: String = "已进入 mock error 场景（验收故障注入）"

    /**
     * 删除确认框标题。
     *
     * **原版实测文案**（`interaction-matrix.md §2.3` 039/040）：点书架多选「删除」后弹出
     * 「确定删除浏览历史吗？」。语义上应问「删除书籍」，属原版文案缺陷；
     * 复刻按「以实测为准」保留原文，不改写（任务书要求保留并注释）。
     *
     * task-26 / 确认：`issues/ACC-new-003` 记录的这条 P3 是**原版缺陷本身**，不是复刻回归；
     * P8 按任务要求「与原版一致的缺陷文案 + 注释保留」执行，不改成「删除所选书籍」，
     * 相关判断见 `implementation/android/FINAL-FIXES.md` §P3 与 [ShelfDeleteDialog] KDoc。
     */
    const val DELETE_CONFIRM_TITLE: String = "确定删除浏览历史吗？"

    fun selectedCount(count: Int): String = "已选择 $count 个"

    fun progressLabel(rate: Float?): String = when {
        rate == null -> "未读"
        rate <= 0f -> "未读"
        rate >= 0.999f -> "已读完"
        else -> "已读 ${(rate * 100).toInt()}%"
    }
}

/** 书架页面状态（正常/空/错误三态 + 首帧加载）。 */
enum class ShelfPageState {
    LOADING,
    EMPTY,
    CONTENT,
    ERROR
}

/**
 * 书架筛选 chip（task-28 / V-SHELF-03）。
 *
 * 原版 053 实测 chips 行：`全部 / 阅读 / 听书 / 短剧` + 右侧 `筛选 | 编辑`。
 * 复刻书架只有「阅读」域书籍（无听书/短剧内容），因此只提供**真实可用**的过滤语义：
 * - [ALL] / [READING] → 全部书籍（书目均为阅读类）；
 * - [AUDIO] / [DRAMA] → 空（UI 走空态，并显示「该类型暂无书籍」说明，不是假按钮）。
 */
enum class ShelfFilter(val label: String) {
    ALL("全部"),
    READING("阅读"),
    AUDIO("听书"),
    DRAMA("短剧");

    companion object {
        val DISPLAY_ORDER: List<ShelfFilter> = listOf(ALL, READING, AUDIO, DRAMA)
    }
}

/** 筛选策略（纯函数，可 JVM 单测）。 */
object ShelfFilterPolicy {

    fun apply(items: List<BookshelfItem>, filter: ShelfFilter): List<BookshelfItem> = when (filter) {
        ShelfFilter.ALL, ShelfFilter.READING -> items
        // 复刻范围裁剪：无听书/短剧域数据 → 过滤结果为空（由 UI 显示空态而非空白）。
        ShelfFilter.AUDIO, ShelfFilter.DRAMA -> emptyList()
    }

    /** 筛选后为空且书架本身有书时，空态文案需说明原因（避免误认为"书架空了"）。 */
    fun emptyHint(filter: ShelfFilter): String = when (filter) {
        ShelfFilter.ALL, ShelfFilter.READING -> ShelfStrings.EMPTY_HINT
        ShelfFilter.AUDIO -> "「听书」类型暂无书籍（复刻范围裁剪）"
        ShelfFilter.DRAMA -> "「短剧」类型暂无书籍（复刻范围裁剪）"
    }
}

/** 状态推导（纯函数，可单测）：错误优先，其次空数据，最后正常。 */
object ShelfStates {

    fun derive(items: List<BookshelfItem>, loading: Boolean, hasError: Boolean): ShelfPageState = when {
        hasError -> ShelfPageState.ERROR
        loading && items.isEmpty() -> ShelfPageState.LOADING
        items.isEmpty() -> ShelfPageState.EMPTY
        else -> ShelfPageState.CONTENT
    }
}

/**
 * 书架多选编辑状态机（长按进入 / 点击切换 / 全选 / 完成退出）。
 *
 * 对应 `interaction-matrix.md §2.2`：
 * - 长按书卡 → 进入多选，顶部 `全选` / `已选择 1 个` / `完成`；
 * - 点 `全选` → 文案变 `取消全选`、计数变 `已选择 N 个`；
 * - `完成` → 退出多选、恢复常规 header；
 * - `取消` 删除确认框 → 回多选态（状态不被清空）。
 */
class ShelfSelectionState {

    var active: Boolean = false
        private set

    private val selected = LinkedHashSet<String>()

    val selectedIds: List<String> get() = selected.toList()

    val count: Int get() = selected.size

    /** 进入多选态（可带一个初始选中项）。 */
    fun enter(initialId: String? = null) {
        active = true
        selected.clear()
        if (initialId != null) selected += initialId
    }

    /** 退出多选态并清空选择。 */
    fun exit() {
        active = false
        selected.clear()
    }

    /** 点击切换单项（仅编辑态生效）。 */
    fun toggle(bookId: String) {
        if (!active) return
        if (!selected.remove(bookId)) selected += bookId
    }

    /** 全选（仅编辑态生效）。 */
    fun selectAll(ids: List<String>) {
        if (!active) return
        selected.clear()
        selected += ids
    }

    fun clearSelection() {
        selected.clear()
    }

    fun isSelected(bookId: String): Boolean = selected.contains(bookId)

    fun isAllSelected(ids: List<String>): Boolean = ids.isNotEmpty() && selected.containsAll(ids)

    /** 全选按钮文案：全选 ↔ 取消全选（`interaction-matrix.md §8.2` 实测两态）。 */
    fun selectAllLabel(ids: List<String>): String =
        if (isAllSelected(ids)) ShelfStrings.CANCEL_SELECT_ALL else ShelfStrings.SELECT_ALL
}

/** 批量删除计划（先算后写，删除失败不影响其余行）。 */
data class ShelfDeletePlan(
    val removeIds: List<String>,
    val remainingIds: List<String>
) {
    val isEmpty: Boolean get() = removeIds.isEmpty()
}

/** 书架批量操作（纯函数，可单测）。 */
object ShelfBatchOps {

    /** 删除计划：按列表原顺序移除选中项；未选中/未知 id 不产生删除。 */
    fun deletionPlan(selectedIds: List<String>, allIds: List<String>): ShelfDeletePlan {
        val selectedSet = selectedIds.toSet()
        return ShelfDeletePlan(
            removeIds = allIds.filter { it in selectedSet },
            remainingIds = allIds.filterNot { it in selectedSet }
        )
    }

    /**
     * 多选「加入书架」计划：已在书架的书籍无需重复加入，返回真正需要写库的 id。
     * 书架网格里全部书都已在书架 → 返回空（UI 提示「所选书籍已在书架」）。
     */
    fun addPlan(selectedIds: List<String>, shelfIds: List<String>): List<String> {
        val onShelf = shelfIds.toSet()
        return selectedIds.filterNot { it in onShelf }.distinct()
    }
}

/**
 * 书架子 Tab（task-38 / P19，原版 014/053/054 实测）。
 *
 * - 014（未登录空态）：标题行「书架 历史 收藏 圈子」，书架选中；
 * - 053/054（有书/下滚）：**「历史」选中**，内容为浏览历史网格 + chips 行；
 * - 复刻此前 3 个子 Tab 只是 toast「未在本次复刻范围」，不是真实 Tab —— 本轮改为
 *   可切换的真实 Tab：历史=本机 `reading_history`、收藏=本机关注、圈子=范围说明（D-03）。
 */
enum class ShelfTab(val label: String) {
    SHELF("书架"),
    HISTORY("历史"),
    FAVORITE("收藏"),
    CIRCLE("圈子");

    companion object {
        /** 展示顺序（与原版标题行一致）。 */
        val DISPLAY_ORDER: List<ShelfTab> = entries.toList()
    }
}

/** 子 Tab 的可见性/文案策略（纯函数，JVM 单测）。 */
object ShelfTabPolicy {

    /**
     * 登录条与「今日已读」只在**书架**子 Tab 显示。
     *
     * 证据：原版 014（未登录、书架选中）有登录条 + 今日已读；053/054（历史选中、登录态）
     * 两者都没有。复刻没有账号，登录条恒定展示在书架 Tab，用于对齐未登录态视觉；
     * 进入历史/收藏/圈子（本机数据视图）不显示登录条。
     */
    fun showsLoginBar(tab: ShelfTab): Boolean = tab == ShelfTab.SHELF

    fun showsTodayRead(tab: ShelfTab): Boolean = tab == ShelfTab.SHELF

    /**
     * chips 行（全部/阅读/听书/短剧）显示条件：书架 + 历史。
     *
     * 053（历史选中）实测仍有 chips 行；收藏/圈子子 Tab 原版未采集 → 不显示，避免臆造。
     */
    fun showsFilters(tab: ShelfTab): Boolean = tab == ShelfTab.SHELF || tab == ShelfTab.HISTORY

    /** header 高度：标题行 +（可选的）chips 行。 */
    fun headerHeightDp(tab: ShelfTab, editMode: Boolean): Int = when {
        editMode -> ShelfMetrics.HEADER_HEIGHT_EDIT_DP
        showsFilters(tab) -> ShelfMetrics.HEADER_HEIGHT_NORMAL_DP
        else -> ShelfMetrics.HEADER_TITLE_ROW_DP
    }

    /** 「今日已读 N 分钟」文案（原版 014 实测「今日已读0分钟」）。 */
    fun todayReadLabel(minutes: Long): String = "今日已读${minutes.coerceAtLeast(0L)}分钟"

    /** 各子 Tab 的空态文案。 */
    fun emptyHint(tab: ShelfTab, filter: ShelfFilter): String = when (tab) {
        ShelfTab.SHELF -> ShelfFilterPolicy.emptyHint(filter)
        ShelfTab.HISTORY -> ShelfStrings.HISTORY_EMPTY_HINT
        ShelfTab.FAVORITE -> ShelfStrings.FAVORITE_EMPTY_HINT
        ShelfTab.CIRCLE -> ShelfStrings.CIRCLE_NOTICE
    }
}

/**
 * 历史/收藏 → 书架网格项的投影（纯函数，JVM 单测）。
 *
 * 复用 [ShelfGridAdapter]（3 列封面网格，封面为项目自写色块占位）：
 * - 历史项来自 `reading_history`（书名/作者/封面字段冗余），缓存里有 `books` 投影时优先用它
 *   （拿到主色 `colorDominate` 与真实文案）；否则用历史行内容 + 由 bookId 派生的稳定色块；
 * - 收藏项来自本机关注 id 集合 + `books` 缓存投影；缓存缺失时显示「书籍未缓存」占位色块，
 *   不编造书名（把 bookId 后 4 位作为可追溯线索）。
 */
object ShelfTabItems {

    /** 兜底封面色（项目自写色板；原版封面为真实图片，属 C-01 不复制素材口径）。 */
    val FALLBACK_COVER_COLORS: List<String> = listOf(
        "#4E5A63", "#6D5A4A", "#3F5750", "#5B4A5E", "#5E5A3F", "#44506B"
    )

    /** 由 bookId 派生稳定兜底色（同一本书在不同次渲染颜色一致）。 */
    fun fallbackCoverColor(bookId: String): String {
        if (bookId.isEmpty()) return FALLBACK_COVER_COLORS.first()
        val index = (bookId.hashCode().toLong() and 0x7FFFFFFFL).mod(FALLBACK_COVER_COLORS.size.toLong()).toInt()
        return FALLBACK_COVER_COLORS[index]
    }

    /** 历史列表 → 网格项（顺序保持历史倒序）。 */
    fun fromHistory(history: List<ReadingHistory>, cached: Map<String, BookSummary>): List<BookshelfItem> =
        history.map { item ->
            val cachedBook = cached[item.bookId]
            BookshelfItem(
                bookId = item.bookId,
                lastReadTime = item.readTime,
                book = cachedBook ?: BookSummary(
                    bookId = item.bookId,
                    name = item.bookName,
                    author = item.authorName,
                    abstraction = "",
                    category = "",
                    serialCount = 0,
                    isFinish = 0,
                    wordNumber = 0L,
                    score = "",
                    readCount = 0L,
                    coverUrl = item.coverUrl,
                    colorDominate = fallbackCoverColor(item.bookId),
                    lastChapterTitle = "",
                    lastChapterUpdateTime = 0L
                )
            )
        }

    /** 本机关注 → 网格项（顺序 = 关注先后，与 `FollowRepository.followedBookIds()` 一致）。 */
    fun fromFavorites(followedIds: Set<String>, cached: Map<String, BookSummary>): List<BookshelfItem> =
        followedIds.map { id ->
            val cachedBook = cached[id]
            BookshelfItem(
                bookId = id,
                book = cachedBook ?: BookSummary(
                    bookId = id,
                    name = "书籍未缓存（${id.takeLast(4)}）",
                    author = "",
                    abstraction = "",
                    category = "",
                    serialCount = 0,
                    isFinish = 0,
                    wordNumber = 0L,
                    score = "",
                    readCount = 0L,
                    coverUrl = "",
                    colorDominate = fallbackCoverColor(id),
                    lastChapterTitle = "",
                    lastChapterUpdateTime = 0L
                )
            )
        }
}
