package com.student.amizoneplus.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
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

/**
 * Wall art for big empty spaces on tablets: a layered piece in the page's own ink.
 * A huge tilted outline word with a hard offset shadow and paint drips, a second word
 * crossing it, a couple of small tags, and a scatter of doodles (crown, stars, hearts,
 * arrows, X marks, a scribble loop, squiggles, a smiley) plus spray dots. Everything is
 * low strength, so it reads as decoration and never competes with real content.
 * The layout is seeded from the words, so each piece looks the same every time.
 */
@Composable
fun Graffiti(
    word: String,
    tag: String,
    ink: Color,
    modifier: Modifier = Modifier,
    height: Dp = 320.dp,
    second: String = "",
    tags: List<String> = emptyList(),
) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.fillMaxWidth().height(height)) {
        val w = size.width; val h = size.height; val d = density
        val rnd = Random((word + tag + second).hashCode())
        val faint = ink.copy(alpha = 0.10f)
        val soft = ink.copy(alpha = 0.18f)
        val mid = ink.copy(alpha = 0.26f)
        val line = Stroke(width = 3f * d, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // ── Spray dots in the background ──
        repeat(70) {
            val x = rnd.nextFloat() * w; val y = rnd.nextFloat() * h
            drawCircle(ink.copy(alpha = 0.04f + rnd.nextFloat() * 0.06f), (0.8f + rnd.nextFloat() * 2.2f) * d, Offset(x, y))
        }

        // ── Main word: hard shadow, outline, drips ──
        val bigSize = (h * 0.36f / d).sp
        val big = measurer.measure(word, TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = bigSize, letterSpacing = (-1).sp))
        val k = (w * 0.9f / big.size.width).coerceAtMost(1f)
        val bigLeft = w * 0.05f; val bigTop = h * 0.14f
        rotate(-6f, Offset(w * 0.45f, h * 0.4f)) {
            scale(k, k, Offset(bigLeft, bigTop)) {
                drawText(big, color = faint, topLeft = Offset(bigLeft + 7f * d, bigTop + 7f * d))
                drawText(big, color = mid, topLeft = Offset(bigLeft, bigTop), drawStyle = Stroke(width = 2.6f * d))
            }
            // Paint drips hanging off the word.
            val baseY = bigTop + big.size.height * k * 0.86f
            repeat(6) {
                val x = bigLeft + rnd.nextFloat() * big.size.width * k
                val len = (14f + rnd.nextFloat() * 46f) * d
                drawLine(soft, Offset(x, baseY), Offset(x, baseY + len), 3.2f * d, StrokeCap.Round)
                drawCircle(soft, 3.4f * d, Offset(x, baseY + len + 2f * d))
            }
        }

        // ── Second word, crossing the first ──
        if (second.isNotEmpty()) {
            val sec = measurer.measure(second, TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = (h * 0.15f / d).sp))
            rotate(8f, Offset(w * 0.7f, h * 0.62f)) {
                drawText(sec, color = soft, topLeft = Offset(w * 0.5f, h * 0.55f))
                drawLine(soft, Offset(w * 0.5f, h * 0.55f + sec.size.height.toFloat()), Offset(w * 0.5f + sec.size.width, h * 0.55f + sec.size.height - 4f * d), 3f * d, StrokeCap.Round)
            }
        }

        // ── Tags ──
        val tagStyle = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = (h * 0.075f / d).sp)
        (listOf(tag) + tags).forEachIndexed { i, t ->
            val m = measurer.measure(t, tagStyle)
            val spots = listOf(Offset(w * 0.06f, h * 0.82f), Offset(w * 0.62f, h * 0.06f), Offset(w * 0.3f, h * 0.68f), Offset(w * 0.78f, h * 0.86f))
            val at = spots[i % spots.size]
            rotate(if (i % 2 == 0) -4f else 5f, at) {
                drawText(m, color = mid, topLeft = at)
                if (i == 0) {
                    // Scribble loop around the first tag.
                    val c = Offset(at.x + m.size.width / 2f, at.y + m.size.height / 2f)
                    val loop = Path()
                    for (k in 0..72) {
                        val a = k / 72f * 2.2f * PI.toFloat()
                        val rx = m.size.width * 0.62f + sin(a * 3f) * 3f * d; val ry = m.size.height * 0.8f
                        val p = Offset(c.x + cos(a) * rx, c.y + sin(a) * ry)
                        if (k == 0) loop.moveTo(p.x, p.y) else loop.lineTo(p.x, p.y)
                    }
                    drawPath(loop, soft, style = Stroke(width = 2.2f * d, cap = StrokeCap.Round))
                }
            }
        }

        // ── Doodles ──
        crown(Offset(w * 0.12f, h * 0.06f), 34f * d, mid, line)
        star(Offset(w * 0.9f, h * 0.18f), 15f * d, mid, d)
        star(Offset(w * 0.47f, h * 0.9f), 9f * d, soft, d)
        star(Offset(w * 0.96f, h * 0.6f), 7f * d, soft, d)
        heart(Offset(w * 0.86f, h * 0.42f), 14f * d, soft, line)
        heart(Offset(w * 0.22f, h * 0.58f), 9f * d, faint, line)
        xMark(Offset(w * 0.04f, h * 0.45f), 8f * d, soft, d)
        xMark(Offset(w * 0.66f, h * 0.94f), 6f * d, soft, d)
        smiley(Offset(w * 0.93f, h * 0.88f), 15f * d, soft, line)
        arrow(Offset(w * 0.72f, h * 0.3f), 46f * d, mid, line)
        // Squiggles.
        squiggle(Offset(w * 0.05f, h * 0.7f), w * 0.4f, 7f * d, soft, line, d)
        squiggle(Offset(w * 0.55f, h * 0.48f), w * 0.22f, 5f * d, faint, line, d)
    }
}

private fun DrawScope.star(c: Offset, r: Float, col: Color, d: Float) {
    drawLine(col, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 3f * d, StrokeCap.Round)
    drawLine(col, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 3f * d, StrokeCap.Round)
    drawLine(col, Offset(c.x - r * 0.55f, c.y - r * 0.55f), Offset(c.x + r * 0.55f, c.y + r * 0.55f), 2f * d, StrokeCap.Round)
    drawLine(col, Offset(c.x - r * 0.55f, c.y + r * 0.55f), Offset(c.x + r * 0.55f, c.y - r * 0.55f), 2f * d, StrokeCap.Round)
}

private fun DrawScope.xMark(c: Offset, r: Float, col: Color, d: Float) {
    drawLine(col, Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r), 3f * d, StrokeCap.Round)
    drawLine(col, Offset(c.x - r, c.y + r), Offset(c.x + r, c.y - r), 3f * d, StrokeCap.Round)
}

private fun DrawScope.heart(c: Offset, r: Float, col: Color, s: Stroke) {
    val p = Path().apply {
        moveTo(c.x, c.y + r)
        cubicTo(c.x - r * 1.6f, c.y - r * 0.1f, c.x - r * 0.8f, c.y - r * 1.4f, c.x, c.y - r * 0.4f)
        cubicTo(c.x + r * 0.8f, c.y - r * 1.4f, c.x + r * 1.6f, c.y - r * 0.1f, c.x, c.y + r)
    }
    drawPath(p, col, style = s)
}

private fun DrawScope.crown(at: Offset, size: Float, col: Color, s: Stroke) {
    val p = Path().apply {
        moveTo(at.x, at.y + size * 0.7f)
        lineTo(at.x, at.y + size * 0.15f)
        lineTo(at.x + size * 0.3f, at.y + size * 0.45f)
        lineTo(at.x + size * 0.5f, at.y)
        lineTo(at.x + size * 0.7f, at.y + size * 0.45f)
        lineTo(at.x + size, at.y + size * 0.15f)
        lineTo(at.x + size, at.y + size * 0.7f)
        close()
    }
    drawPath(p, col, style = s)
}

private fun DrawScope.smiley(c: Offset, r: Float, col: Color, s: Stroke) {
    drawCircle(col, r, c, style = s)
    drawCircle(col, r * 0.1f, Offset(c.x - r * 0.35f, c.y - r * 0.25f))
    drawCircle(col, r * 0.1f, Offset(c.x + r * 0.35f, c.y - r * 0.25f))
    drawArc(col, 20f, 140f, false, Offset(c.x - r * 0.55f, c.y - r * 0.4f), Size(r * 1.1f, r * 1.0f), style = s)
}

private fun DrawScope.arrow(tip: Offset, len: Float, col: Color, s: Stroke) {
    val p = Path().apply {
        moveTo(tip.x - len, tip.y + len * 0.6f)
        quadraticTo(tip.x - len * 0.2f, tip.y + len * 0.7f, tip.x, tip.y)
    }
    drawPath(p, col, style = s)
    drawLine(col, tip, Offset(tip.x - len * 0.28f, tip.y + len * 0.08f), s.width, StrokeCap.Round)
    drawLine(col, tip, Offset(tip.x + len * 0.04f, tip.y + len * 0.3f), s.width, StrokeCap.Round)
}

private fun DrawScope.squiggle(start: Offset, length: Float, amp: Float, col: Color, s: Stroke, d: Float) {
    val p = Path().apply {
        moveTo(start.x, start.y)
        var x = start.x
        while (x < start.x + length) { x += 5f * d; lineTo(x, start.y + sin((x - start.x) / (9f * d)) * amp) }
    }
    drawPath(p, col, style = s)
}
