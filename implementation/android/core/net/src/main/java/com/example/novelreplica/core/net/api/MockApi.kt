package com.example.novelreplica.core.net.api

import com.example.novelreplica.core.model.BookDetail
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.RankList
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.model.SearchResult

/**
 * 复刻的模拟后端契约（`architecture/data-schema.md §6.4`）。
 *
 * 运行时**不接任何原版域名/接口、不发真实 HTTP**：只读 `assets/mock/`。
 * 需要验证失败/超时路径时在 JVM 单测里替换 [MockAssetSource] 或切换 [MockScenario]。
 */
interface MockApi {
    /** 列表投影（书架 / 首页推荐 / 搜索结果共用）。 */
    suspend fun getBookList(kind: ListKind): List<BookSummary>

    suspend fun getBookDetail(bookId: String): BookDetail

    suspend fun getCatalog(bookId: String): Catalog

    suspend fun getChapter(bookId: String, chapterId: String): ChapterContent

    suspend fun getRankTabs(): List<RankTab>

    /** 返回单个榜单；[RankList] 是 §6.4 `List<RankPage>` 的类型化封装（含 page_size）。 */
    suspend fun getRank(tabId: String): RankList

    suspend fun search(keyword: String): SearchResult

    suspend fun getHotWords(): List<String>
}

/** 列表投影类型。 */
enum class ListKind {
    /** 书城首页推荐 feed。 */
    RECOMMEND,

    /** 书架（本地书架 → mock 投影）。 */
    SHELF,

    /** 搜索结果列表。 */
    SEARCH_RESULT
}

/**
 * mock 场景开关（键 `key_mock_scenario`，`data-schema.md §4.3`）：
 * normal / empty / error / slow。
 */
enum class MockScenario {
    NORMAL,
    EMPTY,
    ERROR,
    SLOW;

    companion object {
        /** 从 SP 字符串解析；未知值回退 normal（debug 开关不应导致崩溃）。 */
        fun fromKey(key: String?): MockScenario = when (key?.trim()?.lowercase()) {
            "empty" -> EMPTY
            "error" -> ERROR
            "slow" -> SLOW
            else -> NORMAL
        }
    }
}

/** 错误分类。 */
sealed class ApiError(open val message: String) {
    /** 网络失败/模拟失败（对应原版文案"网络出错，请点击重试"）。 */
    data class Network(override val message: String = "网络出错，请点击重试") : ApiError(message)

    /** 资源不存在（书/章/mock 文件缺失）。 */
    data class NotFound(override val message: String) : ApiError(message)

    /** JSON 解析失败（mock 数据损坏）。 */
    data class Parse(override val message: String) : ApiError(message)
}

/** mock 层统一异常（携带 [ApiError]）。 */
class ApiException(val error: ApiError) : RuntimeException(error.message)

/** 可组合的结果包装（不强制，仅提供失败路径的显式表达）。 */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

/** 把可能抛 [ApiException] 的调用折叠成 [ApiResult]。 */
suspend fun <T> safeMockCall(block: suspend () -> T): ApiResult<T> =
    try {
        ApiResult.Success(block())
    } catch (e: ApiException) {
        ApiResult.Failure(e.error)
    }
