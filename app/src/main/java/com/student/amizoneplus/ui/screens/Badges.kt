package com.student.amizoneplus.ui.screens

import com.student.amizoneplus.ui.shell.clearOfSides
import kotlin.math.hypot
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.logic.Badge
import com.student.amizoneplus.logic.Shelf
import com.student.amizoneplus.logic.Tier
import com.student.amizoneplus.logic.progressLine
import com.student.amizoneplus.ui.kit.Btn
import com.student.amizoneplus.ui.kit.BtnKind
import com.student.amizoneplus.ui.kit.Caps
import com.student.amizoneplus.ui.kit.CircleButton
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.Rise
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.kit.progressPill
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private fun shelfColor(s: Shelf) = when (s) { Shelf.Showing -> P.sage; Shelf.Crimes -> P.coral; Shelf.Brains -> P.sky }

/** One line that shrinks to fit instead of being cut. */
@Composable
private fun BigLine(text: String, max: Int, color: Color, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, lines: Int = 1) =
    BasicText(text, modifier, style = Type.display.copy(fontSize = max.sp, lineHeight = 0.96.em(), color = color, textAlign = align), maxLines = lines,
        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = max.sp))

private fun Double.em() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Em)

/* ───────────── The collection ───────────── */

/**
 * Your pins. At the top they hang on a string, swaying; below, every badge there is on three
 * shelves, the ones you don't have as blank castings with how far along you are. Tap one to
 * pick it up.
 */
@Composable
fun BadgeGallery(shelf: List<Badge>, onClose: () -> Unit) {
    var open by remember { mutableStateOf<Badge?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    BackHandler { if (open != null) open = null else onClose() }
    val earned = shelf.filter { it.earned }.sortedWith(compareByDescending<Badge> { it.earnedAt }.thenByDescending { it.tier })
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize().background(P.sheet).clickable(remember { MutableInteractionSource() }, indication = null) {}) {
        val haze = dev.chrisbanes.haze.rememberHazeState()
        // (Background and scrolling stay inside the blurred layer, so the status bar stays readable.)
        val scroll = rememberScrollState()
        // The coloured top has gone (or is dimmed by a pin's sheet): the status icons follow.
        val away by remember { androidx.compose.runtime.derivedStateOf { open != null || scroll.value > with(density) { 230.dp.toPx() } } }
        LaunchedEffect(away) { com.student.amizoneplus.ui.shell.overlayDark.value = away }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { com.student.amizoneplus.ui.shell.overlayDark.value = false } }
        Column(Modifier.fillMaxSize().hazeSource(haze).background(P.sheet).verticalScroll(scroll)) {
            Column(Modifier.fillMaxWidth().background(P.periSoft).padding(top = top + 10.dp, bottom = 62.dp)) {
                Row(Modifier.clearOfSides().padding(horizontal = L.page), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircleButton(Icons.AutoMirrored.Outlined.ArrowBack, onClose, 48.dp)
                    BigLine("BADGES", 46, P.onHero, Modifier.weight(1f))
                    Box(Modifier.background(P.onHero, SquircleShape(50)).padding(horizontal = 16.dp, vertical = 10.dp)) {
                        T("${earned.size} / ${shelf.size}", Type.label, color = P.periSoft, maxLines = 1)
                    }
                }
                if (earned.isEmpty()) T("Nothing on the string yet. Get marked present once and we'll talk.", Type.body, color = P.onHero.copy(alpha = 0.8f),
                    modifier = Modifier.padding(start = L.page, end = L.page, top = 18.dp))
                else HangingPins(earned) { open = it }
            }
            Column(
                Modifier.fillMaxWidth()
                    // Overlaps the hero by more than its corners are deep.
                    .layout { m, c -> val p = m.measure(c); val o = 46.dp.roundToPx(); layout(p.width, (p.height - o).coerceAtLeast(0)) { p.place(0, -o) } }
                    .background(P.sheet, SquircleShape(topStart = L.sheetRadius, topEnd = L.sheetRadius))
                    .clearOfSides().padding(start = L.page, end = L.page, top = 22.dp, bottom = nav + 8.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                Shelf.entries.forEachIndexed { i, sh ->
                    val items = shelf.filter { it.shelf == sh }.sortedWith(compareByDescending<Badge> { it.earned }.thenByDescending { it.progress })
                    Rise(i + 1) {
                        Column {
                            Row(Modifier.padding(start = 6.dp, end = 6.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                    T(sh.label.uppercase(), Type.headline)
                                    T(sh.note, Type.caption, sub = true, modifier = Modifier.padding(top = 2.dp))
                                }
                                Box(Modifier.background(shelfColor(sh), SquircleShape(50)).padding(horizontal = 14.dp, vertical = 8.dp)) {
                                    T("${items.count { it.earned }} of ${items.size}", Type.label, color = P.onHero, maxLines = 1)
                                }
                            }
                            PinGrid(items) { open = it }
                        }
                    }
                }
            }
        }
        com.student.amizoneplus.ui.shell.StatusBlur(haze)
        open?.let { b -> androidx.compose.runtime.key(b.id) { PinSheet(b) { open = null } } }
    }
}

/** Earned pins on a string that sags from side to side; each swings on its own. */
@Composable
private fun HangingPins(pins: List<Badge>, onPick: (Badge) -> Unit) {
    val loop = rememberInfiniteTransition(label = "sway")
    val t by loop.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(5200, easing = LinearEasing)), label = "t")
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        val cell = 104.dp
        val w = maxOf(maxWidth, cell * pins.size + L.page * 2)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Box(Modifier.width(w).height(150.dp)) {
                fun sag(f: Float) = 10f + 22f * (4f * f * (1f - f)) // dp below the top, along the string
                Canvas(Modifier.fillMaxSize()) {
                    drawPath(Path().apply {
                        for (i in 0..40) { val f = i / 40f; val y = sag(f).dp.toPx(); if (i == 0) moveTo(0f, y) else lineTo(size.width * f, y) }
                    }, P.onHero, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                }
                pins.forEachIndexed { i, b ->
                    val slot = w / pins.size
                    val f = (i + 0.5f) / pins.size
                    Box(
                        Modifier.padding(start = slot * i).width(slot).padding(top = sag(f).dp)
                            .graphicsLayer { rotationZ = sin(t + i * 1.7f) * 4.5f; transformOrigin = TransformOrigin(0.5f, 0f) },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        // The clip it hangs from.
                        Box(Modifier.width(3.dp).height(14.dp).background(P.onHero))
                        BadgeArt(b, 88.dp, Modifier.padding(top = 9.dp).press({ onPick(b) }, Feel.Tap, 0.92f), tilt = { Offset(sin(t + i * 1.7f) * 0.35f, 0f) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PinGrid(items: List<Badge>, onPick: (Badge) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 10.dp
        val font = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.4f)
        val cols = ((maxWidth + gap) / (104.dp * font + gap)).toInt().coerceIn(2, 8)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            items.chunked(cols).forEach { row ->
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { b ->
                        Column(
                            Modifier.weight(1f).heightIn(min = 150.dp).fillMaxSize().press({ onPick(b) }, Feel.Tap, 0.95f)
                                .background(if (b.earned) lerp(P.card, Color(b.hue), if (P.cur.dark) 0.16f else 0.3f) else P.card, SquircleShape(26.dp))
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BadgeArt(b, 72.dp)
                            // Plain text (not the tap-to-expand kind), so a tap anywhere opens the pin.
                            androidx.compose.material3.Text(b.title, style = Type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                                color = if (b.earned) P.text else P.sub, textAlign = TextAlign.Center, maxLines = 3, modifier = Modifier.padding(top = 10.dp))
                            Spacer(Modifier.weight(1f))
                            if (!b.earned) Box(Modifier.padding(top = 10.dp, start = 8.dp, end = 8.dp).fillMaxWidth().height(5.dp).drawBehind { progressPill(b.progress, P.cardRaised, P.sky) })
                            else Caps(b.tier.label, P.sub, Modifier.padding(top = 8.dp))
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/* ───────────── One pin, in your hand ───────────── */

/** A big pin you can turn: drag to tilt it in the light, tap to flip it over. */
@Composable
private fun HeldPin(b: Badge, size: Dp, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val tx = remember { Animatable(0f) }
    val ty = remember { Animatable(0f) }
    val flip = remember { Animatable(0f) }
    LaunchedEffect(Unit) { // catches the light once, so it's clear it can move
        delay(380)
        tx.animateTo(0.8f, tween(420, easing = Motion.standard)); tx.animateTo(0f, spring(0.4f, 120f))
    }
    val back = abs(flip.value) % 360f in 90f..270f
    Box(
        modifier.size(size)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { scope.launch { tx.animateTo(0f, spring(0.4f, 160f)) }; scope.launch { ty.animateTo(0f, spring(0.4f, 160f)) } },
                    onDragCancel = { scope.launch { tx.animateTo(0f) }; scope.launch { ty.animateTo(0f) } },
                ) { ch, d ->
                    ch.consume()
                    scope.launch { tx.snapTo((tx.value + d.x / this@pointerInput.size.width * 1.8f).coerceIn(-1f, 1f)) }
                    scope.launch { ty.snapTo((ty.value + d.y / this@pointerInput.size.height * 1.8f).coerceIn(-1f, 1f)) }
                }
            }
            .pointerInput(b.id) {
                detectTapGestures {
                    if (b.earned) { haptics.select(); scope.launch { flip.animateTo(if (flip.targetValue < 90f) 180f else 0f, spring(0.62f, 130f)) } }
                }
            }
            .graphicsLayer { rotationY = tx.value * 26f + flip.value; rotationX = -ty.value * 26f; cameraDistance = 14f * density },
        contentAlignment = Alignment.Center,
    ) {
        if (!back) BadgeArt(b, size, tilt = { Offset(tx.value, ty.value) })
        else Box(Modifier.graphicsLayer { rotationY = 180f }, contentAlignment = Alignment.Center) {
            BadgeBack(b, size)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Caps("EARNED", P.onHero.copy(alpha = 0.6f))
                T(b.earnedAt?.let { SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(it)) } ?: "", Type.title, color = P.onHero, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PinSheet(b: Badge, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val k = remember { Animatable(0f) }
    LaunchedEffect(Unit) { k.animateTo(1f, spring(0.78f, 320f)) }
    fun close() { scope.launch { k.animateTo(0f, tween(200, easing = Motion.standard)); onClose() } }
    BackHandler { close() }
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = k.value.coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.6f))
            .clickable(remember { MutableInteractionSource() }, indication = null) { close() },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val pin = minOf(maxWidth * 0.52f, maxHeight * 0.32f, 230.dp)
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(max = maxHeight * 0.92f)
                .graphicsLayer { translationY = (1f - k.value) * 260.dp.toPx() }
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .background(P.card, SquircleShape(topStart = L.sheetRadius, topEnd = L.sheetRadius))
                .verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = L.pad, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HeldPin(b, pin)
            if (b.earned) T("Drag to tilt it. Tap to flip it.", Type.caption, faint = true, modifier = Modifier.padding(top = 10.dp))
            BigLine(b.title.uppercase(), 40, P.text, Modifier.fillMaxWidth().padding(top = 14.dp), TextAlign.Center, lines = 2)
            T(if (b.earned) b.roast else b.how, Type.body, sub = true, align = TextAlign.Center, modifier = Modifier.padding(top = 8.dp).widthIn(max = 360.dp))
            if (b.earned) T(b.how.trimEnd('.') + " · " + b.tier.label, Type.caption, faint = true, align = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
            else {
                Box(Modifier.padding(top = 18.dp).fillMaxWidth().height(12.dp).drawBehind { progressPill(b.progress * k.value.coerceIn(0f, 1f), P.cardRaised, P.sky) })
                T(b.progressLine() + " · " + b.tier.label, Type.caption, sub = true, align = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

/* ───────────── New badge! ───────────── */

private class Bit(val angle: Float, val speed: Float, val size: Float, val color: Color, val spin: Float, val long: Boolean)

/** A new pin lands: the page takes its colour, the pin drops in spinning, and confetti goes up. */
@Composable
fun Celebration(badges: List<Badge>, onClose: () -> Unit, onSeeAll: () -> Unit) {
    val b = badges.first()
    val haptics = LocalHaptics.current
    BackHandler(onBack = onClose)
    val enter = remember { Animatable(0f) }
    val drop = remember { Animatable(0f) }
    val spin = remember { Animatable(-540f) }
    val burst = remember { Animatable(0f) }
    val hue = Color(b.hue)
    val bits = remember(b.id) {
        val colors = listOf(P.coral, P.sun, P.peri, P.sky, Color(0xFF8FDCAA), Color.White, P.onHero).filter { it != hue }
        List(64) { Bit(Random.nextFloat() * 2 * PI.toFloat(), 0.35f + Random.nextFloat() * 0.75f, 5f + Random.nextFloat() * 8f, colors.random(), Random.nextFloat() * 900f - 450f, Random.nextBoolean()) }
    }
    LaunchedEffect(b.id) {
        launch { enter.animateTo(1f, tween(320, easing = Motion.emphasized)) }
        delay(160)
        launch { spin.animateTo(0f, spring(0.7f, 60f)) }
        launch { delay(230); haptics.celebrate(); burst.animateTo(1f, tween(1900, easing = Motion.emphasized)) }
        drop.animateTo(1f, spring(0.5f, 170f))
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = enter.value }.background(hue).clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        // Short and wide (a phone on its side): the pin on the left, the words on the right.
        val beside = maxWidth > maxHeight && maxHeight < 520.dp
        val pin = if (beside) minOf(maxWidth * 0.34f, maxHeight * 0.62f) else minOf(maxWidth * 0.62f, maxHeight * 0.34f, 300.dp)
        Canvas(Modifier.fillMaxSize()) {
            // Slow rays behind everything.
            val c = if (beside) Offset(size.width * 0.27f, size.height * 0.5f) else Offset(size.width / 2, size.height * 0.42f)
            rotate(burst.value * 24f, c) {
                for (i in 0 until 14) {
                    val a = i * 2 * PI / 14; val h = PI / 32; val far = hypot(size.width, size.height)
                    drawPath(Path().apply {
                        moveTo(c.x, c.y)
                        lineTo(c.x + (cos(a - h) * far).toFloat(), c.y + (sin(a - h) * far).toFloat())
                        lineTo(c.x + (cos(a + h) * far).toFloat(), c.y + (sin(a + h) * far).toFloat()); close()
                    }, Color.White.copy(alpha = 0.13f * drop.value.coerceIn(0f, 1f)))
                }
            }
            val k = burst.value
            if (k > 0f) bits.forEach { p ->
                val d = p.speed * size.minDimension * 0.95f * k
                val at = Offset(c.x + cos(p.angle) * d, c.y + sin(p.angle) * d + size.height * 0.34f * k * k)
                val s = p.size.dp.toPx()
                rotate(p.spin * k, at) {
                    drawRect(p.color, Offset(at.x - s / 2, at.y - s / 4), Size(s, if (p.long) s * 0.45f else s), alpha = (1f - ((k - 0.72f) / 0.28f).coerceIn(0f, 1f)))
                }
            }
        }
        val tag: @Composable () -> Unit = {
            Box(Modifier.background(P.onHero, SquircleShape(50)).padding(horizontal = 18.dp, vertical = 9.dp)) {
                Caps(if (badges.size > 1) "${badges.size} NEW BADGES" else "NEW BADGE", hue)
            }
        }
        val art: @Composable () -> Unit = {
            Box(Modifier.graphicsLayer {
                translationY = -(1f - drop.value) * 420.dp.toPx(); rotationY = spin.value; cameraDistance = 14f * density
            }) { HeldPin(b, pin) }
        }
        val words: @Composable (Int) -> Unit = { size ->
            BigLine(b.title.uppercase(), size, P.onHero, Modifier.fillMaxWidth(), TextAlign.Center, lines = 2)
            T(b.roast, Type.body.copy(fontSize = 17.sp, lineHeight = 24.sp), color = P.onHero.copy(alpha = 0.85f), align = TextAlign.Center, modifier = Modifier.padding(top = 10.dp).widthIn(max = 360.dp))
            if (badges.size > 1) {
                Row(Modifier.padding(top = if (beside) 14.dp else 24.dp), horizontalArrangement = Arrangement.spacedBy((-10).dp), verticalAlignment = Alignment.CenterVertically) {
                    badges.drop(1).take(5).forEachIndexed { i, o -> Rise(12 + i * 2) { BadgeArt(o, if (beside) 44.dp else 54.dp) } }
                }
                if (badges.size > 6) T("and ${badges.size - 6} more", Type.caption, color = P.onHero.copy(alpha = 0.7f), modifier = Modifier.padding(top = 8.dp))
            }
        }
        val buttons: @Composable () -> Unit = {
            Row(Modifier.widthIn(max = 480.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).height(56.dp).press(onSeeAll, Feel.Press).background(P.onHero.copy(alpha = 0.12f), SquircleShape(50)), contentAlignment = Alignment.Center) {
                    T("See them all", Type.label, color = P.onHero, maxLines = 1)
                }
                Box(Modifier.weight(1f).height(56.dp).press(onClose, Feel.Press).background(P.onHero, SquircleShape(50)), contentAlignment = Alignment.Center) {
                    T("I earned this", Type.label, color = lerp(hue, Color.White, 0.3f), maxLines = 1)
                }
            }
        }
        val page = Modifier.fillMaxSize().clearOfSides().statusBarsPadding().navigationBarsPadding().padding(horizontal = L.pad, vertical = if (beside) 4.dp else L.page)
        if (beside) Row(page, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(0.5f), contentAlignment = Alignment.Center) { art() }
            Column(Modifier.weight(0.5f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    tag(); Spacer(Modifier.height(14.dp)); words(46)
                }
                buttons()
            }
        } else Column(page, horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                tag(); Spacer(Modifier.height(26.dp)); art(); Spacer(Modifier.height(26.dp)); words(64)
            }
            buttons()
        }
    }
}
