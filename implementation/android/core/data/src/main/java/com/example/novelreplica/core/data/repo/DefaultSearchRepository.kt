package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.SearchRepository
import com.example.novelreplica.core.data.db.SearchHistoryDao
import com.example.novelreplica.core.data.db.SearchHistoryEntity
import com.example.novelreplica.core.data.db.toModel
import com.example.novelreplica.core.model.SearchHistory
import com.example.novelreplica.core.model.SearchResult
import com.example.novelreplica.core.net.api.MockApi
import com.example.novelreplica.core.util.time.Clock
import com.example.novelreplica.core.util.time.SystemWallClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * [SearchRepository] 默认实现（`data-schema.md §2.8`）。
 *
 * 历史策略（原版上限未知 → 设计选择）：
 * - 去重：同关键词只保留一行，重复搜索 `hit_count + 1` 并刷新 `update_time`；
 * - 上限 [SearchRepository.MAX_HISTORY] = 20 条，超出按 `update_time` 裁剪。
 */
class DefaultSearchRepository(
    private val api: MockApi,
    private val historyDao: SearchHistoryDao,
    private val clock: Clock = SystemWallClock,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : SearchRepository {

    override suspend fun search(keyword: String): SearchResult = withContext(io) {
        val trimmed = keyword.trim()
        val result = api.search(trimmed)
        if (trimmed.isNotEmpty()) {
            recordKeyword(trimmed)
        }
        result
    }

    override suspend fun getHotWords(): List<String> = withContext(io) {
        api.getHotWords()
    }

    override suspend fun getHistory(): List<SearchHistory> = withContext(io) {
        historyDao.getRecent(SearchRepository.MAX_HISTORY).map { it.toModel() }
    }

    override suspend fun saveKeyword(keyword: String) = withContext(io) {
        val trimmed = keyword.trim()
        if (trimmed.isNotEmpty()) recordKeyword(trimmed)
    }

    override suspend fun removeKeyword(keyword: String) = withContext(io) {
        historyDao.delete(keyword.trim())
    }

    override suspend fun clearHistory() = withContext(io) {
        historyDao.clear()
    }

    private suspend fun recordKeyword(keyword: String) {
        val now = clock.nowMs()
        val existing = historyDao.get(keyword)
        historyDao.upsert(
            SearchHistoryEntity(
                keyword = keyword,
                updateTime = now,
                hitCount = (existing?.hitCount ?: 0) + 1
            )
        )
        historyDao.trimTo(SearchRepository.MAX_HISTORY)
    }
}
