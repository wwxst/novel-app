package com.example.novelreplica.core.data

import com.example.novelreplica.core.data.api.FollowRepository
import com.example.novelreplica.core.data.kv.InMemoryKvStore
import com.example.novelreplica.core.data.repo.DefaultFollowRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * task-36 / ACC-011：详情扉页「+ 关注」本机状态仓库。
 *
 * 缺陷现场：点「+ 关注」无任何变化（不写状态、不切换文案）。修复要求：
 * 关注/取消可读写、幂等、重启后由同一份 KV 恢复、空白 id 不落库。
 */
class FollowRepositoryTest {

    @Test
    fun initiallyNotFollowing() {
        val repository = DefaultFollowRepository(InMemoryKvStore())
        assertFalse(repository.isFollowing("9000000000000000001"))
        assertTrue(repository.followedBookIds().isEmpty())
    }

    @Test
    fun follow_persistsAcrossRepositoryInstances() {
        val store = InMemoryKvStore()
        DefaultFollowRepository(store).setFollowing("book-1", true)

        // 新实例（模拟 Activity 重建/进程重启后读同一份 SP）仍能读到已关注。
        val reopened = DefaultFollowRepository(store)
        assertTrue(reopened.isFollowing("book-1"))
        assertEquals(setOf("book-1"), reopened.followedBookIds())
    }

    @Test
    fun follow_isIdempotent_andUnfollowRemoves() {
        val store = InMemoryKvStore()
        val repository = DefaultFollowRepository(store)
        repository.setFollowing("book-1", true)
        repository.setFollowing("book-1", true)
        assertEquals(setOf("book-1"), repository.followedBookIds())

        repository.setFollowing("book-1", false)
        assertFalse(repository.isFollowing("book-1"))
        assertFalse(repository.followedBookIds().contains("book-1"))
    }

    @Test
    fun multipleBooks_areIndependent() {
        val store = InMemoryKvStore()
        val repository = DefaultFollowRepository(store)
        repository.setFollowing("book-1", true)
        repository.setFollowing("book-2", true)
        repository.setFollowing("book-1", false)

        assertFalse(repository.isFollowing("book-1"))
        assertTrue(repository.isFollowing("book-2"))
        assertEquals(setOf("book-2"), repository.followedBookIds())
    }

    @Test
    fun blankBookId_isIgnored() {
        val store = InMemoryKvStore()
        val repository = DefaultFollowRepository(store)
        repository.setFollowing("   ", true)

        assertTrue(repository.followedBookIds().isEmpty())
        assertFalse(repository.isFollowing(""))
    }

    @Test
    fun idsAreTrimmed_soWhitespaceVariantsAreTheSameBook() {
        val store = InMemoryKvStore()
        val repository = DefaultFollowRepository(store)
        repository.setFollowing("  book-9  ", true)

        assertTrue(repository.isFollowing("book-9"))
        assertTrue(repository.isFollowing(" book-9 "))
    }

    @Test
    fun overLimit_dropsOldestEntries() {
        val store = InMemoryKvStore()
        val repository = DefaultFollowRepository(store)
        repeat(FollowRepository.MAX_ENTRIES + 5) { index ->
            repository.setFollowing("book-$index", true)
        }

        assertEquals(FollowRepository.MAX_ENTRIES, repository.followedBookIds().size)
        assertFalse("最旧条目应被淘汰", repository.isFollowing("book-0"))
        assertTrue("最新条目必须保留", repository.isFollowing("book-${FollowRepository.MAX_ENTRIES + 4}"))
    }

    @Test
    fun corruptedValue_doesNotCrash_andYieldsEmptySet() {
        val store = InMemoryKvStore(
            mapOf(com.example.novelreplica.core.data.api.DataKeys.FOLLOWED_BOOK_IDS to ", ,")
        )
        val repository = DefaultFollowRepository(store)
        assertTrue(repository.followedBookIds().isEmpty())
    }
}
