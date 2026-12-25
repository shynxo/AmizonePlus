package com.student.amizoneplus.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.data.PetLook
import com.student.amizoneplus.ui.kit.Caps
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.FitText
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.kit.squirclePath
import com.student.amizoneplus.ui.pets.PetSprites
import com.student.amizoneplus.ui.pets.Species
import com.student.amizoneplus.ui.pets.drawPetArt
import com.student.amizoneplus.ui.pets.petArt
import com.student.amizoneplus.ui.shell.clearOfSides
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * The story player behind the first-run tour and "What's new". One scene per idea: a colour
 * page with a moving picture, and the app's sheet with the words. Three things carry over from
 * scene to scene so it reads as one piece: the page colour flows, one shape (the "tile") turns
 * into the main object of the next picture, and the cat walks along the sheet's edge to show
 * how far you are.
 */

/** The shape that travels between scenes. Sizes and position are fractions of the picture's width, from its middle. */
class Tile(val w: Float, val h: Float, val x: Float = 0f, val y: Float = 0f, val turn: Float = 0f, val round: Float = 0.08f, val color: Color = Color.White)

/** What a picture knows while it draws: [t] = seconds since its scene began. */
class Shot(val t: Float, val tm: TextMeasurer) {
    /** 0..1 over [dur] seconds from [at]: arrives fast, settles slowly. */
    fun go(at: Float, dur: Float = 0.7f): Float = Motion.emphasized.transform(((t - at) / dur).coerceIn(0f, 1f))
    /** 0..1 at an even pace. */
    fun even(at: Float, dur: Float): Float = ((t - at) / dur).coerceIn(0f, 1f)
    /** A slow, never-ending sway between -1 and 1, so nothing stands dead still. */
    fun sway(period: Float, phase: Float = 0f): Float = kotlin.math.sin((t / period + phase) * 2 * Math.PI).toFloat()
}

class Scene(
    val color: Color,
    val title: String,
    val body: String,
    val tile: (Float) -> Tile,
    /** What the cat does while you read. */
    val pose: List<String> = listOf("sit0", "sit0", "sit0", "sit1"),
    val behind: (DrawScope.(Shot) -> Unit)? = null,
    val art: DrawScope.(Shot) -> Unit,
)

private val WALK = listOf("walk0", "walk1", "walk2", "walk3")
private val travel = CubicBezierEasing(0.3f, 0.1f, 0.1f, 1f)

@Composable
fun Story(caps: String, scenes: List<Scene>, last: String, cat: PetLook, onBackOut: (() -> Unit)?, onDone: () -> Unit) {
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val tm = rememberTextMeasurer(cacheSize = 48)
    val ctx = LocalContext.current
    // "Remove animations" in the phone's settings: show every picture finished and still.
    val still = remember { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }

    var place by rememberSaveable { mutableIntStateOf(0) } // survives turning the phone
    var pos by remember { mutableFloatStateOf(place.toFloat()) }
    var glide by remember { mutableStateOf<Job?>(null) }
    val page by remember { derivedStateOf { pos.roundToInt().coerceIn(scenes.indices) } }
    var clock by remember { mutableFloatStateOf(if (still) 100f else 0f) }
    val since = remember { mutableStateListOf(*Array(scenes.size) { 0f }) }
    LaunchedEffect(Unit) {
        if (!still) { var t0 = 0L; while (true) withFrameNanos { if (t0 == 0L) t0 = it; clock = (it - t0) / 1e9f } }
    }
    var seen by remember { mutableIntStateOf(place) }
    LaunchedEffect(page) { place = page; if (page != seen) { if (!still) since[page] = clock; seen = page; haptics.select() } }

    fun go(to: Int) {
        val target = to.coerceIn(scenes.indices)
        glide?.cancel()
        glide = scope.launch { animate(pos, target.toFloat(), animationSpec = tween(850, easing = travel)) { v, _ -> pos = v } }
    }
    fun next() { if (page == scenes.lastIndex) { haptics.success(); onDone() } else go(page + 1) }
    BackHandler(enabled = page > 0 || onBackOut != null) { if (page > 0) go(page - 1) else onBackOut?.invoke() }

    fun hero(): Color {
        val i = pos.toInt().coerceIn(scenes.indices); val f = pos - i
        return lerp(scenes[i].color, scenes[(i + 1).coerceAtMost(scenes.lastIndex)].color, f.coerceIn(0f, 1f))
    }

    BoxWithConstraints(
        Modifier.fillMaxSize()
            // Nothing leaks through to a page underneath.
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val side = maxWidth > maxHeight
        val total = maxHeight
        // (Sideways, the finger crosses the whole screen but the picture is only half of it.)
        val reach = if (side) 1.8f else 1.1f
        var from by remember { mutableIntStateOf(0) } // the scene this drag started on
        val drag = rememberDraggableState { dx ->
            val edge = (pos <= 0f && dx > 0) || (pos >= scenes.lastIndex && dx < 0)
            pos = (pos - dx / wPx * (if (edge) 0.15f else reach)).coerceIn(maxOf(from - 1f, -0.12f), minOf(from + 1f, scenes.lastIndex + 0.12f))
        }
        val swipe = Modifier.draggable(drag, Orientation.Horizontal, onDragStarted = { glide?.cancel(); from = page }, onDragStopped = { v ->
            val f = pos - from
            // A flick decides by its direction; a slow drag by how far it got.
            go(if (v < -600) from + 1 else if (v > 600) from - 1 else if (f > 0.2f) from + 1 else if (f < -0.2f) from - 1 else from)
        })

        val picture: @Composable (Modifier) -> Unit = { m -> Picture(m, scenes, { pos }, { i -> clock - since[i] }, { page }, tm, cat, side, still) }
        val words: @Composable (Modifier) -> Unit = { m -> Words(m, caps, scenes, page, last, side, ::next, onDone) }
        val skip: @Composable (Modifier) -> Unit = { m ->
            if (page < scenes.lastIndex) Box(
                m.press({ onDone() }, Feel.Select, 0.94f).background(P.onHero.copy(alpha = 0.12f), SquircleShape(50)).padding(horizontal = 18.dp, vertical = 11.dp),
            ) { T("Skip", Type.label, color = P.onHero) }
        }
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        Canvas(Modifier.fillMaxSize()) { drawRect(hero()) }
        if (side) Row(Modifier.fillMaxSize().then(swipe).clearOfSides()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                picture(Modifier.fillMaxSize().padding(top = top))
            }
            words(Modifier.weight(0.95f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize().then(swipe)) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                picture(Modifier.fillMaxSize().padding(top = top + 44.dp))
                skip(Modifier.align(Alignment.TopEnd).padding(end = L.page, top = top + 10.dp))
            }
            // Larger text gets a taller sheet; the picture shrinks to match.
            val grow = 1f + (androidx.compose.ui.platform.LocalDensity.current.fontScale - 1f).coerceIn(0f, 1f) * 0.75f
            words(Modifier.fillMaxWidth().height((total * 0.42f * grow).coerceIn(340.dp * grow, 440.dp * grow).coerceAtMost(total * 0.64f)))
        }
    }
}

/* ───────────── The picture ───────────── */

@Composable
private fun Picture(
    modifier: Modifier, scenes: List<Scene>, pos: () -> Float, since: (Int) -> Float, page: () -> Int,
    tm: TextMeasurer, cat: PetLook, side: Boolean, still: Boolean,
) {
    // Which way the cat faces, and whether it's on the move.
    var lastPos by remember { mutableFloatStateOf(0f) }
    var facing by remember { mutableFloatStateOf(1f) }
    var stepping by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) withFrameNanos {
            val p = pos(); val v = p - lastPos
            stepping = abs(v) > 0.0008f
            if (stepping) facing = if (v > 0) 1f else -1f
            lastPos = p
        }
    }
    Box(modifier) {
        @Composable
        fun layer(i: Int, draw: DrawScope.(Shot) -> Unit) = Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                // The old picture is gone by halfway and the new one builds up from there.
                val d = i - pos()
                alpha = (1f - abs(d) * 2.1f).coerceIn(0f, 1f)
                translationX = d * size.width * 0.55f
            },
        ) { if (abs(i - pos()) < 0.5f) frame(side) { draw(Shot(since(i), tm)) } }

        val at = page()
        val near = scenes.indices.filter { abs(it - at) <= 1 }
        near.forEach { i -> scenes[i].behind?.let { b -> androidx.compose.runtime.key("b$i") { layer(i, b) } } }
        Canvas(Modifier.fillMaxSize()) {
            frame(side) {
                val p = pos().coerceIn(0f, scenes.lastIndex.toFloat())
                val i = p.toInt(); val j = (i + 1).coerceAtMost(scenes.lastIndex); val f = p - i
                // Reshapes in the middle of the way, holding its form at both ends.
                val k = (f * f * (3 - 2 * f))
                val a = scenes[i].tile(since(i)); val b = scenes[j].tile(if (page() == j) since(j) else 0f)
                fun mix(x: Float, y: Float) = x + (y - x) * k
                val w = size.width
                val tw = mix(a.w, b.w) * w; val th = mix(a.h, b.h) * w
                val c = Offset(size.width / 2 + mix(a.x, b.x) * w, size.height / 2 + mix(a.y, b.y) * w)
                rotate(mix(a.turn, b.turn), c) {
                    drawPath(squirclePath(Rect(c.x - tw / 2, c.y - th / 2, c.x + tw / 2, c.y + th / 2), mix(a.round, b.round) * w), lerp(a.color, b.color, k))
                }
            }
        }
        near.forEach { i -> androidx.compose.runtime.key("a$i") { layer(i, scenes[i].art) } }

        // The cat, on the edge of the sheet.
        Canvas(Modifier.fillMaxSize()) {
            val p = pos(); val i = page()
            val t = since(i)
            val px = catPx()
            val room = (if (side) 0.12f else 0.16f)
            val x = size.width * (room + (1f - 2 * room) * (p / (scenes.size - 1).coerceAtLeast(1)))
            val poses = scenes[i].pose
            val name = when {
                stepping -> WALK[(abs(p) * 26).toInt() % WALK.size]
                still -> poses.first()
                else -> poses[((t.coerceAtLeast(0f)) * 3.2f).toInt() % poses.size]
            }
            // On its side the phone has no sheet edge below the picture: give the cat a floor.
            val ground = if (side) size.height - 26.dp.toPx() else size.height + 1f
            if (side) drawRect(P.onHero.copy(alpha = 0.12f), Offset(-60.dp.toPx(), ground), androidx.compose.ui.geometry.Size(size.width + 120.dp.toPx(), size.height - ground))
            drawPetArt(petArt(Species.Cat, name, cat), px, facing < 0, Offset(x - PetSprites.W * px / 2, ground - PetSprites.H * px))
        }
    }
}

private fun DrawScope.catPx() = (size.height / 150f).coerceIn(1.7f * density, 2.9f * density) * PetSprites.FINE

/** Runs [block] inside the picture's box: as big as fits, 1 : 0.9, clear of the cat and its floor. */
private inline fun DrawScope.frame(side: Boolean, block: DrawScope.() -> Unit) {
    val floor = catPx() * 21 + (if (side) 26.dp.toPx() else 0f)
    val h = size.height - floor
    val w = minOf(size.width - 36.dp.toPx(), h / 0.9f, 460.dp.toPx())
    if (w <= 1f) return
    val x = (size.width - w) / 2; val y = (h - w * 0.9f) / 2
    inset(x, y, x, size.height - y - w * 0.9f) { block() }
}

/* ───────────── The words ───────────── */

@Composable
private fun Words(modifier: Modifier, caps: String, scenes: List<Scene>, page: Int, last: String, side: Boolean, onNext: () -> Unit, onSkip: () -> Unit) {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val shape = if (side) SquircleShape(topStart = L.sheetRadius, bottomStart = L.sheetRadius) else SquircleShape(topStart = L.sheetRadius, topEnd = L.sheetRadius)
    Column(
        modifier.background(P.sheet, shape).padding(start = 26.dp, end = 26.dp, top = if (side) top + 20.dp else 26.dp, bottom = nav + 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Caps(caps, P.sub, Modifier.weight(1f))
            T("${page + 1} of ${scenes.size}", Type.caption, faint = true)
            // (Upright, Skip sits over the picture.)
            if (side && page < scenes.lastIndex) Box(
                Modifier.padding(start = 14.dp).press(onSkip, Feel.Select, 0.94f).background(P.cardRaised, SquircleShape(50)).padding(horizontal = 18.dp, vertical = 11.dp),
            ) { T("Skip", Type.label) }
        }
        AnimatedContent(
            page, Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (fadeIn(tween(420, 90)) + slideInHorizontally(tween(620, 40, Motion.emphasized)) { dir * it / 6 }) togetherWith
                    (fadeOut(tween(140)) + slideOutHorizontally(tween(260, easing = Motion.standard)) { -dir * it / 10 })
            },
            contentAlignment = Alignment.CenterStart, label = "words",
        ) { i ->
            BoxWithConstraints(Modifier.fillMaxSize()) {
              val big = if (maxHeight < 230.dp) 38.sp else if (side && maxHeight > 460.dp) 68.sp else 48.sp
              Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
                BasicText(
                    scenes[i].title.uppercase(), Modifier.fillMaxWidth().semantics { heading() },
                    style = Type.display.copy(color = P.text, fontSize = big, lineHeight = 0.96f.em()), maxLines = 2,
                    autoSize = TextAutoSize.StepBased(minFontSize = 22.sp, maxFontSize = big),
                )
                T(scenes[i].body, Type.body, sub = true, modifier = Modifier.padding(top = 10.dp, bottom = 8.dp))
              }
            }
        }
        Row(
            Modifier.fillMaxWidth().height(58.dp).press(onNext, Feel.Press).background(if (P.cur.dark) P.cream else P.onHero, SquircleShape(50)).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedContent(if (page == scenes.lastIndex) last else "Next", transitionSpec = { fadeIn(tween(220, 80)) togetherWith fadeOut(tween(90)) }, contentAlignment = Alignment.Center, label = "next") {
                FitText(it, Type.label.copy(textAlign = TextAlign.Center), if (P.cur.dark) P.onHero else Color.White)
            }
        }
    }
}

private fun Float.em() = androidx.compose.ui.unit.TextUnit(this, androidx.compose.ui.unit.TextUnitType.Em)
