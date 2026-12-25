package com.student.amizoneplus.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.data.CourseResult
import com.student.amizoneplus.data.Results
import com.student.amizoneplus.data.SemesterResult
import com.student.amizoneplus.ui.UiState
import com.student.amizoneplus.ui.kit.Card
import com.student.amizoneplus.ui.kit.Chip
import com.student.amizoneplus.ui.kit.CircleButton
import com.student.amizoneplus.ui.kit.CountUp
import com.student.amizoneplus.ui.kit.FitText
import com.student.amizoneplus.ui.kit.Rise
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.Tone
import com.student.amizoneplus.ui.kit.squirclePath
import com.student.amizoneplus.ui.shell.StretchRefresh
import com.student.amizoneplus.ui.shell.clearOfSides
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import dev.chrisbanes.haze.hazeSource
import kotlin.math.abs

/** CGPA after each semester. Amizone leaves it blank (0) for the first: it's the same as that SGPA. */
internal fun cgpas(sems: List<SemesterResult>): List<Double?> =
    sems.mapIndexed { i, s -> if (s.cgpa > 0) s.cgpa else if (i == 0 && s.sgpa > 0) s.sgpa else null }

private fun SemesterResult.short(i: Int) = "Sem " + key.ifEmpty { "${i + 1}" }
private fun two(v: Double?) = if (v == null || v <= 0) "—" else "%.2f".format(v)
private fun credits(v: Double) = if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)
private fun SemesterResult.backs() = backPapers.filter { it.isDigit() }.toIntOrNull() ?: 0

/** Best grades in green-grey, then blue, yellow, and coral for the ones that hurt. */
private fun gradeColor(gp: Double) = when { gp >= 9 -> P.sage; gp >= 8 -> P.sky; gp >= 6 -> P.sun; else -> P.coralSoft }

/**
 * Results, one semester at a time. The chart at the top is the picker: a bar per semester with
 * your CGPA running across them. Below, the chosen semester's numbers and every grade in it.
 */
@Composable
fun ResultsScreen(s: UiState, start: Int?, onRefresh: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val r = s.data?.results
    val sems = r?.semesters.orEmpty()
    var pick by remember(sems.size) { mutableIntStateOf((start ?: sems.lastIndex).coerceIn(0, sems.lastIndex.coerceAtLeast(0))) }
    val haptics = LocalHaptics.current
    fun choose(i: Int) { if (i != pick) { haptics.select(); pick = i } }

    val density = LocalDensity.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scroll = rememberScrollState()

    // On a phone lying on its side the big number moves up beside the title, so the whole chart fits.
    val short = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 480
    val now = cgpas(sems).lastOrNull { it != null }
    val hero: @Composable ColumnScope.() -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CircleButton(Icons.AutoMirrored.Outlined.ArrowBack, onClose, 48.dp)
            FitText("RESULTS", Type.display, P.onHero, Modifier.weight(1f))
            if (short && now != null) {
                T("CGPA", Type.caption, color = P.onHero.copy(alpha = 0.72f))
                CountUp(now, 2, style = Type.display, color = P.onHero)
            }
        }
        if (r != null && sems.isNotEmpty()) {
            val all = sems.sumOf { x -> r.coursesOf(x).sumOf { it.credits } }
            val backs = sems.lastOrNull()?.backs() ?: 0
            if (!short) Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (now != null) CountUp(now, 2, style = Type.hero, color = P.onHero) else T("—", Type.hero, color = P.onHero)
                Column(Modifier.weight(1f).padding(bottom = 9.dp)) {
                    T("CGPA", Type.title, color = P.onHero)
                    T(listOfNotNull(
                        if (sems.size == 1) "1 semester" else "${sems.size} semesters",
                        if (all > 0 && sems.all { r.coursesOf(it).isNotEmpty() }) "${credits(all)} credits" else null,
                        if (backs > 0) (if (backs == 1) "1 back paper" else "$backs back papers") else null,
                    ).joinToString(" · "), Type.caption, color = P.onHero.copy(alpha = 0.72f))
                }
            }
            SemesterChart(sems, pick, ::choose, Modifier.padding(top = 16.dp))
        }
    }
    val body: @Composable ColumnScope.() -> Unit = {
        if (r == null || sems.isEmpty()) {
            if (r != null && r.courses.isNotEmpty()) Subjects(r.courses)
            else Column(Modifier.padding(horizontal = 8.dp, vertical = 30.dp)) {
                T("NOTHING PUBLISHED YET", Type.headline)
                T("Your grades show up here once Amizone publishes your first results. Pull down to check again.", Type.body, sub = true, modifier = Modifier.padding(top = 8.dp))
            }
        } else AnimatedContent(
            pick, transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (fadeIn(tween(260, 60)) + slideInHorizontally(tween(460, easing = Motion.emphasized)) { dir * it / 8 }) togetherWith
                    (fadeOut(tween(120)) + slideOutHorizontally(tween(220, easing = Motion.standard)) { -dir * it / 12 }) using SizeTransform(clip = false) { _, _ -> tween(420, easing = Motion.emphasized) }
            }, label = "semester",
        ) { i -> Semester(r, sems, i.coerceIn(sems.indices)) }
    }

    val page = Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) {}
    BoxWithConstraints(page.background(P.sun)) {
        // Room for both side by side: a tablet, or a phone on its side.
        val wide = maxWidth >= 600.dp && maxWidth > maxHeight || maxWidth >= 840.dp
        val away by remember(wide) { derivedStateOf { !wide && scroll.value > with(density) { 250.dp.toPx() } } }
        LaunchedEffect(away) { com.student.amizoneplus.ui.shell.overlayDark.value = away }
        DisposableEffect(Unit) { onDispose { com.student.amizoneplus.ui.shell.overlayDark.value = false } }
        if (wide) Row(Modifier.fillMaxSize().clearOfSides()) {
            Column(Modifier.weight(0.46f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = top + 12.dp, bottom = nav + 20.dp), content = hero)
            val shape = SquircleShape(topStart = L.sheetRadius, bottomStart = L.sheetRadius)
            StretchRefresh(s.refreshing, onRefresh, Modifier.weight(0.54f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize().background(P.sheet, shape).clip(shape).verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = top + 20.dp, bottom = nav + 24.dp), content = body)
            }
        } else {
            val h = maxHeight
            val haze = dev.chrisbanes.haze.rememberHazeState()
            StretchRefresh(s.refreshing, onRefresh, Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().hazeSource(haze).background(P.sheet).verticalScroll(scroll)) {
                    Column(Modifier.fillMaxWidth().background(P.sun).padding(start = L.page, end = L.page, top = top + 10.dp, bottom = 64.dp), content = hero)
                    Column(
                        Modifier.fillMaxWidth()
                            // Overlaps the hero by more than its corners are deep.
                            .layout { m, c -> val p = m.measure(c); val o = 46.dp.roundToPx(); layout(p.width, (p.height - o).coerceAtLeast(0)) { p.place(0, -o) } }
                            .heightIn(min = h * 0.5f)
                            .background(P.sheet, SquircleShape(topStart = L.sheetRadius, topEnd = L.sheetRadius))
                            .padding(start = L.page, end = L.page, top = 22.dp, bottom = nav + 20.dp),
                        content = body,
                    )
                }
            }
            com.student.amizoneplus.ui.shell.StatusBlur(haze)
        }
    }
}

/* ───────────── One semester ───────────── */

@Composable
private fun Semester(r: Results, sems: List<SemesterResult>, i: Int) {
    val sem = sems[i]
    val list = r.coursesOf(sem)
    val before = sems.getOrNull(i - 1)?.takeIf { it.sgpa > 0 && sem.sgpa > 0 }
    Column(verticalArrangement = Arrangement.spacedBy(L.block)) {
        Rise(0) {
            Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FitText("SEMESTER ${sem.key.ifEmpty { "${i + 1}" }}", Type.headline, modifier = Modifier.weight(1f))
                if (before != null) {
                    val d = sem.sgpa - before.sgpa
                    Chip(if (abs(d) < 0.005) "Same as ${before.short(i - 1)}" else (if (d > 0) "Up " else "Down ") + "%.2f".format(abs(d)) + " from ${before.short(i - 1)}",
                        if (d >= -0.005) Tone.Good else Tone.Bad)
                }
            }
        }
        Rise(1) {
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Figure(two(sem.sgpa), "SGPA")
                Figure(two(cgpas(sems)[i]), "CGPA")
                if (list.isNotEmpty()) Figure(credits(list.sumOf { it.credits }), "Credits")
                if (sem.backs() > 0) Figure("${sem.backs()}", if (sem.backs() == 1) "Back paper" else "Back papers", P.bad)
            }
        }
        if (list.isEmpty()) Rise(2) {
            Card {
                T("No subject grades yet", Type.label)
                T("Amizone hasn't sent this semester's subjects to the app. Pull down to try again.", Type.body, sub = true, modifier = Modifier.padding(top = 4.dp))
            }
        } else Subjects(list)
    }
}

@Composable
private fun RowScope.Figure(value: String, label: String, tint: Color = P.text) {
    Column(Modifier.weight(1f).fillMaxHeight().background(P.card, SquircleShape(22.dp)).padding(horizontal = 14.dp, vertical = 13.dp)) {
        FitText(value, Type.num.copy(fontSize = 38.sp, lineHeight = 38.sp), tint)
        FitText(label, Type.caption, P.sub, min = 9f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Subjects(list: List<CourseResult>) {
    val sorted = list.sortedWith(compareByDescending<CourseResult> { it.gradePoint }.thenByDescending { it.credits }.thenBy { it.name })
    Column(verticalArrangement = Arrangement.spacedBy(L.block)) {
        // The semester in one line: how many of each grade.
        Rise(2) {
            FlowRow(Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                T("GRADES", Type.title, modifier = Modifier.padding(end = 6.dp))
                sorted.groupBy { it.grade.ifEmpty { "—" } }.forEach { (g, of) ->
                    Row(Modifier.background(gradeColor(of.first().gradePoint), SquircleShape(50)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        T("${of.size} × $g", Type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = P.onHero, maxLines = 1)
                    }
                }
            }
        }
        sorted.forEachIndexed { i, c -> Rise(3 + i) { Subject(c) } }
        sorted.firstOrNull { it.published.isNotBlank() }?.let { T("Published ${it.published}", Type.caption, faint = true, modifier = Modifier.padding(start = 8.dp, top = 2.dp)) }
    }
}

@Composable
private fun Subject(c: CourseResult) {
    Card(padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(58.dp).background(gradeColor(c.gradePoint), SquircleShape(19.dp)), contentAlignment = Alignment.Center) {
                FitText(c.grade.ifEmpty { "—" }, Type.numSm, P.onHero, Modifier.padding(horizontal = 6.dp))
            }
            Column(Modifier.weight(1f)) {
                T(c.name.ifEmpty { c.code }, Type.label, maxLines = 3)
                T(listOfNotNull(c.code.ifEmpty { null }, if (c.credits > 0) credits(c.credits) + (if (c.credits == 1.0) " credit" else " credits") else null).joinToString(" · "),
                    Type.caption, sub = true, modifier = Modifier.padding(top = 2.dp))
            }
            // Grade points out of ten.
            Column(Modifier.padding(end = 6.dp), horizontalAlignment = Alignment.End) {
                T(credits(c.gradePoint), Type.numSm, maxLines = 1)
                T("of 10", Type.caption, sub = true, maxLines = 1)
            }
        }
    }
}

/* ───────────── The chart ───────────── */

/**
 * A bar per semester (SGPA, written on it) with the CGPA after each one as a line across. The
 * scale fits your numbers, so small differences still show. Tap a semester to pick it.
 */
@Composable
internal fun SemesterChart(sems: List<SemesterResult>, picked: Int?, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cg = cgpas(sems)
    val values = sems.map { it.sgpa }.filter { it > 0 } + cg.filterNotNull()
    val hi = values.maxOrNull() ?: 10.0
    val span = maxOf(hi - (values.minOrNull() ?: 0.0), 1.0)
    // The lowest number still gets a bar tall enough to write on.
    val lo = (hi - span * 1.75).coerceAtLeast(0.0)
    val tm = rememberTextMeasurer(cacheSize = 32)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1100, 120, Motion.standard)) }
    val on = sems.indices.map { animateFloatAsState(if (it == picked) 1f else 0f, tween(300, easing = Motion.standard), label = "on").value }

    Column(modifier.fillMaxWidth().background(P.onHero.copy(alpha = 0.08f), SquircleShape(26.dp)).padding(horizontal = 10.dp, vertical = 14.dp)) {
        Row(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(10.dp).background(P.onHero.copy(alpha = 0.35f), SquircleShape(3.dp)))
            T("SGPA", Type.caption, color = P.onHero.copy(alpha = 0.75f))
            Box(Modifier.padding(start = 8.dp).size(10.dp).background(P.onHero, CircleShape).padding(2.5.dp).background(Color.White, CircleShape))
            T("CGPA after it", Type.caption, color = P.onHero.copy(alpha = 0.75f))
        }
        BoxWithConstraints {
            val roomy = maxWidth / sems.size.coerceAtLeast(1) >= 54.dp
            Canvas(Modifier.fillMaxWidth().height(150.dp)) {
                val slot = size.width / sems.size
                val bw = minOf(slot * 0.74f, 84.dp.toPx())
                fun y(v: Double) = 8.dp.toPx() + (size.height - 8.dp.toPx()) * (1f - ((v - lo) / (hi - lo)).toFloat().coerceIn(0f, 1f))
                sems.forEachIndexed { i, x ->
                    val g = Motion.emphasized.transform(((grow.value * 1.6f) - i * 0.6f / sems.size).coerceIn(0f, 1f))
                    val cx = slot * (i + 0.5f)
                    val full = size.height - (if (x.sgpa > 0) y(x.sgpa) else size.height - 10.dp.toPx())
                    val t = size.height - full * g
                    if (g > 0.01f) drawPath(squirclePath(Rect(cx - bw / 2, t, cx + bw / 2, size.height), minOf(14.dp.toPx(), bw * 0.3f)), lerp(P.onHero.copy(alpha = 0.16f), P.onHero, on[i]))
                    if (x.sgpa > 0) {
                        var st = Type.numSm.copy(fontSize = (if (roomy) 21 else 17).sp)
                        var m = tm.measure(two(x.sgpa), st, maxLines = 1, softWrap = false)
                        if (m.size.width > bw * 0.88f) { st = st.copy(fontSize = st.fontSize * (bw * 0.88f / m.size.width)); m = tm.measure(two(x.sgpa), st, maxLines = 1, softWrap = false) }
                        drawText(m, lerp(P.onHero, P.sun, on[i]), Offset(cx - m.size.width / 2f, size.height - m.size.height - 7.dp.toPx()), alpha = g)
                    }
                }
                // The CGPA line, with a light edge so it reads over dark and light bars alike.
                val pts = cg.mapIndexedNotNull { i, v -> v?.let { Offset(slot * (i + 0.5f), y(it)) } }
                val far = Motion.standard.transform(((grow.value - 0.35f) / 0.65f).coerceIn(0f, 1f)) * (pts.size - 1)
                if (pts.size > 1 && far > 0f) {
                    val p = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) { val f = (far - (i - 1)).coerceIn(0f, 1f); if (f > 0f) lineTo(pts[i - 1].x + (pts[i].x - pts[i - 1].x) * f, pts[i - 1].y + (pts[i].y - pts[i - 1].y) * f) }
                    }
                    drawPath(p, Color.White, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(p, P.onHero, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                pts.forEachIndexed { i, o ->
                    if (grow.value > 0.35f && far >= i - 0.02f) { drawCircle(Color.White, 7.5.dp.toPx(), o); drawCircle(P.onHero, 5.8.dp.toPx(), o); drawCircle(Color.White, 2.8.dp.toPx(), o) }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                sems.forEachIndexed { i, x ->
                    Column(
                        Modifier.weight(1f)
                            .selectable(i == picked, remember { MutableInteractionSource() }, indication = null) { onPick(i) }
                            .semantics(mergeDescendants = true) { contentDescription = "Semester ${x.key}, SGPA ${two(x.sgpa)}, CGPA ${two(cg[i])}" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.height(158.dp))
                        Box(Modifier.background(P.onHero.copy(alpha = on[i]), SquircleShape(50)).padding(horizontal = if (roomy) 11.dp else 7.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                            FitText(if (roomy) x.short(i) else x.key, Type.label.copy(fontSize = 14.sp), lerp(P.onHero, P.sun, on[i]), min = 9f)
                        }
                    }
                }
            }
        }
    }
}
