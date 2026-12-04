package com.example.novelreplica.core.data.kv

import com.example.novelreplica.core.data.api.KvStore

/**
 * 内存 KV（纯 Kotlin，无 Android 依赖）。
 *
 * 用途：
 * 1. JVM 单测替身（DAO/Repository/KV 测试不依赖 Robolectric）；
 * 2. feature 组写单测时可直接 new 一个，避免搭 SharedPreferences；
 * 3. debug 预览 / 纯逻辑场景。
 *
 * 值按 [Any] 原样保存，不做类型转换；读取时类型不符回退默认值（与 SP 行为一致）。
 */
class InMemoryKvStore(
    initial: Map<String, Any?> = emptyMap()
) : KvStore {

    private val values: LinkedHashMap<String, Any?> = LinkedHashMap()

    init {
        initial.forEach { (k, v) -> if (v != null) values[k] = v }
    }

    override fun getInt(key: String, defaultValue: Int): Int = values[key] as? Int ?: defaultValue

    override fun putInt(key: String, value: Int) {
        values[key] = value
    }

    override fun getLong(key: String, defaultValue: Long): Long = values[key] as? Long ?: defaultValue

    override fun putLong(key: String, value: Long) {
        values[key] = value
    }

    override fun getFloat(key: String, defaultValue: Float): Float = values[key] as? Float ?: defaultValue

    override fun putFloat(key: String, value: Float) {
        values[key] = value
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        values[key] as? Boolean ?: defaultValue

    override fun putBoolean(key: String, value: Boolean) {
        values[key] = value
    }

    override fun getString(key: String, defaultValue: String): String =
        values[key] as? String ?: defaultValue

    override fun putString(key: String, value: String) {
        values[key] = value
    }

    override fun contains(key: String): Boolean = values.containsKey(key)

    override fun remove(key: String) {
        values.remove(key)
    }

    override fun clear() {
        values.clear()
    }

    /** 测试断言用：当前全部键值快照。 */
    fun snapshot(): Map<String, Any?> = LinkedHashMap(values)
}
