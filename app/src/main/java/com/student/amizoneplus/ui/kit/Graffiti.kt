package com.student.amizoneplus.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.ui.theme.Condensed
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.sin

/**
 * Wall-art filler for big empty spaces on tablets: a huge tilted outline word, a smaller
 * solid tag, and a few hand-drawn doodles (stars, a squiggle, an arrow), all in the page's
 * own ink at low strength so it reads as decoration, never as content.
 */
@Composable
fun Graffiti(word: String, tag: String, ink: Color, modifier: Modifier = Modifier, height: Dp = 260.dp) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.fillMaxWidth().height(height)) {
        val w = size.width; val h = size.height
        // Big outline word, tilted.
        val big = measurer.measure(word, TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = (h * 0.42f / density).sp, letterSpacing = (-1).sp))
        rotate(-7f, Offset(w * 0.45f, h * 0.45f)) {
            drawText(big, color = ink.copy(alpha = 0.14f), topLeft = Offset(w * 0.04f, h * 0.12f),
                drawStyle = Stroke(width = 2.5f * density))
        }
        // Small solid tag.
        val small = measurer.measure(tag, TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = (h * 0.11f / density).sp))
        rotate(4f, Offset(w * 0.7f, h * 0.8f)) {
            drawText(small, color = ink.copy(alpha = 0.22f), topLeft = Offset(w * 0.55f, h * 0.74f))
        }
        val stroke = Stroke(width = 3f * density, cap = StrokeCap.Round)
        val c = ink.copy(alpha = 0.2f)
        // Sparkle stars.
        fun star(x: Float, y: Float, r: Float) {
            drawLine(c, Offset(x - r, y), Offset(x + r, y), 3f * density, StrokeCap.Round)
            drawLine(c, Offset(x, y - r), Offset(x, y + r), 3f * density, StrokeCap.Round)
            drawLine(c, Offset(x - r * 0.6f, y - r * 0.6f), Offset(x + r * 0.6f, y + r * 0.6f), 2f * density, StrokeCap.Round)
        }
        star(w * 0.88f, h * 0.16f, 14f * density)
        star(w * 0.12f, h * 0.84f, 10f * density)
        star(w * 0.95f, h * 0.55f, 7f * density)
        // Squiggle underline.
        val sq = Path().apply {
            moveTo(w * 0.06f, h * 0.66f)
            var x = w * 0.06f
            while (x < w * 0.5f) { x += 6f * density; lineTo(x, h * 0.66f + sin(x / (9f * density)) * 7f * density) }
        }
        drawPath(sq, c, style = stroke)
        // Little arrow.
        val ax = w * 0.78f; val ay = h * 0.34f
        drawPath(Path().apply { moveTo(ax - 40f * density, ay + 26f * density); quadraticTo(ax - 10f * density, ay + 30f * density, ax, ay) }, c, style = stroke)
        drawLine(c, Offset(ax, ay), Offset(ax - 12f * density, ay + 4f * density), 3f * density, StrokeCap.Round)
        drawLine(c, Offset(ax, ay), Offset(ax + 2f * density, ay + 13f * density), 3f * density, StrokeCap.Round)
    }
}
