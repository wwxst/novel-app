package com.example.novelreplica.core.data

/**
 * :core:data 模块入口标记与全局常量（T06）。
 *
 * 架构职责：Room `replica.db`（8 张表）、`KvStore` / `ReaderSettingsStore`、
 * 章节文件缓存（TTL 信封）、`*Repository` 接口与 Mock 实现。
 *
 * 对外接口清单见 `implementation/android/WAVE1-STATUS.md`。
 */
object DataModule {
    const val MODULE_ID: String = "core:data"
    const val OWNER_TASK: String = "T06"

    /** Room 数据库名（`data-schema.md §2`）。 */
    const val DATABASE_NAME: String = "replica.db"

    /** Room schema 版本（v1；升级规则见 `data-schema.md §7`）。 */
    const val DATABASE_VERSION: Int = 1

    /** 章节正文文件缓存根目录（相对 `filesDir`）。 */
    const val CHAPTER_CACHE_DIR: String = "chapters"

    /** 章节正文 TTL：24h（原版实测信封头 86400000）。 */
    const val CHAPTER_CONTENT_TTL_MS: Long = 86_400_000L
}
