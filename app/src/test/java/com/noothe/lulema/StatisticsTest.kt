package com.noothe.lulema

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StatisticsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun entry(id: String, t: String) = Entry(id, Instant.parse(t).toEpochMilli())
    @Test fun localBoundaryAndYear() {
        val entries = listOf(entry("1", "2025-12-31T15:59:59Z"), entry("2", "2025-12-31T16:00:00Z"))
        val d = LocalDate.of(2026,1,1)
        assertEquals(listOf("2"), filterEntries(entries, Period.DAY, d, zone).map { it.id })
        assertEquals(1, filterEntries(entries, Period.MONTH, d, zone).size)
        assertEquals(1, filterEntries(entries, Period.YEAR, d, zone).size)
    }
    @Test fun leapMonth() {
        val d = LocalDate.of(2028,2,29)
        val list = listOf(entry("1", "2028-02-29T01:00:00Z"))
        val series = buckets(list, Period.MONTH, d, zone)
        assertEquals(29, series.size)
        assertEquals(1, series.last().count)
    }
    @Test fun feedbackIsNeutralAndLimitOptional() {
        assertTrue(feedback(3, null, Period.MONTH, 2).contains("超过"))
        assertTrue(feedback(2, null, Period.MONTH, 2).contains("达到"))
        assertFalse(feedback(2, null, Period.MONTH, 0).contains("上限"))
        assertTrue(feedback(0, null, Period.DAY, 0).contains("暂无记录"))
    }
}
