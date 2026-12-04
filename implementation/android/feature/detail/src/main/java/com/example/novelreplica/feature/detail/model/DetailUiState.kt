package com.example.novelreplica.feature.detail.model

import com.example.novelreplica.core.model.BookDetail

/**
 * 详情扉页状态机（T12 / `pages/07-book-detail.md`）。
 *
 * 扉页数据来自 `:core:data` 的 `BookRepository.getBookDetail(bookId)`；
 * 该页整屏无可滚动内容（实测两次下滑画面 SHA 不变），只有三态：加载 / 内容 / 错误（手动重试）。
 */
enum class DetailPhase { LOADING, CONTENT, ERROR }

data class DetailUiState(
    val phase: DetailPhase = DetailPhase.LOADING,
    val detail: BookDetail? = null,
    val errorMessage: String? = null
)

sealed interface DetailAction {
    data object LoadStarted : DetailAction

    data class Loaded(val detail: BookDetail) : DetailAction

    data class Failed(val message: String) : DetailAction

    data object Retry : DetailAction
}

object DetailReducer {

    /** 原版错误文案（同 `:core:net` 的 `ApiError.Network`）。 */
    const val DEFAULT_ERROR_MESSAGE: String = "网络出错，请点击重试"

    fun reduce(state: DetailUiState, action: DetailAction): DetailUiState = when (action) {
        DetailAction.LoadStarted, DetailAction.Retry -> state.copy(
            phase = DetailPhase.LOADING,
            errorMessage = null
        )

        is DetailAction.Loaded -> state.copy(
            phase = DetailPhase.CONTENT,
            detail = action.detail,
            errorMessage = null
        )

        is DetailAction.Failed -> state.copy(
            phase = DetailPhase.ERROR,
            errorMessage = action.message.ifBlank { DEFAULT_ERROR_MESSAGE }
        )
    }
}
