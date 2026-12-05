package com.example.novel.feature.reader

/**
 * 阅读器模块（排版引擎 / 阅读页 UI / 菜单·目录·设置 / 进度恢复）。
 *
 * 对外入口：
 * - [com.example.novel.feature.reader.ui.ReaderActivity]：在 `:feature:reader` 的
 *   AndroidManifest 中注册，用 `ReaderActivity.newIntent(context, bookId, chapterId?)` 启动；
 * - 纯逻辑引擎位于 `engine/`（`ReaderTypography` / `ReaderPaginator` / `ReaderRenderPlanner`），
 *   可 JVM 单测，不依赖 Android Canvas；
 * - 数据接口位于 `data/`（`ReaderRepository` / `ReaderSettingsStore` / `ReadingProgressRepository`），
 *   当前默认实现为 MockApi + SharedPreferences，**TODO 对接 `:core:data`**。
 */
object ReaderFeature {
    const val MODULE_ID: String = "feature:reader"

    /** 阅读器默认翻页模式（2=覆盖，量取默认）。 */
    const val DEFAULT_PAGE_TURN_MODE: Int = 2

    /** 阅读器页脚/顶栏文字字号（14sp，reader-spec v2 §1）。 */
    const val CHROME_TEXT_SIZE_SP: Float = 14f
}
