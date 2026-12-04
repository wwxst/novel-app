package com.example.novelreplica.feature.reader.data

import android.content.Context

/**
 * 阅读器**界面态**偏好（task-23 新增）：
 * 护眼模式 / 自动阅读 / 背景纹理 / 评论开关。
 *
 * 为什么单独一个 SP 文件：这些是"本轮新增的 UI 开关"，不在 `data-schema.md §4.1` 的
 * 阅读排版键里（排版键仍走 [ReaderSettingsStore] / `:core:data` 同源键，未改动）。
 * 用独立文件避免污染原版键空间，也不影响既有 store 的单测。
 */
class ReaderUiPrefs(context: Context) {

    private val sp = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    /** 护眼模式：在纸色上叠加暖色遮罩（降低蓝光观感）。 */
    fun eyeCare(): Boolean = sp.getBoolean(KEY_EYE_CARE, false)

    fun setEyeCare(enabled: Boolean) {
        sp.edit().putBoolean(KEY_EYE_CARE, enabled).apply()
    }

    /** 自动阅读：按 [AUTO_READ_INTERVAL_MS] 自动翻页。 */
    fun autoRead(): Boolean = sp.getBoolean(KEY_AUTO_READ, false)

    fun setAutoRead(enabled: Boolean) {
        sp.edit().putBoolean(KEY_AUTO_READ, enabled).apply()
    }

    /** 背景纹理 id（见 `engine.PaperTexture`）。 */
    fun paperTexture(): Int = sp.getInt(KEY_PAPER_TEXTURE, 0)

    fun setPaperTexture(id: Int) {
        sp.edit().putInt(KEY_PAPER_TEXTURE, id).apply()
    }

    /** 评论开关（设置·其他·评论设置）：关闭后菜单评论入口给明确降级提示。 */
    fun commentsEnabled(): Boolean = sp.getBoolean(KEY_COMMENTS_ENABLED, true)

    fun setCommentsEnabled(enabled: Boolean) {
        sp.edit().putBoolean(KEY_COMMENTS_ENABLED, enabled).apply()
    }

    /** 音量键翻页（原版 MMKV `key_volume_key_page_turn`，默认关）。 */
    fun volumeKeyTurn(): Boolean = sp.getBoolean(KEY_VOLUME_KEY_TURN, false)

    fun setVolumeKeyTurn(enabled: Boolean) {
        sp.edit().putBoolean(KEY_VOLUME_KEY_TURN, enabled).apply()
    }

    /** 屏幕常亮（原版 `key_lock_screen_time`；复刻默认开，保持阅读体验）。 */
    fun lockScreenTime(): Boolean = sp.getBoolean(KEY_LOCK_SCREEN_TIME, true)

    fun setLockScreenTime(enabled: Boolean) {
        sp.edit().putBoolean(KEY_LOCK_SCREEN_TIME, enabled).apply()
    }

    companion object {
        const val FILE_NAME: String = "reader_ui_prefs"
        const val KEY_EYE_CARE: String = "ui_eye_care"
        const val KEY_AUTO_READ: String = "ui_auto_read"
        const val KEY_PAPER_TEXTURE: String = "ui_paper_texture"
        const val KEY_COMMENTS_ENABLED: String = "ui_comments_enabled"
        const val KEY_VOLUME_KEY_TURN: String = "ui_volume_key_turn"
        const val KEY_LOCK_SCREEN_TIME: String = "ui_lock_screen_time"

        /** 自动阅读翻页间隔（原版"开启自动阅读"的节奏无实测值，取 3s 便于验收观察）。 */
        const val AUTO_READ_INTERVAL_MS: Long = 3_000L

        /** 护眼遮罩色（暖黄，alpha 由 [EYE_CARE_ALPHA] 控制）。 */
        const val EYE_CARE_COLOR: Int = 0xFFFFC66B.toInt()

        /** 护眼遮罩不透明度（0..255，约 10%）。 */
        const val EYE_CARE_ALPHA: Int = 26
    }
}
