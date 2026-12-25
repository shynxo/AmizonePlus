package com.student.amizoneplus.logic

import com.student.amizoneplus.data.AmizoneData
import com.student.amizoneplus.data.ScheduledClass
import java.util.Calendar

private fun ScheduledClass.marked() = state == "present" || state == "absent"

/** Attendance rate per weekday (Mon..Sun); null when no marked classes that day. */
fun weekdayRates(history: List<ScheduledClass>, courseCode: String? = null): List<Double?> {
    val p = IntArray(7)
    val t = IntArray(7)
    for (c in history) {
        if (!c.marked() || (courseCode != null && c.code != courseCode)) continue
        val dow = Calendar.getInstance().apply { timeInMillis = c.startMs }.get(Calendar.DAY_OF_WEEK)
        val d = (dow + 5) % 7 // Mon=0
        t[d]++
        if (c.state == "present") p[d]++
    }
    return (0 until 7).map { if (t[it] > 0) p[it].toDouble() / t[it] else null }
}

/** One day of the current week, as the Today screen's circles show it. */
data class WeekDay(val label: String, val epochDay: Long, val kind: Kind, val present: Int, val marked: Int, val total: Int) {
    enum class Kind { Rate, Free, Pending, Future }
    val rate: Double get() = if (marked > 0) present.toDouble() / marked else 0.0
}

/**
 * Monday..Sunday of this week from the real classes on each date:
 * a percentage only for days whose classes were actually marked, [WeekDay.Kind.Free]
 * for past days with no classes at all (no fake 100%), and [WeekDay.Kind.Future] ahead.
 */
fun currentWeek(history: List<ScheduledClass>, schedule: List<ScheduledClass>, now: Long = System.currentTimeMillis()): List<WeekDay> {
    val zone = java.time.ZoneId.systemDefault()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    val byDay = (history + schedule)
        .distinctBy { it.code + "@" + it.startMs }
        .groupBy { java.time.Instant.ofEpochMilli(it.startMs).atZone(zone).toLocalDate() }
    val labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    return (0 until 7).map { i ->
        val d = monday.plusDays(i.toLong())
        val cs = byDay[d].orEmpty().filter { it.state != "cancelled" }
        val marked = cs.count { it.marked() }
        val present = cs.count { it.state == "present" }
        val kind = when {
            d.isAfter(today) -> WeekDay.Kind.Future
            cs.isEmpty() -> WeekDay.Kind.Free
            marked == 0 -> WeekDay.Kind.Pending
            else -> WeekDay.Kind.Rate
        }
        WeekDay(labels[i], d.toEpochDay(), kind, present, marked, cs.size)
    }
}

/** Consecutive "present" classes, counting back from the most recent marked class. */
fun presentStreak(history: List<ScheduledClass>): Int =
    history.filter { it.marked() }.sortedByDescending { it.startMs }.takeWhile { it.state == "present" }.size
