package com.student.amizoneplus.ui.pets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.ui.shell.Route
import com.student.amizoneplus.ui.theme.Haptics
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Sans
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * The app's pets: one cat and/or one dog that live across the whole app. Each pet
 * is on exactly one tab at a time; it walks, runs, sits, naps and plays there, jumps
 * onto cards, buttons and titles, hangs from the timetable clock's hands, and now
 * and then wanders off to another tab (or comes to visit yours). You can pet it
 * (tap), pick it up (drag), throw it, drop it onto anything, or carry it to another
 * tab by hovering over that tab in the nav.
 */

enum class Species { Cat, Dog }

enum class Act {
    Idle, Walk, Run, Sit, Groom, Loaf, Sleep, Knead, Stretch, Yawn, Meow, Crouch, Air, Hang, Held,
    Bark, Scratch, Lie, Belly, Dig, Sniff, Bow, Zoomies, Spin, Wag, Happy, Startle, Away,
    // both
    Wave, Dance, Box, Eat, Study, Read, Phone, Curl, Sneeze,
    // cat / dog only
    Yarn, Beg, Howl, Shake, Chew, Dead, Fetch,
}

/** Tricks you can ask for on the customise page, per species. */
fun tricksFor(s: Species): List<Pair<Act, String>> =
    listOf(Act.Wave to "Wave", Act.Dance to "Dance", Act.Eat to "Snack", Act.Box to "Box") +
        (if (s == Species.Cat) listOf(Act.Yarn to "Yarn", Act.Groom to "Groom", Act.Belly to "Belly up")
        else listOf(Act.Beg to "Beg", Act.Fetch to "Fetch", Act.Howl to "Howl", Act.Dead to "Play dead", Act.Chew to "Bone")) +
        listOf(Act.Study to "Study", Act.Phone to "Doomscroll", Act.Read to "Read", Act.Curl to "Nap", Act.Zoomies to "Zoomies")

private fun rnd(a: Float, b: Float) = a + Random.nextFloat() * (b - a)
private fun chance(p: Float) = Random.nextFloat() < p

class Pet(val species: Species, startRoute: Route) {
    var route by mutableStateOf(startRoute)
    // Drawn state (read only during layout / draw, so moving never recomposes).
    var x by mutableFloatStateOf(0f)          // anchor x (feet, or grip when top-anchored)
    var y by mutableFloatStateOf(0f)          // anchor y
    var facing by mutableFloatStateOf(1f)
    var frame by mutableStateOf("idle0")
    var topAnchored by mutableStateOf(false)  // hanging / carried: anchor is the grip at the top
    var tilt by mutableFloatStateOf(0f)
    var squash by mutableFloatStateOf(0f)
    var boxLeft = 0f
    var boxTop = 0f

    // Simulation
    var act = Act.Idle
    var t = 0f
    var dur = 1.5f
    var anim = 0f
    var vx = 0f
    var vy = 0f
    var perch: Perch? = null
    var relX = 0f
    var targetX = 0f
    var free = false               // may walk past the screen edges (arriving / leaving)
    var leaving = false
    var then: (() -> Unit)? = null // what to do after a walk / crouch
    var aim: (() -> Offset?)? = null
    var aimGrab = false
    var hangAt: (() -> Offset?)? = null
    var swingV = 0f
    var blinkT = 3f
    var held = false
    var lastHeldX = 0f
    var hoverRoute: Route? = null
    var hoverT = 0f
    var wander = rnd(90f, 180f)
    var beats = 0
    var beatT = 0f
    var placed = false
    var lastFun: Act? = null       // so the same trick doesn't come up twice in a row
    var taps = 0
    var tapAt = 0f                 // seconds since the last tap

    /** Name, coat, accessories, size and energy, from settings. */
    var look by mutableStateOf(com.student.amizoneplus.data.PetLook())
    /** One sprite pixel in dp. */
    val dot get() = PetSprites.FINE * when (look.size) { 0 -> 1.15f; 2 -> 1.8f; else -> 1.4f }
}

/* ═══════════════════════════════ Engine ═══════════════════════════════ */

class PetEngine(private val world: PetWorld, private val haptics: Haptics) {
    private val d get() = world.density
    fun px(p: Pet) = p.dot * d                             // one sprite pixel
    private fun w(p: Pet) = PetSprites.W * px(p)
    private fun h(p: Pet) = PetSprites.H * px(p)
    private val g get() = 2600f * d
    private var visitT = 8f
    private var lastRoute: Route? = null
    private val dipping = HashSet<Perch>()

    /* ── public: input ── */

    fun tap(p: Pet) {
        if (p.held) return
        haptics.select()
        p.taps = if (p.tapAt < 1.6f) p.taps + 1 else 1
        p.tapAt = 0f
        val cat = p.species == Species.Cat
        val name = p.look.name.trim()
        when {
            p.act == Act.Sleep || p.act == Act.Curl -> { bubble(p, if (cat) "5 more min" else "!"); start(p, Act.Startle, 0.5f) }
            p.taps == 3 && grounded(p) -> { hearts(p, 4); perform(p, Act.Dance) }
            p.taps >= 6 && grounded(p) -> {
                p.taps = 0
                if (cat) { bubble(p, "ok ENOUGH"); walkTo(p, if (p.x < world.width / 2) world.width * 0.9f else world.width * 0.1f, run = true) }
                else { bubble(p, "MORE!!"); perform(p, Act.Zoomies) }
            }
            else -> {
                hearts(p, 3)
                val hello = if (name.isNotEmpty() && chance(0.3f)) "i'm $name!" else null
                bubble(p, hello ?: (if (cat) listOf("prrr", "mrrp?", "meow!", "♥", "pspsps") else listOf("woof!", "arf!", "♥", "hooman!!")).random())
                if (grounded(p)) when {
                    hello != null -> start(p, Act.Wave, 1.6f)
                    cat -> start(p, if (chance(0.3f)) Act.Belly else Act.Happy, 1.5f)
                    chance(0.3f) -> start(p, Act.Beg, 1.8f)
                    else -> { leap(p, 0f, -380f * d); p.then = { start(p, Act.Wag, 1.6f) } }
                }
            }
        }
    }

    /** Does a trick right now (also used by the customise page's buttons). */
    fun perform(p: Pet, act: Act) {
        if (p.held || !grounded(p)) return
        p.then = null; p.free = false; p.leaving = false
        val cat = p.species == Species.Cat
        when (act) {
            Act.Wave -> { start(p, act, 2f); bubble(p, listOf("hi!", "heyy", "hello!!").random()) }
            Act.Dance -> { start(p, act, rnd(2.8f, 4.2f)); p.then = { start(p, Act.Happy, 0.9f); hearts(p, 2) } }
            Act.Box -> { start(p, act, rnd(4.5f, 6f)); p.squash = 1f; p.beats = 1 }
            Act.Eat -> { start(p, act, rnd(2.8f, 4f)); p.then = { bubble(p, listOf("nom.", "10/10", "seconds?").random()); start(p, if (cat) Act.Groom else Act.Wag, 1.6f) } }
            Act.Study -> { start(p, act, rnd(5f, 9f)); bubble(p, listOf("viva prep", "due when??", "ctrl+z ctrl+z", "75% loading").random())
                p.then = { if (chance(0.5f)) { start(p, if (cat) Act.Loaf else Act.Lie, 1f); p.then = { start(p, Act.Sleep, rnd(5f, 8f)) } } else start(p, Act.Yawn, 1.3f) } }
            Act.Read -> { start(p, act, rnd(4f, 7f)); if (chance(0.5f)) bubble(p, listOf("hmm.", "not in syllabus", "plot twist!").random()) }
            Act.Phone -> { start(p, act, rnd(4f, 7f)); bubble(p, listOf("1 more reel", "lol", "seen at 2am", "brb 3 hrs").random()) }
            Act.Curl -> { start(p, act, rnd(7f, 13f)); p.then = { start(p, if (cat) Act.Stretch else Act.Shake, 1.1f) } }
            Act.Sneeze -> { start(p, act, 1.1f); p.beats = 1 }
            Act.Yarn -> { start(p, act, rnd(2.5f, 4f)); p.then = { start(p, Act.Crouch, 0.5f); p.then = { leap(p, p.facing * 170f * d, -400f * d) } } }
            Act.Beg -> { start(p, act, rnd(2f, 3.2f)); bubble(p, listOf("pls", "treat?", "🥺").random()) }
            Act.Howl -> { start(p, act, 2.4f); p.beats = 1 }
            Act.Shake -> start(p, act, 1.1f)
            Act.Chew -> start(p, act, rnd(3f, 5f))
            Act.Dead -> { start(p, act, 2.6f); bubble(p, "x_x"); p.then = { bubble(p, "jk!"); start(p, Act.Wag, 1.4f) } }
            Act.Fetch -> {
                bubble(p, "BALL!!")
                val home = p.x
                walkTo(p, if (p.x < world.width / 2) world.width * 0.88f else world.width * 0.12f, run = true)
                p.then = {
                    walkTo(p, home, run = true); p.act = Act.Fetch
                    p.then = { bubble(p, listOf("again!", "throw it", "again again").random()); start(p, Act.Wag, 1.8f) }
                }
            }
            Act.Zoomies -> {
                p.beats = Random.nextInt(2, 5)
                val n = p.beats
                walkTo(p, if (p.x < world.width / 2) world.width * 0.9f else world.width * 0.1f, run = true)
                p.act = Act.Zoomies; p.beats = n
            }
            else -> start(p, act, 2.4f)
        }
    }

    fun grab(p: Pet) {
        haptics.press()
        p.held = true; p.topAnchored = true; p.perch = null
        p.act = Act.Held; p.t = 0f; p.anim = 0f; p.then = null; p.aim = null; p.hangAt = null
        p.lastHeldX = p.x
        if (chance(0.5f)) bubble(p, if (p.species == Species.Cat) "mew?!" else "!")
    }

    fun carry(p: Pet, finger: Offset) {
        p.x = finger.x
        p.y = finger.y + 4f * d
    }

    fun release(p: Pet, vx: Float, vy: Float) {
        p.held = false
        p.topAnchored = false
        p.y += h(p) * 0.92f // grip → feet
        p.tilt = 0f
        val lim = 2600f * d
        startAir(p, vx.coerceIn(-lim, lim), vy.coerceIn(-lim, lim))
    }

    /* ── per frame ── */

    fun step(dt: Float) {
        if (world.width <= 0f) return
        val route = world.route
        if (lastRoute != route) {
            lastRoute = route
            if (world.pets.none { it.route == route }) visitT = rnd(3f, 8f)
        }
        // nothing on this tab? someone may come to visit
        if (world.pets.none { it.route == route }) {
            visitT -= dt
            if (visitT <= 0f) {
                world.pets.filter { !it.held }.randomOrNull()?.let { arrive(it) }
                visitT = rnd(12f, 25f)
            }
        }
        for (p in world.pets) {
            if (!p.placed) place(p)
            p.tapAt += dt
            if (p.held) { stepHeld(p, dt); continue }
            if (p.route != route) continue
            stepPet(p, dt)
        }
        // perch dips settle back
        val it = dipping.iterator()
        while (it.hasNext()) {
            val pr = it.next()
            pr.dip.floatValue *= exp(-dt * 12f)
            if (abs(pr.dip.floatValue) < 0.2f) { pr.dip.floatValue = 0f; it.remove() }
        }
        stepFx(dt)
    }

    private fun place(p: Pet) {
        p.placed = true
        p.x = if (world.stage) world.width * rnd(0.46f, 0.54f) else world.width * (if (p.species == Species.Cat) rnd(0.2f, 0.4f) else rnd(0.6f, 0.8f))
        p.y = world.floor()
        p.facing = if (chance(0.5f)) 1f else -1f
        start(p, Act.Idle, rnd(1f, 2f))
    }

    private fun arrive(p: Pet) {
        p.route = world.route
        val left = chance(0.5f)
        p.x = if (left) -w(p) else world.width + w(p)
        p.y = world.floor(); p.perch = null; p.topAnchored = false; p.leaving = false
        p.facing = if (left) 1f else -1f
        walkTo(p, world.width * rnd(0.25f, 0.75f), run = chance(0.4f), free = true)
        if (chance(0.6f)) p.then = { bubble(p, if (p.species == Species.Cat) "hi!" else "woof!"); start(p, Act.Idle, 1.2f) }
    }

    /** A pet that moved to this tab earlier: it's simply there, lounging somewhere. */
    private fun settleIn(p: Pet) {
        p.x = world.width * rnd(0.15f, 0.85f)
        p.y = world.floor(); p.perch = null; p.topAnchored = false; p.free = false; p.leaving = false
        p.facing = if (chance(0.5f)) 1f else -1f
        val r = Random.nextFloat()
        if (p.species == Species.Cat) when {
            r < 0.4f -> start(p, Act.Sleep, rnd(4f, 9f))
            r < 0.7f -> start(p, Act.Loaf, rnd(2f, 4f))
            else -> start(p, Act.Sit, rnd(2f, 4f))
        } else when {
            r < 0.4f -> start(p, Act.Sleep, rnd(4f, 9f))
            r < 0.7f -> start(p, Act.Lie, rnd(2f, 4f))
            else -> start(p, Act.Wag, rnd(1.5f, 3f))
        }
    }

    private fun stepHeld(p: Pet, dt: Float) {
        p.route = world.route
        p.anim += dt
        p.frame = "held" + ((p.anim / 0.18f).toInt() % 2)
        // swing with the hand's motion
        val v = (p.x - p.lastHeldX) / max(dt, 1e-3f)
        p.lastHeldX = p.x
        p.tilt += ((-v / (40f * d)).coerceIn(-28f, 28f) - p.tilt) * min(1f, dt * 8f)
        if (abs(v) > 10f * d) p.facing = if (v > 0) 1f else -1f
        // carry to another tab: hover over it in the nav
        val finger = Offset(p.x, p.y - 4f * d)
        val over = world.navTabs.entries.firstOrNull { it.value.inflate(6f * d).contains(finger) }?.key
        if (over != null && over != world.route) {
            if (p.hoverRoute != over) { p.hoverRoute = over; p.hoverT = 0f }
            p.hoverT += dt
            if (p.hoverT > 0.45f) { haptics.select(); world.switchTab(over); p.route = over; p.hoverT = -10f }
        } else { p.hoverRoute = null; p.hoverT = 0f }
    }

    private fun grounded(p: Pet) = p.act != Act.Air && p.act != Act.Hang && !p.held && !p.topAnchored

    private fun stepPet(p: Pet, dt: Float) {
        if (p.act == Act.Away) { settleIn(p); return } // you came to the tab it moved to
        p.t += dt; p.anim += dt
        p.wander -= dt
        p.squash = max(0f, p.squash - dt * 5f)

        // Stay glued to whatever we stand on.
        if (p.act != Act.Air && p.act != Act.Hang) {
            val pr = p.perch
            if (pr != null) {
                if (!world.usable(pr, p.route)) { p.perch = null; startAir(p, 0f, 0f) }
                else { p.x = pr.rect.left + p.relX; p.y = pr.rect.top + pr.dip.floatValue }
            } else p.y = world.floor()
        }

        when (p.act) {
            Act.Air -> stepAir(p, dt)
            Act.Hang -> stepHang(p, dt)
            Act.Walk, Act.Run, Act.Sniff, Act.Zoomies, Act.Fetch -> stepWalk(p, dt)
            Act.Dance -> { beat(p, dt, 0.38f) { note(p) }; timed(p) }
            Act.Eat -> { beat(p, dt, 0.22f) { crumb(p) }; timed(p) }
            Act.Chew -> { beat(p, dt, 1.4f) { bubble(p, listOf("nom", "nom nom", "crunch").random()) }; timed(p) }
            Act.Shake -> { beat(p, dt, 0.05f) { drop(p, rnd(-1f, 1f)) }; timed(p) }
            Act.Box -> { if (p.beats > 0 && p.t > 1.3f) { p.beats = 0; bubble(p, listOf("boo!", "if i fits", "mine now").random()); haptics.tick() }; timed(p) }
            Act.Sneeze -> { if (p.beats > 0 && p.t > 0.55f) { p.beats = 0; bubble(p, "achoo!"); repeat(5) { drop(p, p.facing) } }; timed(p) }
            Act.Howl -> { if (p.beats > 0 && p.t > 0.5f) { p.beats = 0; bubble(p, "awoooo") }; timed(p) }
            Act.Curl -> { beat(p, dt, 1.3f) { zed(p) }; timed(p) }
            Act.Spin -> { if ((p.anim / 0.16f).toInt() % 2 == 0) p.facing = 1f else p.facing = -1f; timed(p) }
            Act.Dig -> {
                p.beatT -= dt
                if (p.beatT <= 0f) { p.beatT = 0.07f; dirt(p) }
                timed(p)
            }
            Act.Bark -> {
                p.beatT -= dt
                if (p.beatT <= 0f && p.beats > 0) { p.beats--; p.beatT = 0.7f; bubble(p, listOf("WOOF!", "woof", "ARF!").random()); haptics.tick() }
                timed(p)
            }
            Act.Sleep -> {
                p.beatT -= dt
                if (p.beatT <= 0f) { p.beatT = 1.1f; zed(p) }
                timed(p)
            }
            Act.Knead -> {
                p.beatT -= dt
                if (p.beatT <= 0f) { p.beatT = 1.6f; bubble(p, "prrr") }
                timed(p)
            }
            Act.Crouch -> if (p.t >= p.dur) { val n = p.then; p.then = null; if (n != null) n() else think(p) }
            else -> timed(p)
        }
        if (p.act != Act.Hang) p.tilt *= exp(-dt * 10f)
        blink(p, dt)
        p.frame = frameFor(p)
    }

    private inline fun beat(p: Pet, dt: Float, every: Float, act: () -> Unit) {
        p.beatT -= dt
        if (p.beatT <= 0f) { p.beatT = every; act() }
    }

    private fun timed(p: Pet) { if (p.t >= p.dur) { val n = p.then; p.then = null; if (n != null) n() else think(p) } }

    private fun stepWalk(p: Pet, dt: Float) {
        val speed = d * when (p.act) {
            Act.Run, Act.Zoomies, Act.Fetch -> if (p.species == Species.Cat) 130f else 150f
            Act.Sniff -> 18f
            else -> if (p.species == Species.Cat) 36f else 42f
        } * when (p.look.energy) { 0 -> 0.8f; 2 -> 1.25f; else -> 1f }
        val dir = when { p.targetX > p.x + 1f -> 1f; p.targetX < p.x - 1f -> -1f; else -> 0f }
        if (dir != 0f) p.facing = dir
        var nx = p.x + dir * speed * dt
        if ((dir > 0 && nx >= p.targetX) || (dir < 0 && nx <= p.targetX)) nx = p.targetX
        val (lo, hi) = bounds(p)
        if (!p.free) nx = nx.coerceIn(lo, hi)
        p.x = nx
        p.perch?.let { p.relX = nx - it.rect.left }
        // left the screen: off to another tab
        if (p.leaving && (p.x < -w(p) || p.x > world.width + w(p))) {
            val others = Route.entries.filter { it != world.route }
            p.route = others.random()
            p.leaving = false; p.free = false
            start(p, Act.Away, 1f)
            return
        }
        val arrived = abs(p.x - p.targetX) < 1.5f || dir == 0f || (p.t > 9f && !p.leaving) ||
            (!p.free && (p.x <= lo + 0.5f && dir < 0 || p.x >= hi - 0.5f && dir > 0))
        if (arrived) {
            p.free = false
            if (p.act == Act.Zoomies && p.beats > 0) {
                p.beats--
                walkTo(p, if (p.x < world.width / 2) world.width * rnd(0.75f, 0.92f) else world.width * rnd(0.08f, 0.25f), run = true)
                p.act = Act.Zoomies
                return
            }
            val n = p.then; p.then = null
            if (n != null) n() else think(p)
        }
    }

    private fun stepAir(p: Pet, dt: Float) {
        // aimed jump onto a moving target (clock hand / edge)
        p.aim?.let { aimFn ->
            val tgt = aimFn()
            if (tgt == null) { p.aim = null } else if (p.t >= p.dur) {
                p.aim = null
                if (p.aimGrab) { hang(p, p.hangAt ?: { tgt }); return }
            }
        }
        val ny = p.y + p.vy * dt + 0.5f * g * dt * dt
        p.vy += g * dt
        var nx = p.x + p.vx * dt
        if (nx < w(p) / 2) { nx = w(p) / 2; p.vx = abs(p.vx) * 0.35f }
        if (nx > world.width - w(p) / 2) { nx = world.width - w(p) / 2; p.vx = -abs(p.vx) * 0.35f }
        if (p.vx != 0f) p.facing = if (p.vx > 0) 1f else -1f
        p.tilt = (p.vy / (90f * d)).coerceIn(-12f, 12f) * p.facing
        if (p.vy > 0f) {
            val land = world.perchesOn(p.route)
                .filter { it.rect.top + 0.5f >= p.y && it.rect.top <= ny && nx in (it.rect.left + 4f * d)..(it.rect.right - 4f * d) }
                .minByOrNull { it.rect.top }
            if (land != null) { landOn(p, land, nx); return }
            if (ny >= world.floor()) { landOn(p, null, nx); return }
        }
        p.x = nx; p.y = ny
    }

    private fun landOn(p: Pet, pr: Perch?, nx: Float) {
        val hard = p.vy > 1400f * d
        p.x = nx
        p.perch = pr
        if (pr != null) {
            p.relX = nx - pr.rect.left; p.y = pr.rect.top
            pr.dip.floatValue = (if (hard) 6f else 3.5f) * d; dipping += pr
        } else p.y = world.floor()
        p.vx = 0f; p.vy = 0f; p.tilt = 0f
        p.squash = if (hard) 1f else 0.6f
        haptics.tick()
        val n = p.then; p.then = null
        if (n != null) n() else if (hard) {
            bubble(p, if (p.species == Species.Cat) listOf("!", "hmph", "mrow!").random() else listOf("woof!", "!", "again!").random())
            start(p, Act.Idle, 0.9f)
        } else start(p, Act.Idle, rnd(0.4f, 1.2f))
    }

    private fun stepHang(p: Pet, dt: Float) {
        val pt = p.hangAt?.invoke()
        if (pt == null) { drop(p); return }
        p.x = pt.x; p.y = pt.y
        // pendulum
        p.swingV += (-34f * p.tilt - 1.4f * p.swingV) * dt
        p.tilt += p.swingV * dt
        if (p.t > 1.2f && chance(dt * 0.6f)) p.swingV += rnd(-50f, 50f) // a little kick now and then
        if (p.t >= p.dur) { val n = p.then; p.then = null; if (n != null) n() else drop(p) }
    }

    private fun drop(p: Pet) {
        p.topAnchored = false
        p.hangAt = null
        p.y += h(p) * 0.92f
        startAir(p, 0f, 0f)
    }

    private fun blink(p: Pet, dt: Float) {
        p.blinkT -= dt
        if (p.blinkT < -0.13f) p.blinkT = rnd(2f, 5f)
    }

    /* ── starting things ── */

    private fun start(p: Pet, act: Act, dur: Float) {
        // Sleepy pets linger over everything; chaotic ones can't sit still.
        val pace = if (dur < 2f || dur > 90f) 1f else when (p.look.energy) { 0 -> 1.35f; 2 -> 0.7f; else -> 1f }
        p.act = act; p.t = 0f; p.dur = dur * pace; p.anim = 0f; p.beatT = 0f
        if (act != Act.Hang) p.topAnchored = false
    }

    private fun startAir(p: Pet, vx: Float, vy: Float) {
        p.perch = null; p.topAnchored = false
        p.vx = vx; p.vy = vy
        start(p, Act.Air, 99f)
    }

    private fun leap(p: Pet, vx: Float, vy: Float) {
        p.perch = null
        p.vx = vx; p.vy = vy
        start(p, Act.Air, 99f)
    }

    private fun bounds(p: Pet): Pair<Float, Float> {
        val pr = p.perch
        return if (pr != null) (pr.rect.left + 8f * d) to (pr.rect.right - 8f * d)
        else (w(p) / 2 + 3f * d).let { it to (world.width - it) } // the whole pet stays on screen
    }

    private fun walkTo(p: Pet, x: Float, run: Boolean = false, free: Boolean = false, sniff: Boolean = false) {
        start(p, when { sniff -> Act.Sniff; run -> Act.Run; else -> Act.Walk }, 99f)
        p.free = free
        p.targetX = if (free) x else bounds(p).let { (lo, hi) -> x.coerceIn(lo, hi) }
    }

    /** Ballistic jump that lands the feet (or the paws, for a grab) on a point at time T. */
    private fun jumpAt(p: Pet, target: () -> Offset?, grab: Boolean) {
        val tgt = target() ?: return think(p)
        val dy = tgt.y - p.y
        val dx = tgt.x - p.x
        val minT = sqrt(2f * max(0f, -dy) / g) * 1.18f
        val tt = max(min(0.42f + abs(dx) / (2400f * d), 0.75f), minT)
        p.facing = if (dx >= 0) 1f else -1f
        leap(p, dx / tt, (dy - 0.5f * g * tt * tt) / tt)
        p.dur = tt
        p.aim = target
        p.aimGrab = grab
        haptics.tick()
    }

    private fun hang(p: Pet, at: () -> Offset?) {
        val pt = at() ?: return drop(p)
        p.hangAt = at
        p.x = pt.x; p.y = pt.y
        p.topAnchored = true
        p.swingV = (p.vx / d) * 0.12f
        p.vx = 0f; p.vy = 0f
        start(p, Act.Hang, rnd(3f, 7f))
        p.topAnchored = true
        haptics.tick()
        if (chance(0.5f)) bubble(p, listOf("wheee", "hehe", "mine!", "nya~").random())
    }

    /* ── deciding what to do next ── */

    private fun think(p: Pet) {
        p.free = false
        val onPerch = p.perch != null
        val r = p.route
        // time to see the rest of the app?
        if (!world.stage && p.wander <= 0f && r == world.route && world.pets.count { it.route == r } >= 1) {
            p.wander = rnd(90f, 200f)
            if (onPerch) return hopDown(p) { leave(p) }
            return leave(p)
        }
        when (p.look.energy) {
            0 -> if (chance(0.3f)) return perform(p, Act.Curl)
            2 -> if (chance(0.3f)) return perform(p, listOf(Act.Zoomies, Act.Dance, Act.Zoomies, Act.Box).random())
        }
        if (!onPerch && chance(0.1f) && together(p)) return
        if (chance(0.42f)) return funThing(p, onPerch)
        if (p.species == Species.Cat) thinkCat(p, onPerch) else thinkDog(p, onPerch)
    }

    /** One of the bigger set pieces, nudged by the time of day and whether you're in class. */
    private fun funThing(p: Pet, onPerch: Boolean) {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val pool = arrayListOf(Act.Wave, Act.Dance, Act.Eat, Act.Read, Act.Phone, Act.Curl, Act.Sneeze, Act.Study)
        if (!onPerch) pool += Act.Box
        if (p.species == Species.Cat) pool += listOf(Act.Yarn, Act.Yarn, Act.Belly)
        else { pool += listOf(Act.Beg, Act.Shake, Act.Chew, Act.Dead, Act.Howl); if (!onPerch) pool += listOf(Act.Fetch, Act.Fetch) }
        if (world.inClass) pool += listOf(Act.Study, Act.Study, Act.Study, Act.Read, Act.Phone)
        if (hour in 12..13 || hour in 19..20) pool += listOf(Act.Eat, Act.Eat, Act.Eat)
        if (hour >= 23 || hour < 6) pool += listOf(Act.Curl, Act.Curl, Act.Curl, Act.Phone, Act.Phone)
        val act = pool.filter { it != p.lastFun }.random()
        p.lastFun = act
        perform(p, act)
    }

    /** The cat and the dog do something as a pair: dance, make friends, or nap side by side. */
    private fun together(p: Pet): Boolean {
        val o = world.pets.firstOrNull { it !== p && it.route == p.route } ?: return false
        if (o.held || !grounded(o) || o.perch != null || o.leaving || o.free) return false
        if (o.act == Act.Walk || o.act == Act.Run || o.act == Act.Zoomies || o.act == Act.Fetch) return false
        val gap = (w(p) + w(o)) * 0.36f
        val asleep = o.act == Act.Curl || o.act == Act.Sleep
        walkTo(p, if (p.x < o.x) o.x - gap else o.x + gap)
        if (!asleep) { o.then = null; start(o, Act.Idle, 1.9f) }
        p.then = {
            val near = o.route == p.route && !o.held && grounded(o) && o.perch == null && abs(o.x - p.x) < gap * 1.6f
            p.facing = if (o.x > p.x) 1f else -1f
            if (!near) start(p, Act.Idle, 1f)
            else {
                if (!asleep) { o.facing = -p.facing; o.then = null }
                when {
                    asleep -> { hearts(p, 1); start(p, Act.Curl, 9f) }
                    chance(0.45f) -> { start(p, Act.Dance, 3.6f); start(o, Act.Dance, 3.6f); bubble(p, "♪") }
                    chance(0.5f) -> { hearts(p, 2); hearts(o, 2); start(p, Act.Happy, 1.6f); start(o, Act.Happy, 1.6f) }
                    else -> { start(p, Act.Wave, 1.4f); start(o, Act.Wave, 1.6f); bubble(p, "bestie") }
                }
            }
        }
        return true
    }

    private fun leave(p: Pet) {
        val toLeft = p.x < world.width / 2
        walkTo(p, if (toLeft) -w(p) * 2 else world.width + w(p) * 2, run = chance(0.5f), free = true)
        p.leaving = true
        if (chance(0.5f)) bubble(p, listOf("brb", "bye!", "exploring~").random())
    }

    private fun hopDown(p: Pet, after: (() -> Unit)? = null) {
        val pr = p.perch ?: return think(p)
        val toRight = p.x > pr.rect.center.x
        val edge = if (toRight) pr.rect.right - 9f * d else pr.rect.left + 9f * d
        walkTo(p, edge)
        p.then = {
            p.facing = if (toRight) 1f else -1f
            leap(p, p.facing * rnd(70f, 130f) * d, -rnd(260f, 380f) * d)
            p.then = after
        }
    }

    private fun perchTargets(p: Pet, maxRise: Float): List<Perch> =
        world.perchesOn(p.route).filter {
            it != p.perch && it.rect.top < p.y - 20f * d && p.y - it.rect.top < maxRise &&
                abs(it.rect.center.x - p.x) < world.width * 0.85f
        }

    private fun jumpUp(p: Pet, maxRise: Float): Boolean {
        val options = perchTargets(p, maxRise)
        val pr = options.randomOrNull() ?: return false
        val tx = rnd(pr.rect.left + 14f * d, pr.rect.right - 14f * d)
        val edgeGrab = p.species == Species.Cat && chance(0.3f)
        start(p, Act.Crouch, rnd(0.35f, 0.7f))
        p.facing = if (tx >= p.x) 1f else -1f
        p.then = {
            if (edgeGrab) {
                val leftEdge = abs(p.x - pr.rect.left) < abs(p.x - pr.rect.right)
                val gx = { if (leftEdge) pr.rect.left + 12f * d else pr.rect.right - 12f * d }
                val grip = { if (world.usable(pr, p.route)) Offset(gx(), pr.rect.top + 2f * d) else null }
                p.hangAt = grip
                jumpAt(p, { grip()?.let { Offset(it.x, it.y + h(p) * 0.92f) } }, grab = true)
                // after hanging a moment, scramble up onto it
                p.then = { climb(p, pr) }
            } else {
                jumpAt(p, { if (world.usable(pr, p.route)) Offset(pr.rect.left + (tx - pr.rect.left), pr.rect.top) else null }, grab = false)
            }
        }
        return true
    }

    private fun climb(p: Pet, pr: Perch) {
        if (p.act != Act.Hang) return start(p, Act.Idle, 0.6f)
        p.topAnchored = false; p.hangAt = null; p.tilt = 0f
        if (!world.usable(pr, p.route)) return drop(p)
        p.perch = pr
        p.relX = (p.x - pr.rect.left).coerceIn(10f * d, pr.rect.width - 10f * d)
        p.y = pr.rect.top; p.squash = 0.7f
        pr.dip.floatValue = 3f * d; dipping += pr
        start(p, Act.Idle, 0.8f)
    }

    private fun hangFromClock(p: Pet): Boolean {
        val pts = world.hangPointsOn(p.route)
        if (pts.isEmpty()) return false
        val i = Random.nextInt(pts.size)
        val at = { world.hangPointsOn(p.route).getOrNull(i) }
        start(p, Act.Crouch, 0.5f)
        p.facing = if ((pts[i].x) >= p.x) 1f else -1f
        p.then = {
            p.hangAt = at
            jumpAt(p, { at()?.let { Offset(it.x, it.y + h(p) * 0.92f) } }, grab = true)
        }
        return true
    }

    private fun thinkCat(p: Pet, onPerch: Boolean) {
        val dog = world.pets.firstOrNull { it.species == Species.Dog && it.route == p.route && it.act == Act.Run && abs(it.x - p.x) < 140f * d }
        if (dog != null && !onPerch) {
            bubble(p, "!"); start(p, Act.Startle, 0.35f)
            p.then = { if (!jumpUp(p, world.height * 0.6f)) walkTo(p, if (dog.x < p.x) world.width - 20f * d else 20f * d, run = true) }
            return
        }
        val roll = Random.nextFloat() * 100f
        when {
            roll < 24 && hangFromClock(p) -> Unit
            roll < 34 && jumpUp(p, world.height * 0.55f) -> Unit
            roll < 40 && onPerch -> hopDown(p)
            roll < 50 -> walkTo(p, p.x + rnd(-1f, 1f) * world.width * 0.5f)
            roll < 55 -> walkTo(p, if (p.x < world.width / 2) world.width * 0.85f else world.width * 0.15f, run = true)
            roll < 64 -> {
                start(p, Act.Sit, rnd(3f, 6f))
                when {
                    chance(0.3f) -> p.then = { start(p, Act.Meow, 0.9f); bubble(p, listOf("meow", "mew", "nya", "mrrp").random()) }
                    chance(0.3f) -> p.then = { start(p, Act.Yawn, 1.4f) }
                }
            }
            roll < 71 -> start(p, Act.Groom, rnd(2f, 3.5f))
            roll < 79 -> {
                start(p, Act.Loaf, rnd(2.5f, 4f))
                if (chance(0.55f)) p.then = { start(p, Act.Sleep, rnd(7f, 14f)); p.then = { start(p, Act.Stretch, 1.2f); p.then = { start(p, Act.Yawn, 1.2f) } } }
            }
            roll < 84 -> start(p, Act.Knead, rnd(2f, 3f))
            roll < 88 -> start(p, Act.Stretch, 1.2f)
            roll < 94 -> { // pounce on nothing in particular
                start(p, Act.Crouch, rnd(0.6f, 1.1f))
                p.then = { leap(p, p.facing * rnd(150f, 240f) * d, -rnd(380f, 520f) * d) }
            }
            else -> start(p, Act.Idle, rnd(1.5f, 3.5f))
        }
    }

    private fun thinkDog(p: Pet, onPerch: Boolean) {
        val cat = world.pets.firstOrNull { it.species == Species.Cat && it.route == p.route && !it.held }
        val roll = Random.nextFloat() * 100f
        when {
            cat != null && roll < 9 && !onPerch -> { // chase the cat!
                bubble(p, "!")
                walkTo(p, cat.x, run = true)
                p.then = { start(p, Act.Bark, 2f); p.beats = 2; p.then = { start(p, Act.Wag, 1.5f) } }
            }
            roll < 15 && jumpUp(p, world.height * 0.28f) -> Unit
            roll < 26 && onPerch -> hopDown(p)
            roll < 38 -> walkTo(p, p.x + rnd(-1f, 1f) * world.width * 0.5f)
            roll < 45 && !onPerch -> walkTo(p, p.x + rnd(-1f, 1f) * world.width * 0.3f, sniff = true).also { p.then = { if (chance(0.5f)) start(p, Act.Dig, rnd(1.5f, 2.5f)) else think(p) } }
            roll < 50 -> { start(p, Act.Bow, 0.9f); p.then = { start(p, Act.Zoomies, 99f); p.beats = Random.nextInt(2, 5); walkTo(p, if (p.x < world.width / 2) world.width * 0.9f else world.width * 0.1f, run = true); p.act = Act.Zoomies } }
            roll < 58 -> start(p, Act.Sit, rnd(3f, 6f))
            roll < 63 -> { start(p, Act.Bark, 1.8f); p.beats = Random.nextInt(1, 3) }
            roll < 68 -> start(p, Act.Scratch, rnd(1.2f, 2.2f))
            roll < 76 -> {
                start(p, Act.Lie, rnd(2.5f, 4f))
                if (chance(0.6f)) p.then = { start(p, Act.Sleep, rnd(7f, 13f)); p.then = { start(p, Act.Wag, 1.2f) } }
            }
            roll < 81 -> { start(p, Act.Belly, rnd(2f, 3.2f)); hearts(p, 2) }
            roll < 86 && !onPerch -> start(p, Act.Dig, rnd(1.5f, 2.5f))
            roll < 90 -> start(p, Act.Spin, rnd(1.2f, 2f))
            roll < 95 -> start(p, Act.Wag, rnd(1.5f, 3f))
            else -> start(p, Act.Idle, rnd(1.5f, 3f))
        }
    }

    /* ── which picture to show ── */

    private fun frameFor(p: Pet): String {
        val a = p.anim
        val blink = p.blinkT < 0f
        fun cyc(names: List<String>, step: Float) = names[(a / step).toInt() % names.size]
        when (p.act) {
            Act.Wave -> return cyc(listOf("wave0", "wave1"), 0.2f)
            Act.Dance -> return cyc(listOf("dance0", "dance1", "dance2", "dance3"), 0.19f)
            Act.Box -> {
                val left = p.dur - p.t
                return when {
                    p.t < 0.6f || left < 0.25f -> "box0"
                    p.t < 1.2f || left < 0.5f -> "box1"
                    a % 2.2f > 1.75f -> "box1"
                    else -> "box2"
                }
            }
            Act.Eat -> return cyc(listOf("eat0", "eat1"), 0.18f)
            Act.Study -> return if (a % 3.4f > 2.7f) "study0" else cyc(listOf("study0", "study1"), 0.13f)
            Act.Read -> return cyc(listOf("read0", "read1"), 1.1f)
            Act.Phone -> return cyc(listOf("phone0", "phone0", "phone1"), 0.7f)
            Act.Curl -> return cyc(listOf("curl0", "curl1"), 1.1f)
            Act.Sneeze -> return if (p.t < 0.55f) "sneeze0" else "sneeze1"
            Act.Yarn -> return cyc(listOf("yarn0", "yarn1"), 0.24f)
            Act.Beg -> return cyc(listOf("beg0", "beg1"), 0.2f)
            Act.Howl -> return if (p.t < 0.5f || p.dur - p.t < 0.3f) "howl0" else "howl1"
            Act.Shake -> return cyc(listOf("shake0", "shake1"), 0.06f)
            Act.Chew -> return cyc(listOf("chew0", "chew1"), 0.26f)
            Act.Dead -> return "dead0"
            Act.Fetch -> return cyc(listOf("fetch0", "fetch1"), 0.085f)
            else -> Unit
        }
        return if (p.species == Species.Cat) when (p.act) {
            Act.Idle -> if (blink) "idle_blink" else if (a % 6f > 4.8f) "idle_up" else cyc(listOf("idle0", "idle1", "idle2", "idle1"), 0.38f)
            Act.Walk, Act.Sniff -> cyc(listOf("walk0", "walk1", "walk2", "walk3"), 0.13f)
            Act.Run, Act.Zoomies -> cyc(listOf("run0", "run1"), 0.085f)
            Act.Sit, Act.Away, Act.Bark, Act.Scratch, Act.Wag, Act.Bow -> if (blink) "sit_blink" else if (a % 5f > 4f) "sit_up" else cyc(listOf("sit0", "sit1"), 1.2f)
            Act.Happy -> cyc(listOf("sit_happy", "idle_happy"), 0.7f)
            Act.Meow -> "meow"
            Act.Yawn -> if (a < 0.9f) "yawn" else "sit_blink"
            Act.Groom -> cyc(listOf("groom0", "groom1"), 0.28f)
            Act.Loaf, Act.Lie -> if (blink) "loaf0" else "loaf_awake"
            Act.Sleep -> cyc(listOf("loaf0", "loaf1"), 1.0f)
            Act.Belly -> cyc(listOf("belly0", "belly1"), 0.35f)
            Act.Knead -> cyc(listOf("knead0", "knead1"), 0.22f)
            Act.Stretch -> "stretch"
            Act.Crouch, Act.Dig -> cyc(listOf("crouch0", "crouch1"), 0.1f)
            Act.Startle -> "crouch0"
            Act.Spin -> cyc(listOf("run0", "run1"), 0.085f)
            Act.Air -> if (p.vy < 0f) "jump" else "fall"
            Act.Hang -> if (a % 4f > 3.2f) "hang_happy" else cyc(listOf("hang0", "hang1"), 0.45f)
            Act.Held -> cyc(listOf("held0", "held1"), 0.18f)
            else -> "idle0"
        } else when (p.act) {
            Act.Idle -> if (blink) "idle_blink" else if (a % 5f > 3.6f) "idle_tongue" else cyc(listOf("idle0", "idle1"), 0.35f)
            Act.Wag, Act.Happy -> cyc(listOf("wag0", "wag1"), 0.1f)
            Act.Walk -> cyc(listOf("walk0", "walk1", "walk2", "walk3"), 0.13f)
            Act.Run, Act.Zoomies, Act.Spin -> cyc(listOf("run0", "run1"), 0.08f)
            Act.Sniff -> cyc(listOf("sniff0", "sniff1"), 0.25f)
            Act.Sit, Act.Away, Act.Meow, Act.Yawn, Act.Groom, Act.Knead, Act.Stretch ->
                if (blink) "sit_blink" else if (a % 4f > 2.6f) "sit_tongue" else cyc(listOf("sit0", "sit1"), 0.5f)
            Act.Bark -> if (p.beatT > 0.45f) "bark0" else "sit0"
            Act.Scratch -> cyc(listOf("scratch0", "scratch1"), 0.08f)
            Act.Lie, Act.Loaf -> if (blink) "lie0" else "lie_awake"
            Act.Sleep -> cyc(listOf("lie0", "lie1"), 1.0f)
            Act.Belly -> cyc(listOf("belly0", "belly1"), 0.25f)
            Act.Dig -> cyc(listOf("dig0", "dig1"), 0.12f)
            Act.Bow -> cyc(listOf("bow0", "bow1"), 0.14f)
            Act.Crouch, Act.Startle -> cyc(listOf("bow0", "bow1"), 0.1f)
            Act.Air, Act.Hang -> "jump"
            Act.Held -> cyc(listOf("held0", "held1"), 0.2f)
            else -> "idle0"
        }
    }

    /* ── effects ── */

    private fun bubble(p: Pet, text: String) {
        world.fx.removeAll { it.kind == Fx.Kind.Bubble && it.follow === p }
        world.fx += Fx(Fx.Kind.Bubble, p.x, p.y, text, life = 1.6f, route = p.route).also { it.follow = p }
    }

    private fun hearts(p: Pet, n: Int) = repeat(n) {
        world.fx += Fx(Fx.Kind.Heart, p.x + rnd(-10f, 10f) * d, p.y - h(p) * 0.8f, vx = rnd(-20f, 20f) * d, vy = -rnd(40f, 70f) * d, life = 1.2f + it * 0.15f, route = p.route)
    }

    private fun zed(p: Pet) {
        world.fx += Fx(Fx.Kind.Zed, p.x + p.facing * 8f * d, p.y - h(p) * 0.6f, vx = p.facing * 10f * d, vy = -22f * d, life = 2f, route = p.route)
    }

    private fun dirt(p: Pet) {
        world.fx += Fx(Fx.Kind.Dirt, p.x + p.facing * 10f * d, p.y - 2f * d, vx = -p.facing * rnd(40f, 120f) * d, vy = -rnd(120f, 240f) * d, life = 0.7f, route = p.route)
    }

    private fun note(p: Pet) {
        world.fx += Fx(Fx.Kind.Note, p.x + rnd(-14f, 14f) * d, p.y - h(p) * 0.95f, vx = rnd(-16f, 16f) * d, vy = -rnd(28f, 46f) * d, life = 1.1f, route = p.route).also { it.color = NOTES.random() }
    }

    private fun crumb(p: Pet) {
        world.fx += Fx(Fx.Kind.Dirt, p.x + p.facing * 11f * d, p.y - 6f * d, vx = rnd(-50f, 70f) * d, vy = -rnd(70f, 140f) * d, life = 0.5f, route = p.route).also { it.color = Color(0xFFE0A94E) }
    }

    private fun drop(p: Pet, dir: Float) {
        world.fx += Fx(Fx.Kind.Dirt, p.x + dir * 10f * d, p.y - h(p) * rnd(0.3f, 0.7f), vx = dir * rnd(60f, 150f) * d, vy = -rnd(60f, 180f) * d, life = 0.55f, route = p.route).also { it.color = Color(0xFFBDE9F4) }
    }

    private fun stepFx(dt: Float) {
        val it = world.fx.iterator()
        val dead = ArrayList<Fx>()
        while (it.hasNext()) {
            val f = it.next()
            f.age += dt
            if (f.age >= f.life) { dead += f; continue }
            when (f.kind) {
                Fx.Kind.Dirt -> {
                    f.vy += g * 0.5f * dt; f.x += f.vx * dt; f.y += f.vy * dt
                    val ground = world.floor() - 2f * d
                    if (f.y > ground) { f.y = ground; f.vy = 0f; f.vx = 0f }
                }
                Fx.Kind.Bubble -> f.follow?.let { f.x = it.x; f.y = if (it.topAnchored) it.y else it.y - h(it) }
                else -> { f.x += f.vx * dt; f.y += f.vy * dt }
            }
        }
        if (dead.isNotEmpty()) world.fx.removeAll(dead)
    }
}

/* ═══════════════════════════════ UI layer ═══════════════════════════════ */

/**
 * Draws the pets (and their hearts / z's / bubbles) over the app and handles touch:
 * tap to pet, drag to carry, release to drop or throw. [settings] says which pets are
 * out and how they look. [active] pauses everything while a sheet / web page covers the app.
 */
@Composable
fun PetLayer(world: PetWorld, settings: com.student.amizoneplus.data.Settings, active: Boolean) {
    val choice = settings.pets
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
    val statusTop = with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() }
    val engine = remember { PetEngine(world, haptics) }
    world.engine = engine
    var tick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(choice) {
        val want = when (choice) { "cat" -> listOf(Species.Cat); "dog" -> listOf(Species.Dog); "both" -> listOf(Species.Cat, Species.Dog); else -> emptyList() }
        world.pets.removeAll { it.species !in want }
        want.filter { s -> world.pets.none { it.species == s } }.forEach { world.pets += Pet(it, world.route) }
        world.fx.clear()
    }
    LaunchedEffect(choice, settings.cat, settings.dog) {
        world.pets.forEach { it.look = if (it.species == Species.Cat) settings.cat else settings.dog }
    }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                engine.step(dt)
                tick = now
            }
        }
    }
    if (!active || world.pets.isEmpty()) return

    BoxWithConstraints(Modifier.fillMaxSize()) {
        world.width = constraints.maxWidth.toFloat()
        world.height = constraints.maxHeight.toFloat()
        world.statusTop = statusTop
        world.density = density.density * world.zoom
        val measurer = rememberTextMeasurer()

        val route = world.route
        world.pets.forEach { pet -> key(pet) { if (pet.route == route || pet.held) PetSprite(pet, engine) } }

        // hearts, z's, dirt, bubbles (no touch handling, so taps pass through)
        Canvas(Modifier.fillMaxSize()) {
            if (tick < 0L) return@Canvas
            val px = 1.4f * world.density
            world.fx.forEach { f ->
                if (f.route != route) return@forEach
                val k = 1f - f.age / f.life
                when (f.kind) {
                    Fx.Kind.Heart -> pixelArt(HEART, f.x, f.y, px, Color(0xFFF7A8B8).copy(alpha = k))
                    Fx.Kind.Zed -> pixelArt(ZED, f.x, f.y, px, (if (com.student.amizoneplus.ui.theme.P.cur.dark) Color(0xFFDCD6EA) else Color(0xFF8C84B4)).copy(alpha = k))
                    Fx.Kind.Note -> pixelArt(NOTE, f.x, f.y, px, f.color.copy(alpha = k))
                    Fx.Kind.Dirt -> drawRect(f.color.copy(alpha = k), Offset(f.x, f.y), Size(px * 1.4f, px * 1.4f))
                    Fx.Kind.Spark -> drawRect(Color.White.copy(alpha = k), Offset(f.x, f.y), Size(px, px))
                    Fx.Kind.Bubble -> {
                        val a = (min(1f, f.age * 8f) * min(1f, (f.life - f.age) * 4f)).coerceIn(0f, 1f)
                        val layout = measurer.measure(f.text, TextStyle(fontFamily = Sans, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, fontSize = 11.sp, color = if (com.student.amizoneplus.ui.theme.P.cur.dark) Color(0xFF2B2433) else Color.White))
                        val w = layout.size.width + 14f * density.density
                        val h = layout.size.height + 8f * density.density
                        val left = (f.x - w / 2).coerceIn(4f, size.width - w - 4f)
                        val top = f.y - h - 8f * density.density
                        // (White would vanish on light mode's pages.)
                        val balloon = if (com.student.amizoneplus.ui.theme.P.cur.dark) Color.White else Color(0xFF2B2433)
                        drawPath(com.student.amizoneplus.ui.kit.squirclePillPath(androidx.compose.ui.geometry.Rect(left, top, left + w, top + h)), balloon.copy(alpha = a))
                        drawRect(balloon.copy(alpha = a), Offset(f.x - 3f * density.density, top + h - 1f), Size(6f * density.density, 4f * density.density))
                        drawText(layout, topLeft = Offset(left + 7f * density.density, top + 4f * density.density), alpha = a)
                    }
                }
            }
        }
    }
}

private val HEART = listOf(".KK.KK.", "KKKKKKK", "KKKKKKK", ".KKKKK.", "..KKK..", "...K...")
private val NOTE = listOf("..KKK", "..K.K", "..K.K", "KKKKK", "KK.KK")
private val NOTES = listOf(Color(0xFFF06A55), Color(0xFFF7C54A), Color(0xFFBDE9F4), Color(0xFF8C90F7), Color(0xFF8FDCAA))
private val ZED = listOf("KKKK", "..K.", ".K..", "KKKK")

private fun DrawScope.pixelArt(rows: List<String>, cx: Float, cy: Float, px: Float, color: Color) {
    val w = rows[0].length * px
    rows.forEachIndexed { y, line ->
        line.forEachIndexed { x, c -> if (c != '.') drawRect(color, Offset(cx - w / 2 + x * px, cy + y * px), Size(px + 0.5f, px + 0.5f)) }
    }
}

@Composable
private fun PetSprite(pet: Pet, engine: PetEngine) {
    val density = LocalDensity.current
    val px = engine.px(pet)
    val wPx = PetSprites.W * px
    val hPx = PetSprites.H * px
    Box(
        Modifier
            .offset {
                val flip = pet.facing < 0f
                val col = if (pet.topAnchored) PetSprites.GRIP_X else PetSprites.FOOT_X
                val anchorCol = if (flip) PetSprites.W - 1 - col else col
                val left = pet.x - (anchorCol + 0.5f) * px
                val top = if (pet.topAnchored) pet.y else pet.y - hPx
                pet.boxLeft = left; pet.boxTop = top
                IntOffset(left.roundToInt(), top.roundToInt())
            }
            .size(with(density) { wPx.toDp() }, with(density) { hPx.toDp() })
            .pointerInput(pet) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val t0 = down.uptimeMillis
                    val start = down.position + Offset(pet.boxLeft, pet.boxTop)
                    val vt = VelocityTracker()
                    vt.addPosition(down.uptimeMillis, start)
                    var dragging = false
                    var lastUp = t0
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        val abs = ch.position + Offset(pet.boxLeft, pet.boxTop)
                        lastUp = ch.uptimeMillis
                        if (!ch.pressed) break
                        vt.addPosition(ch.uptimeMillis, abs)
                        if (!dragging && (abs - start).getDistance() > viewConfiguration.touchSlop) {
                            dragging = true
                            engine.grab(pet)
                        }
                        if (dragging) { ch.consume(); engine.carry(pet, abs) }
                    }
                    if (dragging) {
                        val v = vt.calculateVelocity()
                        engine.release(pet, v.x, v.y)
                    } else if (lastUp - t0 < 500) engine.tap(pet)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val a = petArt(pet.species, pet.frame, pet.look)
            val flip = pet.facing < 0f
            val col = if (pet.topAnchored) PetSprites.GRIP_X else PetSprites.FOOT_X
            val anchorCol = if (flip) PetSprites.W - 1 - col else col
            val pivot = Offset((anchorCol + 0.5f) * px, if (pet.topAnchored) 0f else hPx)
            val sq = pet.squash
            withTransform({
                rotate(pet.tilt, pivot)
                scale(1f + 0.12f * sq, 1f - 0.16f * sq, pivot)
            }) {
                drawPetArt(a, px, flip)
            }
        }
    }
}
