package com.noothe.lulema

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth

internal data class Entry(val id: String, val time: Long, val mood: String = "", val note: String = "")
internal data class Profile(val name: String = "匿名小鹿", val monthlyLimit: Int = 0, val avatarVersion: Long = 0)
internal enum class Period(val title: String) { DAY("日"), MONTH("月"), YEAR("年") }
internal data class Bucket(val label: String, val count: Int)
internal fun Entry.date(zone: ZoneId = ZoneId.systemDefault()) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
internal fun filterEntries(entries: List<Entry>, period: Period, date: LocalDate, zone: ZoneId = ZoneId.systemDefault()) = entries.filter {
    val d = it.date(zone)
    when (period) {
        Period.DAY -> d == date
        Period.MONTH -> YearMonth.from(d) == YearMonth.from(date)
        Period.YEAR -> d.year == date.year
    }
}
internal fun buckets(entries: List<Entry>, period: Period, date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Bucket> {
    val filtered = filterEntries(entries, period, date, zone)
    return when (period) {
        Period.DAY -> (0..5).map { i -> Bucket("%02d–%02d时".format(i*4,i*4+3), filtered.count { Instant.ofEpochMilli(it.time).atZone(zone).hour/4 == i }) }
        Period.MONTH -> (1..date.lengthOfMonth()).map { d -> Bucket("${d}日", filtered.count { it.date(zone).dayOfMonth == d }) }
        Period.YEAR -> (1..12).map { m -> Bucket("${m}月", filtered.count { it.date(zone).monthValue == m }) }
    }
}
internal fun feedback(count: Int, previous: Int?, period: Period, limit: Int): String = when {
    count == 0 -> "该时段暂无记录。是否记录由你决定。"
    period == Period.MONTH && limit > 0 && count > limit -> "记录次数已超过自设上限。可以回顾感受，按需要调整目标。"
    period == Period.MONTH && limit > 0 && count == limit -> "已达到自设上限。目标只是参考，按自己的需要安排。"
    period == Period.MONTH && limit > 0 -> "目前未达到自设上限。保持如实记录即可。"
    previous != null && count > previous -> "比上一完整时段记录更多。可以结合日常感受观察变化。"
    previous != null && count < previous -> "比上一完整时段记录更少。次数变化不代表好坏。"
    previous != null -> "与上一完整时段记录次数相同。继续按自己的需要记录。"
    else -> "这是你所记录的次数。无需用次数定义自己。"
}
