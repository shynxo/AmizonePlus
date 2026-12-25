package com.student.amizoneplus.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.student.amizoneplus.data.PetLook
import com.student.amizoneplus.data.Settings
import com.student.amizoneplus.ui.kit.Caps
import com.student.amizoneplus.ui.kit.CircleButton
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.Segmented
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.kit.squirclePillPath
import com.student.amizoneplus.ui.pets.ACCENT_COLORS
import com.student.amizoneplus.ui.pets.EYE_COLORS
import com.student.amizoneplus.ui.pets.FACES
import com.student.amizoneplus.ui.pets.HATS
import com.student.amizoneplus.ui.pets.MARK_COLORS
import com.student.amizoneplus.ui.pets.NECKS
import com.student.amizoneplus.ui.pets.PetFace
import com.student.amizoneplus.ui.pets.PetLayer
import com.student.amizoneplus.ui.pets.PetSprites
import com.student.amizoneplus.ui.pets.PetWorld
import com.student.amizoneplus.ui.pets.Species
import com.student.amizoneplus.ui.pets.coatOrder
import com.student.amizoneplus.ui.pets.coatsFor
import com.student.amizoneplus.ui.pets.tricksFor
import com.student.amizoneplus.ui.shell.Route
import com.student.amizoneplus.ui.shell.clearOfSides
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type

private const val NAME_MAX = 14

/**
 * Dress up a pet. The top half is a little stage where the pet lives, big: it wanders, does
 * tricks, and can be tapped, picked up and thrown like anywhere else. The bottom half holds
 * the options. Short, wide screens put the two halves side by side.
 */
@Composable
fun PetStudio(settings: Settings, start: Species, update: ((Settings) -> Settings) -> Unit, onClose: () -> Unit) {
    val haptics = LocalHaptics.current
    var species by remember { mutableStateOf(start) }
    var tab by remember { mutableIntStateOf(0) }
    val look = if (species == Species.Cat) settings.cat else settings.dog
    fun set(f: (PetLook) -> PetLook) = update { if (species == Species.Cat) it.copy(cat = f(it.cat)) else it.copy(dog = f(it.dog)) }
    // One stage per species, so switching feels like the other one walking on.
    val worlds = remember { Species.entries.associateWith { PetWorld().apply { stage = true; route = Route.More } } }
    val world = worlds.getValue(species)
    BackHandler { onClose() }

    val hero by animateColorAsState(if (species == Species.Cat) P.periSoft else P.coralSoft, tween(420), label = "hero")
    val out = if (species == Species.Cat) settings.catOn else settings.dogOn

    val stage: @Composable (Modifier) -> Unit = { m ->
        Stage(m, hero, species, look, settings, world,
            onSpecies = { species = it },
            onName = { n -> set { it.copy(name = n) } },
            onShuffle = {
                haptics.expand()
                set {
                    it.copy(
                        coat = coatsFor(species).indices.random(),
                        marks = if ((0..2).random() == 0) MARK_COLORS.indices.random() else -1,
                        eyes = if ((0..2).random() == 0) EYE_COLORS.indices.random() else -1,
                        hat = HATS.random().first, face = if ((0..1).random() == 0) "none" else FACES.random().first,
                        neck = NECKS.random().first, accent = ACCENT_COLORS.indices.random(),
                    )
                }
                world.pets.firstOrNull()?.let { world.engine?.perform(it, com.student.amizoneplus.ui.pets.Act.Happy) }
            },
            onClose = onClose)
    }
    val options: @Composable (Modifier) -> Unit = { m ->
        Options(m, species, look, out, tab, { tab = it },
            onOut = { v -> update { if (species == Species.Cat) it.withPets(cat = v) else it.withPets(dog = v) } },
            set = ::set,
            trick = { act -> world.pets.firstOrNull()?.let { world.engine?.perform(it, act) } })
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(hero)
            // Nothing leaks through to the settings underneath.
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        if (maxWidth > maxHeight) Row(Modifier.fillMaxSize().clearOfSides()) {
            stage(Modifier.weight(1f).fillMaxHeight())
            options(Modifier.weight(1f).fillMaxHeight().padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()))
        } else Column(Modifier.fillMaxSize()) {
            stage(Modifier.weight(1f).fillMaxWidth())
            // Behind the options' round corners: more floor, not a flash of the wall.
            Box(Modifier.weight(1f).fillMaxWidth().background(lerp(hero, P.onHero, 0.16f))) { options(Modifier.fillMaxSize()) }
        }
    }
}

/* ───────────── The stage ───────────── */

@Composable
private fun Stage(
    modifier: Modifier, hero: Color, species: Species, look: PetLook, settings: Settings, world: PetWorld,
    onSpecies: (Species) -> Unit, onName: (String) -> Unit, onShuffle: () -> Unit, onClose: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(modifier) {
        val h = maxHeight
        val floorBand = (h * 0.16f).coerceIn(34.dp, 72.dp)
        // Big, but always with headroom for a hat, a speech bubble and a jump.
        val room = h - top - 124.dp - floorBand * 0.55f
        world.zoom = (room / (PetSprites.H * 1.4f * PetSprites.FINE).dp).coerceIn(1.4f, 4.2f) / (if (look.size == 2) 1.15f else 1f)
        world.floorInset = with(density) { (floorBand * 0.5f).toPx() }

        Canvas(Modifier.fillMaxSize()) {
            val fy = size.height - floorBand.toPx()
            // A soft spotlight, the floor, and a rug in the accessory colour.
            drawCircle(Color.White.copy(alpha = 0.14f), radius = size.minDimension * 0.42f, center = Offset(size.width / 2, fy - size.minDimension * 0.14f))
            drawRect(lerp(hero, P.onHero, 0.16f), Offset(0f, fy), Size(size.width, size.height - fy))
            val rw = size.width * 0.62f; val rh = floorBand.toPx() * 0.4f
            val rx = (size.width - rw) / 2; val ry = fy + floorBand.toPx() * 0.34f
            val rug = ACCENT_COLORS[look.accent.coerceIn(ACCENT_COLORS.indices)].let { if (it == P.coral) P.sun else it }
            drawPath(squirclePillPath(Rect(rx, ry, rx + rw, ry + rh)), rug)
            drawPath(squirclePillPath(Rect(rx + rh * 0.35f, ry + rh * 0.22f, rx + rw - rh * 0.35f, ry + rh * 0.78f)), Color.White.copy(alpha = 0.35f))
        }
        androidx.compose.runtime.key(species) {
            PetLayer(world, settings.copy(pets = if (species == Species.Cat) "cat" else "dog"), active = true)
        }

        Column(Modifier.fillMaxWidth().padding(top = top + 10.dp, start = L.page, end = L.page)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleButton(Icons.AutoMirrored.Outlined.ArrowBack, onClose, 48.dp)
                Segmented(listOf(Species.Cat to "Cat", Species.Dog to "Dog"), species, { focus.clearFocus(); onSpecies(it) }, Modifier.weight(1f),
                    bg = P.onHero.copy(alpha = 0.12f), idle = P.onHero.copy(alpha = 0.72f))
                CircleButton(Icons.Outlined.AutoAwesome, onShuffle, 48.dp)
            }
            androidx.compose.runtime.key(species) { NameField(look.name, onName) }
        }
    }
}

/** The pet's name, big; tap it to change it. */
@Composable
private fun NameField(name: String, onName: (String) -> Unit) {
    var text by remember { mutableStateOf(name) }
    val focus = LocalFocusManager.current
    val req = remember { FocusRequester() }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 10.dp)) {
    // As wide as the name in capitals (which is how it is drawn), and smaller when it wouldn't fit.
    val density = LocalDensity.current
    val room = with(density) { (maxWidth - 46.dp).toPx() }
    fun wide(s: androidx.compose.ui.text.TextStyle) = measurer.measure(text.uppercase().ifEmpty { "NAME ME" }, s, maxLines = 1, softWrap = false).size.width
    val pad = with(density) { 4.dp.toPx() }
    val full = wide(Type.display) + pad
    val style = if (full > room) Type.display.copy(fontSize = Type.display.fontSize * (room / full * 0.98f)) else Type.display
    val w = with(density) { (wide(style) + pad).coerceAtMost(room).toDp() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Box(contentAlignment = Alignment.Center) {
            if (text.isEmpty()) T("NAME ME", style, color = P.onHero.copy(alpha = 0.35f), maxLines = 1)
            BasicTextField(
                text, { v -> text = v.replace("\n", "").take(NAME_MAX); onName(text) },
                singleLine = true,
                textStyle = style.copy(color = P.onHero, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(P.onHero),
                visualTransformation = { t -> TransformedText(AnnotatedString(t.text.map { it.uppercaseChar() }.joinToString("")), OffsetMapping.Identity) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                modifier = Modifier.width(w).focusRequester(req),
            )
        }
        Box(Modifier.padding(start = 10.dp).size(32.dp).press({ req.requestFocus() }, Feel.Select, 0.88f).background(P.onHero.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Edit, "Rename", tint = P.onHero, modifier = Modifier.size(16.dp))
        }
    }
    }
}

/* ───────────── The options ───────────── */

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Options(
    modifier: Modifier, species: Species, look: PetLook, out: Boolean, tab: Int, onTab: (Int) -> Unit,
    onOut: (Boolean) -> Unit, set: ((PetLook) -> PetLook) -> Unit, trick: (com.student.amizoneplus.ui.pets.Act) -> Unit,
) {
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(modifier.background(P.sheet, SquircleShape(topStart = L.sheetRadius, topEnd = L.sheetRadius))) {
        Segmented(listOf(0 to "Coat", 1 to "Outfit", 2 to "Mood", 3 to "Tricks"), tab, onTab, Modifier.padding(start = L.page, end = L.page, top = 16.dp))
        AnimatedContent(tab to species, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(90)) }, label = "tab", modifier = Modifier.weight(1f)) { (t, _) ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = L.page + 2.dp, end = L.page + 2.dp, top = 6.dp, bottom = nav + 28.dp),
            ) {
                when (t) {
                    0 -> {
                        Head(if (species == Species.Cat) "Coat" else "Breed")
                        TileGrid(coatOrder(species).map { i -> Triple(i, coatsFor(species)[i].name, look.copy(coat = i, marks = -1, eyes = -1, hat = "none", face = "none", neck = "none")) }, look.coat, species) { v -> set { it.copy(coat = v) } }
                        Head(if (species == Species.Cat) "Patches" else "Ears & patches")
                        Dots(MARK_COLORS, look.marks, auto = true) { v -> set { it.copy(marks = v) } }
                        Head("Eyes")
                        Dots(EYE_COLORS, look.eyes, auto = true) { v -> set { it.copy(eyes = v) } }
                    }
                    1 -> {
                        Head("Colour")
                        Dots(ACCENT_COLORS, look.accent, auto = false) { v -> set { it.copy(accent = v) } }
                        Head("Hat")
                        TileGrid(HATS.map { (k, n) -> Triple(k, n, look.copy(hat = k)) }, look.hat, species) { v -> set { it.copy(hat = v) } }
                        Head("Glasses")
                        TileGrid(FACES.map { (k, n) -> Triple(k, n, look.copy(face = k)) }, look.face, species) { v -> set { it.copy(face = v) } }
                        Head("Neck")
                        TileGrid(NECKS.map { (k, n) -> Triple(k, n, look.copy(neck = k)) }, look.neck, species) { v -> set { it.copy(neck = v) } }
                    }
                    2 -> {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 14.dp).background(P.card, SquircleShape(L.radius)).padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                T("Out and about", Type.label)
                                T(if (out) "Roams every tab of the app" else "Staying in here for now", Type.caption, sub = true, modifier = Modifier.padding(top = 2.dp))
                            }
                            Toggle(out, onOut)
                        }
                        Head("Energy")
                        Segmented(listOf(0 to "Sleepy", 1 to "Normal", 2 to "Chaos"), look.energy, { v -> set { it.copy(energy = v) } })
                        T(listOf("Mostly naps. Relatable.", "A healthy mix of naps and nonsense.", "Zoomies first, questions later.")[look.energy.coerceIn(0, 2)],
                            Type.caption, sub = true, modifier = Modifier.padding(start = 6.dp, top = 8.dp))
                        Head("Size")
                        Segmented(listOf(0 to "Smol", 1 to "Regular", 2 to "Chonk"), look.size, { v -> set { it.copy(size = v) } })
                    }
                    else -> {
                        T("Tap a trick and watch the stage.", Type.caption, sub = true, modifier = Modifier.padding(start = 6.dp, top = 16.dp, bottom = 12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            tricksFor(species).forEach { (act, label) ->
                                Box(Modifier.press({ trick(act) }, Feel.Tap, 0.92f).background(P.card, SquircleShape(50)).padding(horizontal = 18.dp, vertical = 13.dp)) {
                                    T(label, Type.label, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Head(text: String) = Caps(text, P.sub, Modifier.padding(start = 6.dp, top = 20.dp, bottom = 10.dp))

/** Equal tiles, as many a row as comfortably fit, each showing the pet's face wearing the option. */
@Composable
private fun <V> TileGrid(items: List<Triple<V, String, PetLook>>, value: V, species: Species, onPick: (V) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 8.dp
        val cols = ((maxWidth + gap) / (78.dp + gap)).toInt().coerceAtLeast(3)
        val w: Dp = (maxWidth - gap * (cols - 1)) / cols
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            items.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { (v, name, look) ->
                        val on = v == value
                        val k by animateFloatAsState(if (on) 1f else 0f, spring(0.7f, 420f), label = "tile")
                        Column(
                            Modifier.width(w).press({ onPick(v) }, Feel.Select, 0.93f)
                                .background(lerp(P.card, P.sky, k.coerceIn(0f, 1f)), SquircleShape(22.dp)).padding(top = 10.dp, bottom = 9.dp, start = 4.dp, end = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PetFace(species, look, Modifier.size(w * 0.66f).graphicsLayer { val s = 1f + 0.08f * k; scaleX = s; scaleY = s })
                            // Long names (Headphones) shrink to fit the tile.
                            com.student.amizoneplus.ui.kit.FitText(name, Type.caption.copy(textAlign = TextAlign.Center), lerp(P.sub, P.onHero, k.coerceIn(0f, 1f)), Modifier.padding(top = 6.dp), min = 8f)
                        }
                    }
                }
            }
        }
    }
}

/** Colour dots; with [auto], a first pill that goes back to the coat's own colour (-1). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Dots(colors: List<Color>, value: Int, auto: Boolean, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (auto) Box(
            Modifier.height(44.dp).press({ onPick(-1) }, Feel.Select, 0.92f).background(if (value !in colors.indices) P.sky else P.card, SquircleShape(50)).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) { Caps("Natural", if (value !in colors.indices) P.onHero else P.sub) }
        colors.forEachIndexed { i, c ->
            val k by animateFloatAsState(if (i == value) 1f else 0f, spring(0.6f, 420f), label = "dot")
            Box(
                Modifier.size(44.dp).press({ onPick(i) }, Feel.Select, 0.88f).border(2.5.dp, P.text.copy(alpha = k.coerceIn(0f, 1f)), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(44.dp - 12.dp * k.coerceIn(0f, 1f)).background(c, CircleShape).border(1.dp, P.line, CircleShape)) }
        }
    }
}
