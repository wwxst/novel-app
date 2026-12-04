package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary

/**
 * 分类页 mock 分类树（task-23 / VS-P1-06 分类页真实化）。
 *
 * 证据缺口：原版分类页**没有 C 组实测**（`visual-spec.md §9`、`WAVE1-STATUS.md §8-7`），
 * 复刻此前是显式占位页。本轮按"通用分类页"结构实现（推断实现，见 WAVE2-STATUS.md）：
 * 顶部一级分组（男生 / 女生 / 出版）→ 二级分类宫格（名称 + 书数）→ 点入分类书籍列表。
 *
 * **数据全部为项目自写 mock**：分类名用通用题材词，不复制原版页面文案，不接原服务。
 * 分类树是纯 Kotlin 常量 + 纯函数（JVM 单测覆盖映射与兜底逻辑）。
 */
data class CategoryGroup(
    /** 一级分组 id（"male" / "female" / "publish"）。 */
    val id: String,
    /** 一级分组名。 */
    val name: String,
    /** 二级分类。 */
    val categories: List<CategoryItem>
)

/** 二级分类项。 */
data class CategoryItem(
    /** 分类 id（稳定字符串，用于二级页标题与断言）。 */
    val id: String,
    /** 分类名。 */
    val name: String,
    /** mock 书数（展示用；不来自服务端）。 */
    val bookCount: Int,
    /** 匹配书籍用的关键词（命中 category / tags / name 任一即算命中）。 */
    val keywords: List<String>
)

/** 分类页数据源与纯函数。 */
object CategoryCatalog {

    /** 三个一级分组（mock；与底部 tab 无关，仅本页内切换）。 */
    val GROUPS: List<CategoryGroup> = listOf(
        CategoryGroup(
            id = "male",
            name = "男生",
            categories = listOf(
                CategoryItem("xuanhuan", "玄幻", 12480, listOf("玄幻", "东方", "奇幻")),
                CategoryItem("dushi", "都市", 9680, listOf("都市", "现实", "职场")),
                CategoryItem("lishi", "历史", 6420, listOf("历史", "古代", "朝代")),
                CategoryItem("kehuan", "科幻", 4380, listOf("科幻", "未来", "星际")),
                CategoryItem("xianxia", "仙侠", 7210, listOf("仙侠", "修真", "仙门")),
                CategoryItem("youxi", "游戏", 3160, listOf("游戏", "竞技", "网游")),
                CategoryItem("xuanyi", "悬疑", 5820, listOf("悬疑", "寻宝", "推理")),
                CategoryItem("junshi", "军事", 2140, listOf("军事", "战争", "军旅"))
            )
        ),
        CategoryGroup(
            id = "female",
            name = "女生",
            categories = listOf(
                CategoryItem("yanqing", "言情", 15260, listOf("言情", "爱情", "甜")),
                CategoryItem("guyan", "古言", 8740, listOf("古言", "宫廷", "古代")),
                CategoryItem("huanyan", "幻言", 6310, listOf("幻言", "幻想", "都市")),
                CategoryItem("xiaoyuan", "校园", 4920, listOf("校园", "青春", "成长")),
                CategoryItem("nuanwen", "暖文", 3520, listOf("暖文", "治愈", "生活")),
                CategoryItem("chuanyue", "穿越", 9280, listOf("穿越", "重生", "古代")),
                CategoryItem("lingyi", "灵异", 2760, listOf("灵异", "神秘", "怪谈")),
                CategoryItem("dushi-nv", "都女", 4180, listOf("都市", "职场", "女性"))
            )
        ),
        CategoryGroup(
            id = "publish",
            name = "出版",
            categories = listOf(
                CategoryItem("wenxue", "文学", 5620, listOf("文学", "经典", "散文")),
                CategoryItem("sheke", "社科", 3840, listOf("社科", "社会", "历史")),
                CategoryItem("jingguan", "经管", 3120, listOf("经管", "商业", "管理")),
                CategoryItem("jishi", "纪实", 2480, listOf("纪实", "真实", "人物")),
                CategoryItem("shenghuo", "生活", 4210, listOf("生活", "美食", "旅行")),
                CategoryItem("yishu", "艺术", 1860, listOf("艺术", "设计", "绘画"))
            )
        )
    )

    /** 分类总数（用于首页「N分类」入口计数；由 mock 树算出，不从服务端取）。 */
    fun totalCategoryCount(): Int = GROUPS.sumOf { it.categories.size }

    /** 所有二级分类（扁平）。 */
    fun allCategories(): List<CategoryItem> = GROUPS.flatMap { it.categories }

    fun findCategory(id: String): CategoryItem? = allCategories().firstOrNull { it.id == id }

    fun findGroupOf(categoryId: String): CategoryGroup? =
        GROUPS.firstOrNull { group -> group.categories.any { it.id == categoryId } }

    /**
     * 按分类过滤书籍（mock 数据没有真实分类体系，按关键词软匹配）。
     *
     * 匹配顺序：category 命中 > tags 命中 > 书名命中；**没有任何命中时返回全部书籍**，
     * 让"分类页至少可浏览"这一目标在 mock 数据不足时也成立（结果区会标注推断实现）。
     */
    fun filterBooks(books: List<BookSummary>, category: CategoryItem): List<BookSummary> {
        val keywords = category.keywords.ifEmpty { listOf(category.name) }
        val matched = books.filter { book ->
            keywords.any { keyword ->
                book.category.contains(keyword, ignoreCase = true) ||
                    book.tags.any { tag -> tag.contains(keyword, ignoreCase = true) } ||
                    book.name.contains(keyword, ignoreCase = true)
            }
        }
        return if (matched.isNotEmpty()) matched else books
    }

    /** 分类书数展示文案：「1.2万本」/「420本」。 */
    fun bookCountLabel(count: Int): String {
        if (count < 10_000) return "${count}本"
        val wan = count / 10_000.0
        val rounded = Math.round(wan * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) "${rounded.toLong()}万本" else "${rounded}万本"
    }

    /**
     * 分类页展示的书数（task-26 / ACC-new-005：一级宫格与二级列表必须同源）。
     *
     * 复测缺陷：一级宫格用 mock 统计常量（玄幻 12480 → 「1.2万本」），二级页头却写
     * 「1本 · 1.2万本」且列表只有 1 本 —— 两个数字不同源。本轮统一为
     * **实际可列出的 mock 书数**（与 [filterBooks] 结果同源）；书单尚未加载时才回退常量。
     */
    fun visibleCount(books: List<BookSummary>, item: CategoryItem): Int =
        if (books.isEmpty()) item.bookCount else filterBooks(books, item).size
}
