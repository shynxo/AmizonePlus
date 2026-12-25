package com.student.amizoneplus.ui.screens

import com.student.amizoneplus.ui.kit.SquircleShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import kotlinx.coroutines.flow.first
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.ui.UiState
import com.student.amizoneplus.ui.kit.Caps
import com.student.amizoneplus.ui.kit.Card
import com.student.amizoneplus.ui.kit.Chip
import com.student.amizoneplus.ui.kit.ClockDial
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.Rise
import com.student.amizoneplus.ui.kit.Segmented
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.Tone
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.shell.HeroPage
import com.student.amizoneplus.ui.shell.MenuButton
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

@Composable
fun ScheduleScreen(s: UiState, onRefresh: () -> Unit, banner: (@Composable () -> Unit)?, focusTab: String? = null, onFocusHandled: () -> Unit = {}) {
    var tab by remember { mutableStateOf(focusTab ?: "classes") }
    LaunchedEffect(focusTab) { if (focusTab != null) { tab = focusTab; onFocusHandled() } }
    var day by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val exams = s.data?.exams?.exams.orEmpty()
    // The past week (kept from earlier refreshes) and the week ahead.
    val days = remember { List(PAST_DAYS + 7) { i -> Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, i - PAST_DAYS) }.timeInMillis } }
    val all = remember(s.data) {
        (s.data?.schedule.orEmpty() + s.data?.history.orEmpty()).distinctBy { it.code + "@" + it.startMs }.sortedBy { it.startMs }
    }
    val classes = all.filter { sameDay(it.startMs, day) }
    val clashes = remember(s.data, day) { com.student.amizoneplus.logic.findClashes(classes) }
    val hot = classes.firstOrNull { it.endMs > now && it.state != "cancelled" }
    val groups = labGroups(classes)
    val hotGroup = groups.firstOrNull { g -> hot != null && hot in g }
    val tz = TimeZone.getDefault().let { z ->
        val off = z.getOffset(now) / 60000
        "UTC" + (if (off >= 0) "+" else "-") + "%d".format(kotlin.math.abs(off) / 60) + (if (off % 60 != 0) ":%02d".format(kotlin.math.abs(off) % 60) else "")
    }

    HeroPage(
        heroColor = P.sage,
        refreshing = s.refreshing,
        onRefresh = onRefresh,
        banner = banner,
        hero = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(if (sameDay(day, now)) "TODAY'S\nTIMING" else SimpleDateFormat("EEEE\nd MMM", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(Date(day)).uppercase(),
                    Type.display, color = P.onHero, modifier = Modifier.weight(1f))
                MenuButton()
            }
            Box(Modifier.fillMaxWidth().padding(top = 18.dp), contentAlignment = Alignment.Center) {
                ClockDial(
                    groups.flatMap { g -> g.map { com.student.amizoneplus.ui.kit.ClockArc(it.startMs, it.endMs, g == hotGroup, lab = g.size > 1, cancelled = it.state == "cancelled") } },
                    // As wide as the page, but never so tall that it can't be seen whole (small sideways phones, foldables).
                    Modifier.widthIn(max = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.62f).dp).fillMaxWidth().aspectRatio(1f),
                    links = groups.filter { it.size > 1 }.flatMap { g -> g.zipWithNext { a, b -> com.student.amizoneplus.ui.kit.ClockArc(a.endMs, b.startMs, g == hotGroup, lab = true) } },
                )
            }
            ClockLegend(
                hot = hotGroup != null,
                plain = groups.any { g -> g != hotGroup && g.size == 1 && g[0].state != "cancelled" },
                lab = groups.any { g -> g != hotGroup && g.size > 1 },
                cancelled = classes.any { it.state == "cancelled" },
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.background(P.onHero.copy(alpha = 0.08f), SquircleShape(50)).padding(horizontal = 14.dp, vertical = 8.dp)) { T(tz, Type.label, color = P.onHero) }
                Box(Modifier.weight(1f))
                Box(Modifier.background(P.onHero.copy(alpha = 0.08f), SquircleShape(50)).padding(horizontal = 14.dp, vertical = 8.dp)) {
                    T(SimpleDateFormat("HH:mm:ss", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(Date(now)), Type.label, color = P.onHero)
                }
            }
            if (com.student.amizoneplus.ui.shell.isWide()) com.student.amizoneplus.ui.kit.StickerWall(listOf("8AM IS A CRIME", "SLEEPING IN CLASS", "MASS BUNK", "LAB FILE?"), P.sun,
                Modifier.padding(top = 20.dp), height = 320.dp)
        },
    ) {
        Segmented(listOf("classes" to "Timetable", "exams" to (if (exams.isNotEmpty()) "Exams · ${exams.size}" else "Exams")), tab, { tab = it })
        AnimatedContent(tab, transitionSpec = { fadeIn(tween(280, easing = Motion.emphasized)) togetherWith fadeOut(tween(140)) }, label = "tab") { t ->
            Column(verticalArrangement = Arrangement.spacedBy(L.block)) {
                if (t == "classes") {
                    val strip = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = PAST_DAYS - 2)
                    // The chosen day is always whole, never cut by the edge.
                    LaunchedEffect(day) {
                        val i = days.indexOfFirst { sameDay(it, day) }
                        val info = androidx.compose.runtime.snapshotFlow { strip.layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
                        val item = info.visibleItemsInfo.firstOrNull { it.index == i }
                        val end = info.viewportEndOffset - info.afterContentPadding
                        when {
                            i < 0 -> {}
                            item == null -> strip.animateScrollToItem((i - 1).coerceAtLeast(0))
                            item.offset + item.size > end -> strip.animateScrollBy((item.offset + item.size - end).toFloat())
                            item.offset < 0 -> strip.animateScrollBy(item.offset.toFloat())
                        }
                    }
                    // Runs to the screen's edges, past the page margin.
                    androidx.compose.foundation.lazy.LazyRow(
                        Modifier.layout { m, c ->
                            val out = L.page.roundToPx()
                            val p = m.measure(c.copy(minWidth = c.maxWidth + out * 2, maxWidth = c.maxWidth + out * 2))
                            layout(c.maxWidth, p.height) { p.place(-out, 0) }
                        },
                        state = strip, horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = L.page),
                    ) {
                        items(days.size) { i ->
                            val d = days[i]
                            val f = SimpleDateFormat("EEE d", androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
                            val active = sameDay(d, day)
                            val onDay = all.filter { sameDay(it.startMs, d) && it.state != "cancelled" }
                            val past = i < PAST_DAYS
                            // Past days: green if you made every marked class, red if you missed one.
                            val dot = when {
                                onDay.isEmpty() -> null
                                onDay.any { it.state == "absent" } -> P.bad
                                onDay.any { it.state == "present" } -> P.good
                                active -> P.coral
                                else -> P.sub
                            }
                            Row(
                                Modifier.press({ day = d }, if (active) Feel.None else Feel.Select, 0.94f)
                                    .background(if (active) P.cream else Color.Transparent, SquircleShape(50))
                                    .border(1.dp, if (active) P.cream else P.line, SquircleShape(50))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Caps(when (i) { PAST_DAYS -> "Today"; PAST_DAYS - 1 -> "Yesterday"; else -> f.format(Date(d)) }, if (active) P.onCream else if (past) P.sub else P.text)
                                if (dot != null) Box(Modifier.padding(start = 8.dp).size(6.dp).background(dot, CircleShape))
                            }
                        }
                    }
                    if (classes.isEmpty()) T(if (day < now && !sameDay(day, now)) "No classes on record for this day." else "No classes on this day.",
                        Type.body, sub = true, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 32.dp))
                    if (day >= now || sameDay(day, now)) clashes.filter { it.to > now }.forEach { ClashBanner(it, now) }
                    ClassTimeline(classes, now, showNow = sameDay(day, now))
                } else {
                    s.data?.exams?.title?.let { T(it.uppercase(), Type.caption, sub = true) }
                    if (exams.isEmpty()) T("No exams scheduled right now.", Type.body, sub = true, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 32.dp))
                    exams.forEachIndexed { i, e ->
                        val past = (e.timeMs ?: Long.MAX_VALUE) + com.student.amizoneplus.logic.EXAM_LENGTH_MS < now
                        val live = e.timeMs?.let { now >= it && !past } == true
                        val left = e.timeMs?.let { com.student.amizoneplus.logic.daysUntil(it, now) }
                        Rise(i) {
                            Card(color = P.card) {
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    Column(
                                        Modifier.width(66.dp).background(if (past) P.cardRaised else P.coral, SquircleShape(20.dp)).padding(vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Caps(e.timeMs?.let { SimpleDateFormat("MMM", Locale.getDefault()).format(Date(it)).uppercase() } ?: "—", if (past) P.sub else P.onHero)
                                        T(e.timeMs?.let { Calendar.getInstance().apply { timeInMillis = it }.get(Calendar.DAY_OF_MONTH).toString() } ?: "?",
                                            Type.num.copy(fontSize = 38.sp, lineHeight = 38.sp), color = if (past) P.sub else P.onHero)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        T(e.name.uppercase(), Type.title, maxLines = 2, faint = past)
                                        T(e.code + (e.timeMs?.let { " · " + SimpleDateFormat("EEE h:mm a", Locale.getDefault()).format(Date(it)) } ?: ""),
                                            Type.caption, sub = true, modifier = Modifier.padding(top = 4.dp))
                                        if (e.location.isNotEmpty()) T(e.location, Type.caption, sub = true, modifier = Modifier.padding(top = 2.dp))
                                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (e.mode.isNotEmpty()) Chip(e.mode, Tone.Lav)
                                            if (!past && left != null) Chip(when { live -> "Now"; left <= 0 -> "Today"; left == 1 -> "Tomorrow"; else -> "In $left days" },
                                                if (left <= 3) Tone.Bad else Tone.Sage)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val PAST_DAYS = 7
