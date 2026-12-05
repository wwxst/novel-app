package com.example.novel.core.data

/**
 * :core:data 模块入口标记与全局常量。
 *
 * 架构职责：Room `novel.db`（8 张表）、`KvStore` / `ReaderSettingsStore`、
 * 章节文件缓存（TTL 信封）、`*Repository` 接口与 Mock 实现。
 *
 * 对外接口清单见 `implementation/android/`。
 */
object DataModule {
    const val MODULE_ID: String = "core:data"

    /** Room 数据库名。 */
    const val DATABASE_NAME: String = "novel.db"

    /** Room schema 版本（v1；升级需写 Migration）。 */
    const val DATABASE_VERSION: Int = 1

    /** 章节正文文件缓存根目录（相对 `filesDir`）。 */
    const val CHAPTER_CACHE_DIR: String = "chapters"

    /** 章节正文 TTL：24h（设计稿量取信封头 86400000）。 */
    const val CHAPTER_CONTENT_TTL_MS: Long = 86_400_000L
}
