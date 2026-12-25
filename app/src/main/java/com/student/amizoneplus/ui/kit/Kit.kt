package com.student.amizoneplus.ui.kit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.student.amizoneplus.ui.pets.hangPoints
import com.student.amizoneplus.ui.pets.perch
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.cos
import androidx.compose.ui.graphics.drawscope.clipPath
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** True inside a fused shape: children draw no background and dim instead of shrinking. */
val LocalInFused = compositionLocalOf { false }

/* ───────────── Text ───────────── */

@Composable
fun T(
    text: String,
    style: TextStyle = Type.body,
    modifier: Modifier = Modifier,
    ink: Boolean = false,
    sub: Boolean = false,
    faint: Boolean = false,
    color: Color? = null,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
) {
    val c = color ?: if (faint) P.faint else if (sub) P.sub else P.text
    // Big titles are things pets can stand on.
    val m = if (style.fontSize.isSp && style.fontSize.value >= 30f) modifier.perch() else modifier
    FitText(text, m, c, style, maxLines, align)
}

@Composable
fun Caps(text: String, color: Color, modifier: Modifier = Modifier) = FitText(text, modifier, color, Type.caps, 1, null)

/**
 * Text that ends in "…" when it doesn't fit — and then opens up to show everything
 * when tapped (tap again to fold it back). Text that fits behaves like plain text.
 */
@Composable
fun FitText(text: String, modifier: Modifier, color: Color, style: TextStyle, maxLines: Int, align: TextAlign?) {
    var open by remember(text) { mutableStateOf(false) }
    var cut by remember(text) { mutableStateOf(false) }
    val haptics = LocalHaptics.current
    val canOpen = maxLines != Int.MAX_VALUE && (cut || open)
    Text(
        text,
        modifier
            .then(
                if (canOpen) Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { haptics.select(); open = !open }
                else Modifier,
            )
            .animateContentSize(tween(Motion.MORPH_MS, easing = Motion.emphasized)),
        color = color, style = style,
        maxLines = if (open) Int.MAX_VALUE else maxLines,
        overflow = TextOverflow.Ellipsis, textAlign = align,
        onTextLayout = { if (!open) cut = it.hasVisualOverflow },
    )
}

/** Attendance target: 75 (Amizone's minimum) to 95, in steps of 5. */
@Composable
fun TargetPicker(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier, bg: Color = P.cardRaised, fg: Color = P.text, activeBg: Color = P.cream, activeFg: Color = P.onCream) {
    val haptics = LocalHaptics.current
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        com.student.amizoneplus.logic.TARGETS.forEach { v ->
            val on = v == value
            val bgc by animateColorAsState(if (on) activeBg else bg, tween(260), label = "tgt")
            Box(
                Modifier.weight(1f).height(40.dp).press({ if (!on) { haptics.select(); onChange(v) } }, Feel.None, 0.92f)
                    .background(bgc, SquircleShape(50)),
                contentAlignment = Alignment.Center,
            ) { Text("$v%", style = Type.label, color = if (on) activeFg else fg, maxLines = 1) }
        }
    }
}

/* ───────────── Press: scale, or dim inside fused shapes; with haptics ───────────── */

enum class Feel { Tap, Press, Select, None }

fun Modifier.press(onClick: (() -> Unit)?, feel: Feel = Feel.Tap, scaleTo: Float = 0.97f): Modifier = composed {
    if (onClick == null) return@composed this
    val haptics = LocalHaptics.current
    val inFused = LocalInFused.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val k by animateFloatAsState(if (pressed) 1f else 0f, if (pressed) Motion.press() else Motion.spring(), label = "press")
    this
        .graphicsLayer {
            if (inFused) alpha = 1f - 0.25f * k
            else { val s = 1f - (1f - scaleTo) * k; scaleX = s; scaleY = s }
        }
        .clickable(interactionSource = source, indication = null) {
            when (feel) {
                Feel.Tap -> haptics.tap()
                Feel.Press -> haptics.press()
                Feel.Select -> haptics.select()
                Feel.None -> Unit
            }
            onClick()
        }
}

/* ───────────── Rise: smooth glide-in, whole block as one layer ───────────── */

@Composable
fun Rise(index: Int = 0, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(30 + index * Motion.STAGGER_MS)
        p.animateTo(1f, tween(Motion.ENTER_MS, easing = Motion.emphasized))
    }
    Box(
        modifier.graphicsLayer {
            alpha = (p.value * 1.4f).coerceAtMost(1f)
            translationY = 12f * density * (1f - p.value)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
    ) { content() }
}

/* ───────────── Surfaces ───────────── */

/** Rounded card. Dark grey in dark mode, white in light mode. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    color: Color = P.card,
    onClick: (() -> Unit)? = null,
    feel: Feel = Feel.Tap,
    padding: Dp = L.pad,
    radius: Dp = L.radius,
    /** Drawn on the card's own colour, under its content and inside its corners. */
    under: (androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val inFused = LocalInFused.current
    Column(
        modifier
            .perch()
            .press(onClick, feel)
            .then(if (inFused) Modifier else Modifier.background(color, SquircleShape(radius)))
            .then(if (under == null) Modifier else Modifier.drawBehind {
                clipPath(squirclePath(Rect(0f, 0f, size.width, size.height), radius.toPx())) { under() }
            })
            .padding(padding),
        content = content,
    )
}

/** Old name for [Card]; kept for screens not yet restyled. */
@Composable
fun Ink(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, feel: Feel = Feel.Tap, padding: Dp = L.pad, content: @Composable ColumnScope.() -> Unit) =
    Card(modifier, P.card, onClick, feel, padding, content = content)

/** Round button: cream disc with a dark icon (or any colours). */
@Composable
fun CircleButton(
    icon: ImageVector,
    onClick: (() -> Unit)?,
    size: Dp = 48.dp,
    bg: Color = P.cream,
    fg: Color = P.onCream,
    feel: Feel = Feel.Tap,
    badge: Boolean = false,
) {
    Box(Modifier.perch().size(size).press(onClick, feel, 0.9f).background(bg, SquircleShape(50)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(size * 0.44f))
        if (badge) Box(Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = 9.dp).size(8.dp).background(P.red, CircleShape))
    }
}

/** The reference's ↗ button. */
@Composable
fun ArrowButton(onClick: (() -> Unit)?, size: Dp = 44.dp) = CircleButton(Icons.Outlined.NorthEast, onClick, size)

/** Red floating + button. */
@Composable
fun Fab(onClick: () -> Unit, icon: ImageVector = Icons.Outlined.Add) =
    CircleButton(icon, onClick, 56.dp, P.red, Color.White, Feel.Press)

@Composable
fun Avatar(text: String, color: Color = P.sun, size: Dp = 48.dp) {
    val initials = text.split(' ', '/', '-').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1) }.uppercase().ifEmpty { "?" }
    Box(Modifier.perch().size(size).background(color, SquircleShape(size * 0.32f)), contentAlignment = Alignment.Center) {
        Text(initials, style = Type.title.copy(fontSize = (size.value * 0.42f).sp), color = P.onHero)
    }
}

/**
 * A pill track filled to [frac] (0..1). The fill is always a full pill: below one bar-height it
 * slides out through the track's rounded end, so it empties smoothly all the way to zero.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.progressPill(frac: Float, track: Color, fill: Color) {
    val h = size.height
    val trackPath = squirclePillPath(Rect(0f, 0f, size.width, h))
    drawPath(trackPath, track)
    val w = size.width * frac.coerceIn(0f, 1f)
    if (w <= 0f) return
    clipPath(trackPath) { drawPath(squirclePillPath(Rect(min(0f, w - h), 0f, w, h)), fill) }
}

/* ───────────── Pills & chips ───────────── */

enum class Tone { Lav, Ink, Good, Warn, Bad, Ghost, Sage, Sky, Sun, Cream }

@Composable
fun Chip(text: String, tone: Tone = Tone.Lav, dot: Color? = null) {
    val (bg, fg) = when (tone) {
        Tone.Lav -> P.lilac to P.onHero
        Tone.Sage -> P.sage to P.onHero
        Tone.Sky -> P.sky to P.onHero
        Tone.Sun -> P.sun to P.onHero
        Tone.Cream -> P.cream to P.onCream
        Tone.Ink -> P.cardRaised to P.text
        Tone.Good -> P.goodSoft to P.good
        Tone.Warn -> P.warnSoft to P.warn
        Tone.Bad -> P.badSoft to P.bad
        Tone.Ghost -> Color.Transparent to P.sub
    }
    Row(
        Modifier
            .background(bg, SquircleShape(50))
            .then(if (tone == Tone.Ghost) Modifier.border(1.dp, P.line, SquircleShape(50)) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) { Box(Modifier.size(9.dp).background(dot, CircleShape)); Spacer(Modifier.width(7.dp)) }
        Caps(text, fg)
    }
}

/** Pill with a ⌄ — filters and selectors ("all ⌄", "this week ⌄"). */
@Composable
fun DropdownPill(text: String, onClick: () -> Unit, bg: Color = P.cream, fg: Color = P.onCream) {
    Row(
        Modifier.perch().press(onClick, Feel.Select).background(bg, SquircleShape(50)).padding(start = 16.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(text, Type.label, color = fg, maxLines = 1)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Outlined.KeyboardArrowDown, null, tint = fg, modifier = Modifier.size(18.dp))
    }
}

/** Big white selector pill (the reference's "The Daily Grind, NY ⌄"). */
@Composable
fun SelectorPill(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.perch().fillMaxWidth().press(onClick).background(P.cream, SquircleShape(50)).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = P.onCream, modifier = Modifier.size(20.dp))
        T(text, Type.label, color = P.onCream, maxLines = 1, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        Box(Modifier.size(42.dp).background(P.onCream, SquircleShape(50)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.KeyboardArrowDown, null, tint = P.cream, modifier = Modifier.size(20.dp))
        }
    }
}

/** "64 employees" — a big number with a small label, on a translucent tile. */
@Composable
fun RowScope.StatTile(value: String, label: String, bg: Color, fg: Color = P.onHero, onClick: (() -> Unit)? = null) {
    // The label sits beside the number, or under it when its longest word wouldn't fit there.
    androidx.compose.ui.layout.Layout({
        // Trim the font's built-in space above/below the digits, so the number sits centred
        // in the box instead of floating high with an empty band underneath.
        Text(value, style = Type.num.copy(lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
            androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both)),
            color = fg, maxLines = 1)
        T(label, Type.caption, color = fg.copy(alpha = 0.8f), maxLines = 2)
    }, Modifier.weight(1f).fillMaxHeight().perch().press(onClick).background(bg, SquircleShape(22.dp)).padding(horizontal = 18.dp, vertical = 16.dp)) { (num, lab), c ->
        val gap = 10.dp.roundToPx()
        val free = c.copy(minWidth = 0, minHeight = 0)
        val n = num.measure(free)
        // (Asked for, not measured: this also runs while the row works out its height.)
        val room = c.maxWidth - num.maxIntrinsicWidth(c.maxHeight) - gap
        val beside = room >= lab.minIntrinsicWidth(c.maxHeight)
        val l = lab.measure(if (beside) free.copy(maxWidth = room) else free)
        if (beside) {
            val h = maxOf(n.height, l.height, c.minHeight)
            layout(c.maxWidth, h) { n.place(0, (h - n.height) / 2); l.place(n.width + gap, (h - l.height) / 2) }
        } else {
            val under = 4.dp.roundToPx()
            layout(c.maxWidth, maxOf(n.height + under + l.height, c.minHeight)) { n.place(0, 0); l.place(0, n.height + under) }
        }
    }
}

@Composable
fun SearchPill(value: String, onChange: (String) -> Unit, placeholder: String, bg: Color = P.cardRaised, fg: Color = P.text, onSearch: () -> Unit = {}) {
    Row(
        Modifier.perch().fillMaxWidth().heightIn(min = 54.dp).background(bg, SquircleShape(50)).padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = fg.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp)) {
            if (value.isEmpty()) T(placeholder, Type.body, color = fg.copy(alpha = 0.6f), maxLines = 1)
            BasicTextField(value, onChange, singleLine = true, textStyle = Type.body.copy(color = fg),
                modifier = Modifier.fillMaxWidth().semantics { this.contentDescription = placeholder },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onSearch() }),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(fg))
        }
        if (value.isNotEmpty()) Box(Modifier.size(40.dp).press({ onChange("") }, Feel.Select, 0.9f), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Close, "Clear", tint = fg, modifier = Modifier.size(18.dp))
        }
    }
}

/** Live "2:59:12"-style countdown chip. */
@Composable
fun CountdownChip(targetMs: Long, color: Color = P.good) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val ms = (targetMs - now).coerceAtLeast(0)
    Box(Modifier.background(color.copy(alpha = 0.2f), SquircleShape(8.dp)).padding(horizontal = 6.dp, vertical = 1.dp)) {
        T("%d:%02d:%02d".format(ms / 3_600_000, (ms % 3_600_000) / 60_000, (ms % 60_000) / 1000), Type.label, color = color, maxLines = 1)
    }
}

/* ───────────── Fused geometry (kept for the menu's unfolding rows) ───────────── */

private fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float) = squirclePath(Rect(l, t, r, b), rad)

private fun Path.unionWith(other: Path): Path = Path().also { it.op(this, other, PathOperation.Union) }
private fun Path.minus(other: Path): Path = Path().also { it.op(this, other, PathOperation.Difference) }

fun stackPath(w: Float, blocks: List<Pair<Float, Float>>, radius: Float, notch: Float): Path {
    var p = Path()
    blocks.forEach { (t, h) -> p = p.unionWith(rr(0f, t, w, t + h, min(radius, h / 2))) }
    for (i in 0 until blocks.size - 1) {
        val bot = blocks[i].first + blocks[i].second
        val top = blocks[i + 1].first
        val g = (top - bot) / 2
        if (g <= 0f) continue
        p = p.unionWith(Path().apply { addRect(Rect(0f, bot, w, top)) })
        val n = min(notch, w / 2 - g)
        p = p.minus(rr(-4 * g, bot, n, top, g)).minus(rr(w - n, bot, w + 4 * g, top, g))
    }
    return p
}

fun pairPath(w: Float, h: Float, gap: Float, radius: Float, notch: Float): Path {
    val w1 = (w - gap) / 2
    val r = min(radius, h / 2)
    val g = gap / 2
    val n = min(notch, h / 2 - g)
    return rr(0f, 0f, w1, h, r).unionWith(rr(w1 + gap, 0f, w, h, r))
        .unionWith(Path().apply { addRect(Rect(w1, 0f, w1 + gap, h)) })
        .minus(rr(w1, -4 * g, w1 + gap, n, g)).minus(rr(w1, h - n, w1 + gap, h + 4 * g, g))
}

@Composable
fun Fused(modifier: Modifier = Modifier, color: Color = P.card, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val joint = with(d) { L.joint.roundToPx() }
    val radius = with(d) { L.radius.toPx() }
    val notch = with(d) { L.notch.toPx() }
    val blocks = remember { mutableStateOf(listOf<Pair<Float, Float>>()) }
    Layout(
        content = { CompositionLocalProvider(LocalInFused provides true) { content() } },
        modifier = modifier.drawBehind { if (blocks.value.isNotEmpty()) drawPath(stackPath(size.width, blocks.value, radius, notch), color) },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        var y = 0
        val list = ArrayList<Pair<Float, Float>>()
        placeables.forEachIndexed { i, p -> if (i > 0) y += joint; list += y.toFloat() to p.height.toFloat(); y += p.height }
        if (list != blocks.value) blocks.value = list
        layout(constraints.maxWidth, y) {
            var yy = 0
            placeables.forEachIndexed { i, p -> if (i > 0) yy += joint; p.place(0, yy); yy += p.height }
        }
    }
}

@Composable
fun PairCards(modifier: Modifier = Modifier, left: @Composable () -> Unit, right: @Composable () -> Unit) {
    Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(L.block)) {
        Box(Modifier.weight(1f).fillMaxSize().background(P.card, SquircleShape(L.radius))) { left() }
        Box(Modifier.weight(1f).fillMaxSize().background(P.card, SquircleShape(L.radius))) { right() }
    }
}

/* ───────────── Buttons & rows ───────────── */

enum class BtnKind { Lav, Ghost, Ink, Outline }

@Composable
fun RowScope.Btn(label: String, kind: BtnKind = BtnKind.Lav, icon: ImageVector? = null, onClick: (() -> Unit)?) {
    val bg = when (kind) { BtnKind.Lav -> P.cream; BtnKind.Ink -> P.text; else -> Color.Transparent }
    val fg = when (kind) { BtnKind.Lav -> P.onCream; BtnKind.Ink -> P.bg; BtnKind.Ghost, BtnKind.Outline -> P.text }
    val border = when (kind) { BtnKind.Ghost, BtnKind.Outline -> P.line; else -> bg }
    Row(
        Modifier.weight(1f).press(onClick, Feel.Press).height(54.dp).background(bg, SquircleShape(50))
            .border(1.dp, border, SquircleShape(50)).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Caps(label, fg)
    }
}

/** A list row card: title, subtitle, and a trailing ↗ (or custom). */
@Composable
fun OutlineRow(title: String, sub: String? = null, onClick: (() -> Unit)? = null, right: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.perch().fillMaxWidth().press(onClick).heightIn(min = 72.dp).background(P.card, SquircleShape(24.dp)).padding(start = L.pad, end = 14.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            T(title, Type.title.copy(fontSize = 21.sp, lineHeight = 23.sp), maxLines = 2)
            if (sub != null) T(sub, Type.caption, sub = true, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
        }
        if (right != null) right() else if (onClick != null) ArrowButton(onClick, 40.dp) else Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = P.sub)
    }
}

@Composable
fun SectionLabel(text: String, color: Color = P.sub) = Caps(text, color, Modifier.padding(start = 6.dp, top = 6.dp))

/* ───────────── Numbers ───────────── */

@Composable
fun CountUp(value: Double, decimals: Int = 0, suffix: String = "", style: TextStyle = Type.num, color: Color = P.text, modifier: Modifier = Modifier) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) { anim.animateTo(value.toFloat(), tween(900, easing = Motion.emphasized)) }
    Text("%.${decimals}f".format(anim.value) + suffix, modifier, color = color, style = style, maxLines = 1)
}

/** Segmented bar, filling smoothly. */
@Composable
fun SegBar(pct: Double, marker: Int?, tone: Color, modifier: Modifier = Modifier, segments: Int = 20, height: Dp = 32.dp, track: Color = P.cardRaised) {
    val haptics = LocalHaptics.current
    val target = ((pct.coerceIn(0.0, 100.0) / 100.0) * segments).roundToInt()
    var filled by remember { mutableIntStateOf(0) }
    LaunchedEffect(target) {
        filled = 0; delay(200)
        for (n in 1..target) { filled = n; if (n % 4 == 0) haptics.tick(); delay((14 + 30 * (n.toFloat() / target).pow(3)).toLong()) }
    }
    val markIdx = marker?.let { ((it / 100.0) * segments).roundToInt() - 1 } ?: -1
    Row(modifier.height(height), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(segments) { i ->
            val c by animateColorAsState(if (i < filled) tone else track, tween(220), label = "seg")
            Box(Modifier.weight(1f).fillMaxSize().background(c, SquircleShape(4.dp))
                .then(if (i == markIdx && i >= filled) Modifier.border(1.dp, P.sub, SquircleShape(4.dp)) else Modifier))
        }
    }
}

/** Mon–Sun bars, growing smoothly. */
@Composable
fun WeekBars(values: List<Double?>, height: Dp = 72.dp, bar: Color = P.sky, track: Color = P.cardRaised) {
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(height).background(track, SquircleShape(10.dp)), contentAlignment = Alignment.BottomCenter) {
                    if (v != null) {
                        val f = remember { Animatable(0f) }
                        LaunchedEffect(v) { delay(100L + i * 40L); f.animateTo(v.coerceAtLeast(0.06).toFloat(), tween(650, easing = Motion.emphasized)) }
                        Box(Modifier.fillMaxWidth().height(height * f.value).background(bar, SquircleShape(10.dp)))
                    }
                }
                T(days[i], Type.caption.copy(fontSize = 11.sp), sub = true, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** Weekday % circles (reference "Venue Capacity" row). Null days are hatched. */
private val WeekDayFree = com.student.amizoneplus.logic.WeekDay.Kind.Free
private val WeekDayFuture = com.student.amizoneplus.logic.WeekDay.Kind.Future

/** No classes on this day (past or ahead): drawn with an emoji instead of a number. */
val com.student.amizoneplus.logic.WeekDay.restDay: Boolean
    get() = total == 0 && (kind == WeekDayFree || kind == WeekDayFuture)

@Composable
fun DayCircles(days: List<com.student.amizoneplus.logic.WeekDay>, selected: Int, onSelect: (Int) -> Unit, onColor: Color = P.onHero, todayIdx: Int = -1) {
    // The "no classes" bubble opens only when a free day is tapped (tap again to close).
    var bubble by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        // Seven equal columns; the circles give way on narrow screens so they never touch.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cell = maxWidth / days.size.coerceAtLeast(1)
        val dot = (cell - 6.dp).coerceIn(24.dp, 40.dp)
        // One size for all seven names (and all seven numbers), capped to what fits.
        val (nameStyle, numStyle) = with(androidx.compose.ui.platform.LocalDensity.current) {
            Type.caption.copy(fontSize = minOf(13.sp.toDp(), cell * 0.4f).toSp()) to Type.caption.copy(fontSize = minOf(11.sp.toDp(), dot * 0.34f).toSp(), letterSpacing = 0.sp)
        }
        Row(Modifier.fillMaxWidth()) {
            days.forEachIndexed { i, d ->
                val active = i == selected
                val scale by animateFloatAsState(if (active) (if (d.restDay) 1.16f else 1.08f) else 1f, Motion.spring(), label = "dc")
                val emojiScale by animateFloatAsState(if (active && d.restDay) 1.22f else 1f, Motion.spring(), label = "de")
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).press({ bubble = if (i == selected && bubble) false else d.restDay; onSelect(i) }, Feel.Select, 0.9f)) {
                    T(d.label, nameStyle, color = onColor.copy(alpha = 0.75f), maxLines = 1)
                    Box(
                        Modifier.padding(top = 8.dp).size(dot).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
                            .drawBehind {
                                val r = size.minDimension / 2
                                when {
                                    active -> drawCircle(P.onHero)
                                    d.kind == WeekDayFuture -> {
                                        drawCircle(Color.White.copy(alpha = 0.18f))
                                        clipRect { // hatched: still ahead
                                            var x = -size.width
                                            while (x < size.width) {
                                                drawLine(Color.White.copy(alpha = 0.30f), Offset(x, size.height), Offset(x + size.width, 0f), 1.5f)
                                                x += 6.dp.toPx()
                                            }
                                        }
                                    }
                                    d.kind == WeekDayFree -> drawCircle(Color.White.copy(alpha = 0.30f))
                                    d.kind == com.student.amizoneplus.logic.WeekDay.Kind.Pending -> drawCircle(Color.White.copy(alpha = 0.55f), r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                                    else -> { drawCircle(Color.White.copy(alpha = 0.55f)); drawCircle(Color.White, r - 3.dp.toPx()) }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val ink = if (active) Color.White else P.onHero
                        when {
                            d.restDay -> Text(Quips.freeDay(d.epochDay).emoji, fontSize = 18.sp,
                                modifier = Modifier.graphicsLayer { scaleX = emojiScale; scaleY = emojiScale; alpha = if (d.kind == WeekDayFuture && !active) 0.75f else 1f })
                            d.kind == com.student.amizoneplus.logic.WeekDay.Kind.Rate ->
                                T("${(d.rate * 100).roundToInt()}", numStyle, color = ink, maxLines = 1)
                            else -> T("${d.total}", numStyle, color = ink, maxLines = 1) // classes, not marked yet / ahead
                        }
                    }
                }
            }
        }
        }

        // The speech bubble that unfolds from a tapped emoji.
        val sel = days.getOrNull(selected)
        val caretX by animateFloatAsState((selected + 0.5f) / days.size.coerceAtLeast(1), Motion.spring(), label = "caret")
        androidx.compose.animation.AnimatedVisibility(
            visible = bubble && sel?.restDay == true,
            enter = androidx.compose.animation.expandVertically(tween(Motion.MORPH_MS, easing = Motion.emphasized), expandFrom = Alignment.Top) +
                androidx.compose.animation.scaleIn(tween(Motion.MORPH_MS, easing = Motion.emphasized), initialScale = 0.4f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(caretX, 0f)) +
                androidx.compose.animation.fadeIn(tween(220)),
            exit = androidx.compose.animation.shrinkVertically(tween(300, easing = Motion.emphasized), shrinkTowards = Alignment.Top) +
                androidx.compose.animation.scaleOut(tween(300, easing = Motion.emphasized), targetScale = 0.5f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(caretX, 0f)) +
                androidx.compose.animation.fadeOut(tween(160)),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                // caret pointing at the tapped day
                Box(Modifier.fillMaxWidth().height(9.dp).drawBehind {
                    val cx = size.width * caretX
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx - 9.dp.toPx(), size.height); lineTo(cx, 0f); lineTo(cx + 9.dp.toPx(), size.height); close()
                    }
                    drawPath(path, P.onHero)
                })
                Row(
                    Modifier.fillMaxWidth().background(P.onHero, SquircleShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    androidx.compose.animation.AnimatedContent(sel?.epochDay ?: 0L, transitionSpec = {
                        (androidx.compose.animation.fadeIn(tween(220)) + androidx.compose.animation.scaleIn(tween(320, easing = Motion.emphasized), initialScale = 0.6f)) togetherWith
                            androidx.compose.animation.fadeOut(tween(120))
                    }, label = "bubbleEmoji") { e -> Text(Quips.freeDay(e).emoji, fontSize = 30.sp) }
                    Column(Modifier.weight(1f)) {
                        T("No classes scheduled", Type.label, color = Color.White)
                        T(sel?.let { Quips.freeDay(it.epochDay).line }.orEmpty(),
                            Type.caption, color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}



private fun fullDay(short: String) = when (short) {
    "Mon" -> "Monday"; "Tue" -> "Tuesday"; "Wed" -> "Wednesday"; "Thu" -> "Thursday"
    "Fri" -> "Friday"; "Sat" -> "Saturday"; else -> "Sunday"
}

/** One line about the selected day under the circles (rest days get the bubble instead). */
fun dayLine(d: com.student.amizoneplus.logic.WeekDay, isToday: Boolean): String? {
    if (d.restDay) return null
    val name = if (isToday) "Today" else d.label
    return when (d.kind) {
        com.student.amizoneplus.logic.WeekDay.Kind.Rate -> "$name · ${d.present} of ${d.marked} present" + if (d.total > d.marked) " · ${d.total - d.marked} not marked yet" else ""
        com.student.amizoneplus.logic.WeekDay.Kind.Pending -> "$name · ${d.total} class${if (d.total == 1) "" else "es"}, attendance not marked yet"
        com.student.amizoneplus.logic.WeekDay.Kind.Future -> "$name · ${d.total} class${if (d.total == 1) "" else "es"} ahead"
        else -> null
    }
}

/**
 * Area chart (0..1 values) that draws itself in and morphs between data sets.
 * A dotted guide marks [highlight].
 */
@Composable
fun AreaChart(values: List<Float>, modifier: Modifier = Modifier, fill: Color = P.coral, highlight: Int? = null, guide: Color = P.onHero,
              lines: List<Pair<Float, Color>> = emptyList()) {
    val reveal = remember { Animatable(0f) }
    val morph = remember { Animatable(1f) }
    var from by remember { mutableStateOf(values) }
    var to by remember { mutableStateOf(values) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(900, easing = Motion.emphasized)) }
    LaunchedEffect(values) {
        if (values != to) {
            from = interp(from, to, morph.value); to = values
            morph.snapTo(0f); morph.animateTo(1f, tween(Motion.MORPH_MS, easing = Motion.emphasized))
        }
    }
    Canvas(modifier) {
        val pts = interp(from, to, morph.value)
        if (pts.size < 2) return@Canvas
        val w = size.width; val h = size.height
        // Room at both ends for a whole dot.
        val x0 = CHART_INSET.toPx(); val x9 = w - x0
        val step = (x9 - x0) / (pts.size - 1)
        fun y(v: Float) = h - (v.coerceIn(0f, 1f) * h * 0.86f) - h * 0.04f
        val line = Path().apply {
            moveTo(x0, y(pts[0]))
            for (i in 1 until pts.size) {
                val a = x0 + (i - 1) * step; val x1 = x0 + i * step
                cubicTo(a + step / 2, y(pts[i - 1]), x1 - step / 2, y(pts[i]), x1, y(pts[i]))
            }
        }
        val area = Path().apply { addPath(line); lineTo(x9, h); lineTo(x0, h); close() }
        clipRect(right = w * reveal.value) {
            drawPath(area, Brush.verticalGradient(listOf(fill, fill.copy(alpha = 0.55f))))
            drawPath(line, guide, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            pts.forEachIndexed { i, v -> if (i % 3 == 0 || i == pts.lastIndex) drawCircle(guide, 3.5.dp.toPx(), Offset(x0 + i * step, y(v))) }
        }
        // Reference lines (e.g. 50%, the target), dashed so they read over the fill.
        lines.forEach { (v, c) ->
            drawLine(c, Offset(0f, y(v)), Offset(w, y(v)), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
        }
        highlight?.takeIf { it in pts.indices }?.let { i ->
            val x = x0 + i * step
            drawLine(guide, Offset(x, 0f), Offset(x, h), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 6.dp.toPx())), cap = StrokeCap.Round)
            drawCircle(guide, 5.dp.toPx(), Offset(x, y(pts[i])))
        }
    }
}

/** Space [AreaChart] keeps clear at either end, so the outer dots aren't cut in half. */
val CHART_INSET = 5.dp

/** Where [AreaChart] draws a value, as a fraction of its height from the top. */
fun areaChartY(v: Float) = 1f - v.coerceIn(0f, 1f) * 0.86f - 0.04f

private fun interp(a: List<Float>, b: List<Float>, t: Float): List<Float> {
    if (a.isEmpty()) return b
    val n = b.size
    return List(n) { i ->
        val av = a.getOrElse((i.toFloat() / (n - 1).coerceAtLeast(1) * (a.size - 1)).roundToInt()) { 0f }
        av + (b[i] - av) * t
    }
}

/**
 * Clock dial (reference "Operational Timing"): 12-hour face with tick marks,
 * today's classes as arcs (current/next highlighted), and live hands.
 */
@Composable
fun ClockDial(arcs: List<ClockArc>, modifier: Modifier = Modifier, links: List<ClockArc> = emptyList()) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(arcs) { sweep.snapTo(0f); sweep.animateTo(1f, tween(1100, easing = Motion.emphasized)) }
    // A cat can hang from the hour and minute hands (a point ~60% along each).
    val hands = Modifier.hangPoints { b ->
        val cal = Calendar.getInstance()
        val r = min(b.width, b.height) / 2
        val c = b.center
        val hA = Math.toRadians(((cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) / 12f * 360f - 90f).toDouble())
        val mA = Math.toRadians(((cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f) / 60f * 360f - 90f).toDouble())
        listOf(
            Offset((c.x + cos(mA) * r * 0.55f).toFloat(), (c.y + sin(mA) * r * 0.55f).toFloat()),
            Offset((c.x + cos(hA) * r * 0.36f).toFloat(), (c.y + sin(hA) * r * 0.36f).toFloat()),
        )
    }
    Canvas(modifier.then(hands)) {
        val c = center
        val r = size.minDimension / 2
        // A round white face in a soft white halo; the hour dots and the class track follow
        // the same outline.
        val face = r * 0.9f
        for (k in 14 downTo 1) {
            drawPath(superellipse(c, face * (1f + k * 0.008f)), Color.White.copy(alpha = 0.05f))
        }
        drawPath(superellipse(c, face), ClockFace)
        fun angleOf(ms: Long): Float {
            val cal = Calendar.getInstance().apply { timeInMillis = ms }
            val h = cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f + cal.get(Calendar.SECOND) / 3600f
            return h / 12f * 360f - 90f
        }
        // Hour dashes just inside the edge; longer and darker at 12, 3, 6 and 9.
        for (i in 0 until 12) {
            val big = i % 3 == 0
            val deg = i * 30f - 90f
            drawLine(P.onHero.copy(alpha = if (big) 0.7f else 0.25f), onSquircle(c, face * (if (big) 0.885f else 0.905f), deg), onSquircle(c, face * 0.955f, deg),
                (if (big) 2.6f else 1.8f).dp.toPx(), cap = StrokeCap.Round)
        }
        // Classes: rounded segments on one track that runs around the squircle, over a faint
        // groove showing the whole 12 hours. The current/next class is coral and a bit bolder,
        // lab periods are lilac and stapled across their break, cancelled ones dashed.
        val track = face * 0.8f
        val ringW = face * 0.085f
        drawPath(squircleArc(c, track, -90f, 359.9f), P.onHero.copy(alpha = 0.05f), style = Stroke(ringW))
        fun colorOf(a: ClockArc) = when { a.cancelled -> P.onHero.copy(alpha = 0.25f); a.hot -> P.coral; a.lab -> P.lilac; else -> ClockClass }
        arcs.forEach { a ->
            val span = (((a.end - a.start) / 3_600_000f) * 30f * sweep.value).coerceAtMost(359f)
            if (span <= 0.5f) return@forEach
            val w = if (a.hot) ringW * 1.25f else ringW
            // Round caps eat into the gap between classes; pull the ends in so they still part.
            val inset = (w / 2 / track * 57.3f).coerceAtMost(span / 3)
            if (a.cancelled) {
                // A hollow pill with a line struck through it, like the struck-out name on its card.
                val seg = squircleArc(c, track, angleOf(a.start) + inset, span - inset * 2)
                val edge = 1.6.dp.toPx()
                drawPath(seg, P.onHero.copy(alpha = 0.3f), style = Stroke(w, cap = StrokeCap.Round))
                drawPath(seg, ClockFace, style = Stroke(w - edge * 2, cap = StrokeCap.Round))
                drawPath(seg, P.onHero.copy(alpha = 0.35f), style = Stroke(edge, cap = StrokeCap.Round))
            } else drawPath(squircleArc(c, track, angleOf(a.start) + inset, span - inset * 2), colorOf(a), style = Stroke(w, cap = StrokeCap.Round))
        }
        if (sweep.value > 0.95f) links.forEach { a ->
            val span = ((a.end - a.start) / 3_600_000f) * 30f
            val ext = ringW / track * 57.3f
            for (k in listOf(-0.3f, 0.3f)) drawPath(squircleArc(c, track + ringW * k, angleOf(a.start) - ext, span + ext * 2), colorOf(a),
                style = Stroke(ringW * 0.16f, cap = StrokeCap.Round))
        }
        // Hands
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val hA = Math.toRadians(((cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) / 12f * 360f - 90f).toDouble())
        val mA = Math.toRadians(((cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f) / 60f * 360f - 90f).toDouble())
        val sA = Math.toRadians((cal.get(Calendar.SECOND) / 60f * 360f - 90f).toDouble())
        // Classic slotted-spear hands (the hour hand a shorter, sturdier copy of the minute
        // hand), each with a soft shadow under it.
        fun hand(path: Path, angle: Double) {
            val deg = Math.toDegrees(angle).toFloat()
            val drop = 1.5.dp.toPx()
            withTransform({ translate(c.x, c.y + drop); rotate(deg, Offset.Zero) }) { drawPath(path, P.onHero.copy(alpha = 0.12f)) }
            withTransform({ translate(c.x, c.y); rotate(deg, Offset.Zero) }) { drawPath(path, P.onHero) }
        }
        hand(minuteHandPath(face * 0.5f, widen = 1.3f), hA)
        hand(minuteHandPath(face * 0.72f), mA)
        drawLine(P.red, Offset((c.x - cos(sA) * face * 0.1f).toFloat(), (c.y - sin(sA) * face * 0.1f).toFloat()),
            Offset((c.x + cos(sA) * face * 0.7f).toFloat(), (c.y + sin(sA) * face * 0.7f).toFloat()), 1.3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(P.red, 2.6.dp.toPx(), c)
    }
}

/* Hands, drawn pointing along +x from the pivot at (0, 0); holes are cut out so the face shows through. */

private fun circlePath(cx: Float, cy: Float, r: Float) = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }

/** Minute hand: a small ring at the pivot and a long tapering spear with a slot down its middle. */
fun minuteHandPath(len: Float, widen: Float = 1f): Path {
    val u = len
    // Widths scale with length; [widen] keeps a shorter hand from looking pinched.
    fun y(v: Float) = u * v * widen
    var solid = circlePath(0f, 0f, y(0.0878f))
    solid = solid.unionWith(Path().apply {
        moveTo(u * 0.0540f, -y(0.0351f))
        quadraticTo(u * 0.2f, -y(0.0540f), u * 0.3f, -y(0.0486f))
        quadraticTo(u * 0.75f, -y(0.0270f), u, 0f)
        quadraticTo(u * 0.75f, y(0.0270f), u * 0.3f, y(0.0486f))
        quadraticTo(u * 0.2f, y(0.0540f), u * 0.0540f, y(0.0351f))
        close()
    })
    val holes = circlePath(0f, 0f, y(0.0378f)).unionWith(Path().apply {
        moveTo(u * 0.13f, 0f)
        quadraticTo(u * 0.14f, -y(0.0189f), u * 0.22f, -y(0.0203f))
        quadraticTo(u * 0.5f, -y(0.0162f), u * 0.66f, 0f)
        quadraticTo(u * 0.5f, y(0.0162f), u * 0.22f, y(0.0203f))
        quadraticTo(u * 0.14f, y(0.0189f), u * 0.13f, 0f)
        close()
    })
    return solid.minus(holes)
}

/* Outline geometry for the clock: a superellipse |x|^n + |y|^n = R^n. n = 2 is a circle;
   raise it (about 4.6) for a squircle face. */
private const val SQ_N = 2.0

/** The point on a squircle of half-size [rad] around [c] in direction [deg] (0° = 3 o'clock). */
fun onSquircle(c: Offset, rad: Float, deg: Float): Offset {
    val t = Math.toRadians(deg.toDouble())
    val cs = cos(t); val sn = sin(t)
    val k = rad / Math.pow(Math.pow(kotlin.math.abs(cs), SQ_N) + Math.pow(kotlin.math.abs(sn), SQ_N), 1 / SQ_N)
    return Offset((c.x + cs * k).toFloat(), (c.y + sn * k).toFloat())
}

/** A stretch of a squircle from [startDeg], [sweepDeg] long. */
fun squircleArc(c: Offset, rad: Float, startDeg: Float, sweepDeg: Float): Path = Path().apply {
    val steps = (sweepDeg / 1.5f).toInt().coerceAtLeast(2)
    for (i in 0..steps) {
        val p = onSquircle(c, rad, startDeg + sweepDeg * i / steps)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
}

/** A whole squircle. */
fun superellipse(c: Offset, rad: Float): Path = squircleArc(c, rad, 0f, 360f).apply { close() }

/** The clock's face colour. */
val ClockFace = Color.White

/** A class on the clock: the app's sage, a shade deeper so it shows on white. */
val ClockClass = Color(0xFF9FB7A8)

/** One class on the [ClockDial]. */
data class ClockArc(val start: Long, val end: Long, val hot: Boolean, val lab: Boolean = false, val cancelled: Boolean = false)

/** One line of big type that shrinks to the width it has, instead of being cut off or wrapping. */
@Composable
fun FitText(text: String, style: TextStyle, color: Color = P.text, modifier: Modifier = Modifier, min: Float = 14f) {
    androidx.compose.foundation.text.BasicText(text, modifier, style.copy(color = color), maxLines = 1, softWrap = false,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = min.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp))
}

/** Segmented toggle with a sliding indicator. */
@Composable
fun <V> Segmented(options: List<Pair<V, String>>, value: V, onChange: (V) -> Unit, modifier: Modifier = Modifier, bg: Color = P.cardRaised, active: Color = P.cream, idle: Color = P.sub) {
    val haptics = LocalHaptics.current
    BoxWithConstraints(modifier.fillMaxWidth().height(52.dp).background(bg, SquircleShape(50)).padding(4.dp)) {
        val segW = maxWidth / options.size
        val idx = options.indexOfFirst { it.first == value }.coerceAtLeast(0)
        val segPx = with(androidx.compose.ui.platform.LocalDensity.current) { segW.toPx() }
        val scope = rememberCoroutineScope()
        val pos = remember { Animatable(segPx * idx) }
        var dragging by remember { mutableStateOf(false) }
        var dragX by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(idx, segPx) { if (!dragging) pos.animateTo(segPx * idx, androidx.compose.animation.core.spring(0.78f, 420f)) }
        val idxNow by rememberUpdatedState(idx)
        val valueNow by rememberUpdatedState(onChange)
        val grow by animateFloatAsState(if (dragging) 1.04f else 1f,
            if (dragging) androidx.compose.animation.core.spring(0.7f, 500f) else androidx.compose.animation.core.spring(0.45f, 380f), label = "seggrow")
        val shown = if (dragging) (dragX / segPx).roundToInt().coerceIn(0, options.lastIndex) else idx
        Box(
            Modifier.offset { IntOffset((if (dragging) dragX else pos.value).roundToInt(), 0) }.width(segW).fillMaxSize()
                .graphicsLayer { scaleX = grow; scaleY = grow }
                .background(active, SquircleShape(50)),
        )
        Row(Modifier.fillMaxSize().pointerInput(segPx) {
            detectHorizontalDragGestures(
                onDragStart = { dragging = true; dragX = segPx * idxNow; haptics.press() },
                onDragEnd = { dragging = false; scope.launch { pos.snapTo(dragX); pos.animateTo(segPx * idxNow, androidx.compose.animation.core.spring(0.6f, 380f)) } },
                onDragCancel = { dragging = false },
            ) { ch, dx ->
                ch.consume()
                dragX = (dragX + dx).coerceIn(0f, segPx * options.lastIndex)
                val t = (dragX / segPx).roundToInt().coerceIn(0, options.lastIndex)
                if (t != idxNow) { haptics.tick(); valueNow(options[t].first) }
            }
        }) {
            options.forEach { (v, label) ->
                Box(
                    Modifier.weight(1f).fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { if (v != value) { haptics.select(); onChange(v) } },
                    contentAlignment = Alignment.Center,
                ) { Caps(label, if (options.indexOfFirst { it.first == v } == shown) P.onCream else idle) }
            }
        }
    }
}

/* ───────────── UnfoldCard: row → filled card → detail grows downward ───────────── */

@Composable
fun UnfoldCard(open: Boolean, onToggle: () -> Unit, head: @Composable RowScope.(onInk: Boolean) -> Unit, body: @Composable ColumnScope.() -> Unit) {
    val d = LocalDensity.current
    val radius = with(d) { 24.dp.toPx() }
    val notch = with(d) { L.notch.toPx() }
    val joint = with(d) { L.joint.toPx() }
    val fill = remember { Animatable(if (open) 1f else 0f) }
    val grow = remember { Animatable(if (open) 1f else 0f) }
    var headH by remember { mutableFloatStateOf(0f) }
    var bodyH by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(open) {
        if (open) coroutineScope {
            launch { fill.animateTo(1f, tween(280, easing = Motion.standard)) }
            delay(100); grow.animateTo(1f, tween(Motion.MORPH_MS, easing = Motion.emphasized))
        } else coroutineScope {
            launch { grow.animateTo(0f, tween(300, easing = Motion.standard)) }
            delay(160); fill.animateTo(0f, tween(240, easing = Motion.standard))
        }
    }

    Column(
        Modifier.fillMaxWidth().drawBehind {
            if (headH <= 0f) return@drawBehind
            val h = bodyH * grow.value
            val blocks = if (h > 2f) listOf(0f to headH, headH + joint to h) else listOf(0f to headH)
            val path = stackPath(size.width, blocks, radius, notch)
            drawPath(path, P.card)
            drawPath(path, P.sky, alpha = fill.value * 0.0f)
        },
    ) {
        Box(Modifier.fillMaxWidth().onSizeChanged { headH = it.height.toFloat() }.clickable(remember { MutableInteractionSource() }, null, onClick = onToggle)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = L.pad).graphicsLayer { alpha = 1f - fill.value },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { head(false) }
            Row(Modifier.matchParentSize().padding(horizontal = L.pad).graphicsLayer { alpha = fill.value },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { head(true) }
        }
        Layout(
            content = {
                Column(Modifier.graphicsLayer {
                    alpha = ((grow.value - 0.2f) / 0.6f).coerceIn(0f, 1f)
                    translationY = -10f * density * (1f - grow.value)
                }) { CompositionLocalProvider(LocalInFused provides true) { body() } }
            },
            modifier = Modifier.graphicsLayer { clip = true },
        ) { measurables, constraints ->
            val p = measurables.first().measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
            if (p.height.toFloat() != bodyH) bodyH = p.height.toFloat()
            val visible = if (grow.value > 0.001f) ((p.height + joint) * grow.value).roundToInt() else 0
            layout(constraints.maxWidth, visible) { p.place(0, joint.roundToInt()) }
        }
    }
}

/* ───────────── Big faint countdown ───────────── */

@Composable
fun BigCountdown(targetMs: Long, caption: String) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val ms = (targetMs - now).coerceAtLeast(0)
    Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T(caption, Type.caption, sub = true, maxLines = 1)
        FitText("%d:%02d:%02d".format(ms / 3_600_000, (ms % 3_600_000) / 60_000, (ms % 60_000) / 1000),
            Type.hero.copy(fontSize = 96.sp, lineHeight = 96.sp), P.text.copy(alpha = 0.10f))
    }
}
