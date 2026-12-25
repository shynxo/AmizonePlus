package com.student.amizoneplus.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.ui.theme.Condensed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Lines for the bubble-letter tags: college life, attendance, bench politics. */
val WALL_LINES = listOf(
    "PROXY?", "75% GANG", "BACKBENCHER", "LAST BENCH LEGEND", "FRONT BENCH = TRAP", "1 MORE BUNK",
    "SIR I WAS PRESENT", "8AM IS A CRIME", "MASS BUNK", "CANTEEN > CLASS", "NOTES PLS", "DEBARRED? NAH",
    "VIVA WHAT VIVA", "CGPA COPE", "ATTENDANCE IS A MYTH", "RELAX", "LIT", "SHORT ATTENDANCE", "WIFI DOWN",
    "EXAM TMRW", "SLEEPING IN CLASS", "MEDICAL LEAVE", "SIGN MY OD", "LAB FILE?", "NO CAP",
)

internal enum class Sticker { Skull, Donut, EightBall, Book, Coffee, Clock, Bolt, Flame, Star, Plane, Pencil, Eye, Grade, Rocket, Heart, Cloud }

/**
 * Sticker-bomb wall for big empty spaces on tablets: a squircle panel in an accent colour,
 * packed with overlapping cartoon stickers (skulls, donuts, 8-balls, rockets, coffee, alarm
 * clocks, A+ papers…) in thick black outlines and white fills, with bubble-letter tags of
 * college one-liners on top. Seeded, so a wall looks the same every time.
 */
@Composable
fun StickerWall(
    lines: List<String>,
    accent: Color,
    modifier: Modifier = Modifier,
    height: Dp = 340.dp,
    seed: Int = lines.hashCode(),
) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.fillMaxWidth().height(height).clip(SquircleShape(28.dp))) {
        val d = density
        drawRect(accent)
        val rnd = Random(seed)
        val ink = Color(0xFF141416)
        val paper = Color(0xFFFAF8F2)
        val cell = 92f * d
        val cols = (size.width / cell).toInt() + 2
        val rows = (size.height / cell).toInt() + 2
        val kinds = Sticker.entries
        for (r in 0 until rows) for (c in 0 until cols) {
            val x = (c - 0.5f + rnd.nextFloat() * 0.6f) * cell + (if (r % 2 == 1) cell / 2 else 0f)
            val y = (r - 0.5f + rnd.nextFloat() * 0.6f) * cell
            val s = cell * (0.85f + rnd.nextFloat() * 0.45f)
            val k = kinds[rnd.nextInt(kinds.size)]
            rotate(rnd.nextFloat() * 50f - 25f, Offset(x, y)) {
                translate(x - s / 2, y - s / 2) { sticker(k, s, ink, paper, accent, measurer) }
            }
        }
        // Bubble-letter tags on top, one per horizontal band so they don't pile up.
        val count = (size.width * size.height / (260f * d * 150f * d)).toInt().coerceIn(2, 5)
        val picks = lines.shuffled(rnd).take(count)
        picks.forEachIndexed { i, text ->
            val fs = 38f + rnd.nextFloat() * 14f
            val m = measurer.measure(text, TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = fs.sp, letterSpacing = 2.sp))
            val maxX = (size.width - m.size.width - 12f * d).coerceAtLeast(1f)
            val band = size.height / picks.size
            val at = Offset(6f * d + rnd.nextFloat() * maxX, band * i + rnd.nextFloat() * (band - m.size.height).coerceAtLeast(1f))
            rotate(rnd.nextFloat() * 14f - 7f, at + Offset(m.size.width / 2f, m.size.height / 2f)) {
                // Bubble letters: a solid drop shadow, a black outline built from offset copies
                // (keeps the letter shapes open, unlike a fat stroke), then the white face.
                val o = 3.2f * d
                val ring = (0 until 12).map { val a = it * PI.toFloat() / 6f; Offset(cos(a) * o, sin(a) * o) }
                ring.forEach { drawText(m, color = ink, topLeft = at + Offset(5f * d, 6f * d) + it) }
                ring.forEach { drawText(m, color = ink, topLeft = at + it) }
                drawText(m, color = paper, topLeft = at)
            }
        }
    }
}

internal fun DrawScope.sticker(k: Sticker, s: Float, ink: Color, paper: Color, accent: Color, tm: TextMeasurer) {
    val w = s * 0.055f
    val line = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun shape(p: Path, fill: Color) { drawPath(p, fill, style = Fill); drawPath(p, ink, style = line) }
    fun circle(c: Offset, r: Float, fill: Color) { drawCircle(fill, r, c); drawCircle(ink, r, c, style = line) }
    fun label(t: String, size: Float, center: Offset) {
        val m = tm.measure(t, TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = (size / density).sp))
        drawText(m, ink, Offset(center.x - m.size.width / 2f, center.y - m.size.height / 2f))
    }
    val cx = s / 2; val cy = s / 2
    when (k) {
        Sticker.Skull -> {
            val head = Path().apply { addOval(Rect(s * 0.14f, s * 0.1f, s * 0.86f, s * 0.72f)) }
            val jaw = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(s * 0.3f, s * 0.55f, s * 0.7f, s * 0.88f, s * 0.08f, s * 0.08f)) }
            shape(Path().apply { op(head, jaw, PathOperation.Union) }, paper)
            drawOval(ink, Offset(s * 0.27f, s * 0.36f), Size(s * 0.18f, s * 0.2f))
            drawOval(ink, Offset(s * 0.55f, s * 0.36f), Size(s * 0.18f, s * 0.2f))
            drawPath(Path().apply { moveTo(cx, s * 0.58f); lineTo(cx - s * 0.05f, s * 0.66f); lineTo(cx + s * 0.05f, s * 0.66f); close() }, ink)
            for (i in 1..3) drawLine(ink, Offset(s * (0.3f + 0.1f * i), s * 0.74f), Offset(s * (0.3f + 0.1f * i), s * 0.86f), w * 0.7f)
        }
        Sticker.Donut -> {
            circle(Offset(cx, cy), s * 0.42f, paper)
            shape(Path().apply {
                for (i in 0..48) {
                    val a = i / 48f * 2 * PI.toFloat(); val r = s * (0.33f + sin(a * 7f) * 0.03f)
                    if (i == 0) moveTo(cx + cos(a) * r, cy + sin(a) * r) else lineTo(cx + cos(a) * r, cy + sin(a) * r)
                }
                close()
            }, accent)
            circle(Offset(cx, cy), s * 0.12f, paper)
            for (i in 0..7) {
                val a = i * 0.8f; val p0 = Offset(cx + cos(a) * s * 0.24f, cy + sin(a) * s * 0.24f)
                drawLine(ink, p0, p0 + Offset(s * 0.05f, s * 0.02f), w * 0.8f, StrokeCap.Round)
            }
        }
        Sticker.EightBall -> {
            circle(Offset(cx, cy), s * 0.4f, ink)
            drawCircle(paper, s * 0.17f, Offset(cx - s * 0.06f, cy - s * 0.06f))
            label("8", s * 0.22f, Offset(cx - s * 0.06f, cy - s * 0.06f))
            drawArc(paper, 200f, 50f, false, Offset(cx - s * 0.32f, cy - s * 0.32f), Size(s * 0.64f, s * 0.64f), style = Stroke(w * 0.8f, cap = StrokeCap.Round))
        }
        Sticker.Book -> {
            shape(Path().apply { moveTo(cx, s * 0.3f); quadraticTo(s * 0.45f, s * 0.2f, s * 0.12f, s * 0.24f); lineTo(s * 0.12f, s * 0.76f); quadraticTo(s * 0.45f, s * 0.72f, cx, s * 0.82f); close() }, paper)
            shape(Path().apply { moveTo(cx, s * 0.3f); quadraticTo(s * 0.55f, s * 0.2f, s * 0.88f, s * 0.24f); lineTo(s * 0.88f, s * 0.76f); quadraticTo(s * 0.55f, s * 0.72f, cx, s * 0.82f); close() }, accent)
            for (i in 0..2) drawLine(ink, Offset(s * 0.2f, s * (0.38f + i * 0.1f)), Offset(s * 0.42f, s * (0.36f + i * 0.1f)), w * 0.6f, StrokeCap.Round)
        }
        Sticker.Coffee -> {
            drawArc(ink, -90f, 180f, false, Offset(s * 0.6f, s * 0.44f), Size(s * 0.22f, s * 0.24f), style = line)
            shape(Path().apply { moveTo(s * 0.22f, s * 0.36f); lineTo(s * 0.7f, s * 0.36f); lineTo(s * 0.64f, s * 0.86f); lineTo(s * 0.28f, s * 0.86f); close() }, paper)
            shape(Path().apply { addRect(Rect(s * 0.25f, s * 0.52f, s * 0.67f, s * 0.66f)) }, accent)
            for (i in 0..2) drawPath(Path().apply { val x = s * (0.33f + i * 0.12f); moveTo(x, s * 0.3f); quadraticTo(x - s * 0.05f, s * 0.22f, x, s * 0.14f) }, ink, style = line)
        }
        Sticker.Clock -> {
            circle(Offset(s * 0.27f, s * 0.22f), s * 0.11f, accent); circle(Offset(s * 0.73f, s * 0.22f), s * 0.11f, accent)
            circle(Offset(cx, s * 0.54f), s * 0.34f, paper)
            drawLine(ink, Offset(cx, s * 0.54f), Offset(cx, s * 0.32f), w, StrokeCap.Round)
            drawLine(ink, Offset(cx, s * 0.54f), Offset(s * 0.66f, s * 0.6f), w, StrokeCap.Round)
            drawLine(ink, Offset(s * 0.3f, s * 0.86f), Offset(s * 0.22f, s * 0.95f), w, StrokeCap.Round)
            drawLine(ink, Offset(s * 0.7f, s * 0.86f), Offset(s * 0.78f, s * 0.95f), w, StrokeCap.Round)
        }
        Sticker.Bolt -> shape(Path().apply {
            moveTo(s * 0.58f, s * 0.06f); lineTo(s * 0.22f, s * 0.56f); lineTo(s * 0.46f, s * 0.56f); lineTo(s * 0.38f, s * 0.94f); lineTo(s * 0.78f, s * 0.4f); lineTo(s * 0.52f, s * 0.4f); close()
        }, accent)
        Sticker.Flame -> {
            shape(Path().apply {
                moveTo(cx, s * 0.06f); cubicTo(s * 0.9f, s * 0.4f, s * 0.86f, s * 0.92f, cx, s * 0.92f)
                cubicTo(s * 0.14f, s * 0.92f, s * 0.1f, s * 0.5f, s * 0.34f, s * 0.3f); cubicTo(s * 0.36f, s * 0.46f, s * 0.44f, s * 0.48f, cx, s * 0.06f); close()
            }, accent)
            label("Lit", s * 0.2f, Offset(cx, s * 0.68f))
        }
        Sticker.Star -> shape(Path().apply {
            for (i in 0 until 10) {
                val a = -PI.toFloat() / 2 + i * PI.toFloat() / 5; val r = if (i % 2 == 0) s * 0.44f else s * 0.2f
                if (i == 0) moveTo(cx + cos(a) * r, cy + sin(a) * r) else lineTo(cx + cos(a) * r, cy + sin(a) * r)
            }
            close()
        }, paper)
        Sticker.Plane -> {
            shape(Path().apply { moveTo(s * 0.08f, s * 0.45f); lineTo(s * 0.92f, s * 0.15f); lineTo(s * 0.55f, s * 0.85f); lineTo(s * 0.45f, s * 0.58f); close() }, paper)
            drawLine(ink, Offset(s * 0.45f, s * 0.58f), Offset(s * 0.92f, s * 0.15f), w * 0.8f, StrokeCap.Round)
        }
        Sticker.Pencil -> rotate(-35f, Offset(cx, cy)) {
            shape(Path().apply { addRect(Rect(s * 0.1f, s * 0.4f, s * 0.7f, s * 0.6f)) }, accent)
            shape(Path().apply { moveTo(s * 0.7f, s * 0.4f); lineTo(s * 0.92f, cy); lineTo(s * 0.7f, s * 0.6f); close() }, paper)
            drawCircle(ink, s * 0.025f, Offset(s * 0.9f, cy))
            shape(Path().apply { addRect(Rect(s * 0.04f, s * 0.4f, s * 0.12f, s * 0.6f)) }, paper)
        }
        Sticker.Eye -> {
            shape(Path().apply { moveTo(s * 0.06f, cy); quadraticTo(cx, s * 0.1f, s * 0.94f, cy); quadraticTo(cx, s * 0.9f, s * 0.06f, cy); close() }, paper)
            circle(Offset(cx, cy), s * 0.17f, accent)
            drawCircle(ink, s * 0.08f, Offset(cx, cy)); drawCircle(paper, s * 0.03f, Offset(cx - s * 0.04f, cy - s * 0.04f))
        }
        Sticker.Grade -> {
            shape(Path().apply { moveTo(s * 0.2f, s * 0.1f); lineTo(s * 0.68f, s * 0.1f); lineTo(s * 0.82f, s * 0.24f); lineTo(s * 0.82f, s * 0.9f); lineTo(s * 0.2f, s * 0.9f); close() }, paper)
            drawCircle(accent, s * 0.2f, Offset(cx, s * 0.52f))
            label("A+", s * 0.3f, Offset(cx, s * 0.52f))
        }
        Sticker.Rocket -> rotate(30f, Offset(cx, cy)) {
            shape(Path().apply { moveTo(s * 0.3f, s * 0.55f); lineTo(s * 0.16f, s * 0.82f); lineTo(s * 0.36f, s * 0.74f); close() }, accent)
            shape(Path().apply { moveTo(s * 0.7f, s * 0.55f); lineTo(s * 0.84f, s * 0.82f); lineTo(s * 0.64f, s * 0.74f); close() }, accent)
            shape(Path().apply { moveTo(cx, s * 0.04f); cubicTo(s * 0.82f, s * 0.3f, s * 0.72f, s * 0.7f, s * 0.64f, s * 0.82f); lineTo(s * 0.36f, s * 0.82f); cubicTo(s * 0.28f, s * 0.7f, s * 0.18f, s * 0.3f, cx, s * 0.04f); close() }, paper)
            circle(Offset(cx, s * 0.4f), s * 0.1f, accent)
            shape(Path().apply { moveTo(s * 0.42f, s * 0.84f); lineTo(cx, s * 0.98f); lineTo(s * 0.58f, s * 0.84f); close() }, accent)
        }
        Sticker.Heart -> shape(Path().apply {
            moveTo(cx, s * 0.86f)
            cubicTo(s * -0.1f, s * 0.42f, s * 0.24f, s * 0.02f, cx, s * 0.3f)
            cubicTo(s * 0.76f, s * 0.02f, s * 1.1f, s * 0.42f, cx, s * 0.86f); close()
        }, accent)
        Sticker.Cloud -> {
            val a = Path().apply { addOval(Rect(s * 0.1f, s * 0.4f, s * 0.46f, s * 0.76f)) }
            val b = Path().apply { addOval(Rect(s * 0.3f, s * 0.22f, s * 0.7f, s * 0.66f)) }
            val c = Path().apply { addOval(Rect(s * 0.52f, s * 0.38f, s * 0.9f, s * 0.76f)) }
            val ab = Path().apply { op(a, b, PathOperation.Union) }
            shape(Path().apply { op(ab, c, PathOperation.Union) }, paper)
            label("zzz", s * 0.16f, Offset(cx, s * 0.55f))
        }
    }
}
