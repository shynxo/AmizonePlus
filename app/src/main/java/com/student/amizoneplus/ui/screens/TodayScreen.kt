package com.student.amizoneplus.ui.screens

import androidx.compose.ui.draw.drawBehind
import com.student.amizoneplus.ui.kit.SquircleShape
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.animation.core.tween
import com.student.amizoneplus.ui.pets.perch
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.student.amizoneplus.data.ScheduledClass
import com.student.amizoneplus.logic.creditsFor
import com.student.amizoneplus.logic.badgeShelf
import com.student.amizoneplus.logic.percent
import com.student.amizoneplus.logic.presentStreak
import com.student.amizoneplus.logic.statusText
import com.student.amizoneplus.logic.currentWeek
import com.student.amizoneplus.ui.UiState
import com.student.amizoneplus.ui.kit.AreaChart
import com.student.amizoneplus.ui.kit.ArrowButton
import com.student.amizoneplus.ui.kit.Avatar
import com.student.amizoneplus.ui.kit.Card
import com.student.amizoneplus.ui.kit.Chip
import com.student.amizoneplus.ui.kit.CircleButton
import com.student.amizoneplus.ui.kit.CountUp
import com.student.amizoneplus.ui.kit.CountdownChip
import com.student.amizoneplus.ui.kit.DayCircles
import com.student.amizoneplus.ui.kit.DropdownPill
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.PairCards
import com.student.amizoneplus.ui.kit.Rise
import com.student.amizoneplus.ui.kit.SectionLabel
import com.student.amizoneplus.ui.kit.SelectorPill
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.Tone
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.kit.progressPill
import com.student.amizoneplus.ui.shell.LocalMenu
import com.student.amizoneplus.ui.shell.PlainPage
import com.student.amizoneplus.ui.shell.Route
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

fun sameDay(a: Long, b: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

fun hm(ms: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ms))

/** Daily attendance rate (0..1) for each day with marked classes, oldest first. */
private fun dailySeries(history: List<ScheduledClass>): List<Pair<Long, Float>> =
    history.filter { it.state == "present" || it.state == "absent" }
        .groupBy { Calendar.getInstance().apply { timeInMillis = it.startMs }.let { c -> c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR) } }
        .map { (_, cs) -> cs.first().startMs to cs.count { it.state == "present" }.toFloat() / cs.size }
        .sortedBy { it.first }

/**
 * The daily attendance curve with what it means spelled out: a heading, % marks up the side
 * (with the target line), and the days along the bottom.
 */
@Composable
private fun LabelledAttendanceChart(series: List<Pair<Long, Float>>, highlight: Int?, target: Int) {
    val ink = P.onHero
    val chartH = 140.dp
    val big = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)
    val small = Type.caption.copy(fontSize = 11.sp(), lineHeight = 13.sp())
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("Daily attendance", Type.label, color = ink, modifier = Modifier.weight(1f))
            highlight?.let { i ->
                T("%.0f%% on %s".format(series[i].second * 100, java.text.SimpleDateFormat("EEE d", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(Date(series[i].first))),
                    small, color = ink, maxLines = 1)
            }
        }
        T("Share of each day's marked classes you attended", small, color = ink.copy(alpha = 0.7f), modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
        Row(Modifier.fillMaxWidth()) {
            // % marks, placed where the chart draws those values.
            val marks = listOfNotNull(1f to "100%", (target / 100f) to "$target%", (0.5f to "50%").takeIf { kotlin.math.abs(target - 50) >= 12 }, 0f to "0%")
            Box(Modifier.width(38.dp * big).height(chartH)) {
                marks.forEach { (v, label) ->
                    T(label, small.copy(fontWeight = if (label == "$target%") androidx.compose.ui.text.font.FontWeight.Bold else null),
                        color = if (label == "$target%") P.sun else ink.copy(alpha = 0.75f), maxLines = 1,
                        // (A high target sits just under "100%" instead of on top of it.)
                        modifier = Modifier.offset(y = maxOf(chartH * com.student.amizoneplus.ui.kit.areaChartY(v),
                            if (v < 1f) chartH * com.student.amizoneplus.ui.kit.areaChartY(1f) + 13.dp * big else 0.dp) - 7.dp))
                }
            }
            AreaChart(
                series.map { it.second }, Modifier.weight(1f).height(chartH), P.coral, highlight,
                lines = listOf(0.5f to ink.copy(alpha = 0.25f), target / 100f to P.sun),
            )
        }
        // Days along the bottom, under their points (thinned out when there are many).
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 38.dp * big + com.student.amizoneplus.ui.kit.CHART_INSET, end = com.student.amizoneplus.ui.kit.CHART_INSET, top = 6.dp).height(16.dp * big)) {
            val n = series.size
            // As many dates as fit without touching (each needs about 54dp, more with large text).
            val fits = (maxWidth / (50.dp * big)).toInt().coerceIn(2, 6).coerceAtMost(n)
            val dated = (0 until fits).map { (it * (n - 1) / (fits - 1f)).roundToInt() }.toSet()
            val step = maxWidth / (n - 1)
            val fmt = java.text.SimpleDateFormat(if (n <= 7) "EEE" else "d MMM", androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
            series.forEachIndexed { i, (d, _) ->
                if (i !in dated) return@forEachIndexed
                val w = 44.dp * big
                val x = when (i) { 0 -> 0.dp; n - 1 -> maxWidth - w; else -> step * i - w / 2 }
                T(fmt.format(Date(d)), small, color = ink.copy(alpha = if (i == highlight) 1f else 0.7f), maxLines = 1,
                    align = when (i) { 0 -> androidx.compose.ui.text.style.TextAlign.Start; n - 1 -> androidx.compose.ui.text.style.TextAlign.End; else -> androidx.compose.ui.text.style.TextAlign.Center },
                    modifier = Modifier.offset(x = x).width(w))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    s: UiState, go: (Route) -> Unit, onRefresh: () -> Unit, onBadges: () -> Unit, banner: (@Composable () -> Unit)?,
    emailPassword: () -> String? = { null },
    onClashDone: (String) -> Unit = {},
    onAvatar: (androidx.compose.ui.geometry.Rect) -> Unit,
) {
    val menu = LocalMenu.current
    val data = s.data
    val t = s.settings.threshold
    // Ticks along, so "NOW", the time bar and clashes stay true while Home is open.
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(10_000); now = System.currentTimeMillis() } }
    val att = data?.attendance.orEmpty()
    val overall = att.sumOf { it.held }.let { h -> if (h > 0) percent(att.sumOf { it.attended }, h) else 0.0 }
    val low = att.filter { it.held > 0 && percent(it.attended, it.held) < t }
    val today = data?.schedule.orEmpty().filter { sameDay(it.startMs, now) }
    val upcoming = data?.schedule.orEmpty().firstOrNull { it.endMs > now && it.state != "cancelled" }
    val live = upcoming != null && upcoming.startMs <= now
    val nextExam = data?.exams?.exams.orEmpty().firstOrNull { (it.timeMs ?: 0) + com.student.amizoneplus.logic.EXAM_LENGTH_MS > now }
    val name = data?.profile?.name ?: s.username ?: ""
    val first = name.substringBefore(' ')
    val shelf = remember(data, t, s.earnedBadges) { badgeShelf(data, t, s.earnedBadges) }
    val badges = shelf.filter { it.earned }.sortedByDescending { it.earnedAt }
    val nextBadge = shelf.filter { !it.earned && it.shelf != com.student.amizoneplus.logic.Shelf.Crimes }.maxByOrNull { it.progress }
    val streak = presentStreak(data?.history.orEmpty())

    var range by remember { mutableStateOf("4 weeks") }
    // Past days plus today's classes marked so far.
    val weekStart = Calendar.getInstance().apply {
        timeInMillis = now; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }.timeInMillis
    // Past days plus today's classes marked so far, over the chosen range.
    val series = dailySeries((data?.history.orEmpty() + data?.schedule.orEmpty().filter { it.startMs <= now }).distinctBy { it.code + "@" + it.startMs })
        .filter { (d, _) -> d >= if (range == "this week") weekStart else weekStart - 21 * 86_400_000L }
    val week = currentWeek(data?.history.orEmpty(), data?.schedule.orEmpty(), now)
    val todayIdx = (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7
    var selDay by remember { mutableIntStateOf((Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7) }
    var i = 0
    val clash = remember(data, s.clashesDone, now / 60_000) {
        com.student.amizoneplus.logic.findClashes(data?.schedule.orEmpty()).firstOrNull { it.to > now && it.id !in s.clashesDone }
    }

    val wide = com.student.amizoneplus.ui.shell.isWide()
    val attendanceCard: @Composable () -> Unit = {
            Column(Modifier.fillMaxWidth().perch().background(P.peri, SquircleShape(30.dp)).padding(20.dp).animateContentSize(tween(Motion.MORPH_MS, easing = Motion.emphasized))) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Shrinks rather than cutting off at large font sizes.
                    androidx.compose.foundation.text.BasicText(
                        "ATTENDANCE", Modifier.weight(1f).padding(end = 8.dp),
                        style = Type.display.copy(fontSize = 38f.sp(), lineHeight = 38f.sp(), color = P.onHero), maxLines = 1,
                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 20f.sp(), maxFontSize = 38f.sp()),
                    )
                    DropdownPill(range, { range = if (range == "4 weeks") "this week" else "4 weeks" }, P.periSoft, P.onHero)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    CountUp(overall, 1, "%", Type.num, P.onHero)
                    androidx.compose.material3.Text("  overall", style = Type.caption, color = P.onHero.copy(alpha = 0.7f), maxLines = 1, softWrap = false,
                        modifier = Modifier.padding(bottom = 8.dp))
                }
                Spacer(Modifier.height(18.dp))
                DayCircles(week, selDay, { selDay = it }, todayIdx = todayIdx)
                androidx.compose.animation.AnimatedContent(selDay, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "dayline") { d ->
                    com.student.amizoneplus.ui.kit.dayLine(week[d], d == todayIdx)?.let {
                        T(it, Type.caption, color = P.onHero.copy(alpha = 0.8f), modifier = Modifier.padding(top = 12.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Spacer(Modifier.height(10.dp))
                if (series.size >= 2) {
                    val hl = series.indexOfFirst { sameDay(it.first, weekStart + selDay * 86_400_000L) }.takeIf { it >= 0 }
                    LabelledAttendanceChart(series, hl, t)
                } else {
                    T("Your daily attendance chart appears once a few classes are marked.", Type.caption, color = P.onHero.copy(alpha = 0.75f),
                        modifier = Modifier.padding(vertical = 12.dp))
                }
                FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Target $t%", Tone.Cream, P.sun)
                    Chip("${low.size} at risk", Tone.Cream, if (low.isEmpty()) P.good else P.coral)
                    Chip("Streak $streak", Tone.Cream, P.sky)
                }
            }
        }
    PlainPage(s.refreshing, onRefresh, banner, aside = if (wide) ({
        Rise(1) { attendanceCard() }
        Rise(2) { UpcomingExamsCard(data?.exams?.exams.orEmpty(), now) { go(Route.Schedule) } }
        Rise(3) { com.student.amizoneplus.ui.kit.StickerWall(listOf("LAST BENCH LEGEND", "1 MORE BUNK", "EXAM TMRW", "NO CAP", "NOTES PLS"), P.lilac, height = 420.dp) }
    }) else null) {
        // Greeting row
        Rise(i++) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                // Tap your initials: Settings / About grows out of this squircle.
                var avatarBox by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
                Box(
                    Modifier
                        .onGloballyPositioned { avatarBox = it.boundsInWindow() }
                        .press({ onAvatar(avatarBox) }, Feel.Select, 0.88f)
                        .semantics { contentDescription = "Settings" },
                ) { Avatar(name.ifEmpty { "A" }, P.sun, 52.dp) }
                T(if (first.isNotEmpty()) "Hi, $first!" else "Hi!", Type.label.copy(fontSize = 18.sp()), modifier = Modifier.weight(1f).padding(start = 14.dp), maxLines = 1)
                com.student.amizoneplus.ui.shell.MenuCircleButton(52.dp)
            }
        }
        Rise(i++) {
            val prof = data?.profile
            AccountPill(
                listOfNotNull(prof?.program?.ifEmpty { null }, prof?.batch?.ifEmpty { null }).joinToString(" · ").ifEmpty { "Amizone ID · ${s.username.orEmpty()}" },
                email = prof?.email.orEmpty(),
                password = emailPassword,
            )
        }

        // Two classes in one slot, today or later this week: say so, loudly, until it's dealt with.
        clash?.let { c -> Rise(i++) { ClashBanner(c, now) { onClashDone(c.id) } } }

        // Alert card (reference "Stabilizing labor cost")
        Rise(i++) {
            Card(onClick = { go(if (upcoming != null || nextExam != null) Route.Schedule else Route.Subjects) }) {
                // Narrow phones: a smaller picture, so the words keep their room.
                val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 350
                Row(horizontalArrangement = Arrangement.spacedBy(if (narrow) 12.dp else 16.dp)) {
                    Box(Modifier.size(if (narrow) 44.dp else 60.dp).background(if (low.isNotEmpty() && upcoming == null) P.coral else P.sun, SquircleShape(20.dp)), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(30.dp).background(P.onHero, SquircleShape(10.dp)), contentAlignment = Alignment.Center) {
                            Icon(when { upcoming != null -> Icons.AutoMirrored.Outlined.EventNote; nextExam != null -> Icons.Outlined.Event; low.isNotEmpty() -> Icons.Outlined.PriorityHigh; else -> Icons.Outlined.TaskAlt },
                                null, tint = P.sun, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        when {
                            upcoming != null -> {
                                // Short name on one line that shrinks to fit, so the card keeps its size at any font scale.
                                val short = com.student.amizoneplus.logic.shortCourseName(upcoming.name)
                                androidx.compose.foundation.text.BasicText(
                                    (if (live) "NOW: " else "NEXT: ") + short.uppercase().replace("OOPS", "OOPs"),
                                    style = Type.headline.copy(fontSize = 27.sp(), color = P.text), maxLines = 1,
                                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 16.sp(), maxFontSize = 27.sp()),
                                )
                                if (!short.equals(upcoming.name, ignoreCase = true))
                                    T(upcoming.name, Type.caption, sub = true, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                                val target = if (live) upcoming.endMs else upcoming.startMs
                                val dayTag = when {
                                    sameDay(upcoming.startMs, now) -> null
                                    sameDay(upcoming.startMs, now + 86_400_000L) -> "Tomorrow"
                                    else -> java.text.SimpleDateFormat("EEE", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(Date(upcoming.startMs))
                                }
                                T(listOfNotNull(dayTag, hm(upcoming.startMs), upcoming.room.takeIf { it.isNotBlank() }?.let { "Room $it" }).joinToString(" · "),
                                    Type.body, sub = true, maxLines = 2, modifier = Modifier.padding(top = 6.dp))
                                // The timer gets its own line, so it never gets squeezed.
                                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                                    T(if (live) "Ends in" else "Starts in", Type.caption, sub = true, maxLines = 1)
                                    if (target - now < 24 * 3_600_000L) CountdownChip(target, if (live) P.skyInk else P.good)
                                    else T(com.student.amizoneplus.logic.daysUntil(upcoming.startMs, now).let { d -> "$d day${if (d == 1) "" else "s"}" }, Type.label, color = P.good)
                                }
                            }
                            nextExam != null -> {
                                // Short name big (OOPs, DSA…), the full name small underneath, like the notification.
                                val short = com.student.amizoneplus.logic.shortCourseName(nextExam.name)
                                // Shrinks to fit rather than cutting the name off ("EXAM: ELECTR…").
                                androidx.compose.foundation.text.BasicText(
                                    "EXAM: ${short.uppercase().replace("OOPS", "OOPs")}",
                                    style = Type.headline.copy(fontSize = 27.sp(), color = P.text), maxLines = 1,
                                    autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 16.sp(), maxFontSize = 27.sp()),
                                )
                                if (!short.equals(nextExam.name, ignoreCase = true))
                                    T(nextExam.name, Type.body, sub = true, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
                                // When first: if the line is too long, it's "Regular" that gets cut, not the date.
                                T(listOfNotNull(nextExam.timeMs?.let { com.student.amizoneplus.logic.examWhen(it, now) }, nextExam.mode.ifBlank { null }).joinToString(" · "),
                                    Type.body, sub = true, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                            }
                            low.isNotEmpty() -> {
                                T("ATTENDANCE AT RISK", Type.headline.copy(fontSize = 27.sp()))
                                T("${low.size} subject${if (low.size > 1) "s are" else " is"} below $t%. Check the semester plan.", Type.body, sub = true, modifier = Modifier.padding(top = 8.dp))
                            }
                            else -> {
                                T("ALL CAUGHT UP", Type.headline.copy(fontSize = 27.sp()))
                                T("No classes or exams coming up. Every subject is above $t%.", Type.body, sub = true, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                    ArrowButton({ go(if (upcoming != null || nextExam != null) Route.Schedule else Route.Subjects) })
                }
            }
        }

        // Periwinkle attendance card (reference "Venue Capacity"); on tablets it has its own column.
        if (!wide) Rise(i++) { attendanceCard() }

        Rise(i++) {
            PairCards(
                left = {
                    Card(Modifier.heightIn(min = 150.dp), onClick = { go(Route.Schedule) }) {
                        T("Classes today", Type.label)
                        T(if (today.isNotEmpty()) "${today.count { it.state == "present" }} marked present" else "Nothing scheduled", Type.caption, sub = true, modifier = Modifier.padding(top = 4.dp))
                        Spacer(Modifier.weight(1f))
                        CountUp(today.count { it.state != "cancelled" }.toDouble(), modifier = Modifier.padding(top = 14.dp))
                    }
                },
                right = {
                    Card(Modifier.heightIn(min = 150.dp), onClick = onBadges) {
                        T("Badges", Type.label)
                        T(nextBadge?.let { "Next: ${it.title}" } ?: "Full set. Go outside.", Type.caption, sub = true, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                        Spacer(Modifier.weight(1f))
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.Bottom) {
                            CountUp(badges.size.toDouble(), modifier = Modifier.weight(1f))
                            // Your latest pins, overlapping like on a bag strap.
                            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                                badges.take(2).forEach { BadgeArt(it, 42.dp) }
                            }
                        }
                    }
                },
            )
        }

        // Tablets: every subject at a glance, right on Home.
        if (wide && att.isNotEmpty()) Rise(i++) { SubjectsGlanceCard(data?.courses.orEmpty(), t) { go(Route.Subjects) } }

        if (low.isNotEmpty()) Rise(i++) { SectionLabel("NEEDS ATTENTION") }
        low.forEach { a ->
            Rise(i++) {
                com.student.amizoneplus.ui.kit.OutlineRow(a.name.uppercase(), statusText(a.attended, a.held, t, creditsFor(a.code, data, s.settings)), { go(Route.Subjects) }) {
                    Chip("%.0f%%".format(percent(a.attended, a.held)), Tone.Bad)
                }
            }
        }

        if (today.isNotEmpty()) Rise(i++) { SectionLabel("TODAY") }
        ClassTimeline(today, now, showNow = true, startIndex = i)
        if (wide) Rise(i++) { com.student.amizoneplus.ui.kit.StickerWall(listOf("75% GANG", "PROXY?", "8AM IS A CRIME", "CANTEEN > CLASS", "SIR I WAS PRESENT"), P.sun, height = 360.dp) }
        Rise(i++) {
            val line = remember { com.student.amizoneplus.ui.kit.Quips.footer() }
            T(line, Type.caption, faint = true, align = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        }
    }
}

private fun Float.sp() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Sp)
private fun Int.sp() = this.toFloat().sp()

/**
 * The Amizone ID pill. Tap it to open it in place, showing your Amity email and its
 * password (hidden until you tap the eye). Tap a value to copy it. It grows from a pill into a
 * squircle card on a soft spring, and the arrow turns.
 */
@Composable
private fun AccountPill(text: String, email: String, password: () -> String?) {
    val haptics = com.student.amizoneplus.ui.theme.LocalHaptics.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    val k by androidx.compose.animation.core.animateFloatAsState(
        if (open) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 420f), label = "acct",
    )
    fun copy(label: String, v: String) {
        val cm = ctx.getSystemService(android.content.ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(android.content.ClipData.newPlainText(label, v))
        haptics.success()
        if (android.os.Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(ctx, "$label copied", android.widget.Toast.LENGTH_SHORT).show()
    }
    Column(
        Modifier.perch().fillMaxWidth()
            .background(P.cream, com.student.amizoneplus.ui.kit.SquircleShape(28.dp))
            .animateContentSize(androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 420f)),
    ) {
        Row(
            Modifier.fillMaxWidth().press({ haptics.expand(); open = !open; if (!open) reveal = false })
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.School, null, tint = P.onCream, modifier = Modifier.size(20.dp))
            T(text, Type.label, color = P.onCream, maxLines = 1, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
            Box(Modifier.size(42.dp).background(P.onCream, com.student.amizoneplus.ui.kit.SquircleShape(50)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.KeyboardArrowDown, null, tint = P.cream, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 180f * k })
            }
        }
        if (open) {
            Column(
                Modifier.padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
                    .graphicsLayer { alpha = ((k - 0.3f) / 0.7f).coerceIn(0f, 1f); translationY = -6.dp.toPx() * (1f - k) },
            ) {
                HorizontalDivider(color = P.onCream.copy(alpha = 0.12f), thickness = 0.5.dp)
                AccountLine(Icons.Outlined.Email, "Email", email.ifBlank { "Not found yet" }, onClick = { if (email.isNotBlank()) copy("Email", email) })
                val pw = password()
                AccountLine(
                    Icons.Outlined.Key, "Password",
                    when { pw.isNullOrEmpty() -> "Not found yet"; reveal -> pw; else -> "•".repeat(pw.length.coerceIn(6, 14)) },
                    onClick = { if (!pw.isNullOrEmpty()) copy("Password", pw) },
                ) {
                    if (!pw.isNullOrEmpty()) Box(
                        Modifier.size(36.dp).press({ haptics.select(); reveal = !reveal }, Feel.Select, 0.85f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(if (reveal) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null, tint = P.onCream.copy(alpha = 0.7f), modifier = Modifier.size(19.dp))
                    }
                }
                T("Your Amity email login, from the Amizone dashboard. Tap to copy. Stored encrypted on this phone only.",
                    Type.caption, color = P.onCream.copy(alpha = 0.55f), modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun AccountLine(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, onClick: () -> Unit, end: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).press(onClick, Feel.Tap, 0.98f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = P.onCream.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            T(label, Type.caption, color = P.onCream.copy(alpha = 0.55f))
            T(value, Type.label, color = P.onCream, maxLines = 1)
        }
        end?.invoke()
    }
}

/** Tablets: the next few exams, each with how far away it is. */
@Composable
private fun UpcomingExamsCard(exams: List<com.student.amizoneplus.data.ScheduledExam>, now: Long, onOpen: () -> Unit) {
    val next = exams.filter { (it.timeMs ?: 0) + com.student.amizoneplus.logic.EXAM_LENGTH_MS > now }.sortedBy { it.timeMs ?: Long.MAX_VALUE }.take(5)
    Card(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("UPCOMING EXAMS", Type.title, modifier = Modifier.weight(1f))
            T("${next.size}", Type.caption, sub = true)
        }
        if (next.isEmpty()) T("No exams scheduled.", Type.body, sub = true, modifier = Modifier.padding(top = 10.dp))
        next.forEachIndexed { i, e ->
            if (i > 0) androidx.compose.material3.HorizontalDivider(color = P.line, thickness = 0.5.dp)
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    T(com.student.amizoneplus.logic.shortCourseName(e.name).replace("OOPS", "OOPs"), Type.label, maxLines = 1)
                    T(e.name, Type.caption, sub = true, maxLines = 1)
                }
                T(e.timeMs?.let { com.student.amizoneplus.logic.examWhen(it, now) } ?: "date tba", Type.caption,
                    color = P.warn, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

/** Tablets: every subject's attendance as a compact two-column list. */
@Composable
private fun SubjectsGlanceCard(courses: List<com.student.amizoneplus.data.Course>, t: Int, onOpen: () -> Unit) {
    val list = courses.filter { it.held > 0 }.sortedBy { percent(it.attended, it.held) }
    Card(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T("SUBJECTS", Type.title, modifier = Modifier.weight(1f))
            T("lowest first", Type.caption, sub = true)
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            list.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    pair.forEach { c ->
                        val p = percent(c.attended, c.held).toFloat()
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                T(com.student.amizoneplus.logic.shortCourseName(c.name, 12).replace("OOPS", "OOPs"), Type.label, maxLines = 1, modifier = Modifier.weight(1f))
                                T("${p.toInt()}%", Type.label, color = if (p < t) P.bad else P.text)
                            }
                            Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(6.dp).drawBehind {
                                progressPill(p / 100f, P.cardRaised, if (p < t) P.bad else P.coral)
                            })
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
