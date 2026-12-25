package com.student.amizoneplus.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import com.student.amizoneplus.logic.Art
import com.student.amizoneplus.logic.Badge
import com.student.amizoneplus.logic.Tier
import com.student.amizoneplus.ui.kit.Sticker
import com.student.amizoneplus.ui.kit.squirclePath
import com.student.amizoneplus.ui.kit.sticker
import com.student.amizoneplus.ui.theme.P
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Badges are enamel pins: a metal rim (bronze, silver, gold or holographic, by how hard they are
 * to get), coloured enamel with sunrays, a cartoon in thick outlines, and a shine that slides
 * across when the pin tilts. Pins you don't have yet are blank grey castings of the same thing.
 */

private val INK = Color(0xFF17171A)
private val PAPER = Color(0xFFFAF8F2)

private fun metal(t: Tier): List<Color> = when (t) {
    Tier.Bronze -> listOf(0xFFF0B58A, 0xFFB46A3C, 0xFFE5A070, 0xFF8A4A26, 0xFFD98F5E)
    Tier.Silver -> listOf(0xFFFFFFFF, 0xFFAEB4C0, 0xFFF1F3F7, 0xFF858C9B, 0xFFD5D9E1)
    Tier.Gold -> listOf(0xFFFFF0B0, 0xFFE0A526, 0xFFFFE07A, 0xFFB57A10, 0xFFF7C54A)
    Tier.Holo -> listOf(0xFFFFB3C7, 0xFFFFE59A, 0xFFB7F5C9, 0xFFA9DFFF, 0xFFC9B6FF)
}.map { Color(it) }

/** Round for common, scalloped for rare, a shield for epic, a starburst for legendary. */
private fun pinPath(t: Tier, c: Offset, r: Float): Path = when (t) {
    Tier.Bronze -> Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
    Tier.Silver -> wavy(c, r, 8, 0.10f)
    Tier.Gold -> Path().apply {
        moveTo(c.x, c.y - r)
        cubicTo(c.x + r * 0.34f, c.y - r * 0.80f, c.x + r * 0.62f, c.y - r * 0.76f, c.x + r * 0.90f, c.y - r * 0.74f)
        cubicTo(c.x + r * 1.02f, c.y + r * 0.06f, c.x + r * 0.72f, c.y + r * 0.70f, c.x, c.y + r)
        cubicTo(c.x - r * 0.72f, c.y + r * 0.70f, c.x - r * 1.02f, c.y + r * 0.06f, c.x - r * 0.90f, c.y - r * 0.74f)
        cubicTo(c.x - r * 0.62f, c.y - r * 0.76f, c.x - r * 0.34f, c.y - r * 0.80f, c.x, c.y - r)
        close()
    }
    Tier.Holo -> wavy(c, r, 14, 0.13f)
}

private fun wavy(c: Offset, r: Float, lobes: Int, depth: Float): Path = Path().apply {
    val steps = lobes * 14
    for (i in 0..steps) {
        val a = i / steps.toFloat() * 2 * PI
        val rr = r * (1f - depth * (1f - cos(lobes * a).toFloat()) / 2f)
        val x = c.x + rr * sin(a).toFloat(); val y = c.y - rr * cos(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * One pin. [tilt] (-1..1 each way) moves the light over the metal and the enamel, for pins that
 * are being handled; [locked] draws the blank casting, with [progress] as an arc round its rim.
 */
@Composable
fun BadgeArt(badge: Badge, size: Dp, modifier: Modifier = Modifier, tilt: () -> Offset = { Offset.Zero }, locked: Boolean = !badge.earned) {
    val tm = rememberTextMeasurer()
    Canvas(modifier.size(size)) { pin(badge, tilt(), locked, tm) }
}

/** The back of a pin: plain metal, for the date. */
@Composable
fun BadgeBack(badge: Badge, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val c = center; val r = this.size.minDimension / 2 * 0.94f
        drawPath(pinPath(badge.tier, c, r), Brush.linearGradient(metal(badge.tier), Offset(0f, 0f), Offset(this.size.width, this.size.height)))
        drawPath(pinPath(badge.tier, c, r * 0.86f), Color.White.copy(alpha = 0.28f))
        drawPath(pinPath(badge.tier, c, r * 0.86f), INK.copy(alpha = 0.14f), style = Stroke(r * 0.02f))
    }
}

internal fun DrawScope.pin(b: Badge, tilt: Offset, locked: Boolean, tm: TextMeasurer) {
    val s = size.minDimension
    val c = Offset(size.width / 2, size.height / 2)
    val r = s / 2 * 0.94f
    val outer = pinPath(b.tier, c, r)
    val inner = pinPath(b.tier, c, r * 0.86f)
    if (locked) {
        drawPath(outer, P.cardRaised)
        drawPath(inner, lerp(P.cardRaised, P.card, 0.55f))
        val icon = s * 0.56f
        translate(c.x - icon / 2, c.y - icon / 2 + (if (b.tier == Tier.Gold) -s * 0.02f else 0f)) {
            art(b.art, icon, lerp(P.faint, P.cardRaised, 0.35f), P.cardRaised, lerp(P.cardRaised, P.card, 0.4f), tm)
        }
        return
    }
    // Shadow, then metal: the gradient's direction follows the light.
    translate(-tilt.x * s * 0.02f, s * 0.025f - tilt.y * s * 0.02f) { drawPath(outer, Color.Black.copy(alpha = 0.22f)) }
    val light = Offset(tilt.x, tilt.y) * (s * 0.5f)
    if (b.tier == Tier.Holo) rotate(tilt.x * 120f + tilt.y * 60f, c) {
        // A rainbow that turns under the outline as the pin tilts.
        rotate(-(tilt.x * 120f + tilt.y * 60f), c) { drawPath(outer, metal(b.tier)[4]) }
    }
    drawPath(outer, if (b.tier == Tier.Holo) Brush.linearGradient(metal(b.tier), Offset(0f, 0f) + light * 1.4f, Offset(s, s) + light * 1.4f, androidx.compose.ui.graphics.TileMode.Mirror)
        else Brush.linearGradient(metal(b.tier), Offset(0f, 0f) + light, Offset(s, s) + light, androidx.compose.ui.graphics.TileMode.Mirror))
    drawPath(outer, INK, style = Stroke(s * 0.018f, join = StrokeJoin.Round))
    // Enamel, a little deeper towards the bottom, with rays behind the cartoon.
    val hue = Color(b.hue)
    drawPath(inner, Brush.verticalGradient(listOf(lerp(hue, Color.White, 0.12f), hue, lerp(hue, INK, 0.16f)), c.y - r, c.y + r))
    clipPath(inner) {
        for (i in 0 until 12) {
            val a = i * PI / 6 + tilt.x * 0.25
            val h = PI / 26
            drawPath(Path().apply {
                moveTo(c.x, c.y)
                lineTo(c.x + (cos(a - h) * r * 1.2f).toFloat(), c.y + (sin(a - h) * r * 1.2f).toFloat())
                lineTo(c.x + (cos(a + h) * r * 1.2f).toFloat(), c.y + (sin(a + h) * r * 1.2f).toFloat())
                close()
            }, Color.White.copy(alpha = 0.16f))
        }
    }
    val icon = s * 0.58f
    val accent = if (b.hue == 0xFFF7C54A) P.coral else P.sun
    // The cartoon floats a touch above the enamel, so it shifts against it when tilted.
    translate(c.x - icon / 2 + tilt.x * s * 0.018f, c.y - icon / 2 + tilt.y * s * 0.018f - (if (b.tier == Tier.Gold) s * 0.02f else 0f)) {
        art(b.art, icon, INK, PAPER, accent, tm)
    }
    drawPath(inner, INK, style = Stroke(s * 0.018f, join = StrokeJoin.Round))
    // The shine: a soft band that slides across.
    clipPath(inner) {
        val x = c.x + (tilt.x * 0.9f - 0.38f) * r
        rotate(24f, c) {
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.34f), Color.Transparent), x - r * 0.22f, x + r * 0.22f),
                Offset(x - r * 0.22f, c.y - r * 1.4f), Size(r * 0.44f, r * 2.8f))
        }
    }
}

/** The cartoons, in an s × s box. Many are the sticker wall's; the rest are drawn here to match. */
private fun DrawScope.art(k: Art, s: Float, ink: Color, paper: Color, accent: Color, tm: TextMeasurer) {
    val shared = when (k) {
        Art.Alarm -> Sticker.Clock; Art.Heart -> Sticker.Heart; Art.Bolt -> Sticker.Bolt; Art.Flame -> Sticker.Flame
        Art.Coffee -> Sticker.Coffee; Art.Rocket -> Sticker.Rocket; Art.Grade -> Sticker.Grade; Art.Skull -> Sticker.Skull
        Art.Book -> Sticker.Book; Art.Star -> Sticker.Star; Art.Donut -> Sticker.Donut; Art.Eight -> Sticker.EightBall; Art.Cloud -> Sticker.Cloud
        else -> null
    }
    if (shared != null) return sticker(shared, s, ink, paper, accent, tm)
    val w = s * 0.055f
    val line = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun shape(p: Path, fill: Color) { drawPath(p, fill); drawPath(p, ink, style = line) }
    fun box(l: Float, t: Float, r: Float, b: Float, rad: Float, fill: Color) = shape(squirclePath(Rect(s * l, s * t, s * r, s * b), s * rad), fill)
    fun poly(fill: Color, vararg p: Float) = shape(Path().apply { moveTo(s * p[0], s * p[1]); for (i in 2 until p.size step 2) lineTo(s * p[i], s * p[i + 1]); close() }, fill)
    fun ln(x0: Float, y0: Float, x1: Float, y1: Float, k0: Float = 1f) = drawLine(ink, Offset(s * x0, s * y0), Offset(s * x1, s * y1), w * k0, StrokeCap.Round)
    fun dot(x: Float, y: Float, r: Float, c: Color = ink) = drawCircle(c, s * r, Offset(s * x, s * y))
    fun ring(x: Float, y: Float, r: Float, fill: Color) { dot(x, y, r, fill); drawCircle(ink, s * r, Offset(s * x, s * y), style = line) }
    when (k) {
        Art.Chair -> {
            ln(0.28f, 0.66f, 0.24f, 0.94f, 1.4f); ln(0.72f, 0.66f, 0.76f, 0.94f, 1.4f)
            box(0.24f, 0.08f, 0.76f, 0.5f, 0.12f, paper)
            box(0.18f, 0.54f, 0.82f, 0.7f, 0.07f, accent)
            ln(0.32f, 0.5f, 0.32f, 0.54f); ln(0.68f, 0.5f, 0.68f, 0.54f)
            // The dent you left.
            drawPath(Path().apply { moveTo(s * 0.36f, s * 0.24f); quadraticTo(s * 0.5f, s * 0.42f, s * 0.64f, s * 0.24f) }, ink, style = line)
        }
        Art.Building -> {
            poly(accent, 0.5f, 0.06f, 0.92f, 0.32f, 0.08f, 0.32f)
            box(0.14f, 0.32f, 0.86f, 0.92f, 0.03f, paper)
            for (i in 0..3) { val x = 0.24f + i * 0.173f; if (i != 1 && i != 2) ln(x, 0.42f, x, 0.82f, 1.3f) }
            box(0.38f, 0.56f, 0.62f, 0.92f, 0.08f, accent)
            dot(0.5f, 0.22f, 0.045f)
            dot(0.45f, 0.45f, 0.03f); dot(0.55f, 0.45f, 0.03f)
        }
        Art.Crown -> {
            poly(accent, 0.1f, 0.3f, 0.3f, 0.52f, 0.5f, 0.16f, 0.7f, 0.52f, 0.9f, 0.3f, 0.82f, 0.82f, 0.18f, 0.82f)
            ln(0.2f, 0.7f, 0.8f, 0.7f)
            ring(0.1f, 0.27f, 0.06f, paper); ring(0.5f, 0.13f, 0.07f, paper); ring(0.9f, 0.27f, 0.06f, paper)
        }
        Art.Flask -> {
            val flask = Path().apply {
                moveTo(s * 0.38f, s * 0.1f); lineTo(s * 0.62f, s * 0.1f); lineTo(s * 0.62f, s * 0.38f)
                lineTo(s * 0.88f, s * 0.8f); quadraticTo(s * 0.9f, s * 0.92f, s * 0.78f, s * 0.92f)
                lineTo(s * 0.22f, s * 0.92f); quadraticTo(s * 0.1f, s * 0.92f, s * 0.12f, s * 0.8f); lineTo(s * 0.38f, s * 0.38f); close()
            }
            drawPath(flask, paper)
            clipPath(flask) { drawRect(accent, Offset(0f, s * 0.62f), Size(s, s * 0.4f)) }
            drawPath(flask, ink, style = line)
            ln(0.32f, 0.1f, 0.68f, 0.1f, 1.4f)
            // Two eyes and a grin: whatever it is, it's alive.
            dot(0.4f, 0.72f, 0.04f); dot(0.6f, 0.72f, 0.04f)
            drawPath(Path().apply { moveTo(s * 0.42f, s * 0.8f); quadraticTo(s * 0.5f, s * 0.88f, s * 0.58f, s * 0.8f) }, ink, style = line)
        }
        Art.Calendar -> {
            box(0.12f, 0.18f, 0.88f, 0.9f, 0.12f, paper)
            clipPath(squirclePath(Rect(s * 0.12f, s * 0.18f, s * 0.88f, s * 0.9f), s * 0.12f)) { drawRect(accent, Offset(0f, s * 0.18f), Size(s, s * 0.2f)) }
            box(0.12f, 0.18f, 0.88f, 0.9f, 0.12f, Color.Transparent)
            ln(0.12f, 0.38f, 0.88f, 0.38f); ln(0.32f, 0.08f, 0.32f, 0.26f, 1.3f); ln(0.68f, 0.08f, 0.68f, 0.26f, 1.3f)
            dot(0.36f, 0.56f, 0.045f); dot(0.64f, 0.56f, 0.045f)
            drawPath(Path().apply { moveTo(s * 0.32f, s * 0.68f); quadraticTo(s * 0.5f, s * 0.86f, s * 0.68f, s * 0.68f) }, ink, style = line)
        }
        Art.Moon -> {
            val full = Path().apply { addOval(Rect(s * 0.12f, s * 0.12f, s * 0.86f, s * 0.86f)) }
            val bite = Path().apply { addOval(Rect(s * 0.42f, s * 0.02f, s * 1.0f, s * 0.62f)) }
            shape(Path().apply { op(full, bite, PathOperation.Difference) }, accent)
            ln(0.3f, 0.56f, 0.4f, 0.6f); drawPath(Path().apply { moveTo(s * 0.36f, s * 0.72f); quadraticTo(s * 0.46f, s * 0.78f, s * 0.54f, s * 0.7f) }, ink, style = line)
            for ((x, y, r) in listOf(Triple(0.72f, 0.26f, 0.05f), Triple(0.88f, 0.46f, 0.035f), Triple(0.58f, 0.42f, 0.03f))) ring(x, y, r, paper)
        }
        Art.Ghost -> {
            shape(Path().apply {
                moveTo(s * 0.16f, s * 0.9f); lineTo(s * 0.16f, s * 0.46f)
                cubicTo(s * 0.16f, s * -0.02f, s * 0.84f, s * -0.02f, s * 0.84f, s * 0.46f); lineTo(s * 0.84f, s * 0.9f)
                lineTo(s * 0.72f, s * 0.78f); lineTo(s * 0.61f, s * 0.9f); lineTo(s * 0.5f, s * 0.78f); lineTo(s * 0.39f, s * 0.9f); lineTo(s * 0.28f, s * 0.78f); close()
            }, paper)
            drawOval(ink, Offset(s * 0.32f, s * 0.34f), Size(s * 0.11f, s * 0.17f)); drawOval(ink, Offset(s * 0.57f, s * 0.34f), Size(s * 0.11f, s * 0.17f))
            drawOval(accent, Offset(s * 0.44f, s * 0.56f), Size(s * 0.12f, s * 0.12f)); drawOval(ink, Offset(s * 0.44f, s * 0.56f), Size(s * 0.12f, s * 0.12f), style = Stroke(w * 0.8f))
        }
        Art.Tightrope -> {
            drawPath(Path().apply { moveTo(0f, s * 0.8f); quadraticTo(s * 0.5f, s * 0.92f, s, s * 0.8f) }, ink, style = Stroke(w * 1.3f, cap = StrokeCap.Round))
            ln(0.04f, 0.5f, 0.96f, 0.4f, 1.3f)
            ln(0.5f, 0.42f, 0.5f, 0.64f, 2.6f); ln(0.5f, 0.62f, 0.4f, 0.84f, 1.8f); ln(0.5f, 0.62f, 0.6f, 0.84f, 1.8f)
            ln(0.5f, 0.42f, 0.3f, 0.47f, 1.6f); ln(0.5f, 0.42f, 0.7f, 0.43f, 1.6f)
            ring(0.5f, 0.24f, 0.15f, paper)
            dot(0.45f, 0.23f, 0.022f); dot(0.55f, 0.23f, 0.022f); ring(0.5f, 0.31f, 0.025f, accent)
        }
        Art.Phoenix -> {
            shape(Path().apply {
                moveTo(s * 0.5f, s * 0.5f); cubicTo(s * 0.3f, s * 0.16f, s * 0.1f, s * 0.12f, s * 0.04f, s * 0.2f)
                cubicTo(s * 0.02f, s * 0.5f, s * 0.2f, s * 0.7f, s * 0.42f, s * 0.7f); lineTo(s * 0.34f, s * 0.94f); lineTo(s * 0.5f, s * 0.84f); lineTo(s * 0.66f, s * 0.94f); lineTo(s * 0.58f, s * 0.7f)
                cubicTo(s * 0.8f, s * 0.7f, s * 0.98f, s * 0.5f, s * 0.96f, s * 0.2f); cubicTo(s * 0.9f, s * 0.12f, s * 0.7f, s * 0.16f, s * 0.5f, s * 0.5f); close()
            }, accent)
            ring(0.5f, 0.36f, 0.14f, paper)
            dot(0.45f, 0.34f, 0.022f); dot(0.55f, 0.34f, 0.022f)
            poly(accent, 0.46f, 0.4f, 0.54f, 0.4f, 0.5f, 0.47f)
            drawPath(Path().apply { moveTo(s * 0.5f, s * 0.22f); quadraticTo(s * 0.44f, s * 0.12f, s * 0.52f, s * 0.05f) }, ink, style = line)
        }
        Art.Shield -> {
            shape(Path().apply {
                moveTo(s * 0.5f, s * 0.06f); lineTo(s * 0.86f, s * 0.2f); cubicTo(s * 0.88f, s * 0.6f, s * 0.74f, s * 0.8f, s * 0.5f, s * 0.94f)
                cubicTo(s * 0.26f, s * 0.8f, s * 0.12f, s * 0.6f, s * 0.14f, s * 0.2f); close()
            }, paper)
            drawPath(Path().apply { moveTo(s * 0.3f, s * 0.5f); lineTo(s * 0.45f, s * 0.65f); lineTo(s * 0.72f, s * 0.34f) }, ink, style = Stroke(w * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(Path().apply { moveTo(s * 0.3f, s * 0.5f); lineTo(s * 0.45f, s * 0.65f); lineTo(s * 0.72f, s * 0.34f) }, accent, style = Stroke(w * 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Art.Mask -> {
            // Balaclava: just the eyes, and no regrets.
            shape(Path().apply {
                moveTo(s * 0.18f, s * 0.92f); lineTo(s * 0.16f, s * 0.44f); cubicTo(s * 0.16f, s * 0.0f, s * 0.84f, s * 0.0f, s * 0.84f, s * 0.44f); lineTo(s * 0.82f, s * 0.92f)
                quadraticTo(s * 0.5f, s * 1.0f, s * 0.18f, s * 0.92f); close()
            }, accent)
            box(0.24f, 0.34f, 0.76f, 0.56f, 0.11f, paper)
            dot(0.38f, 0.45f, 0.05f); dot(0.62f, 0.45f, 0.05f)
            ln(0.3f, 0.35f, 0.44f, 0.39f); ln(0.7f, 0.35f, 0.56f, 0.39f)
            drawPath(Path().apply { moveTo(s * 0.4f, s * 0.74f); quadraticTo(s * 0.52f, s * 0.8f, s * 0.62f, s * 0.7f) }, ink, style = line)
            ln(0.36f, 0.16f, 0.4f, 0.22f, 0.8f); ln(0.64f, 0.16f, 0.6f, 0.22f, 0.8f)
        }
        else -> Unit
    }
}
