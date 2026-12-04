package com.example.novelreplica.feature.home.model

import com.example.novelreplica.core.model.BookSummary
import com.example.novelreplica.core.model.RankPage
import com.example.novelreplica.core.model.RankTab

/**
 * 首页四态状态机（`implementation-plan T08-7`、`pages/11-states.md`、`feedback-states.md §5.5`）。
 *
 * 状态语义：
 * - [HomePhase.LOADING]：首次进入 / 重试，内容区显示**四点圆形 loading 动画**（不显示骨架屏）；
 * - [HomePhase.CONTENT]：正常内容（榜单卡 + 爆款 feed）；
 * - [HomePhase.EMPTY]：`MockScenario.EMPTY` 下的空数据（mock 场景可切换，便于演示）；
 * - [HomePhase.ERROR]：失败态，文案「网络出错，请点击重试」，**手动重试**（对齐原版不自动刷新）。
 *
 * 下拉刷新与四态正交：刷新时保留 [HomePhase.CONTENT]，由 [HomeUiState.refreshing] 驱动顶部四点动画。
 */
enum class HomePhase { LOADING, CONTENT, EMPTY, ERROR }

data class HomeUiState(
    val phase: HomePhase = HomePhase.LOADING,
    val refreshing: Boolean = false,
    val errorMessage: String? = null,
    val rankTabs: List<RankTab> = emptyList(),
    val rankPages: List<RankPage> = emptyList(),
    val feed: List<BookSummary> = emptyList(),
    /** 当前榜单 tab 下标（0 = 推荐榜）。 */
    val selectedRankTab: Int = 0,
    /** 当前频道下标（见 [HomeChannelTab]）。 */
    val selectedChannel: Int = 0
) {
    val hasContent: Boolean get() = phase == HomePhase.CONTENT
}

/** 首页动作（ViewModel/Fragment → Reducer）。 */
sealed interface HomeAction {
    /** 首次加载/重试开始。 */
    data object LoadStarted : HomeAction

    /** 下拉刷新开始（保留已有内容）。 */
    data object RefreshStarted : HomeAction

    /** 首屏数据到齐。 */
    data class Loaded(
        val rankTabs: List<RankTab>,
        val rankPages: List<RankPage>,
        val feed: List<BookSummary>
    ) : HomeAction

    /** 切换榜单 tab 后新的榜单页到达（保留 feed）。 */
    data class RankLoaded(val pages: List<RankPage>) : HomeAction

    /** 点击榜单 tab（先清空该卡分页，再异步加载）。 */
    data class RankTabSelected(val index: Int) : HomeAction

    /** 频道切换（不触发网络，页面在本地切换以保留各自滚动位置）。 */
    data class ChannelSelected(val index: Int) : HomeAction

    /** 加载失败。 */
    data class Failed(val message: String) : HomeAction

    /** 手动重试（等价 LoadStarted，语法糖便于 UI 表达）。 */
    data object Retry : HomeAction
}

/**
 * 首页纯函数状态机（无 Android 依赖，单测直接覆盖状态转移）。
 */
object HomeReducer {

    /** 原版错误文案（`MockApi` 的 `ApiError.Network` 同文案）。 */
    const val DEFAULT_ERROR_MESSAGE: String = "网络出错，请点击重试"

    fun reduce(state: HomeUiState, action: HomeAction): HomeUiState = when (action) {
        HomeAction.LoadStarted, HomeAction.Retry -> state.copy(
            phase = HomePhase.LOADING,
            refreshing = false,
            errorMessage = null
        )

        HomeAction.RefreshStarted -> state.copy(refreshing = true, errorMessage = null)

        is HomeAction.Loaded -> {
            val tabCount = action.rankTabs.size
            val selected = if (tabCount == 0) 0 else state.selectedRankTab.coerceIn(0, tabCount - 1)
            val empty = action.feed.isEmpty() && action.rankPages.isEmpty()
            if (empty) {
                state.copy(
                    phase = HomePhase.EMPTY,
                    refreshing = false,
                    errorMessage = null,
                    rankTabs = action.rankTabs,
                    rankPages = emptyList(),
                    feed = emptyList(),
                    selectedRankTab = selected
                )
            } else {
                state.copy(
                    phase = HomePhase.CONTENT,
                    refreshing = false,
                    errorMessage = null,
                    rankTabs = action.rankTabs,
                    rankPages = action.rankPages,
                    feed = action.feed,
                    selectedRankTab = selected
                )
            }
        }

        is HomeAction.RankLoaded -> state.copy(
            rankPages = action.pages,
            refreshing = false,
            // 榜单切换失败不把整页打成错误态（原版只在首屏拉取失败时出错误页）。
            errorMessage = if (action.pages.isEmpty()) state.errorMessage else null
        )

        is HomeAction.RankTabSelected -> {
            val index = if (state.rankTabs.isEmpty()) {
                0
            } else {
                action.index.coerceIn(0, state.rankTabs.size - 1)
            }
            state.copy(selectedRankTab = index, rankPages = emptyList())
        }

        is HomeAction.ChannelSelected -> state.copy(
            selectedChannel = action.index.coerceIn(0, HomeChannelTab.ALL.lastIndex)
        )

        is HomeAction.Failed -> {
            // 已有内容（下拉刷新失败）时保留内容，只停刷新；首屏失败才进入错误态。
            if (state.phase == HomePhase.CONTENT) {
                state.copy(refreshing = false, errorMessage = action.message)
            } else {
                state.copy(
                    phase = HomePhase.ERROR,
                    refreshing = false,
                    errorMessage = action.message.ifBlank { DEFAULT_ERROR_MESSAGE }
                )
            }
        }
    }
}
