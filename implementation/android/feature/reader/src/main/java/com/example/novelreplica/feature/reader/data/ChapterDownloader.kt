package com.example.novelreplica.feature.reader.data

import android.content.Context
import android.util.Log
import com.example.novelreplica.core.model.Catalog
import com.example.novelreplica.core.model.ChapterContent
import com.example.novelreplica.core.model.ContentBlock
import java.io.File
import java.util.Locale

/** 下载任务状态（纯 Kotlin，可 JVM 单测）。 */
enum class ChapterDownloadState {
    /** 未开始。 */
    IDLE,

    /** 下载中。 */
    RUNNING,

    /** 全部章成功。 */
    COMPLETED,

    /** 有章失败（部分成功时也归此类，[ChapterDownloadProgress.failed] > 0）。 */
    FAILED
}

/** 一次下载的可观测进度（供 UI 展示"已缓存 N/M 章"）。 */
data class ChapterDownloadProgress(
    val total: Int,
    val completed: Int,
    val failed: Int,
    val bytes: Long,
    val state: ChapterDownloadState
) {
    /** 进度百分比 0..100。 */
    val percent: Int
        get() = if (total <= 0) 0 else ((completed + failed) * 100 / total).coerceIn(0, 100)

    val isFinished: Boolean
        get() = state == ChapterDownloadState.COMPLETED || state == ChapterDownloadState.FAILED
}

/**
 * 下载队列状态机（纯逻辑，task-23 / VS-P1-02 下载入口）。
 *
 * 设计：单本书顺序下载，`markSuccess` / `markFail` 各推进一章；UI 只读 [snapshot]。
 * 与 IO 完全解耦，便于 JVM 单测覆盖边界（空目录、末章、部分失败、重复完成）。
 */
class ChapterDownloadQueue(totalChapters: Int) {

    private val total: Int = totalChapters.coerceAtLeast(0)
    private var completed: Int = 0
    private var failed: Int = 0
    private var bytes: Long = 0L
    private var state: ChapterDownloadState =
        if (total == 0) ChapterDownloadState.IDLE else ChapterDownloadState.IDLE
    private var started: Boolean = false

    /** 开始下载（幂等）。 */
    fun start() {
        if (total == 0) {
            state = ChapterDownloadState.FAILED
            return
        }
        if (started) return
        started = true
        state = ChapterDownloadState.RUNNING
    }

    fun markSuccess(writtenBytes: Long) {
        if (state != ChapterDownloadState.RUNNING) return
        completed++
        bytes += writtenBytes.coerceAtLeast(0L)
        settleIfDone()
    }

    fun markFail() {
        if (state != ChapterDownloadState.RUNNING) return
        failed++
        settleIfDone()
    }

    private fun settleIfDone() {
        if (completed + failed >= total) {
            state = if (failed > 0) ChapterDownloadState.FAILED else ChapterDownloadState.COMPLETED
        }
    }

    fun snapshot(): ChapterDownloadProgress =
        ChapterDownloadProgress(
            total = total,
            completed = completed,
            failed = failed,
            bytes = bytes,
            state = state
        )

    companion object {
        /** 进度文案（下载中）：「正在缓存 3/30 章」。 */
        fun progressLabel(progress: ChapterDownloadProgress): String =
            "正在缓存 ${progress.completed}/${progress.total} 章"

        /** 完成文案（全部成功）：「已缓存 30 章 · 512KB」。 */
        fun completeLabel(progress: ChapterDownloadProgress): String =
            "已缓存 ${progress.completed} 章 · ${formatBytes(progress.bytes)}"

        /** 失败文案（部分失败）：「缓存完成 20/30 章（10 章失败）」。 */
        fun failureLabel(progress: ChapterDownloadProgress): String =
            "缓存完成 ${progress.completed}/${progress.total} 章（${progress.failed} 章失败）"

        /** 字节数格式化（KB/MB，1 位小数）。 */
        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "${bytes}B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(Locale.ROOT, "%.1fKB", kb)
            return String.format(Locale.ROOT, "%.1fMB", kb / 1024.0)
        }
    }
}

/**
 * 章节本地缓存下载器（真实 IO）。
 *
 * 落盘位置：`files/downloads/<bookId>/<chapterIndex>_<chapterId>.txt` + `manifest.json`。
 * 内容 = 章节标题 + 正文纯文本（复刻无加密格式，`data-schema.md §5` 的章节缓存在
 * `:core:data` 是另一份；本目录是"显式下载"的独立产物，便于验收时直接查看文件）。
 *
 * 不使用网络：数据来自 [ReaderRepository]（运行时 = 本地 mock assets），
 * 因此"下载"是真实可用的本地缓存动作，不是假按钮。
 */
class ChapterDownloader(
    context: Context,
    private val repository: ReaderRepository
) {

    private val root: File = File(context.applicationContext.filesDir, "downloads")

    /** 该书是否已有完整下载（manifest 存在且章数一致）。 */
    fun isDownloaded(bookId: String, totalChapters: Int): Boolean {
        val bookDir = File(root, bookId)
        if (!bookDir.isDirectory) return false
        if (totalChapters <= 0) return bookDir.listFiles()?.isNotEmpty() == true
        val manifest = File(bookDir, MANIFEST_NAME)
        return manifest.isFile && bookDir.listFiles()?.count { it.extension == "txt" } == totalChapters
    }

    /** 已缓存字节数（用于菜单图标"已缓存"态展示）。 */
    fun cachedBytes(bookId: String): Long {
        val bookDir = File(root, bookId)
        if (!bookDir.isDirectory) return 0L
        return bookDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    /**
     * 顺序下载整本书（在 IO 线程调用）。
     *
     * @param onProgress 每章完成后回调（UI 线程切换由调用方负责）。
     */
    suspend fun downloadBook(
        bookId: String,
        catalog: Catalog,
        onProgress: (ChapterDownloadProgress) -> Unit = {}
    ): ChapterDownloadProgress {
        val queue = ChapterDownloadQueue(catalog.chapters.size)
        queue.start()
        onProgress(queue.snapshot())
        if (catalog.chapters.isEmpty()) return queue.snapshot()

        val bookDir = File(root, bookId)
        if (!bookDir.exists() && !bookDir.mkdirs()) {
            // 目录建不出来（存储只读等）：明确失败，不静默当成功。
            repeat(catalog.chapters.size) { queue.markFail() }
            return queue.snapshot()
        }
        val manifestLines = ArrayList<String>(catalog.chapters.size)
        catalog.chapters.forEach { chapter ->
            try {
                val content = repository.getChapter(bookId, chapter.chapterId)
                val target = File(
                    bookDir,
                    String.format(Locale.ROOT, "%04d_%s.txt", chapter.chapterIndex, chapter.chapterId)
                )
                val text = buildText(content)
                target.writeText(text, Charsets.UTF_8)
                manifestLines += "${chapter.chapterIndex}|${chapter.chapterId}|${target.length()}"
                queue.markSuccess(target.length())
            } catch (t: Throwable) {
                Log.w(TAG, "章节下载失败 book=$bookId chapter=${chapter.chapterId}", t)
                queue.markFail()
            }
            onProgress(queue.snapshot())
        }
        runCatching {
            File(bookDir, MANIFEST_NAME).writeText(
                buildString {
                    append("{\n")
                    append("  \"book_id\": \"").append(bookId).append("\",\n")
                    append("  \"total_chapters\": ").append(catalog.totalChapters).append(",\n")
                    append("  \"chapters\": [\n")
                    manifestLines.forEachIndexed { index, line ->
                        val parts = line.split('|')
                        append("    {\"index\": ").append(parts[0])
                            .append(", \"chapter_id\": \"").append(parts[1])
                            .append("\", \"bytes\": ").append(parts[2]).append("}")
                        if (index != manifestLines.lastIndex) append(',')
                        append('\n')
                    }
                    append("  ]\n}")
                },
                Charsets.UTF_8
            )
        }
        return queue.snapshot()
    }

    /** 章节 → 纯文本（标题 + 正文块）。 */
    fun buildText(content: ChapterContent): String = buildString {
        append(content.title).append("\n\n")
        content.blocks.forEach { block ->
            when (block) {
                is ContentBlock.Title -> append(block.text).append("\n\n")
                is ContentBlock.Paragraph -> append(block.text).append("\n\n")
                is ContentBlock.Quote -> append(block.text).append("\n\n")
                is ContentBlock.Image -> append("[图片] ").append(block.alt.ifBlank { block.src }).append("\n\n")
            }
        }
    }

    private companion object {
        const val TAG: String = "ChapterDownloader"
        const val MANIFEST_NAME: String = "manifest.json"
    }
}
