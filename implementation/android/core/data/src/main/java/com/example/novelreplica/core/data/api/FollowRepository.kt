package com.example.novelreplica.core.data.api

/**
 * 详情扉页「关注」的本地状态仓库（task-36 / ACC-011）。
 *
 * 口径与边界：
 * - 原版「+ 关注」需要登录（`design-spec/original/pages/07-book-detail.md §8`：
 *   「需要登录（未登录点击会拉起登录，未采集）」）→ 复刻**不做账号体系**（范围外 D-05），
 *   因此这里只持久化**本机关注标记**，不冒充已登录/已关注到账号。
 * - 存储：`book_follow.xml` 的 `key_followed_book_ids`（逗号分隔 id），沿用 `:core:data`
 *   的 [KvStore] 抽象，JVM 单测用 InMemoryKvStore。
 * - 幂等：重复关注/取消不产生重复条目；容量上限 [MAX_ENTRIES]（超出丢最旧）。
 */
interface FollowRepository {

    /** 该 bookId 是否已被本机关注。 */
    fun isFollowing(bookId: String): Boolean

    /** 写入关注状态（幂等）；`following=false` 表示取消关注。 */
    fun setFollowing(bookId: String, following: Boolean)

    /** 全部已关注 bookId（顺序 = 关注先后，最旧在前）。 */
    fun followedBookIds(): Set<String>

    companion object {
        /** 本机关注条目上限（超出丢最旧；避免 KV 值无限增长）。 */
        const val MAX_ENTRIES: Int = 200
    }
}
