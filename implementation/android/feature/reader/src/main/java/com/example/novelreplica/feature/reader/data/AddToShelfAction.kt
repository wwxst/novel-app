package com.example.novelreplica.feature.reader.data

import com.example.novelreplica.core.data.api.ShelfRepository
import com.example.novelreplica.core.model.BookSummary

/**
 * 阅读器菜单「加入书架」的真实业务动作（task-24 / ACC-001，P0）。
 *
 * 背景：验收报告实锤旧实现 `onAddToShelfClick = { statusOverlay.showBoundaryTip("已加入书架") }`
 * ——只弹提示不写库，书架永远为空。本类把「加入」收敛为可注入、可单测的用例：
 * 1. 服务未装配 → [AddToShelfResult.SERVICE_UNAVAILABLE]；
 * 2. 已在架 → [AddToShelfResult.ALREADY_ON_SHELF]（幂等，不重复写）；
 * 3. 写入 `:core:data` 的 `bookshelf` + `books` 表（`ShelfRepository.addToShelf(book=...)`）
 *    成功 → [AddToShelfResult.ADDED]；
 * 4. 任意异常 → [AddToShelfResult.FAILED]（不崩溃，界面给明确文案）。
 *
 * `ReaderActivity` 直接把菜单回调委托给本类；测试用真实 Room 库验证
 * 「点击 → 写 DB → 书架读取 → 重开库仍在」（`ReaderAddToShelfTest`）。
 */
class AddToShelfAction(
    private val shelfRepository: ShelfRepository?
) {

    /** 执行加入；[book] 用于同时写 `books` 表，保证书架网格能渲染。 */
    suspend fun add(bookId: String, book: BookSummary?): AddToShelfResult {
        val repository = shelfRepository ?: return AddToShelfResult.SERVICE_UNAVAILABLE
        if (bookId.isBlank() || book == null) return AddToShelfResult.FAILED
        return runCatching {
            if (repository.isOnShelf(bookId)) {
                AddToShelfResult.ALREADY_ON_SHELF
            } else if (repository.addToShelf(bookId, book = book)) {
                AddToShelfResult.ADDED
            } else {
                AddToShelfResult.FAILED
            }
        }.getOrDefault(AddToShelfResult.FAILED)
    }

    companion object {
        const val TIP_ADDED: String = "已加入书架"
        const val TIP_ALREADY: String = "已在书架中"
        const val TIP_FAILED: String = "加入书架失败，请稍后重试"
        const val TIP_SERVICE_UNAVAILABLE: String = "书架服务未就绪，暂时无法加入"

        /** 结果 → 用户可见文案（点击必有反馈，杜绝「无响应假按钮」）。 */
        fun tip(result: AddToShelfResult): String = when (result) {
            AddToShelfResult.ADDED -> TIP_ADDED
            AddToShelfResult.ALREADY_ON_SHELF -> TIP_ALREADY
            AddToShelfResult.FAILED -> TIP_FAILED
            AddToShelfResult.SERVICE_UNAVAILABLE -> TIP_SERVICE_UNAVAILABLE
        }

        /** 加入成功后按钮态文案（原版书架入口进入后显示「已在书架」）。 */
        const val LABEL_ON_SHELF: String = "已在书架"

        /** 未在架时按钮文案。 */
        const val LABEL_ADD: String = "加入书架"
    }
}

/** 加入书架结果。 */
enum class AddToShelfResult {
    ADDED,
    ALREADY_ON_SHELF,
    SERVICE_UNAVAILABLE,
    FAILED
}
