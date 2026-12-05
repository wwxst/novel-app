package com.example.novel.feature.detail

/**
 * `:feature:detail` 模块入口标记。
 *
 * 交付内容（详见 `implementation/android/`）：
 * - `BookDetailActivity`（冻结 FQN `ActivityNames.DETAIL`）= 设计稿「阅读器扉页」等价页：
 *   整屏不可滚动、书封/书名/作者/评分/简介 + 「← 左滑开始阅读」；
 * - `ui/SwipeToReadLayout` + `model/SwipeToReadController`：左滑 1:1 跟手 + 松手 180–350ms 缓出补齐；
 * - `ui/DetailCoverView`（冻结公开 API `render(book, state)`，供 reader 书封页复用）。
 *
 * 依赖方向：feature → core + app-shell（**不依赖** :feature:reader，导航走 `NovelNavigator`）。
 */
object DetailFeature {
    const val MODULE_ID: String = "feature:detail"

    /** 详情扉页 Activity 冻结 FQN（`ActivityNames.DETAIL`）。 */
    const val BOOK_DETAIL_ACTIVITY_FQN: String = "com.example.novel.feature.detail.BookDetailActivity"
}
