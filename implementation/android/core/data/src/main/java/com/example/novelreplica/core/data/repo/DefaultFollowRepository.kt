package com.example.novelreplica.core.data.repo

import com.example.novelreplica.core.data.api.DataKeys
import com.example.novelreplica.core.data.api.FollowRepository
import com.example.novelreplica.core.data.api.KvStore

/**
 * [FollowRepository] 默认实现：逗号分隔 id 存在 KV（`book_follow.xml`）。
 *
 * 只存 id 列表，不存用户身份/昵称；`commit()` 由 [KvStore] 实现保证同步落盘，
 * 因此「关注 → 杀进程 → 重开」状态可恢复（ACC-011 设备复测项）。
 */
class DefaultFollowRepository(
    private val kv: KvStore
) : FollowRepository {

    override fun isFollowing(bookId: String): Boolean =
        normalize(bookId).isNotEmpty() && normalize(bookId) in readIds()

    override fun setFollowing(bookId: String, following: Boolean) {
        val id = normalize(bookId)
        if (id.isEmpty()) return
        val ids = readIds().toMutableSet()
        if (following) {
            ids.add(id)
        } else {
            ids.remove(id)
        }
        writeIds(capToLimit(ids))
    }

    override fun followedBookIds(): Set<String> = readIds()

    /** 读 KV；空/损坏值按空集合处理，不抛异常。 */
    private fun readIds(): Set<String> {
        val raw = kv.getString(KEY, "")
        if (raw.isEmpty()) return emptySet()
        return raw.split(SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toCollection(LinkedHashSet())
    }

    private fun writeIds(ids: Set<String>) {
        kv.putString(KEY, ids.joinToString(SEPARATOR))
    }

    /** 超上限时丢最旧（LinkedHashSet 顺序 = 关注先后）。 */
    private fun capToLimit(ids: MutableSet<String>): Set<String> {
        if (ids.size <= FollowRepository.MAX_ENTRIES) return ids
        val iterator = ids.iterator()
        repeat(ids.size - FollowRepository.MAX_ENTRIES) {
            if (iterator.hasNext()) {
                iterator.next()
                iterator.remove()
            }
        }
        return ids
    }

    private fun normalize(bookId: String): String = bookId.trim()

    private companion object {
        /** 已关注 bookId 列表（逗号分隔；原版无对应 KV 键，复刻自建并登记）。 */
        const val KEY: String = DataKeys.FOLLOWED_BOOK_IDS

        const val SEPARATOR: String = ","
    }
}
