package com.peng.markdownviewer.ui.util

import java.util.Calendar

enum class DateBucket(val label: String) {
    TODAY("今天"),
    YESTERDAY("昨天"),
    THIS_WEEK("本周"),
    EARLIER("更早"),
}

data class DateGroup(val bucket: DateBucket, val timestamps: List<Long>)

/**
 * 将一组时间戳按"今天/昨天/本周/更早"分组，结果按 DateBucket 声明顺序排列，
 * 每个桶内保持输入顺序（调用方负责按 timestamp 排序后再传入）。
 */
fun groupByDate(timestamps: List<Long>, nowMillis: Long): List<DateGroup> {
    if (timestamps.isEmpty()) return emptyList()

    fun startOfDayOffset(base: Calendar, offsetDays: Int): Long {
        val c = (base.clone() as Calendar)
        c.add(Calendar.DAY_OF_YEAR, offsetDays)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    val base = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        firstDayOfWeek = Calendar.MONDAY
    }
    val todayStart = startOfDayOffset(base, 0)
    val yesterdayStart = startOfDayOffset(base, -1)
    // 周一首为周首：算出距本周一的天数偏移
    val dayOfWeek = base.get(Calendar.DAY_OF_WEEK)
    val mondayOffset = ((dayOfWeek - Calendar.MONDAY) + 7) % 7
    val weekStart = startOfDayOffset(base, -mondayOffset)

    val buckets = LinkedHashMap<DateBucket, MutableList<Long>>()
    DateBucket.values().forEach { buckets[it] = mutableListOf() }

    for (ts in timestamps) {
        val bucket = when {
            ts >= todayStart -> DateBucket.TODAY
            ts >= yesterdayStart -> DateBucket.YESTERDAY
            ts >= weekStart -> DateBucket.THIS_WEEK
            else -> DateBucket.EARLIER
        }
        buckets[bucket]!!.add(ts)
    }

    return DateBucket.values()
        .map { DateGroup(it, buckets[it]!!) }
        .filter { it.timestamps.isNotEmpty() }
}
