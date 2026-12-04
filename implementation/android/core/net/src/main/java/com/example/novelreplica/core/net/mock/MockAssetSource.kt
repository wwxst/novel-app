package com.example.novelreplica.core.net.mock

import android.content.Context

/**
 * mock assets 读取抽象：生产用 Android [android.content.res.AssetManager]，
 * JVM 单测用文件系统实现（test 源集 `FileMockAssetSource`）。
 */
fun interface MockAssetSource {
    /**
     * 读取 `assets/mock/` 下的相对路径（如 `books/index.json`）。
     * 文件不存在时抛异常，由 [AssetMockApi] 包装为 [com.example.novelreplica.core.net.api.ApiError.NotFound]。
     */
    fun readText(relativePath: String): String
}

/** 生产实现：`context.assets.open("mock/$relativePath")`。 */
class AndroidMockAssetSource(private val context: Context) : MockAssetSource {
    override fun readText(relativePath: String): String =
        context.assets.open("$MOCK_ROOT/$relativePath").bufferedReader(Charsets.UTF_8).use { it.readText() }

    companion object {
        const val MOCK_ROOT: String = "mock"
    }
}
