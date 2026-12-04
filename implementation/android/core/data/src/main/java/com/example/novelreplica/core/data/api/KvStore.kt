package com.example.novelreplica.core.data.api

/**
 * MMKV 等价的键值存储抽象（`architecture/data-schema.md §4`）。
 *
 * 原版用 MMKV（native `.so`，复刻不引入 native）；这里用 SharedPreferences 封装，
 * 使单测可用 [com.example.novelreplica.core.data.kv.InMemoryKvStore] 替身。
 *
 * 约定：**键名照搬原版**，便于与调研报告逐条对照；键名常量集中在 [DataKeys]。
 */
interface KvStore {
    fun getInt(key: String, defaultValue: Int): Int

    fun putInt(key: String, value: Int)

    fun getLong(key: String, defaultValue: Long): Long

    fun putLong(key: String, value: Long)

    fun getFloat(key: String, defaultValue: Float): Float

    fun putFloat(key: String, value: Float)

    fun getBoolean(key: String, defaultValue: Boolean): Boolean

    fun putBoolean(key: String, value: Boolean)

    fun getString(key: String, defaultValue: String): String

    fun putString(key: String, value: String)

    fun contains(key: String): Boolean

    fun remove(key: String)

    fun clear()
}

/**
 * 全部 KV 键名与 SP 文件名（`data-schema.md §4`）。
 *
 * 原版实测键名：[G:data-flow.md §2.1]、[C:reader-spec.md §4]、[G:data-models.md §2.6]。
 */
object DataKeys {
    // ===== SharedPreferences 文件名 =====
    const val PREFS_APP_SETTINGS: String = "app_settings"
    const val PREFS_READER_SETTINGS: String = "reader_settings"
    const val PREFS_READER_LAST_CHAPTER: String = "reader_last_chapter"
    /** 详情扉页「关注」本机状态（task-36 / ACC-011；原版需登录、无对应本地键，复刻自建）。 */
    const val PREFS_BOOK_FOLLOW: String = "book_follow"

    /** 本机阅读时长（task-38 / P19 书架「今日已读」；原版本地统计，复刻自建键名）。 */
    const val PREFS_READING_TIME: String = ReadingTimeRepository.PREFS_NAME

    // ===== reader_settings.xml（data-schema §4.1，键名照搬原版） =====
    const val READER_FONT_DP_SIZE: String = "reader_font_dp_size"
    const val READER_FONT_NAME: String = "reader_lib_font_name"
    const val READER_LINE_SPACING_MODE: String = "reader_lib_key_line_spacing_mode"
    const val READER_PAGE_MARGIN_MODE: String = "key_page_space_setting"
    const val READER_LOCAL_LINE_SPACE: String = "key_local_line_space_setting"
    const val READER_LOCAL_PARAGRAPH_SPACE: String = "key_local_para_space_setting"
    const val READER_THEME: String = "reader_lib_theme"
    const val READER_DAY_THEME: String = "reader_lib_reader_day_theme"
    const val READER_DARK_THEME: String = "reader_lib_reader_dark_theme"
    const val READER_INTELLIGENT_THEME: String = "key_intelligent_theme"
    const val READER_PAGE_TURN_MODE: String = "reader_lib_page_turn_mode"
    const val READER_VOLUME_KEY_PAGE_TURN: String = "key_volume_key_page_turn"
    const val READER_ONE_HAND_TURN_PAGE: String = "key_one_hand_turn_page"
    const val READER_LOCK_SCREEN_TIME: String = "key_lock_screen_time"
    const val READER_PROGRESS_TYPE: String = "key_reader_progress_type"

    // ===== reader_last_chapter.xml（data-schema §4.2） =====
    const val LAST_CHAPTER_ID: String = "key_last_chapter_id_list"

    // ===== app_settings.xml（data-schema §4.3） =====
    const val SKIN_MODE: String = "key_skin_mode"
    const val FONT_SCALE_LEVEL: String = "key_font_scale_level"
    const val BOOT_GATE_DONE: String = "key_boot_gate_done"
    const val MOCK_SCENARIO: String = "key_mock_scenario"

    // ===== book_follow.xml（task-36 / ACC-011：本机关注标记，逗号分隔 bookId） =====
    const val FOLLOWED_BOOK_IDS: String = "key_followed_book_ids"

    // ===== reading_time.xml（task-38 / P19：本机阅读时长，按本地自然日） =====
    /** 统计所属自然日（`yyyy-MM-dd`，本地时区）。 */
    const val READING_TIME_DAY: String = "key_reading_time_day"

    /** 当日累计阅读秒数。 */
    const val READING_TIME_SECONDS: String = "key_reading_time_seconds"
}

/** `app_settings.xml` 默认值（data-schema §4.3：字号档默认 2 = 标准 1.0x）。 */
object AppSettingsDefaults {
    const val SKIN_MODE: String = "LIGHT"
    const val FONT_SCALE_LEVEL: Int = 2
    const val BOOT_GATE_DONE: Boolean = false
    const val MOCK_SCENARIO: String = "normal"

    /**
     * 全局字号档位合法范围：**1 基 1..5**（档 2 = 标准 1.0x，与 data-schema §4.3 的"默认 2"对齐）。
     * 换算由 `app-shell` 的 `FontScaleController` 完成（LEVELS[level-1]）。
     */
    const val FONT_SCALE_LEVEL_MIN: Int = 1
    const val FONT_SCALE_LEVEL_MAX: Int = 5
}
