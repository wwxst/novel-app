package com.example.novelreplica.feature.reader.ui

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * P12 / task-31：阅读菜单开合状态回调（`ReaderActivity` 用它同步听书球可见性）。
 *
 * 原版 023 菜单展开态才有听书球，022/024 无 → 菜单 open()/close() 必须发出真实状态变化，
 * 否则球会停留在旧状态（旧实现完全没有这个回调）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderMenuOpenStateTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun openAndClose_notifyStateChanges() {
        val menu = ReaderMenuView(context)
        val states = ArrayList<Boolean>()
        menu.onOpenStateChanged = { states.add(it) }

        menu.open(animated = false)
        menu.close(animated = false)
        menu.open(animated = false)

        assertEquals(listOf(true, false, true), states)
    }

    @Test
    fun closeWithoutOpen_emitsNothing() {
        val menu = ReaderMenuView(context)
        val states = ArrayList<Boolean>()
        menu.onOpenStateChanged = { states.add(it) }
        menu.close(animated = false)
        assertEquals(emptyList<Boolean>(), states)
    }

    @Test
    fun menuIsOpenReflectsState() {
        val menu = ReaderMenuView(context)
        assertEquals(false, menu.isOpen)
        menu.open(animated = false)
        assertEquals(true, menu.isOpen)
        menu.close(animated = false)
        assertEquals(false, menu.isOpen)
    }
}
