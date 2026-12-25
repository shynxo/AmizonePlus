package com.student.amizoneplus.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.data.PetLook
import com.student.amizoneplus.data.Settings
import com.student.amizoneplus.logic.badgeShelf
import com.student.amizoneplus.ui.kit.ClockClass
import com.student.amizoneplus.ui.kit.Sticker
import com.student.amizoneplus.ui.kit.squirclePath
import com.student.amizoneplus.ui.kit.squirclePillPath
import com.student.amizoneplus.ui.kit.sticker
import com.student.amizoneplus.ui.pets.PetSprites
import com.student.amizoneplus.ui.pets.Species
import com.student.amizoneplus.ui.pets.drawPetArt
import com.student.amizoneplus.ui.pets.petArt
import com.student.amizoneplus.ui.theme.Condensed
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Sans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The version code the "What's new" scenes describe. Raise it (and rewrite [newScenes]) when a release has news to show. */
const val WHATS_NEW_CODE = 8

/** First install: what the app is and what it gives you, then the login screen. */
@Composable
fun Onboarding(onDone: () -> Unit) {
    val scenes = remember { tourScenes() }
    Story("Welcome to Amizone+", scenes, "Sign in", PetLook(), onBackOut = null, onDone = onDone)
}

/** Once after an update: a scene for each thing that's new. */
@Composable
fun WhatsNew(settings: Settings, onDone: () -> Unit) {
    val scenes = remember { newScenes(settings) }
    Story("What's new in 2.5", scenes, "Let's go", settings.cat, onBackOut = onDone, onDone = onDone)
}

private fun tourScenes() = listOf(
    Scene(
        P.periSoft, "Amizone, but nice to use",
        "Amizone+ puts your classes, attendance, files and results in one quick app. It's unofficial, and made for Amity students.",
        tile = { t -> Tile(0.42f, 0.42f, turn = -5f + sin(t * 1.1f) * 2f, round = 0.13f, color = P.sun) },
        pose = listOf("wave0", "wave1", "wave0", "wave1", "sit0", "sit0", "sit0", "sit0", "sit_blink", "sit0", "sit0"),
        art = { s -> stickers(s); tileText(s, "A+", null) },
    ),
    Scene(
        P.sage, "Your day on one clock",
        "See which class is on, where it is and what comes next. You get a reminder before each one starts.",
        tile = { Tile(0.5f, 0.5f, round = 0.25f) }, // (hidden behind the round face, which grows out of it)
        pose = listOf("sit_up", "sit_up", "sit_up", "sit0", "sit0", "yawn", "yawn", "sit0"),
        art = { s -> clock(s) },
    ),
    Scene(
        P.coralSoft, "Know what you can miss",
        "Every subject shows your attendance and how many classes you can skip, or need to attend, to stay above your target.",
        tile = { Tile(0.92f, 0.56f, round = 0.085f) },
        pose = listOf("loaf0", "loaf0", "loaf0", "loaf1"),
        art = { s -> attendance(s) },
    ),
    Scene(
        P.sky, "Files, exams and results",
        "Open files from the LMS or Nexacad, check your exam dates, and see every semester's results without hunting through menus.",
        tile = { Tile(0.44f, 0.58f, turn = 0f, round = 0.07f) },
        pose = listOf("read0", "read0", "read0", "read1"),
        behind = { s -> sheetsBehind(s) },
        art = { s -> sheetFront(s) },
    ),
    Scene(
        P.lilac, "And some company",
        "Collect badges for how you attend, and bunk. A cat and a dog live in the app too, and you can dress them up.",
        tile = { Tile(0.9f, 0.022f, y = -0.4f, round = 0.011f, color = P.onHero) },
        pose = listOf("dance0", "dance1", "dance2", "dance3"),
        art = { s -> pins(s, 0.84f); inset(0f, size.height * 0.5f, 0f, 0f) { petPair(s, PetLook(), PetLook(), null) } },
    ),
    Scene(
        P.sun, "Your login stays yours",
        "Your password is encrypted on this phone and sent only to Amizone. No ads and no trackers.",
        tile = { Tile(0.5f, 0.42f, y = 0.1f, round = 0.11f, color = P.onHero) },
        pose = listOf("sit0", "sit0", "sit0", "sit_blink"),
        behind = { s -> shackle(s) },
        art = { s -> lockFace(s) },
    ),
)

private fun newScenes(set: Settings) = listOf(
    Scene(
        P.periSoft, "Amizone+ just levelled up",
        "Version 2.5 is a big one. Here's a quick look at what changed.",
        tile = { t -> Tile(0.42f, 0.42f, turn = -5f + sin(t * 1.1f) * 2f, round = 0.13f, color = P.sun) },
        pose = listOf("wave0", "wave1", "wave0", "wave1", "sit0", "sit0", "sit0", "sit0", "sit_blink", "sit0", "sit0"),
        art = { s -> stickers(s); tileText(s, "2.1", "2.5") },
    ),
    Scene(
        P.sage, "Class, minute by minute",
        "The time bar now rides down the class that's on, so you can see how much is left at a glance.",
        tile = { Tile(0.74f, 0.44f, x = 0.11f, round = 0.08f) },
        pose = listOf("sit_up", "sit_up", "sit_up", "sit0", "sit0", "yawn", "yawn", "sit0"),
        art = { s -> liveClass(s) },
    ),
    Scene(
        P.coral, "Two classes, one slot?",
        "If Amizone books you into two rooms at once, the app warns you and writes the message to your CR.",
        tile = { t -> Tile(0.8f, 0.25f, x = -0.05f, y = -0.17f, turn = -2f + knock(t) * -1.6f, round = 0.07f) },
        pose = listOf("meow", "sit0", "meow", "sit0", "sit0", "sit0"),
        art = { s -> clash(s) },
    ),
    Scene(
        P.sky, "Study material, by subject",
        "The LMS tab is now Study Material. Switch to Nexacad to search a subject for its PYQs, notes and slides.",
        tile = { Tile(0.44f, 0.58f, turn = 0f, round = 0.07f) },
        pose = listOf("read0", "read0", "read0", "read1"),
        behind = { s -> sheetsBehind(s) },
        art = { s -> sheetFront(s) },
    ),
    Scene(
        P.lilac, "24 badges to earn",
        "For perfect weeks, mass bunks and everything in between. Tilt them, flip them, and see how close you are to the rest.",
        tile = { Tile(0.92f, 0.022f, y = -0.4f, round = 0.011f, color = P.onHero) },
        pose = listOf("yarn0", "yarn0", "yarn1", "yarn1"),
        art = { s -> pins(s, 1.3f) },
    ),
    Scene(
        P.sky, "Make the pets yours",
        "Name them, pick a coat or breed, a hat and glasses, and choose who's around. They've learned a lot of new tricks too.",
        tile = { Tile(0.62f, 0.15f, y = -0.31f, round = 0.075f, color = P.onHero) },
        pose = listOf("dance0", "dance1", "dance2", "dance3"),
        art = { s ->
            inset(0f, size.height * 0.24f, 0f, 0f) { petPair(s, set.cat, set.dog, OUTFITS) }
            nameTag(s, listOf(set.cat.name.trim().ifEmpty { "Mochi" }, set.dog.name.trim().ifEmpty { "Biscuit" }))
        },
    ),
    Scene(
        P.sun, "Results, semester by semester",
        "Pick a semester to see its SGPA, credits and every grade, with your CGPA drawn across all of them.",
        tile = { Tile(0.94f, 0.74f, round = 0.09f) },
        pose = listOf("study0", "study0", "study1", "study1"),
        art = { s -> semesters(s) },
    ),
    Scene(
        P.coralSoft, "At home on every screen",
        "Small phones, foldables, tablets, sideways, light or dark: it all fits. The attendance bar drags smoothly to zero as well.",
        tile = { t -> device(t).let { Tile(it.x, it.y, round = 0.075f, color = P.onHero) } },
        pose = listOf("box0", "box0", "box1", "box1", "box2", "box2"),
        art = { s -> screens(s) },
    ),
)

/* ───────────── Drawing helpers: everything is a fraction of the picture's width ───────────── */

private fun DrawScope.words(s: Shot, text: String, px: Float, at: Offset, color: Color, sans: Boolean = false, center: Boolean = false, right: Boolean = false, alpha: Float = 1f, weight: FontWeight = FontWeight.Bold) {
    if (alpha <= 0f || text.isEmpty()) return
    // (Sized to the picture, not the phone's text size: these are part of the drawing.)
    val m = s.tm.measure(text, TextStyle(fontFamily = if (sans) Sans else Condensed, fontWeight = weight, fontSize = (px / density / fontScale).sp), maxLines = 1, softWrap = false)
    val x = if (center) at.x - m.size.width / 2f else if (right) at.x - m.size.width else at.x
    drawText(m, color, Offset(x, at.y - m.size.height / 2f), alpha)
}

private fun DrawScope.pill(l: Float, t: Float, r: Float, b: Float, c: Color, alpha: Float = 1f) = drawPath(squirclePillPath(Rect(l, t, r, b)), c, alpha)

private fun DrawScope.chip(s: Shot, text: String, l: Float, cy: Float, h: Float, bg: Color, fg: Color, alpha: Float = 1f, center: Boolean = false): Float {
    val m = s.tm.measure(text, TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = (h * 0.46f / density / fontScale).sp), maxLines = 1, softWrap = false)
    val w = m.size.width + h * 0.9f
    val x = if (center) l - w / 2 else l
    pill(x, cy - h / 2, x + w, cy + h / 2, bg, alpha)
    drawText(m, fg, Offset(x + h * 0.45f, cy - m.size.height / 2f), alpha)
    return x + w
}

private val GREY = Color(0xFF7A7A80)

/* ── Hello ── */

private fun DrawScope.stickers(s: Shot) {
    val w = size.width
    val ink = Color(0xFF141416); val paper = Color(0xFFFAF8F2)
    val kinds = listOf(Sticker.Book to P.sky, Sticker.Coffee to P.coral, Sticker.Rocket to P.coral, Sticker.Grade to P.sun, Sticker.Clock to P.sun, Sticker.Donut to Color(0xFFFFB3C7))
    kinds.forEachIndexed { i, (k, accent) ->
        val g = s.go(0.12f + i * 0.08f, 0.9f)
        if (g <= 0f) return@forEachIndexed
        // They burst out from behind the tile and then drift round it, slowly.
        val a = (-90f + i * 60f + s.t * 3f) * PI.toFloat() / 180f
        val r = w * (0.385f + 0.012f * s.sway(3.4f, i * 0.17f)) * g
        val c = Offset(w / 2 + cos(a) * r * 1.02f, size.height / 2 + sin(a) * r * 0.94f)
        val sz = w * 0.19f * (0.4f + 0.6f * g)
        rotate(-14f + i * 9f + 5f * s.sway(4.2f, i * 0.23f) + (1 - g) * 120f, c) {
            translate(c.x - sz / 2, c.y - sz / 2) { sticker(k, sz, ink, paper, accent, s.tm) }
        }
    }
}

/** The big letters on the tile; with [next], the old ones roll away and the new ones roll in. */
private fun DrawScope.tileText(s: Shot, text: String, next: String?) {
    val w = size.width; val c = Offset(w / 2, size.height / 2)
    val px = w * 0.21f
    val roll = if (next == null) 0f else s.go(0.75f, 0.8f)
    rotate(-5f + sin(s.t * 1.1f) * 2f, c) {
        val q = w * 0.21f
        clipPath(squirclePath(Rect(c.x - q, c.y - q, c.x + q, c.y + q), w * 0.13f)) {
            words(s, text, px, c - Offset(0f, w * 0.36f * roll), P.onHero, center = true)
            if (next != null) words(s, next, px, c + Offset(0f, w * 0.36f * (1 - roll)), P.onHero, center = true)
        }
    }
}

/* ── The day on a clock ── */

private fun DrawScope.clock(s: Shot) {
    val w = size.width; val c = Offset(w / 2, size.height / 2); val r = w * 0.38f
    fun on(deg: Float, rad: Float) = Offset(c.x + cos((deg - 90) * PI.toFloat() / 180) * rad, c.y + sin((deg - 90) * PI.toFloat() / 180) * rad)
    drawCircle(Color.White, r * (0.66f + 0.34f * s.go(0f, 0.7f)), c)
    for (i in 0 until 12) {
        val g = s.go(0.2f + i * 0.025f, 0.5f)
        drawLine(P.onHero.copy(alpha = 0.75f * g), on(i * 30f, r * 0.93f), on(i * 30f, r * (0.93f - 0.08f * g)), w * 0.008f, StrokeCap.Round)
    }
    // Three classes, drawn one after another round the rim: the middle one is on now.
    listOf(Triple(270f, 26f, ClockClass), Triple(300f, 27f, P.coral), Triple(345f, 27f, ClockClass)).forEachIndexed { i, (from, sweep, col) ->
        val g = s.go(0.35f + i * 0.16f, 0.8f)
        if (g > 0.01f) drawArc(col, from - 90, sweep * g, false, Offset(c.x - r * 0.72f, c.y - r * 0.72f), Size(r * 1.44f, r * 1.44f), style = Stroke(w * 0.055f, cap = StrokeCap.Round))
    }
    // The hands sweep round from nine to just after ten, then creep.
    val mins = 9 * 60 + 80f * s.go(0.3f, 1.6f) + s.t * 0.25f
    drawLine(P.onHero, c, on(mins / 2f, r * 0.36f), w * 0.03f, StrokeCap.Round)
    drawLine(P.onHero, c, on(mins * 6f, r * 0.56f), w * 0.02f, StrokeCap.Round)
    drawCircle(P.coral, w * 0.022f, c)
    val g = s.go(0.95f)
    val lift = (1 - g) * w * 0.06f + s.sway(4f) * w * 0.006f
    chip(s, "Next at 11:15 · E2-204", w / 2, size.height / 2 + r * 0.98f + lift, w * 0.105f, P.onHero, Color.White, g, center = true)
}

/* ── Attendance ── */

private fun DrawScope.attendance(s: Shot) {
    val w = size.width; val l = w * 0.1f; val r = w * 0.9f; val cy = size.height / 2
    val g = s.go(0.15f, 1.5f)
    words(s, "Data Structures", w * 0.05f, Offset(l, cy - w * 0.205f), GREY, sans = true, weight = FontWeight.SemiBold)
    words(s, "${(82 * g).toInt()}%", w * 0.19f, Offset(l, cy - w * 0.08f), P.onHero)
    val a = s.go(0.95f)
    chip(s, "Can miss 3", r - w * 0.31f + (1 - a) * w * 0.08f, cy - w * 0.07f, w * 0.1f, P.sage, P.onHero, a)
    val h = w * 0.085f; val y = cy + w * 0.105f
    val track = squirclePillPath(Rect(l, y - h / 2, r, y + h / 2))
    drawPath(track, Color(0xFFEDECE7))
    val end = l + (r - l) * 0.82f * g
    clipPath(track) { drawPath(squirclePillPath(Rect(min(l, end - h), y - h / 2, end, y + h / 2)), P.coral) }
    val m = l + (r - l) * 0.75f
    val mg = s.go(0.6f)
    drawLine(P.onHero.copy(alpha = mg), Offset(m, y - h * 0.78f), Offset(m, y + h * 0.78f), w * 0.007f, StrokeCap.Round)
    words(s, "75% target", w * 0.04f, Offset(m, y + h * 1.25f), GREY, sans = true, center = true, alpha = mg, weight = FontWeight.Medium)
}

/* ── Files ── */

private fun DrawScope.sheetsBehind(s: Shot) {
    val w = size.width; val c = Offset(w / 2, size.height / 2 + w * 0.29f)
    listOf(Triple(-15f, P.coralSoft, 0.12f), Triple(15f, P.sun, 0.2f)).forEach { (turn, col, at) ->
        val g = s.go(at, 0.9f)
        rotate(turn * g + 1.2f * s.sway(5f, at), c) {
            val x = w / 2 + w * 0.13f * g * (if (turn < 0) -1 else 1)
            val top = size.height / 2 - w * 0.28f
            drawPath(squirclePath(Rect(x - w * 0.21f, top, x + w * 0.21f, top + w * 0.54f), w * 0.07f), col)
            words(s, if (turn < 0) "EXAMS" else "PPT", w * 0.06f, Offset(if (turn < 0) x - w * 0.16f else x + w * 0.16f, top + w * 0.065f), P.onHero, right = turn > 0, alpha = g)
        }
    }
}

private fun DrawScope.sheetFront(s: Shot) {
    val w = size.width; val l = w * 0.335f; val top = size.height / 2 - w * 0.29f
    words(s, "UNIT 3", w * 0.075f, Offset(l, top + w * 0.08f), P.onHero)
    // Lines of text writing themselves.
    listOf(0.33f, 0.28f, 0.31f, 0.2f).forEachIndexed { i, len ->
        val g = s.go(0.3f + i * 0.1f)
        val y = top + w * (0.165f + i * 0.055f)
        if (g > 0.02f) drawLine(Color(0xFFDAD9D3), Offset(l, y), Offset(l + w * len * g, y), w * 0.018f, StrokeCap.Round)
    }
    val g = s.go(0.85f, 0.6f)
    val cy = top + w * 0.47f
    scale(0.6f + 0.4f * g, Offset(w / 2, cy)) { chip(s, "PDF · Open", w / 2, cy, w * 0.1f, P.onHero, Color.White, g, center = true) }
}

/* ── Badges ── */

private val PINS by lazy {
    val all = badgeShelf(null, 75, emptyMap()).associateBy { it.id }
    listOf("massbunk", "linkedin", "8am").mapNotNull { all[it]?.copy(earnedAt = 1L) }
}

private fun DrawScope.pins(s: Shot, big: Float) {
    val w = size.width; val rail = size.height / 2 - w * 0.4f
    PINS.forEachIndexed { i, b ->
        val at = 0.15f + i * 0.16f
        val g = s.go(at, 0.85f)
        if (g <= 0f) return@forEachIndexed
        val x = w * (0.2f + 0.3f * i)
        val len = w * (if (i == 1) 0.2f else 0.09f) * (if (big > 1f) 1.35f else 0.75f)
        val d = w * 0.225f * big
        // Dropped onto the rail, each swings hard, then settles into a slow sway.
        val swing = 24f * cos((s.t - at) * 5.2f) * kotlin.math.exp(-(s.t - at) * 1.5f) + 2.6f * s.sway(3.6f, i * 0.3f)
        rotate(swing, Offset(x, rail)) {
            val y = rail + len * g - (1 - g) * w * 0.3f
            drawLine(P.onHero, Offset(x, rail), Offset(x, y + d * 0.06f), w * 0.007f)
            inset(x - d / 2, y, size.width - x - d / 2, size.height - y - d) { pin(b, Offset(swing / 26f, s.sway(4.4f, i * 0.2f) * 0.5f), false, s.tm) }
        }
    }
}

/* ── Pets ── */

/** Looks to try on, one after another, starting and ending on your own. */
private val OUTFITS: List<(PetLook) -> PetLook> = listOf(
    { it }, { it.copy(hat = "crown", neck = "bow", accent = 1) }, { it.copy(hat = "beanie", neck = "scarf", accent = 2) },
    { it.copy(hat = "party", face = "shades", accent = 3) }, { it.copy(hat = "grad", face = "specs", accent = 4) },
)
private val DANCE = listOf("dance0", "dance1", "dance2", "dance3")

private fun DrawScope.petPair(s: Shot, cat: PetLook, dog: PetLook, outfits: List<(PetLook) -> PetLook>?) {
    val w = size.width; val h = size.height
    val px = min(w / 58f, h / 27f) * PetSprites.FINE
    listOf(Species.Cat to cat, Species.Dog to dog).forEachIndexed { i, (sp, look) ->
        val g = s.go(0.1f + i * 0.12f, 0.8f)
        // Outfits change with a little hop.
        val beat = (s.t - 0.9f - i * 0.25f) / 1.5f
        val n = if (outfits == null || beat < 0) 0 else (beat.toInt() + 1) % outfits.size
        val hop = if (outfits == null || beat < 0) 0f else (beat - beat.toInt()).let { f -> if (f < 0.22f) sin(f / 0.22f * PI.toFloat()) else 0f }
        val shown = outfits?.get(n)?.invoke(look) ?: look
        val cx = w * (if (i == 0) 0.29f else 0.71f) + (1 - g) * w * (if (i == 0) -0.6f else 0.6f)
        val frame = if (g < 0.98f) "run${(s.t * 9).toInt() % 2}" else if (hop > 0) "jump" else DANCE[(s.t * 3.4f + i).toInt() % 4]
        drawOval(P.onHero.copy(alpha = 0.14f), Offset(cx - px * 14, h - px * 2.3f), Size(px * 28, px * 3.6f))
        drawPetArt(petArt(sp, frame, shown), px, flip = i == 1, at = Offset(cx - PetSprites.W * px / 2, h - PetSprites.H * px - hop * px * 5))
    }
}

private fun DrawScope.nameTag(s: Shot, names: List<String>) {
    val w = size.width
    // Types a name, holds it, rubs it out, types the other one.
    val cycle = 3f
    val at = (s.t - 0.4f).coerceAtLeast(0f)
    val name = names[(at / cycle).toInt() % names.size]
    val f = at % cycle
    val n = if (f < 2.3f) (f * 9).toInt() else ((cycle - f) * 14).toInt()
    val shown = name.take(n.coerceIn(0, name.length))
    val c = Offset(w / 2, size.height / 2 - w * 0.31f)
    val fit = w * min(0.095f, 1.05f / name.length.coerceAtLeast(1))
    val m = s.tm.measure(shown, TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = (fit / density / fontScale).sp), maxLines = 1, softWrap = false)
    drawText(m, Color.White, Offset(c.x - m.size.width / 2f, c.y - m.size.height / 2f))
    if ((s.t * 1.8f).toInt() % 2 == 0) drawLine(P.sun, Offset(c.x + m.size.width / 2f + w * 0.014f, c.y - w * 0.036f), Offset(c.x + m.size.width / 2f + w * 0.014f, c.y + w * 0.036f), w * 0.008f, StrokeCap.Round)
}

/* ── The lock ── */

private fun DrawScope.shackle(s: Shot) {
    val w = size.width; val c = Offset(w / 2, size.height / 2 - w * 0.1f)
    // Swings shut, with a small dip as it lands.
    val g = s.go(0.55f, 0.55f)
    val y = c.y - w * 0.075f * (1 - g)
    val r = w * 0.14f
    val p = Path().apply {
        moveTo(c.x - r, y + w * 0.12f); lineTo(c.x - r, y - w * 0.04f)
        arcTo(Rect(c.x - r, y - w * 0.04f - r, c.x + r, y - w * 0.04f + r), 180f, 180f, false)
        lineTo(c.x + r, y + w * (0.02f + 0.1f * g))
    }
    drawPath(p, P.onHero, style = Stroke(w * 0.062f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.lockFace(s: Shot) {
    val w = size.width; val cy = size.height / 2 + w * 0.1f
    // A password, one dot at a time; it goes in, and only the lock keeps it.
    for (i in 0 until 5) {
        val g = s.go(0.12f + i * 0.09f, 0.4f)
        drawCircle(lerp(P.sun, Color.White, if (i % 2 == 0) 0f else 0.55f), w * 0.024f * g * (1f + 0.08f * s.sway(2.6f, i * 0.16f)), Offset(w / 2 + (i - 2) * w * 0.078f, cy - w * 0.05f))
    }
    words(s, "ONLY ON THIS PHONE", w * 0.052f, Offset(w / 2, cy + w * 0.08f), Color.White, center = true, alpha = s.go(0.9f))
}

/* ── The live class ── */

private fun DrawScope.liveClass(s: Shot) {
    val w = size.width; val cx = w / 2; val cy = size.height / 2
    val l = cx + w * (0.11f - 0.37f); val r = l + w * 0.74f; val top = cy - w * 0.22f; val bot = cy + w * 0.22f
    // Neighbours above and below, so it's clearly a day's list.
    val n = s.go(0.1f)
    listOf(top - w * 0.2f to "9:20", bot + w * 0.03f to "11:15").forEach { (y, time) ->
        drawPath(squirclePath(Rect(l, y, r, y + w * 0.17f), w * 0.07f), Color.White, 0.42f * n)
        words(s, time, w * 0.045f, Offset(l - w * 0.03f, y + w * 0.085f), P.onHero, sans = true, right = true, alpha = 0.55f * n, weight = FontWeight.Medium)
        drawLine(P.onHero.copy(alpha = 0.2f * n), Offset(l + w * 0.06f, y + w * 0.085f), Offset(l + w * 0.36f, y + w * 0.085f), w * 0.02f, StrokeCap.Round)
    }
    // The bar rides down the card: quickly to begin with, then as slow as a lecture.
    val f = (0.62f * s.go(0.45f, 2.2f) + (s.t - 1f).coerceAtLeast(0f) * 0.012f).coerceAtMost(0.94f)
    val y = top + (bot - top) * f
    clipPath(squirclePath(Rect(l, top, r, bot), w * 0.08f)) { drawRect(P.sky, Offset(l, top), Size(r - l, y - top)) }
    words(s, "DATA STRUCTURES", w * 0.078f, Offset(l + w * 0.055f, top + w * 0.1f), P.onHero)
    words(s, "10:20 – 11:15", w * 0.047f, Offset(l + w * 0.055f, top + w * 0.185f), P.onHero.copy(alpha = 0.7f), sans = true, weight = FontWeight.Medium)
    val x = chip(s, "Live", l + w * 0.055f, bot - w * 0.085f, w * 0.085f, P.onHero, Color.White)
    chip(s, "Room E2-204", x + w * 0.02f, bot - w * 0.085f, w * 0.085f, P.sage, P.onHero)
    val a = s.go(0.3f)
    drawLine(P.onHero.copy(alpha = a), Offset(l - w * 0.02f, y), Offset(r + w * 0.015f, y), w * 0.008f, StrokeCap.Round)
    val mins = 10 * 60 + 20 + (55 * f).toInt()
    chip(s, "%d:%02d".format(mins / 60, mins % 60), l - w * 0.105f, y, w * 0.095f, P.onHero, Color.White, a, center = true)
}

/* ── The clash ── */

/** The jolt when the second class lands on the first (at 0.55 s), dying away. */
private fun knock(t: Float): Float { val k = t - 0.62f; return if (k <= 0f) 0f else sin(k * 26f) * kotlin.math.exp(-k * 5f) }

private fun DrawScope.clash(s: Shot) {
    val w = size.width; val cx = w / 2; val cy = size.height / 2
    fun card(c: Offset, turn: Float, name: String, room: String, bg: Color?, alpha: Float) = rotate(turn, c) {
        val hw = w * 0.4f; val hh = w * 0.125f
        if (bg != null) drawPath(squirclePath(Rect(c.x - hw, c.y - hh, c.x + hw, c.y + hh), w * 0.07f), bg, alpha)
        words(s, name, w * 0.078f, Offset(c.x - hw + w * 0.055f, c.y - w * 0.04f), P.onHero, alpha = alpha)
        words(s, "10:20 – 11:15 · $room", w * 0.045f, Offset(c.x - hw + w * 0.055f, c.y + w * 0.045f), P.onHero.copy(alpha = 0.65f), sans = true, alpha = alpha, weight = FontWeight.Medium)
    }
    val k = knock(s.t)
    card(Offset(cx - w * 0.05f, cy - w * 0.17f), -2f + k * -1.6f, "DATA STRUCTURES", "E2-204", null, 1f)
    val g = s.go(0.3f, 0.6f)
    card(Offset(cx + w * 0.05f + (1 - g) * w * 0.9f, cy + w * 0.035f), 3f + (1 - g) * 14f + k * 2.4f, "DIGITAL ELECTRONICS", "F1-101", P.sun, g)
    // The warning, and the message it writes for you.
    val m = s.go(1.05f, 0.7f)
    val y = cy + w * 0.285f + (1 - m) * w * 0.1f + s.sway(3.8f) * w * 0.004f
    val e = chip(s, "Message the CR  →", cx + w * 0.045f, y, w * 0.13f, P.onHero, Color.White, m, center = true)
    val wide = e - (cx + w * 0.045f)
    val bx = cx + w * 0.045f - wide - w * 0.085f
    rotate(k * 14f + 3f * s.sway(1.9f), Offset(bx, y)) {
        drawCircle(Color.White, w * 0.065f, Offset(bx, y), m)
        words(s, "!", w * 0.1f, Offset(bx, y), P.coral, center = true, alpha = m)
    }
}

/* ── Results ── */

private fun DrawScope.semesters(s: Shot) {
    val w = size.width; val cx = w / 2; val cy = size.height / 2
    val l = cx - w * 0.4f; val r = cx + w * 0.4f; val base = cy + w * 0.23f; val top = cy - w * 0.17f
    words(s, "SEMESTERS", w * 0.075f, Offset(l, cy - w * 0.285f), P.onHero)
    val sg = listOf(0.52f, 0.72f, 0.6f, 0.86f, 0.78f)
    val cg = listOf(0.52f, 0.62f, 0.61f, 0.68f, 0.7f)
    val slot = (r - l) / sg.size
    // One semester is always picked: the highlight walks along, like the page's own picker.
    val pick = if (s.t < 1.9f) 0 else (((s.t - 1.9f) / 1.3f).toInt()) % sg.size
    sg.forEachIndexed { i, v ->
        val g = s.go(0.15f + i * 0.09f, 0.9f)
        val x = l + slot * i + slot * 0.14f
        val on = i == pick && s.t > 1.9f
        val y = base - (base - top) * v * g
        if (g > 0.01f) drawPath(squirclePath(Rect(x, y, x + slot * 0.72f, base), w * 0.032f), if (on) P.coral else P.sun)
        words(s, "Sem ${i + 1}", w * 0.04f, Offset(x + slot * 0.36f, base + w * 0.05f), if (on) P.onHero else GREY, sans = true, center = true, alpha = g, weight = if (on) FontWeight.SemiBold else FontWeight.Medium)
    }
    // Your CGPA, drawn across them.
    val g = s.go(0.9f, 1.1f) * (cg.size - 1)
    fun pt(i: Int) = Offset(l + slot * i + slot / 2, base - (base - top) * cg[i])
    if (g > 0f) {
        val p = Path().apply {
            moveTo(pt(0).x, pt(0).y)
            for (i in 1 until cg.size) { val f = (g - (i - 1)).coerceIn(0f, 1f); if (f > 0f) { val a = pt(i - 1); val b = pt(i); lineTo(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f) } }
        }
        drawPath(p, P.onHero, style = Stroke(w * 0.012f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        cg.indices.forEach { i -> if (g >= i - 0.02f) { drawCircle(P.onHero, w * 0.018f, pt(i)); drawCircle(Color.White, w * 0.009f, pt(i)) } }
    }
}

/* ── Every screen ── */

private val DEVICES = listOf(Offset(0.38f, 0.78f), Offset(0.68f, 0.8f), Offset(0.94f, 0.46f), Offset(0.7f, 0.62f))
private const val HOLD = 2.2f

/** The device's size as it turns from a phone into a tablet, a phone on its side and a foldable. */
private fun device(t: Float): Offset {
    val k = (t - 0.5f).coerceAtLeast(0f) / HOLD
    val i = k.toInt(); val f = k - i
    val m = com.student.amizoneplus.ui.theme.Motion.emphasized.transform((f * HOLD / 0.8f).coerceAtMost(1f))
    if (k <= 0f) return DEVICES[0]
    val a = DEVICES[i % DEVICES.size]; val b = DEVICES[(i + 1) % DEVICES.size]
    return Offset(a.x + (b.x - a.x) * m, a.y + (b.y - a.y) * m)
}

private fun DrawScope.screens(s: Shot) {
    val w = size.width; val cx = w / 2; val cy = size.height / 2
    val d = device(s.t)
    val b = w * 0.022f
    val rect = Rect(cx - d.x * w / 2 + b, cy - d.y * w / 2 + b, cx + d.x * w / 2 - b, cy + d.y * w / 2 - b)
    val beat = ((s.t - 0.5f).coerceAtLeast(0f) / HOLD)
    val hue = listOf(P.sage, P.sky, P.sun, P.periSoft)
    val i = beat.toInt()
    val f = ((beat - i) * HOLD / 0.6f).coerceIn(0f, 1f).let { if (beat <= 0f) 0f else it }
    val hero = lerp(hue[i % 4], hue[(i + 1) % 4], f)
    // Dark on one screen, light on the next.
    fun mode(n: Int) = if (n % 2 == 0) 0f else 1f
    val lit = mode(i) + (mode(i + 1) - mode(i)) * f
    val sheet = lerp(Color(0xFF1F1F21), Color(0xFFF8F7F4), lit)
    val card = lerp(Color(0xFF34343A), Color(0xFFE4E2DB), lit)
    clipPath(squirclePath(rect, w * 0.055f)) {
        drawRect(hero, rect.topLeft, rect.size)
        // Wide screens put the colour beside the sheet; tall ones above it.
        val k = ((rect.width / rect.height - 0.9f) / 0.25f).coerceIn(0f, 1f)
        val sx = rect.left + rect.width * 0.4f * k; val sy = rect.top + rect.height * 0.36f * (1 - k)
        drawPath(squirclePath(Rect(sx, sy, rect.right + w * 0.1f, rect.bottom + w * 0.1f), w * 0.05f), sheet)
        drawLine(P.onHero, Offset(rect.left + w * 0.045f, rect.top + w * 0.075f), Offset(rect.left + w * 0.16f, rect.top + w * 0.075f), w * 0.03f, StrokeCap.Round)
        drawLine(P.onHero.copy(alpha = 0.4f), Offset(rect.left + w * 0.045f, rect.top + w * 0.13f), Offset(rect.left + w * 0.22f, rect.top + w * 0.13f), w * 0.018f, StrokeCap.Round)
        // Cards: as many columns as fit.
        val inL = sx + w * 0.03f; val inR = rect.right - w * 0.03f
        val cols = if (inR - inL > w * 0.42f) 2 else 1
        val gap = w * 0.022f; val cw = (inR - inL - gap * (cols - 1)) / cols; val ch = w * 0.1f
        var y = sy + w * 0.035f
        while (y < rect.bottom - w * 0.03f) {
            for (c in 0 until cols) { val x = inL + c * (cw + gap); drawPath(squirclePath(Rect(x, y, x + cw, y + ch), w * 0.03f), card) }
            y += ch + gap
        }
    }
}
