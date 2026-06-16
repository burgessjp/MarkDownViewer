package com.peng.markdownviewer.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DateGroupingTest {

    // 基准"当前时间" = 2026-06-16 15:00 (周二)。now 与所有被测日期基于同一个 Calendar，
    // 确保 groupByDate 收到的 nowMillis 与测试构造的日期在同一时区/日历口径下一致。
    private fun nowMillis(): Long = baseCal().timeInMillis

    private fun baseCal(): java.util.Calendar = java.util.Calendar.getInstance().apply {
        firstDayOfWeek = java.util.Calendar.MONDAY
        clear()
        set(2026, java.util.Calendar.JUNE, 16, 15, 0, 0) // 2026-06-16 15:00 周二
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int = 9): Long =
        baseCal().apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
        }.timeInMillis

    @Test
    fun `同一日的文档分到今天`() {
        val groups = groupByDate(listOf(at(2026, 6, 16, 10)), nowMillis())
        assertEquals(1, groups.size)
        assertEquals(DateBucket.TODAY, groups.first().bucket)
    }

    @Test
    fun `昨天的文档分到昨天`() {
        val groups = groupByDate(listOf(at(2026, 6, 15, 10)), nowMillis())
        assertEquals(DateBucket.YESTERDAY, groups.first().bucket)
    }

    @Test
    fun `本周早于昨天的文档分到本周`() {
        // now 改为周四 6-18，本周一 6-15 落在 THIS_WEEK（非昨天）
        val nowThu = baseCal().apply { clear(); set(2026, java.util.Calendar.JUNE, 18, 15, 0, 0) }.timeInMillis
        val monday = at(2026, 6, 15, 9) // 6-15 周一
        val groups = groupByDate(listOf(monday), nowThu)
        assertEquals(DateBucket.THIS_WEEK, groups.first().bucket)
    }

    @Test
    fun `本周一之前的文档分到更早`() {
        val lastWeek = at(2026, 6, 7, 9) // 上周日之前
        val groups = groupByDate(listOf(lastWeek), nowMillis())
        assertEquals(DateBucket.EARLIER, groups.first().bucket)
    }

    @Test
    fun `多文档按 bucket 顺序分组并保持桶内原始顺序`() {
        val earlier = at(2026, 6, 1, 9)
        val today1 = at(2026, 6, 16, 9)
        val today2 = at(2026, 6, 16, 10)
        val groups = groupByDate(listOf(today1, earlier, today2), nowMillis())
        assertEquals(listOf(DateBucket.TODAY, DateBucket.EARLIER), groups.map { it.bucket })
        val todayGroup = groups.first { it.bucket == DateBucket.TODAY }
        assertEquals(listOf(today1, today2), todayGroup.timestamps)
    }

    @Test
    fun `空列表返回空分组`() {
        assertEquals(emptyList<DateGroup>(), groupByDate(emptyList(), nowMillis()))
    }
}
