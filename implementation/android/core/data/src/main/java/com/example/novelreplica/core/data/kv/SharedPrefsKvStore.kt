package com.example.novelreplica.core.data.kv

import android.content.Context
import android.content.SharedPreferences
import com.example.novelreplica.core.data.api.KvStore

/**
 * 生产实现：SharedPreferences 封装（MMKV 等价语义，`data-schema.md §1/§4`）。
 *
 * 原版 MMKV 是同步落盘；SharedPreferences 单进程内也是同步提交（[SharedPreferences.Editor.commit]）。
 * 这里用 `commit()` 而非 `apply()`：阅读设置改动后需要立刻可读（原版实测 MMKV 有 0.7–1.2s
 * 异步滞后，复刻同步写即可，`implementation-plan.md T15-6`）。
 */
class SharedPrefsKvStore(
    context: Context,
    prefsName: String
) : KvStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun getInt(key: String, defaultValue: Int): Int = prefs.getInt(key, defaultValue)

    override fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).commit()
    }

    override fun getLong(key: String, defaultValue: Long): Long = prefs.getLong(key, defaultValue)

    override fun putLong(key: String, value: Long) {
        prefs.edit().putLong(key, value).commit()
    }

    override fun getFloat(key: String, defaultValue: Float): Float = prefs.getFloat(key, defaultValue)

    override fun putFloat(key: String, value: Float) {
        prefs.edit().putFloat(key, value).commit()
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = prefs.getBoolean(key, defaultValue)

    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).commit()
    }

    override fun getString(key: String, defaultValue: String): String = prefs.getString(key, defaultValue) ?: defaultValue

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).commit()
    }

    override fun contains(key: String): Boolean = prefs.contains(key)

    override fun remove(key: String) {
        prefs.edit().remove(key).commit()
    }

    override fun clear() {
        prefs.edit().clear().commit()
    }
}
