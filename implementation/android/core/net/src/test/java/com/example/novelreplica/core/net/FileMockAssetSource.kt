package com.example.novelreplica.core.net

import com.example.novelreplica.core.net.mock.MockAssetSource
import java.io.File

/**
 * JVM 单测用 mock assets 读取实现（不依赖 Android 运行时）。
 * 相对路径以 core:net 模块目录为基准（build.gradle.kts 已设置 Test.workingDir = projectDir）。
 */
class FileMockAssetSource(private val baseDir: File) : MockAssetSource {
    override fun readText(relativePath: String): String {
        val file = File(baseDir, relativePath)
        check(file.isFile) { "mock asset 不存在: ${file.absolutePath}（工作目录=${baseDir.absolutePath}）" }
        return file.readText(Charsets.UTF_8)
    }
}

/** 测试共用的 mock 根目录（`src/main/assets/mock`）。 */
internal fun mockAssetsDir(): File = File("src/main/assets/mock")
