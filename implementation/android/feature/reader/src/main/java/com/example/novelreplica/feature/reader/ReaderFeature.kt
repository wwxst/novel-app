package com.example.novelreplica.feature.reader

/**
 * Wave 1B 阅读器模块（T13 排版引擎 / T14 阅读页 UI / T15 菜单·目录·设置 / T16 进度恢复）。
 *
 * 对外入口：
 * - [com.example.novelreplica.feature.reader.ui.ReaderActivity]：在 `:feature:reader` 的
 *   AndroidManifest 中注册，用 `ReaderActivity.newIntent(context, bookId, chapterId?)` 启动；
 * - 纯逻辑引擎位于 `engine/`（`ReaderTypography` / `ReaderPaginator` / `ReaderRenderPlanner`），
 *   可 JVM 单测，不依赖 Android Canvas；
 * - 数据接口位于 `data/`（`ReaderRepository` / `ReaderSettingsStore` / `ReadingProgressRepository`），
 *   当前默认实现为 MockApi + SharedPreferences，**TODO 对接 `:core:data`**。
 */
object ReaderFeature {
    const val MODULE_ID: String = "feature:reader"
    const val OWNER_TASK: String = "T13,T14,T15,T16"

    /** 阅读器默认翻页模式（2=覆盖，实测默认）。 */
    const val DEFAULT_PAGE_TURN_MODE: Int = 2

    /** 阅读器页脚/顶栏文字字号（14sp，reader-spec v2 §1）。 */
    const val CHROME_TEXT_SIZE_SP: Float = 14f
}
