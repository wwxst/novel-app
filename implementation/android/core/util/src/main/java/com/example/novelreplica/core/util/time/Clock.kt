package com.example.novelreplica.core.util.time

/** 可注入时钟（纯抽象，便于 TTL/进度聚合逻辑做确定性单测）。 */
fun interface Clock {
    fun nowMs(): Long
}

/** 生产用时钟。 */
object SystemWallClock : Clock {
    override fun nowMs(): Long = System.currentTimeMillis()
}
