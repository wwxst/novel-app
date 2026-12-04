package com.example.novelreplica.feature.mine

/**
 * 「我的 → 浏览历史」列表的纯逻辑（无 Android 依赖，可单测）。
 *
 * task-24 / ACC-004：阅读器现在会真实写 `reading_history`（`ReaderActivity.recordReadingHistory`），
 * 本页读取该表渲染；本对象只负责「相对时间」与「来源标签」两个展示规则。
 */
object HistoryFormatter {

    /** 来源 → 中文标签（resource 由写入方给出，未知值原样展示，不编造）。 */
    fun resourceLabel(resource: String): String = when (resource) {
        "reader" -> "来自阅读器"
        "home" -> "来自书城"
        "shelf" -> "来自书架"
        "search" -> "来自搜索"
        "history" -> "来自浏览历史"
        "continue_ball" -> "来自继续阅读"
        "" -> "阅读记录"
        else -> resource
    }

    /**
     * 阅读时间的相对展示：
     * <1 分钟 →「刚刚」；<1 小时 →「N 分钟前」；<1 天 →「N 小时前」；
     * <7 天 →「N 天前」；其余 →「yyyy-MM-dd」。
     */
    fun relativeTime(nowMs: Long, readTimeMs: Long): String {
        if (readTimeMs <= 0L) return "未知时间"
        val diff = (nowMs - readTimeMs).coerceAtLeast(0L)
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour
        return when {
            diff < minute -> "刚刚"
            diff < hour -> "${diff / minute} 分钟前"
            diff < day -> "${diff / hour} 小时前"
            diff < 7 * day -> "${diff / day} 天前"
            else -> {
                val format = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
                format.format(java.util.Date(readTimeMs))
            }
        }
    }
}

/** 我的页本地 mock 数据（消息中心）。 */
object MineMockData {

    /** 一条本地消息（**项目自写文案**，不复制原版 UGC/服务端内容）。 */
    data class MockMessage(
        val id: String,
        val category: String,
        val title: String,
        val body: String,
        val timeLabel: String
    )

    /** 消息列表（本地示例数据；不接原版服务）。 */
    val MESSAGES: List<MockMessage> = listOf(
        MockMessage(
            id = "msg-1",
            category = "系统通知",
            title = "复刻工程说明",
            body = "本应用为本地复刻工程，消息、榜单与书评均为项目自写 mock 数据，不连接原版服务。",
            timeLabel = "今天"
        ),
        MockMessage(
            id = "msg-2",
            category = "阅读提醒",
            title = "继续阅读你加入书架的书",
            body = "书架与阅读进度都保存在本机数据库中，换设备不会同步。",
            timeLabel = "今天"
        ),
        MockMessage(
            id = "msg-3",
            category = "功能更新",
            title = "夜间模式已支持全局切换",
            body = "在「我的 → 设置 → 夜间模式」切换后，首页、我的、设置等页面会一起变深色。",
            timeLabel = "昨天"
        ),
        MockMessage(
            id = "msg-4",
            category = "活动",
            title = "阅读时长记录（示例）",
            body = "这是一条本地示例活动消息，仅用于展示消息列表结构，没有真实奖励。",
            timeLabel = "3 天前"
        ),
        MockMessage(
            id = "msg-5",
            category = "评论",
            title = "书籍评论入口已上线",
            body = "阅读器菜单里的「评论」会打开本地示例书评页，可在设置中关闭该入口。",
            timeLabel = "上周"
        )
    )
}
