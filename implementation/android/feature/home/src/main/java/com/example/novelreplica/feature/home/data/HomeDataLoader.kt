package com.example.novelreplica.feature.home.data

import com.example.novelreplica.core.data.api.BookRepository
import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab
import com.example.novelreplica.core.net.api.ListKind

/** 首页首屏数据（榜单 tab + 当前榜单分页 + 爆款 feed）。 */
data class HomeLoadResult(
    val rankTabs: List<RankTab>,
    val rankPages: List<RankPage>,
    val feed: List<BookSummary>
)

/**
 * 首页数据装载器（唯一数据入口，便于替换/单测）。
 *
 * 使用已冻结的 `:core:data` 接口 [BookRepository]；**不直接 new Room DAO / MockApi**。
 * 真实数据来自 `:core:net` 的 `AssetMockApi`（场景 normal/empty/error/slow 由 `AppSettingsStore` 切换）。
 */
class HomeDataLoader(private val bookRepository: BookRepository) {

    /** 首屏：榜单 tab + 第一个榜单分页 + 推荐 feed。 */
    suspend fun loadHome(): HomeLoadResult {
        val tabs = bookRepository.getRankTabs()
        val pages = tabs.firstOrNull()?.let { bookRepository.getRank(it.tabId).pages } ?: emptyList()
        val feed = bookRepository.getBookList(ListKind.RECOMMEND)
        return HomeLoadResult(rankTabs = tabs, rankPages = pages, feed = feed)
    }

    /** 切换榜单 tab：只拉该榜单分页。 */
    suspend fun loadRank(tabId: String): List<RankPage> = bookRepository.getRank(tabId).pages
}
