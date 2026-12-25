package com.student.amizoneplus.data

import android.content.Context
import com.student.amizoneplus.work.Notifier

/**
 * Single place that knows how to refresh: fetch from Amizone, keep previous
 * values for sections that failed, cache, then update alerts and reminders.
 * Used by both the UI and the background worker.
 */
class Repository private constructor(context: Context) {
    val storage = Storage(context)
    val client = AmizoneClient { storage.loadCredentials() }
    val lms = Lms(client)
    private val app = context.applicationContext

    suspend fun refreshAll(): AmizoneData {
        val fresh = client.fetchAll()
        val old = storage.loadCache()
        val merged = fresh.copy(
            profile = fresh.profile?.let { if (it.enrollmentNo.isEmpty()) it.copy(enrollmentNo = old?.profile?.enrollmentNo.orEmpty()) else it } ?: old?.profile,
            exams = fresh.exams ?: old?.exams,
            courses = fresh.courses.ifEmpty { old?.courses.orEmpty() },
            attendance = fresh.attendance.ifEmpty { old?.attendance.orEmpty() },
            schedule = if ("Timetable" in fresh.errors) old?.schedule.orEmpty() else fresh.schedule,
            history = mergeHistory(old?.history.orEmpty() + old?.schedule.orEmpty(), fresh.history + fresh.schedule),
            results = fresh.results?.let { withPastSemesters(it, old?.results) } ?: old?.results,
            notices = fresh.notices.ifEmpty { old?.notices.orEmpty() },
            credits = fresh.credits.ifEmpty { old?.credits.orEmpty() },
            hours = fresh.hours.ifEmpty { old?.hours.orEmpty() },
        )
        if (fresh.emailPassword.isNotEmpty()) storage.saveSecret("email_pw", fresh.emailPassword)
        storage.saveCache(merged)
        Notifier.process(app, merged, storage.loadSettings(), storage)
        return merged
    }

    /**
     * Amizone's Results page only lists the latest semester's subjects. The earlier ones are
     * looked up once and then kept, unless that semester's SGPA changes (a back paper cleared).
     */
    private suspend fun withPastSemesters(r: Results, old: Results?): Results {
        val latest = r.latest.ifEmpty { r.semesters.lastOrNull()?.key.orEmpty() }
        val sgpaWas = old?.semesters.orEmpty().associate { it.key to it.sgpa }
        val map = LinkedHashMap<String, List<CourseResult>>()
        for (s in r.semesters) {
            val kept = old?.bySemester?.get(s.key)?.takeIf { sgpaWas[s.key] == s.sgpa }
            val list = when {
                s.key == latest && r.courses.isNotEmpty() -> r.courses
                kept != null -> kept
                else -> runCatching { client.semesterCourses(s.key) }.getOrDefault(emptyList())
                    // If Amizone ignored the choice and sent the latest semester again, don't mislabel it.
                    .takeIf { l -> l.map { it.code } != r.courses.map { it.code } }.orEmpty()
            }
            if (list.isNotEmpty()) map[s.key] = list
        }
        return r.copy(latest = latest, bySemester = map)
    }

    /**
     * Amizone only hands back classes from today on, so the app keeps its own record:
     * every class it has seen up to today, newest marks winning, for the last 120 days.
     */
    private fun mergeHistory(old: List<ScheduledClass>, fresh: List<ScheduledClass>): List<ScheduledClass> {
        val endOfToday = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 23); set(java.util.Calendar.MINUTE, 59); set(java.util.Calendar.SECOND, 59)
        }.timeInMillis
        val floor = System.currentTimeMillis() - 120L * 86_400_000
        val byKey = LinkedHashMap<String, ScheduledClass>()
        for (c in old + fresh) if (c.startMs in floor..endOfToday) byKey[c.code + "@" + c.startMs] = c
        return byKey.values.sortedBy { it.startMs }
    }

    companion object {
        @Volatile private var instance: Repository? = null
        fun get(context: Context): Repository =
            instance ?: synchronized(this) { instance ?: Repository(context).also { instance = it } }
    }
}
