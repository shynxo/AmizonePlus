package com.student.amizoneplus.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.student.amizoneplus.data.ScheduledClass
import com.student.amizoneplus.ui.kit.Card
import com.student.amizoneplus.ui.kit.Chip
import com.student.amizoneplus.ui.kit.Rise
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.Tone
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/* ───────────── Labs ───────────── */

/** Lab rooms have "LA" in their name (E1-OLA2, LAB-3…). */
fun isLabRoom(room: String) = room.uppercase().contains("LA")

/**
 * Classes in time order, with back-to-back periods of the same course in a lab room
 * grouped together. Amizone lists (and marks) them as separate classes, and so does the app;
 * the group only lets the cards and the clock show that they're one lab session.
 */
fun labGroups(classes: List<ScheduledClass>): List<List<ScheduledClass>> {
    val out = ArrayList<MutableList<ScheduledClass>>()
    for (c in classes.sortedBy { it.startMs }) {
        val last = out.lastOrNull()?.lastOrNull()
        val joins = last != null && last.code == c.code && c.code.isNotBlank() &&
            isLabRoom(last.room) && isLabRoom(c.room) &&
            last.state != "cancelled" && c.state != "cancelled" &&
            c.startMs - last.endMs in 0..15 * 60_000L
        if (joins) out.last() += c else out += mutableListOf(c)
    }
    return out
}

/** "Dr D. Ganesh Gopal[315012]" → "Dr D. Ganesh Gopal". */
fun cleanFaculty(s: String) = s.replace(Regex("\\s*\\[[^\\]]*]"), "").replace(Regex("\\s*,\\s*"), ", ").trim()

/* ───────────── Attendance seal ───────────── */

/** Card fills for a marked class. */
val PresentCard = Color(0xFF1D5A3C)
val AbsentCard = Color(0xFF6E1F2B)

enum class Mark { Present, Absent, Unmarked, Live, Upcoming, Cancelled }

fun markOf(c: ScheduledClass, now: Long): Mark = when {
    c.state == "cancelled" -> Mark.Cancelled
    c.state == "present" -> Mark.Present
    c.state == "absent" -> Mark.Absent
    now >= c.endMs -> Mark.Unmarked
    now >= c.startMs -> Mark.Live
    else -> Mark.Upcoming
}

/** A wavy-edged rosette: a circle whose edge ripples [lobes] times. */
private fun rosette(c: Offset, r: Float, lobes: Int = 10, depth: Float = 0.09f): Path = Path().apply {
    val steps = 120
    for (i in 0..steps) {
        val a = i / steps.toFloat() * 2 * PI
        val rr = r * (1f - depth * (1f - cos(lobes * a).toFloat()) / 2f)
        val x = c.x + rr * cos(a).toFloat()
        val y = c.y + rr * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * For a class that isn't marked yet, in the card's top-right corner: a slowly turning dashed
 * grey ring once it's over, and a breathing sky ring while it's on. (Marked classes say
 * present or absent with the card's own colour.)
 */
@Composable
fun AttendanceSeal(mark: Mark, size: Dp = 30.dp) {
    // Present and absent are told by the card's colour; the seal is only for the in-between states.
    if (mark != Mark.Unmarked && mark != Mark.Live) return
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(mark) { pop.snapTo(0.4f); pop.animateTo(1f, spring(0.45f, 420f)) }
    val loop = rememberInfiniteTransition(label = "seal")
    val turn by loop.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "turn")
    val breathe by loop.animateFloat(0.85f, 1.05f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "breathe")
    val label = if (mark == Mark.Live) "Class on now, not marked yet" else "Not marked yet"
    Canvas(
        Modifier.size(size).semantics { contentDescription = label }
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = ((pop.value - 0.4f) / 0.6f).coerceIn(0f, 1f) },
    ) {
        val c = center
        val r = this.size.minDimension / 2
        when (mark) {
            Mark.Unmarked -> {
                rotate(turn) {
                    drawPath(rosette(c, r * 0.92f), P.sub.copy(alpha = 0.9f), style = Stroke(r * 0.14f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.32f, r * 0.24f))))
                }
                drawCircle(P.sub, r * 0.14f, c)
            }
            Mark.Live -> {
                drawCircle(P.skyInk.copy(alpha = 0.25f), r * breathe, c)
                drawCircle(P.skyInk, r * 0.72f, c, style = Stroke(r * 0.16f))
                drawCircle(P.skyInk, r * 0.22f, c)
            }
            else -> Unit
        }
    }
}

/* ───────────── Cards ───────────── */

/** Timeline-style class card: time on the left, details right, attendance seal top-right. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassRow(c: ScheduledClass, onClick: (() -> Unit)? = null, now: Long = System.currentTimeMillis(), lab: Boolean = false, showNow: Boolean = false, clash: Boolean = false) {
    val mark = markOf(c, now)
    val live = mark == Mark.Live || (mark != Mark.Cancelled && c.startMs <= now && now < c.endMs)
    val off = mark == Mark.Cancelled
    // While the class is on, the "now" bar travels down it: at the top when it starts, at the
    // bottom when it ends, with the part that's over washed in sky.
    val riding = live && showNow
    val elapsed = ((now - c.startMs).toFloat() / (c.endMs - c.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
    val sweep = remember(c.startMs, riding) { Animatable(0f) }
    LaunchedEffect(c.startMs, riding) { if (riding) { delay(260); sweep.animateTo(1f, tween(900, easing = com.student.amizoneplus.ui.theme.Motion.emphasized)) } }
    val timeW = timeColumn()
    Box(Modifier.fillMaxWidth()) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TIME_GAP)) {
        Column(Modifier.width(timeW).padding(top = 18.dp)) {
            if (!riding) T(hm(c.startMs), Type.caption, sub = !live, faint = off, color = if (live) P.skyInk else null, maxLines = 1)
            if (!riding) T(hm(c.endMs), Type.caption.copy(fontSize = 12.sp), faint = true, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
        }
        // The whole card takes the attendance colour: green when present, red when absent.
        val tint = when (mark) {
            Mark.Present -> PresentCard
            Mark.Absent -> AbsentCard
            else -> if (live) P.cardRaised else P.card
        }
        Card(Modifier.weight(1f).graphicsLayer { alpha = if (off) 0.6f else 1f }, color = tint, onClick = onClick, padding = 16.dp,
            under = if (!riding) null else ({
                val y = size.height * elapsed * sweep.value
                drawRect(P.sky.copy(alpha = if (P.cur.dark) 0.13f else 0.5f), size = androidx.compose.ui.geometry.Size(size.width, y))
                // Bright in the margins, a whisper behind the words, so it never strikes them through.
                val lw = 2.dp.toPx(); val ly = y.coerceIn(lw / 2, size.height - lw / 2)
                val m = 14.dp.toPx() / size.width
                val strong = P.skyInk.copy(alpha = 0.85f); val soft = P.skyInk.copy(alpha = 0.16f)
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(0f to strong, m * 0.6f to strong, m * 1.4f to soft, 1f - m * 1.4f to soft, 1f - m * 0.6f to strong, 1f to strong),
                    Offset(0f, ly - lw / 2), androidx.compose.ui.geometry.Size(size.width, lw))
            })) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    // Green and red cards are dark in both themes, so their words are always light.
                    val onDark = if (mark == Mark.Present || mark == Mark.Absent) Color(0xFFF4F3EE) else null
                    T(c.name, Type.title.copy(fontSize = 21.sp, lineHeight = 23.sp, textDecoration = if (off) TextDecoration.LineThrough else null),
                        maxLines = 3, faint = off, color = onDark)
                    val fac = cleanFaculty(c.faculty)
                    if (fac.isNotBlank()) T(fac, Type.caption, sub = true, color = onDark?.copy(alpha = 0.72f), maxLines = 2, modifier = Modifier.padding(top = 4.dp))
                }
                AttendanceSeal(mark)
            }
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (off) Chip("Cancelled", Tone.Bad)
                if (live) Chip("Live", Tone.Sky)
                if (clash && !off) Chip("Clash", Tone.Bad)
                if (c.room.isNotBlank()) Chip((if (lab) "Lab " else "Room ") + c.room, Tone.Lav)
                if (c.code.isNotBlank()) Chip(c.code, Tone.Sage)
            }
        }
    }
    if (riding) NowRider(c, now, { elapsed * sweep.value }, timeW, Modifier.matchParentSize())
    }
}

/** Gap between the times and the cards. */
private val TIME_GAP = 12.dp

/** The times' column: grows with the phone's font size, so "10:15 AM" always fits. */
@Composable
private fun timeColumn(): Dp = 64.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.4f)

/** "10:42", without the AM / PM, for the little moving chip. */
@Composable
private fun shortTime(ms: Long): String {
    val h24 = android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current)
    return java.text.SimpleDateFormat(if (h24) "HH:mm" else "h:mm", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(java.util.Date(ms))
}

/**
 * The left side of a class that's on now, as a little ruler: when it started at the top, when it
 * ends at the bottom, and the time chip riding between them, joined to the line on the card.
 */
@Composable
private fun NowRider(c: ScheduledClass, now: Long, at: () -> Float, timeW: Dp, modifier: Modifier) {
    val small = Type.caption.copy(fontSize = 12.sp, lineHeight = 14.sp)
    androidx.compose.ui.layout.Layout(
        content = {
            T(hm(c.startMs), small, sub = true, maxLines = 1)
            T(hm(c.endMs), small, faint = true, maxLines = 1)
            Row(Modifier.width(timeW + TIME_GAP), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.background(P.sky, SquircleShape(50)).padding(horizontal = 9.dp, vertical = 4.dp)) { T(shortTime(now), Type.caption, color = P.onHero, maxLines = 1) }
                Box(Modifier.weight(1f).height(2.dp).background(P.skyInk.copy(alpha = 0.85f)))
                Box(Modifier.size(8.dp).background(P.skyInk, androidx.compose.foundation.shape.CircleShape))
            }
        },
        modifier = modifier,
    ) { ms, cons ->
        val loose = cons.copy(minWidth = 0, minHeight = 0)
        val a = ms[0].measure(loose.copy(maxWidth = timeW.roundToPx())); val b = ms[1].measure(loose.copy(maxWidth = timeW.roundToPx())); val chip = ms[2].measure(loose)
        val h = cons.maxHeight
        layout(cons.maxWidth, h) {
            val y = h * at()
            val inset = 6.dp.roundToPx()
            // The end times step aside as the chip passes over them.
            fun fade(top: Int, height: Int): Float {
                val gap = kotlin.math.abs(y - (top + height / 2f)) - (chip.height + height) / 2f
                return (gap / 8.dp.toPx() + 0.4f).coerceIn(0f, 1f)
            }
            a.placeWithLayer(0, inset) { alpha = fade(inset, a.height) }
            b.placeWithLayer(0, h - b.height - inset) { alpha = fade(h - b.height - inset, b.height) }
            // Its dot sits on the card's edge, on the line.
            chip.place(4.dp.roundToPx(), (y - chip.height / 2f).toInt())
        }
    }
}

/** The staple between two periods of one lab: two bars bridging the cards, and a tag. */
@Composable
private fun LabLink(periods: Int) {
    Row(Modifier.fillMaxWidth().height(30.dp), horizontalArrangement = Arrangement.spacedBy(TIME_GAP)) {
        Box(Modifier.width(timeColumn()).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.padding(start = 16.dp).width(2.dp).fillMaxHeight().background(P.lilac.copy(alpha = 0.6f)))
        }
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Row(Modifier.fillMaxWidth(0.72f).fillMaxHeight(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.width(8.dp).fillMaxHeight().background(P.lilac, SquircleShape(50)))
                Box(Modifier.width(8.dp).fillMaxHeight().background(P.lilac, SquircleShape(50)))
            }
            Box(Modifier.background(P.lilac, SquircleShape(50)).padding(horizontal = 12.dp, vertical = 4.dp)) {
                T("LAB · $periods PERIODS", Type.caps.copy(fontSize = 11.sp), color = P.onHero, maxLines = 1)
            }
        }
    }
}

/** One class, or a lab's linked periods. */
@Composable
fun ClassGroup(group: List<ScheduledClass>, now: Long = System.currentTimeMillis(), onClick: (() -> Unit)? = null, showNow: Boolean = false, clashing: Set<ScheduledClass> = emptySet()) {
    if (group.size == 1) { ClassRow(group[0], onClick, now, lab = isLabRoom(group[0].room), showNow = showNow, clash = group[0] in clashing); return }
    Column {
        group.forEachIndexed { i, c ->
            if (i > 0) {
                if (showNow && now >= group[i - 1].endMs && now < c.startMs) Box(Modifier.padding(top = 8.dp)) { NowMarker(now) }
                LabLink(group.size)
            }
            ClassRow(c, onClick, now, lab = true, showNow = showNow, clash = c in clashing)
        }
    }
}

/**
 * A day's classes with lab periods linked and the "now" marker where it falls: riding down the
 * class that's on, or between the cards when nothing is.
 */
@Composable
fun ClassTimeline(classes: List<ScheduledClass>, now: Long, showNow: Boolean, startIndex: Int = 0, onClick: (() -> Unit)? = null) {
    val groups = labGroups(classes)
    val clashing = remember(classes) { com.student.amizoneplus.logic.findClashes(classes).flatMap { it.classes }.toSet() }
    // A class that's on (or a break inside a lab) carries the marker itself.
    var nowShown = !showNow || groups.any { g -> g.any { it.state != "cancelled" && now >= it.startMs && now < it.endMs } || (g.size > 1 && now >= g.first().startMs && now < g.last().endMs) }
    groups.forEachIndexed { i, g ->
        if (!nowShown && g.first().startMs > now) { nowShown = true; NowMarker(now) }
        Rise(startIndex + i) { ClassGroup(g, now, onClick, showNow, clashing) }
    }
    if (!nowShown && groups.isNotEmpty()) NowMarker(now)
}

/** The "now" marker: a sky time chip with a line across. */
@Composable
fun NowMarker(now: Long) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.background(P.sky, SquircleShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)) { T(hm(now), Type.caption, color = P.onHero) }
        Box(Modifier.weight(1f).height(1.5.dp).background(P.skyInk.copy(alpha = 0.6f)))
    }
}

/* ───────────── Clock legend ───────────── */

private enum class ArcKind { Hot, Class, Lab, Cancelled }

/** A little white squircle tile with a sample of one kind of class segment, as on the [ClockDial]. */
@Composable
private fun ArcSwatch(kind: ArcKind) {
    Canvas(Modifier.size(width = 34.dp, height = 24.dp).background(com.student.amizoneplus.ui.kit.ClockFace, SquircleShape(9.dp))) {
        val y = size.height / 2
        val w = size.height * 0.3f
        val x0 = size.width * 0.22f; val x1 = size.width * 0.78f
        when (kind) {
            ArcKind.Hot -> drawLine(P.coral, Offset(x0, y), Offset(x1, y), w * 1.25f, StrokeCap.Round)
            ArcKind.Class -> drawLine(com.student.amizoneplus.ui.kit.ClockClass, Offset(x0, y), Offset(x1, y), w, StrokeCap.Round)
            ArcKind.Lab -> {
                val mid = size.width / 2
                drawLine(P.lilac, Offset(x0, y), Offset(mid - w * 0.9f, y), w, StrokeCap.Round)
                drawLine(P.lilac, Offset(mid + w * 0.9f, y), Offset(x1, y), w, StrokeCap.Round)
                for (k in listOf(-0.3f, 0.3f)) drawLine(P.lilac, Offset(mid - w * 1.4f, y + w * k), Offset(mid + w * 1.4f, y + w * k), w * 0.16f, StrokeCap.Round)
            }
            ArcKind.Cancelled -> {
                val edge = 1.2.dp.toPx()
                drawLine(P.onHero.copy(alpha = 0.3f), Offset(x0, y), Offset(x1, y), w, StrokeCap.Round)
                drawLine(com.student.amizoneplus.ui.kit.ClockFace, Offset(x0, y), Offset(x1, y), w - edge * 2, StrokeCap.Round)
                drawLine(P.onHero.copy(alpha = 0.35f), Offset(x0, y), Offset(x1, y), edge, StrokeCap.Round)
            }
        }
    }
}

/** What the arcs on the clock mean; only the kinds the day actually has. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockLegend(hot: Boolean, plain: Boolean, lab: Boolean, cancelled: Boolean, modifier: Modifier = Modifier) {
    val items = listOfNotNull(
        (ArcKind.Hot to "Now / next").takeIf { hot },
        (ArcKind.Class to "Class").takeIf { plain },
        (ArcKind.Lab to "Lab periods").takeIf { lab },
        (ArcKind.Cancelled to "Cancelled").takeIf { cancelled },
    )
    if (items.isEmpty()) return
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (k, t) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArcSwatch(k)
                T(t, Type.caption, color = P.onHero, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
