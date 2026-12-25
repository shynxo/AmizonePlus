package com.student.amizoneplus.ui.pets

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.student.amizoneplus.data.PetLook
import kotlin.math.round

/*
 * How pets are dressed: coats, marking and eye colours, and the accessories that sit on the head
 * and neck of each frame. The drawings themselves are in PetArtData.kt, made by tools/pets.
 * Everything is baked into a frame's cached pixels, so a dressed-up pet costs nothing extra to draw.
 */

/**
 * A coat: palette letters to repaint. [eye] is the coat's own eye colour, [breed] a dog's build and
 * [marks] the letters your own marking colour goes on (a tabby's stripes, a Siamese's points…).
 */
class Coat(val name: String, val swatch: Color, val eye: Int, val paint: Map<Char, Int>, val breed: Kind = Kind.Beagle, val marks: String = "O")

private fun c(v: Long) = v.toInt()

val CAT_COATS = listOf(
    Coat("Calico", Color(0xFFFFFFFF), c(0xFF2B2433), emptyMap()),
    Coat("Ginger", Color(0xFFF4B26A), c(0xFF2F6B3C), mapOf('W' to c(0xFFF6BC79), 'G' to c(0xFFDD9A4C), 'O' to c(0xFFF6BC79), 'I' to c(0xFFD9853A), 'K' to c(0xFF3F2716)), marks = "Ii"),
    Coat("Void", Color(0xFF3B3647), c(0xFFF7C54A), mapOf('W' to c(0xFF454052), 'G' to c(0xFF332F3E), 'O' to c(0xFF544D66), 'K' to c(0xFF14111A))),
    Coat("Smoke", Color(0xFFB9BECB), c(0xFF3E7EC4), mapOf('W' to c(0xFFBCC1CE), 'G' to c(0xFF9AA0B0), 'O' to c(0xFFBCC1CE), 'I' to c(0xFF7C8394), 'K' to c(0xFF2A2C36)), marks = "Ii"),
    Coat("Siamese", Color(0xFFF3E6D3), c(0xFF2E7FD0), mapOf('W' to c(0xFFF5E9D7), 'G' to c(0xFFDCC8AE), 'O' to c(0xFFF5E9D7), 'J' to c(0xFF8A6248), 'K' to c(0xFF3A2A21)), marks = "Jj"),
    Coat("Mint", Color(0xFFBFE8D2), c(0xFF1F3A2D), mapOf('W' to c(0xFFC4EBD6), 'G' to c(0xFF9CCFB5), 'O' to c(0xFF5FAE86), 'K' to c(0xFF1F3A2D))),
    Coat("Grape", Color(0xFFC9B8FA), c(0xFF2A2148), mapOf('W' to c(0xFFCDBDFB), 'G' to c(0xFFA998E6), 'O' to c(0xFF7F6BD1), 'K' to c(0xFF2A2148))),
    Coat("Bubblegum", Color(0xFFFFC9DC), c(0xFF4A2233), mapOf('W' to c(0xFFFFCDDF), 'G' to c(0xFFF2A5C0), 'O' to c(0xFFF07C9E), 'K' to c(0xFF4A2233))),
)

/** Saved by position, so new ones go at the end ([coatOrder] is how they're listed). */
val DOG_COATS = listOf(
    Coat("Beagle", Color(0xFFE6B27E), c(0xFF2B2433), emptyMap()),
    Coat("Golden", Color(0xFFF3CF8A), c(0xFF3F2716), mapOf('T' to c(0xFFF5D292), 'B' to c(0xFFE0A94E), 'W' to c(0xFFFFF6E2), 'G' to c(0xFFD9A857), 'K' to c(0xFF46301A)), Kind.Golden),
    Coat("Husky", Color(0xFF9AA3B5), c(0xFF2E8FE0), mapOf('T' to c(0xFFA3ACBE), 'B' to c(0xFF5E6779), 'W' to c(0xFFFFFFFF), 'G' to c(0xFF7E879A), 'K' to c(0xFF242733)), Kind.Husky),
    Coat("Poodle", Color(0xFF9A6542), c(0xFF2B1A10), mapOf('T' to c(0xFFA56D48), 'B' to c(0xFF6B4226), 'W' to c(0xFFE9CFB4), 'G' to c(0xFF7E5032), 'K' to c(0xFF2B1A10)), Kind.Poodle),
    Coat("Panda", Color(0xFFF4F1EC), c(0xFF2B2433), mapOf('T' to c(0xFFF4F1EC), 'B' to c(0xFF3A3544), 'W' to c(0xFFFFFFFF), 'G' to c(0xFFD5D0C8))),
    Coat("Midnight", Color(0xFF4A4658), c(0xFFF7C54A), mapOf('T' to c(0xFF565168), 'B' to c(0xFF37334A), 'W' to c(0xFFBDB6CD), 'G' to c(0xFF423E50), 'K' to c(0xFF14111A)), Kind.Husky),
    Coat("Mint", Color(0xFFBFE8D2), c(0xFF1F3A2D), mapOf('T' to c(0xFFBFE8D2), 'B' to c(0xFF5FAE86), 'W' to c(0xFFF2FFF8), 'G' to c(0xFF93C9AC), 'K' to c(0xFF1F3A2D)), Kind.Poodle),
    Coat("Bubblegum", Color(0xFFFFC9DC), c(0xFF4A2233), mapOf('T' to c(0xFFFFC9DC), 'B' to c(0xFFF07C9E), 'W' to c(0xFFFFF3F7), 'G' to c(0xFFF2A5C0), 'K' to c(0xFF4A2233)), Kind.Pomeranian),
    Coat("Pug", Color(0xFFEFD3A2), c(0xFF2B2433), mapOf('T' to c(0xFFEFD3A2), 'B' to c(0xFF5B4E58), 'W' to c(0xFFFBEBCB), 'G' to c(0xFFCFAD78)), Kind.Pug),
    Coat("Schnauzer", Color(0xFF7C8394), c(0xFF20222B), mapOf('T' to c(0xFF7C8394), 'B' to c(0xFF565B69), 'W' to c(0xFFE9EBF0), 'G' to c(0xFF6A7080), 'K' to c(0xFF20222B)), Kind.Schnauzer),
    Coat("Corgi", Color(0xFFF2A65A), c(0xFF3F2716), mapOf('T' to c(0xFFF2A65A), 'B' to c(0xFFDB8437), 'W' to c(0xFFFFFFFF), 'G' to c(0xFFDB8437), 'K' to c(0xFF3F2716)), Kind.Corgi),
    Coat("Pomeranian", Color(0xFFFFF4E2), c(0xFF2B2433), mapOf('T' to c(0xFFFFF4E2), 'B' to c(0xFFF0D2A0), 'W' to c(0xFFFFFFFF), 'G' to c(0xFFE5CDA6), 'K' to c(0xFF4A3524)), Kind.Pomeranian),
)

fun coatsFor(s: Species) = if (s == Species.Cat) CAT_COATS else DOG_COATS
/** The order coats are offered in: for dogs, real breeds before the made-up colours. */
fun coatOrder(s: Species) = coatsFor(s).indices.sortedBy { s == Species.Dog && DOG_COATS[it].name != DOG_COATS[it].breed.name }

val MARK_COLORS = listOf(0xFFF4B26A, 0xFFA8693F, 0xFF3A3544, 0xFF7C8394, 0xFFF06A55, 0xFF6F73F4, 0xFF5FAE86, 0xFFF07C9E, 0xFFFFFFFF).map { Color(it) }
val EYE_COLORS = listOf(0xFF2B2433, 0xFF2E8FE0, 0xFF2F9A5A, 0xFFE09A1E, 0xFF8A5BE0, 0xFFE0609A, 0xFFE2483D).map { Color(it) }
/** Accessory colours: the app's own accents. */
val ACCENT_COLORS = listOf(0xFFF06A55, 0xFFF7C54A, 0xFF6F73F4, 0xFFBDE9F4, 0xFF8FDCAA, 0xFFF07C9E, 0xFFF4F3EF).map { Color(it) }

val HATS = listOf("none" to "None", "party" to "Party", "crown" to "Crown", "grad" to "Topper", "beanie" to "Beanie", "phones" to "Headphones", "flower" to "Flower", "halo" to "Halo")
val FACES = listOf("none" to "None", "shades" to "Shades", "specs" to "Nerd specs")
val NECKS = listOf("none" to "None", "bow" to "Bow tie", "scarf" to "Scarf")

/* ─────────────── frames ─────────────── */

/** Where the head and neck are in a frame. [turn]: how far the face looks to the right; no neck (-1) means nothing shows there. */
private class Spot(val at: Int, val hx: Int, val hy: Int, val side: Boolean, val turn: Int, val nx: Int, val ny: Int)

/** One animal's frames, unpacked the first time it's drawn. */
private class Frames(packed: String) {
    val cells: ByteArray = java.util.zip.InflaterInputStream(java.util.Base64.getDecoder().decode(packed).inputStream()).use { it.readBytes() }
    val spots = HashMap<String, Spot>()
    init {
        var i = 0
        while (i < cells.size) {
            val nl = (i until cells.size).first { cells[it] == NEWLINE }
            val f = String(cells, i, nl - i, Charsets.US_ASCII).split(' ')
            fun n(k: Int) = f[k].toInt()
            spots[f[0]] = Spot(nl + 1, n(1), n(2), n(3) == 1, n(4), n(5), n(6))
            i = nl + 1 + (PetSprites.W + 1) * PetSprites.H
        }
    }
    companion object { const val NEWLINE = '\n'.code.toByte() }
}

private val kinds = HashMap<Kind, Frames>()
private fun frames(k: Kind) = kinds.getOrPut(k) { Frames(k.packed) }

private fun coatOf(species: Species, look: PetLook) = coatsFor(species).let { it[look.coat.coerceIn(it.indices)] }
private fun kindOf(species: Species, look: PetLook) = if (species == Species.Cat) Kind.Cat else coatOf(species, look).breed

private fun Color.toArgbInt(): Int = (0xFF shl 24) or ((red * 255).toInt() shl 16) or ((green * 255).toInt() shl 8) or (blue * 255).toInt()
/** Towards white ([k] > 0) or black ([k] < 0). */
private fun mix(c: Int, k: Float): Int {
    fun ch(sh: Int): Int { val v = c shr sh and 255; return (if (k > 0) v + (255 - v) * k else v * (1 + k)).toInt() shl sh }
    return (0xFF shl 24) or ch(16) or ch(8) or ch(0)
}

private fun paletteFor(species: Species, look: PetLook): Map<Char, Int> {
    val cat = species == Species.Cat
    val coat = coatOf(species, look)
    val pal = HashMap(PetSprites.PROPS)
    pal.putAll(if (cat) PetSprites.CAT_PALETTE else PetSprites.DOG_PALETTE)
    pal.putAll(coat.paint)
    pal['E'] = if (look.eyes in EYE_COLORS.indices) EYE_COLORS[look.eyes].toArgbInt() else coat.eye
    val mine = if (look.marks in MARK_COLORS.indices) MARK_COLORS[look.marks].toArgbInt() else null
    if (cat) {
        // Stripes and points only show on coats that have them.
        val o = pal.getValue('O'); val w = pal.getValue('W')
        pal['i'] = pal['I'] ?: o; pal['j'] = pal['J'] ?: o
        pal.putIfAbsent('I', w); pal.putIfAbsent('J', w)
        if (mine != null) coat.marks.forEach { pal[it] = mine }
        if (mine != null && coat.marks == "O") { pal['i'] = mine; pal['j'] = mine }
        pal['Q'] = mix(pal.getValue('O'), -0.15f)
    } else {
        if (mine != null) pal['B'] = mine
        // The collar takes the accessory colour once you've picked one.
        if (look.accent != 0) pal['R'] = ACCENT_COLORS[look.accent.coerceIn(ACCENT_COLORS.indices)].toArgbInt()
        pal['C'] = mix(pal.getValue('B'), -0.15f); pal['V'] = mix(pal.getValue('W'), -0.12f); pal['U'] = mix(pal.getValue('R'), -0.15f)
    }
    return pal
}

private fun accessorise(species: Species, kind: Kind, s: Spot, look: PetLook, out: (Int, Int, Int) -> Unit) {
    val cat = species == Species.Cat
    val accent = ACCENT_COLORS[look.accent.coerceIn(ACCENT_COLORS.indices)].toArgbInt()
    val pal = HashMap(Outfits.PALETTE).apply { put('a', accent); put('q', mix(accent, 0.45f)); put('d', mix(accent, -0.22f)) }
    fun put(p: Piece?, x: Int, y: Int) = p?.rows?.forEachIndexed { r, line -> line.forEachIndexed { i, ch -> pal[ch]?.let { out(x + p.dx + i, y + p.dy + r, it) } } }
    if (s.nx >= 0) put(Outfits.NECKS[look.neck], s.nx, s.ny)
    if (!s.side) put(Outfits.FACES[look.face], s.hx + s.turn, s.hy - (if (cat) 0 else 1))
    if (look.hat == "phones") { if (!s.side) put(if (cat) Outfits.CAT_PHONES else Outfits.DOG_PHONES, s.hx, s.hy) }
    else put(Outfits.HATS[look.hat], s.hx + s.turn / 2, s.hy - (if (s.side) 0 else kind.hat))
}

/** A frame's pixels, as runs of one colour: [lens] cells to the right from (x, y). Hats reach above row 0. */
class Art(val xs: IntArray, val ys: IntArray, val lens: IntArray, val colors: IntArray)

private const val ABOVE = 22 // rows kept clear over the frame for hats

private val artCache = object : LinkedHashMap<String, Art>(64, 0.75f, true) {
    override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Art>?) = size > 300
}

fun petArt(species: Species, frame: String, look: PetLook): Art = synchronized(artCache) { // notifications draw off the main thread
    val key = "$species:$frame:${look.coat}:${look.marks}:${look.eyes}:${look.hat}:${look.face}:${look.neck}:${look.accent}"
    artCache.getOrPut(key) {
        val kind = kindOf(species, look)
        val f = frames(kind)
        val s = f.spots[frame] ?: f.spots.getValue("idle0")
        val pal = paletteFor(species, look)
        val w = PetSprites.W; val h = PetSprites.H
        val grid = IntArray(w * (h + ABOVE))
        for (y in 0 until h) for (x in 0 until w) {
            val ch = f.cells[s.at + y * (w + 1) + x].toInt().toChar()
            if (ch != '.') grid[(y + ABOVE) * w + x] = pal[ch] ?: 0xFFFF00FF.toInt()
        }
        accessorise(species, kind, s, look) { x, y, c -> if (x in 0 until w && y in -ABOVE until h) grid[(y + ABOVE) * w + x] = c }
        val xs = ArrayList<Int>(); val ys = ArrayList<Int>(); val ls = ArrayList<Int>(); val cs = ArrayList<Int>()
        for (y in 0 until h + ABOVE) {
            var x = 0
            while (x < w) {
                val c = grid[y * w + x]; val from = x
                while (x < w && grid[y * w + x] == c) x++
                if (c != 0) { xs += from; ys += y - ABOVE; ls += x - from; cs += c }
            }
        }
        Art(xs.toIntArray(), ys.toIntArray(), ls.toIntArray(), cs.toIntArray())
    }
}

/** Draws a frame with its top-left at [at]. Edges land on whole screen pixels, so the art stays crisp. */
fun DrawScope.drawPetArt(a: Art, px: Float, flip: Boolean = false, at: Offset = Offset.Zero) {
    for (i in a.xs.indices) {
        val x = if (flip) PetSprites.W - a.xs[i] - a.lens[i] else a.xs[i]
        cell(at.x, at.y, px, x, a.ys[i], a.lens[i], a.colors[i])
    }
}

private fun DrawScope.cell(ox: Float, oy: Float, px: Float, x: Int, y: Int, len: Int, c: Int) {
    // Rounded from the frame's corner, so a moving pet's pixels keep their sizes.
    val l = round(x * px); val t = round(y * px)
    drawRect(Color(c), Offset(round(ox) + l, round(oy) + t), Size(round((x + len) * px) - l, round((y + 1) * px) - t))
}

/** A still (or gently blinking) portrait: the pet's head, filling the space. */
@Composable
fun PetFace(species: Species, look: PetLook, modifier: Modifier = Modifier) {
    var blink by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) { kotlinx.coroutines.delay(2200L + (0..2200).random()); blink = 1; kotlinx.coroutines.delay(140); blink = 0 }
    }
    Canvas(modifier) {
        val name = if (blink == 1) "sit_blink" else "sit0"
        val a = petArt(species, name, look)
        val s = synchronized(artCache) { frames(kindOf(species, look)).spots.getValue(name) }
        // From the top of the ears or hat down to the collar, or to the end of a scarf.
        val top = a.ys.min() - 1
        val chin = s.hy + 9
        val bottom = s.hy + (if (look.neck == "none") 12 else 18)
        val half = if (look.hat == "phones") 15 else 13
        val px = minOf(size.width / (2 * half + 1), size.height / (bottom - top))
        val ox = size.width / 2 - (s.hx + 0.5f) * px
        val oy = (size.height - (bottom - top) * px) / 2 - top * px
        for (i in a.xs.indices) {
            val y = a.ys[i]
            if (y >= bottom) continue
            if (y > s.hy + 3) { // the tip of a tail, on its own beside the face
                var j = i
                while (j + 1 < a.xs.size && a.ys[j + 1] == y && a.xs[j + 1] == a.xs[j] + a.lens[j]) j++
                if (a.xs[j] + a.lens[j] < s.hx - 9) continue
            }
            // Below the chin only the chest, not the tail lying beside it.
            val reach = if (y > chin) (if (look.neck == "none") 6 else 9) else half + 2
            val from = maxOf(a.xs[i], s.hx - reach); val to = minOf(a.xs[i] + a.lens[i], s.hx + reach + 1)
            if (to > from) cell(ox, oy, px, from, y, to - from, a.colors[i])
        }
    }
}
