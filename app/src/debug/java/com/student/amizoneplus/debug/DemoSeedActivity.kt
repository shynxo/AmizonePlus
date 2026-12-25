package com.student.amizoneplus.debug

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.student.amizoneplus.MainActivity
import com.student.amizoneplus.data.*

/**
 * Debug builds only (not in the release APK). Seeds a made-up student so every screen can be
 * checked on an emulator with the network off:
 *
 *   adb shell am start -n com.student.amizoneplus.native/com.student.amizoneplus.debug.DemoSeedActivity
 *
 * A class is on right now, two later ones clash, and there's enough history for badges.
 */
class DemoSeedActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val st = Storage(applicationContext)
        val min = 60_000L; val day = 86_400_000L
        val now = System.currentTimeMillis()
        val dayStart = java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
        val subjects = listOf(
            Triple("CSE201", "Object Oriented Programming Using C++", "Dr Demo Teacher[100001]"),
            Triple("CSE205", "Data Structures Using C", "Prof. Sample Name[100002]"),
            Triple("MATH201", "Applied Mathematics- III", "Dr Example Person[100003]"),
            Triple("ECE204", "Digital Electronics and Computer Organisation", "Dr Placeholder With A Fairly Long Name[100004]"),
            Triple("EVS142", "Environmental Studies- I", "Ms Demo Faculty[100005]"),
            Triple("LANG231", "Elementary German- III", "Mr Test Teacher[100006]"),
        )
        fun cls(i: Int, s: Long, len: Long, state: String, room: String = "E2-30${i + 1}") =
            subjects[i].let { (c, n, f) -> ScheduledClass(c, n, s, s + len * min, f, room, state) }
        val history = (1..27).flatMap { d ->
            val base = dayStart - d * day
            val dow = java.util.Calendar.getInstance().apply { timeInMillis = base }.get(java.util.Calendar.DAY_OF_WEEK)
            if (dow == java.util.Calendar.SUNDAY || dow == java.util.Calendar.SATURDAY) emptyList()
            else (0..4).map { k -> cls((k + d) % 6, base + (8 * 60 + 15 + k * 65) * min, 55, when { d == 9 && k == 2 -> "cancelled"; d in 11..12 && k < 3 -> "absent"; d == 4 && k == 4 -> "absent"; else -> "present" }, if (k == 3) "E1-LAB2" else "E2-20$k") }
        }
        val today = listOf(
            cls(4, now - 150 * min, 55, "present"),
            cls(2, now - 25 * min, 55, "pending"),
            cls(0, now + 40 * min, 50, "pending", "E1-OLA2"), cls(0, now + 95 * min, 50, "pending", "E1-OLA2"),
            cls(1, now + 160 * min, 55, "pending"), cls(3, now + 175 * min, 55, "pending"),
            cls(5, now + 260 * min, 55, "cancelled"),
        ).filter { it.startMs in dayStart until dayStart + day }
        val week = (1..6).flatMap { d -> (0..3).map { k -> cls((k + d) % 6, dayStart + d * day + (9 * 60 + k * 65) * min, 55, "pending") } }
        val att = listOf(38 to 42, 31 to 40, 27 to 39, 40 to 40, 9 to 14, 0 to 0)
        st.saveCredentials(Credentials("demo", "demo"))
        st.saveCache(AmizoneData(
            profile = Profile("Demo Studentname", "B.Tech. Computer Science & Engineering", "2025-2029", "A0000000000", "demo@example.com"),
            attendance = subjects.mapIndexed { i, (c, n, _) -> AttendanceRecord(c, n, att[i].first, att[i].second) },
            schedule = today + week, history = history,
            exams = ExamSchedule("Mid semester examination", listOf(ScheduledExam("CSE205", "Data Structures Using C", now + 2 * day, "Regular", "E2 Block"), ScheduledExam("ECE204", "Digital Electronics and Computer Organisation", now + 5 * day, "Regular", "E3 Block"))),
            courses = subjects.mapIndexed { i, (c, n, _) -> Course(c, n, "Core", att[i].first, att[i].second, Internals(21.5, 30.0), null) },
            results = demoResults(listOf(CourseResult("CSE101", "Introduction to Programming", "A+", 10.0, 4.0, 10.0), CourseResult("MATH101", "Applied Mathematics- I", "A", 9.0, 4.0, 10.0), CourseResult("PHY101", "Engineering Physics", "A", 9.0, 3.0, 10.0), CourseResult("EVS101", "Communication Skills- I", "A+", 10.0, 1.0, 10.0))),
            fetchedAt = now,
        ))
        // --ei seen 0 shows "What's new" (or, signed out, the tour); by default neither.
        st.seenVersion = intent.getIntExtra("seen", com.student.amizoneplus.BuildConfig.VERSION_CODE)
        if (intent.getBooleanExtra("fresh", true)) st.earnedBadges = emptyMap()
        st.clashesDone = emptySet()
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}

/** Made-up grades: a few semesters with the usual mix, one with a back paper, and one Amizone "didn't send". */
private fun demoResults(first: List<CourseResult>): Results {
    fun c(code: String, name: String, g: String, gp: Double, cr: Double) = CourseResult(code, name, g, gp, cr, 100.0, "31/01/2026")
    val two = listOf(c("CSE102", "Object Oriented Programming using C++", "B+", 7.0, 4.0), c("MATH102", "Applied Mathematics- II", "D", 4.0, 4.0), c("ECE104", "Basic Electronics Engineering", "A-", 8.0, 3.0), c("BC102", "Communication Skills- II", "A", 9.0, 1.0), c("CSE122", "Object Oriented Programming Lab", "A+", 10.0, 1.5))
    val four = listOf(c("CSE207", "Data Structures using C", "A-", 8.0, 5.0), c("CSIT124", "Computer Architecture and Assembly Language", "A", 9.0, 5.0), c("ES203", "Switching Theory and Logic Design", "A+", 10.0, 4.0), c("MATH211", "Discrete Mathematics", "B", 6.0, 4.0), c("ETTP100", "Term Paper", "A", 9.0, 1.0))
    return Results(four, listOf(SemesterResult("1", 7.6, 0.0, "0"), SemesterResult("2", 6.92, 7.27, "1"), SemesterResult("3", 8.1, 7.55, "0"), SemesterResult("4", 8.44, 7.78, "0")),
        latest = "4", bySemester = mapOf("1" to first, "2" to two, "4" to four))
}
