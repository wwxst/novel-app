package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.api.KvStore
import com.example.novelreplica.core.data.api.ProgressRepository
import com.example.novelreplica.core.data.db.ProgressDao
import com.example.novelreplica.core.data.db.toChapterEntity
import com.example.novelreplica.core.data.db.toEntity
import com.example.novelreplica.core.data.db.toModel
import com.example.novelreplica.core.data.progress.ProgressAggregator
import com.example.novelreplica.core.model.ChapterProgress
import com.example.novelreplica.core.model.ReadingProgress
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * [ProgressRepository] 默认实现（`data-schema.md §3.5`）。
 *
 * 时序对齐原版实测（`data-flow.md §1`：翻页写 WAL → ~21.5s 后聚合写权威行）：
 * - [update]：仅内存；
 * - [flushIfDue]：20s 窗口到期才写；
 * - [flush] / [saveNow]：强制写（切章 / onStop / AppLifecycle.onStop）；
 * - 落库同时写 SP 快速键 `key_last_chapter_id_list`（原版冷启动先 KV 再 DB）。
 */
class DefaultProgressRepository(
    private val dao: ProgressDao,
    private val lastChapterKv: KvStore,
    private val clock: Clock = SystemWallClock,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    aggregator: ProgressAggregator = ProgressAggregator(clock)
) : ProgressRepository {

    private val aggregator: ProgressAggregator = aggregator

    override val current = aggregator.current

    override suspend fun load(bookId: String): ReadingProgress? = withContext(io) {
        dao.getRecent(bookId)?.toModel()
    }

    override fun update(progress: ReadingProgress) {
        aggregator.update(progress)
    }

    override suspend fun flush(): Boolean = withContext(io) {
        val progress = aggregator.current.value ?: return@withContext false
        if (!aggregator.isDirty) return@withContext false
        val now = clock.nowMs()
        // 落库行一律标记 update_state=1（已加工），内存态才是 0（原始消费）。
        dao.save(
            recent = progress.toEntity(now).copy(updateState = ProgressAggregator.UPDATE_STATE_AGGREGATED),
            chapter = progress.toChapterEntity(now)
        )
        aggregator.markFlushed(now)
        lastChapterKv.putString(DataKeys.LAST_CHAPTER_ID, progress.chapterId)
        true
    }

    override suspend fun flushIfDue(): Boolean {
        if (!aggregator.shouldFlush()) return false
        return flush()
    }

    override suspend fun saveNow(progress: ReadingProgress) {
        aggregator.update(progress)
        flush()
    }

    override suspend fun getChapterProgress(bookId: String, chapterId: String): ChapterProgress? =
        withContext(io) {
            dao.getChapter(bookId, chapterId)?.toModel()
        }

    override suspend fun getChapterProgresses(bookId: String): List<ChapterProgress> = withContext(io) {
        dao.getChapters(bookId).map { it.toModel() }
    }

    override fun lastChapterId(): String? =
        lastChapterKv.getString(DataKeys.LAST_CHAPTER_ID, "").ifBlank { null }

    override fun setLastChapterId(chapterId: String) {
        lastChapterKv.putString(DataKeys.LAST_CHAPTER_ID, chapterId)
    }

    override fun startAutoFlush(scope: CoroutineScope, intervalMs: Long): Job = scope.launch(io) {
        while (isActive) {
            delay(intervalMs)
            flushIfDue()
        }
    }

    /** 当前聚合器（测试/诊断用）。 */
    fun aggregator(): ProgressAggregator = aggregator
}
