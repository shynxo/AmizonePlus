package com.student.amizoneplus.logic

import com.student.amizoneplus.data.AmizoneData
import com.student.amizoneplus.data.ScheduledClass
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How hard a badge is to get; also the metal its rim is made of. */
enum class Tier(val label: String) { Bronze("Common"), Silver("Rare"), Gold("Epic"), Holo("Legendary") }

enum class Shelf(val label: String, val note: String) {
    Showing("Showing up", "You were there. Physically, at least."),
    Crimes("Crimes", "We're not mad. Just impressed."),
    Brains("Brains", "Proof that something went in."),
}

/** The drawing in the middle of a badge (see BadgeArt). */
enum class Art { Alarm, Chair, Building, Crown, Heart, Flask, Bolt, Flame, Calendar, Moon, Ghost, Skull, Tightrope, Phoenix, Coffee, Rocket, Grade, Shield, Book, Mask, Star, Donut, Eight, Cloud }

/**
 * One badge. Everything comes from your real Amizone record; [have] / [need] is how far along
 * you are, and once earned it's yours for good, even if the numbers dip later.
 */
data class Badge(
    val id: String,
    val title: String,
    val how: String,      // what it takes
    val roast: String,    // what it says once you have it
    val shelf: Shelf,
    val tier: Tier,
    val art: Art,
    val hue: Long,
    val have: Int,
    val need: Int,
    val unit: String = "",
    val earnedAt: Long? = null,
) {
    val earned get() = earnedAt != null
    val progress get() = if (need <= 0) 0f else (have.toFloat() / need).coerceIn(0f, 1f)
    /** Reached right now, whether or not it has been handed over yet. */
    val reached get() = have >= need
}

private fun ScheduledClass.isMarked() = state == "present" || state == "absent"
private fun ScheduledClass.date(zone: ZoneId): LocalDate = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()

private const val CORAL = 0xFFF06A55
private const val SUN = 0xFFF7C54A
private const val PERI = 0xFF8C90F7
private const val SKY = 0xFFBDE9F4
private const val SAGE = 0xFFC6D4CB
private const val MINT = 0xFF8FDCAA
private const val PINK = 0xFFF7A8C4
private const val NIGHT = 0xFF4A4C8F

/** Every badge there is, with your progress. [earned] is what you already own (id → when). */
fun badgeShelf(data: AmizoneData?, threshold: Int, earned: Map<String, Long>): List<Badge> {
    val zone = ZoneId.systemDefault()
    val marked = (data?.history.orEmpty() + data?.schedule.orEmpty()).distinctBy { it.code + "@" + it.startMs }
        .filter { it.isMarked() }.sortedBy { it.startMs }
    val present = marked.filter { it.state == "present" }
    val byDay = marked.groupBy { it.date(zone) }
    val held = data?.attendance.orEmpty().filter { it.held > 0 }
    val totalAttended = maxOf(held.sumOf { it.attended }, present.size)
    val totalMissed = maxOf(held.sumOf { it.held - it.attended }, marked.size - present.size)

    // Best run of presents, and the best run that came right after an absence.
    var best = 0; var run = 0; var comeback = 0; var afterMiss = false
    for (c in marked) {
        if (c.state == "present") { run++; best = maxOf(best, run); if (afterMiss) comeback = maxOf(comeback, run) }
        else { run = 0; afterMiss = true }
    }
    val hourOf = { c: ScheduledClass -> Instant.ofEpochMilli(c.startMs).atZone(zone).hour }
    val endHour = { c: ScheduledClass -> Instant.ofEpochMilli(c.endMs).atZone(zone).let { it.hour * 60 + it.minute } }
    val perfectWeeks = marked.groupBy { it.date(zone).with(DayOfWeek.MONDAY) }
        .count { (monday, cs) -> cs.size >= 5 && cs.all { it.state == "present" } && monday.plusDays(5) <= LocalDate.now(zone) }
    val busiest = byDay.values.maxOfOrNull { d -> d.count { it.state == "present" } } ?: 0
    val fullMondays = byDay.count { (d, cs) -> d.dayOfWeek == DayOfWeek.MONDAY && cs.all { it.state == "present" } }
    val fridayLast = byDay.count { (d, cs) -> d.dayOfWeek == DayOfWeek.FRIDAY && cs.maxBy { it.startMs }.state == "present" }
    val bunkDays = byDay.count { (_, cs) -> cs.size >= 3 && cs.none { it.state == "present" } }
    val cancelled = (data?.history.orEmpty() + data?.schedule.orEmpty()).distinctBy { it.code + "@" + it.startMs }
        .count { it.state == "cancelled" && it.startMs < System.currentTimeMillis() }
    val edge = held.count { it.held >= 8 && percent(it.attended, it.held) in threshold.toDouble()..(threshold + 2.5) }
    val sems = data?.results?.semesters.orEmpty()
    val cgpa = sems.lastOrNull()?.cgpa ?: 0.0
    val jumps = sems.map { it.sgpa }.filter { it > 0 }.zipWithNext { a, b -> b - a }
    // "0", "-", "None" or nothing at all means no back papers.
    fun clean(s: String) = s.trim().trim('-').let { it.isEmpty() || it == "0" || it.equals("none", true) || it.equals("nil", true) || it.equals("na", true) }
    val cleanSems = sems.takeLastWhile { clean(it.backPapers) && it.sgpa > 0 }.size
    val topGrades = (data?.results?.let { r -> r.bySemester.values.flatten().ifEmpty { r.courses } }).orEmpty().count { it.gradePoint >= 9 }
    val onTrack = held.count { percent(it.attended, it.held) >= threshold }

    fun b(id: String, title: String, how: String, roast: String, shelf: Shelf, tier: Tier, art: Art, hue: Long, have: Int, need: Int, unit: String = "") =
        Badge(id, title, how, roast, shelf, tier, art, hue, have.coerceIn(0, need.coerceAtLeast(1)), need.coerceAtLeast(1), unit, earned[id])

    return listOf(
        // Showing up
        b("life", "Proof of Life", "Get marked present once.", "The biometric recognised you. That makes one of us.", Shelf.Showing, Tier.Bronze, Art.Heart, PINK, present.size, 1, "class"),
        b("npc", "Certified NPC", "10 classes in a row without missing one.", "Shows up. Says nothing. Leaves.", Shelf.Showing, Tier.Bronze, Art.Bolt, SUN, best, 10, "in a row"),
        b("furniture", "Furniture", "25 classes in a row.", "The bench has your shape now. It misses you on weekends.", Shelf.Showing, Tier.Silver, Art.Chair, SAGE, best, 25, "in a row"),
        b("building", "Part of the Building", "50 classes in a row.", "Maintenance has added you to the asset list.", Shelf.Showing, Tier.Holo, Art.Building, SKY, best, 50, "in a row"),
        b("week", "Main Character Week", "Attend every single class of a week.", "A whole week. Not one proxy. Who even are you?", Shelf.Showing, Tier.Silver, Art.Crown, SUN, perfectWeeks, 1, "week"),
        b("8am", "8 AM Survivor", "Make it to 5 classes that start before 9.", "Eyes open, brain still buffering.", Shelf.Showing, Tier.Silver, Art.Alarm, CORAL, present.count { hourOf(it) < 9 }, 5, "early classes"),
        b("late", "Last One Standing", "Attend 5 classes that end after 4 PM.", "The guard knows your name. You know the guard's lunch schedule.", Shelf.Showing, Tier.Bronze, Art.Moon, NIGHT, present.count { endHour(it) > 16 * 60 }, 5, "late classes"),
        b("marathon", "Touch Grass", "Attend 6 classes in one day.", "Six in a day. Please go outside.", Shelf.Showing, Tier.Gold, Art.Coffee, MINT, busiest, 6, "in a day"),
        b("monday", "Monday Enjoyer", "Attend every class on 3 Mondays.", "Medical science would like a word.", Shelf.Showing, Tier.Gold, Art.Calendar, PERI, fullMondays, 3, "Mondays"),
        b("friday", "Friday Loyalist", "Sit through the last class on 3 Fridays.", "Everyone else was already on the metro.", Shelf.Showing, Tier.Silver, Art.Donut, PINK, fridayLast, 3, "Fridays"),
        b("lab", "Lab Rat", "Attend 10 lab periods.", "Copied the readings with real confidence.", Shelf.Showing, Tier.Bronze, Art.Flask, MINT, present.count { isLab(it.room) }, 10, "lab periods"),
        b("century", "Rent-Free", "Attend 100 classes in all.", "You basically live here. Rent is due on the 5th.", Shelf.Showing, Tier.Gold, Art.Rocket, SKY, totalAttended, 100, "classes"),
        // Crimes
        b("ghost", "Ghost Protocol", "Miss 5 classes.", "Seen by no one. Not even the biometric.", Shelf.Crimes, Tier.Bronze, Art.Ghost, PERI, totalMissed, 5, "missed"),
        b("massbunk", "Mass Bunk Veteran", "Miss every class on a day that had 3 or more.", "The group chat voted. Democracy won.", Shelf.Crimes, Tier.Silver, Art.Mask, CORAL, bunkDays, 1, "day"),
        b("edge", "Living on the Edge", "Hold a subject within 2.5% above your target.", "One fever away from disaster. Beautiful.", Shelf.Crimes, Tier.Gold, Art.Tightrope, SUN, edge, 1, "subject"),
        b("comeback", "Villain Redemption", "Miss a class, then attend the next 12 in a row.", "Nobody asked for a redemption arc, yet here we are.", Shelf.Crimes, Tier.Silver, Art.Phoenix, CORAL, comeback, 12, "in a row"),
        b("free", "Freedom Fighter", "Have 3 classes cancelled on you.", "You did nothing. You are a national hero.", Shelf.Crimes, Tier.Bronze, Art.Cloud, SKY, cancelled, 3, "cancelled"),
        // Brains
        b("gang", "$threshold% Gang", "Every subject at or above your target.", "Debarred? In this economy?", Shelf.Brains, Tier.Gold, Art.Shield, MINT, onTrack, held.size.coerceAtLeast(1), "subjects"),
        b("weapon", "Academic Weapon", "Reach a CGPA of 8.", "Your notes PDF has more readers than most novels.", Shelf.Brains, Tier.Gold, Art.Flame, CORAL, (cgpa * 10).toInt(), 80),
        b("linkedin", "LinkedIn Final Boss", "Reach a CGPA of 9.", "\"Humbled and honoured to announce…\"", Shelf.Brains, Tier.Holo, Art.Star, SUN, (cgpa * 10).toInt(), 90),
        b("glowup", "Glow Up", "Raise your SGPA by 0.5 in one semester.", "New semester, new personality, same hoodie.", Shelf.Brains, Tier.Silver, Art.Rocket, PINK, ((jumps.maxOrNull() ?: 0.0) * 10).toInt(), 5),
        b("plot", "Plot Twist", "Watch your SGPA fall by 0.5 and carry on.", "Character development. Very expensive character development.", Shelf.Brains, Tier.Bronze, Art.Skull, NIGHT, (-(jumps.minOrNull() ?: 0.0) * 10).toInt(), 5),
        b("clean", "Clean Sheet", "2 semesters in a row with no back papers.", "The exam cell has never heard of you. Keep it that way.", Shelf.Brains, Tier.Silver, Art.Book, SAGE, cleanSems, 2, "semesters"),
        b("grades", "Teacher's Pet", "Score 9 or more grade points in 4 subjects.", "Reminds the teacher about homework. Sleeps peacefully.", Shelf.Brains, Tier.Gold, Art.Grade, PERI, topGrades, 4, "subjects"),
    )
}

/** Lab rooms have "LA" in their name (E1-OLA2, LAB-3…). */
private fun isLab(room: String) = room.uppercase().contains("LA")

/** "7 / 10 in a row", "7.4 / 8 CGPA": where a badge you don't have yet stands. */
fun Badge.progressLine(): String = when (id) {
    "weapon", "linkedin" -> "CGPA %.1f of %.0f".format(have / 10.0, need / 10.0)
    "glowup" -> "Best rise so far +%.1f of 0.5".format(have / 10.0)
    "plot" -> "Biggest drop so far %.1f of 0.5".format(have / 10.0)
    else -> "$have of $need $unit".trim()
}
