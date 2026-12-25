package com.student.amizoneplus.ui.shell

import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.foundation.layout.fillMaxHeight
import com.student.amizoneplus.ui.kit.SquircleShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import com.student.amizoneplus.ui.pets.perch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.student.amizoneplus.ui.kit.CircleButton
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

enum class Route { Today, Schedule, Subjects, Study, More }

/** Tablet / landscape layouts kick in from 840dp wide (Material's "expanded" width). */
@Composable
fun isWide(): Boolean = LocalConfiguration.current.screenWidthDp >= 840

/** The pull-down quick menu, reachable from every screen. */
class MenuController(
    val isOpen: Boolean,
    val open: () -> Unit,
    val close: () -> Unit,
    /** Menu buttons report where they are, so the open menu's close button lands exactly on them. */
    val anchor: (androidx.compose.ui.geometry.Rect) -> Unit = {},
) {
    fun toggle() = if (isOpen) close() else open()
}

val LocalMenu = compositionLocalOf { MenuController(false, {}, {}) }

/** Reports this button's on-screen box to the menu (centre + unscaled size, so a press-shrink doesn't skew it). */
fun Modifier.menuAnchor(menu: MenuController): Modifier = onGloballyPositioned { c ->
    val b = c.boundsInWindow()
    val w = c.size.width.toFloat(); val h = c.size.height.toFloat()
    menu.anchor(androidx.compose.ui.geometry.Rect(b.center.x - w / 2, b.center.y - h / 2, b.center.x + w / 2, b.center.y + h / 2))
}

/**
 * The menu icon: a 3×3 grid of dots at [t] = 0, a cross at [t] = 1, morphing in between.
 * The four edge dots shrink away while the corner and centre dots turn 45° and stretch
 * into the cross's two bars; the whole glyph turns a quarter on the way for a little life.
 */
@Composable
fun MenuGlyph(t: () -> Float, color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val k = t().coerceIn(0f, 1f).let { it * it * (3f - 2f * it) } // smoothstep
        val s = size.minDimension
        val c = center
        val q = s * 0.21f            // dot size
        val d = s * 0.36f            // dot spacing
        val arm = s * 0.5f           // half-length of each cross bar
        val w = s * 0.13f            // cross bar thickness
        fun mix(a: Float, b: Float) = a + (b - a) * k
        rotate(90f * k, c) {
            // Edge dots fade and shrink away in the first part of the morph.
            val e = (1f - k / 0.6f).coerceIn(0f, 1f)
            if (e > 0f) for ((i, j) in listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)) {
                val z = q * e
                drawRoundRect(color, Offset(c.x + i * d - z / 2, c.y + j * d - z / 2), Size(z, z), CornerRadius(z * 0.32f))
            }
            // Diagonals: three dots each, turning and stretching into one continuous bar.
            for (dir in listOf(1f, -1f)) {
                for (n in -1..1) {
                    val dist = mix(d * 1.4142f, arm * 2f / 3f) * n           // distance along the diagonal
                    val px = c.x + dist * 0.7071f
                    val py = c.y + dist * 0.7071f * dir
                    val len = mix(q, arm * 2f / 3f + w * 0.9f)
                    val th = mix(q, w)
                    rotate(45f * k * dir, Offset(px, py)) {
                        drawRoundRect(color, Offset(px - len / 2, py - th / 2), Size(len, th), CornerRadius(mix(q * 0.32f, th / 2)))
                    }
                }
            }
        }
    }
}

/** A round menu button (cream), the same one the open menu shows as its close button. */
@Composable
fun MenuCircleButton(size: androidx.compose.ui.unit.Dp = 48.dp, bg: Color = P.cream, fg: Color = P.onCream) {
    if (isWide()) return // tablets: the menu button lives in the side rail
    val menu = LocalMenu.current
    Box(
        Modifier.menuAnchor(menu).perch().size(size).press({ menu.toggle() }, Feel.Select, 0.9f).semantics { contentDescription = "Menu" }.background(bg, com.student.amizoneplus.ui.kit.SquircleShape(50)),
        contentAlignment = Alignment.Center,
    ) { MenuGlyph({ 0f }, fg, Modifier.size(size * 0.44f)) }
}

fun Modifier.swipeDownToOpen(onOpen: () -> Unit): Modifier = pointerInput(Unit) {
    var total = 0f
    detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total > 36.dp.toPx()) onOpen() }) { _, dy -> total += dy }
}

/* ───────────── Small header pieces ───────────── */

/** Menu toggle shown in headers. */
@Composable
fun MenuButton(bg: Color = P.cream, fg: Color = P.onCream) {
    MenuCircleButton(48.dp, bg, fg)
}

/** Bar used by the menu overlay & sheets: wordmark + close/menu. */
@Composable
fun HeaderBar(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(L.header), verticalAlignment = Alignment.CenterVertically) {
        T("AMIZONE+", Type.headline, modifier = Modifier.weight(1f))
        MenuButton()
    }
}

@Composable
fun HeaderInk(modifier: Modifier = Modifier) = Box(modifier.fillMaxWidth()) { HeaderBar() }

@Composable
fun ErrorBanner(text: String, action: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().press(onClick).background(P.badSoft, SquircleShape(22.dp)).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.ErrorOutline, null, tint = P.bad)
        T("$text  $action", Type.caption, modifier = Modifier.weight(1f))
    }
}

/**
 * Shown when Amizone wants its CAPTCHA before signing in again. Says plainly that the
 * app isn't broken, keeps your saved data on screen, and opens the real login page.
 */
@Composable
fun HumanCheckBanner(onSignIn: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().press(onSignIn, Feel.Select, 0.97f).background(P.sun, SquircleShape(28.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(34.dp).background(P.onHero, SquircleShape(11.dp)), contentAlignment = Alignment.Center) {
                Icon(androidx.compose.material.icons.Icons.Outlined.VerifiedUser, null, tint = P.sun, modifier = Modifier.size(19.dp))
            }
            T("NOTHING'S BROKEN", Type.title, color = P.onHero, modifier = Modifier.weight(1f))
        }
        T("Amizone just wants a quick human check before it lets the app back in. Tick the box once and you're set. Until then you're seeing your last saved data.",
            Type.caption, color = P.onHero.copy(alpha = 0.8f))
        Box(Modifier.padding(top = 6.dp).background(P.onHero, SquircleShape(50)).padding(horizontal = 18.dp, vertical = 10.dp)) {
            T("Do the check →", Type.label, color = P.sun)
        }
    }
}

/* ───────────── Pages ───────────── */

/** Pages whose colour hero has scrolled away, so dark-mode status icons must turn light. */
val heroScrolledAway = androidx.compose.runtime.mutableStateMapOf<Route, Boolean>()

/** The same, for a full-screen overlay such as the badge collection. */
val overlayDark = androidx.compose.runtime.mutableStateOf(false)

/** Keeps [heroScrolledAway] up to date for a page that starts with a colour hero. */
@Composable
fun TrackHero(route: Route, scroll: ScrollState, edgePx: () -> Float) {
    LaunchedEffect(route, scroll) {
        androidx.compose.runtime.snapshotFlow { edgePx().let { it > 0f && scroll.value > it } }.collect { heroScrolledAway[route] = it }
    }
    androidx.compose.runtime.DisposableEffect(route) { onDispose { heroScrolledAway.remove(route) } }
}

private val navClearance: Dp @Composable get() =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (isWide()) 28.dp else L.nav + 36.dp

/**
 * Hero + sheet (reference "Operational Timing" / "Workers"): a colour hero at the
 * top; the content sheet with large rounded corners glides up over it on scroll
 * while the hero eases back and fades.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeroPage(
    heroColor: Color,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    banner: (@Composable () -> Unit)? = null,
    scroll: ScrollState = rememberScrollState(),
    heroModifier: Modifier = Modifier, // lets a caller clip/share-bind the hero band itself
    /** False: no dark sheet below; the colour fills the whole page and the hero is the page. */
    sheet: Boolean = true,
    /** True: the sheet is only tall enough to reach the bottom of the screen, so a short list doesn't leave a long empty scroll. */
    fitSheet: Boolean = false,
    hero: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptics = LocalHaptics.current
    val d = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val screenH = LocalConfiguration.current.screenHeightDp.dp
    var heroH by remember { mutableFloatStateOf(0f) }
    val overlap = 46.dp // deeper than the sheet's corners, so the hero shows behind all of them

    if (sheet && isWide()) {
        // Tablet: the colour hero is a pane on the left, the sheet a pane on the right;
        // each scrolls on its own.
        Row(Modifier.fillMaxSize().background(heroColor)) {
            Column(
                Modifier.weight(0.42f).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(top = statusTop + 8.dp, start = maxOf(railInset(), L.page + 8.dp), end = L.page, bottom = navClearance),
                content = hero,
            )
            StretchRefresh(refreshing, onRefresh, Modifier.weight(0.58f).fillMaxHeight()) {
                Column(
                    Modifier.fillMaxSize()
                        .padding(top = statusTop + 8.dp)
                        .background(P.sheet, SquircleShape(topStart = L.sheetRadius, bottomStart = L.sheetRadius))
                        // Content scrolls away inside the pane's rounded edge, never past it.
                        .clip(SquircleShape(topStart = L.sheetRadius, bottomStart = L.sheetRadius))
                        .verticalScroll(scroll)
                        .padding(start = L.page + 4.dp, end = L.page + 8.dp + railEndInset(), top = 22.dp, bottom = navClearance),
                    verticalArrangement = Arrangement.spacedBy(L.block),
                ) {
                    banner?.invoke()
                    content()
                }
            }
        }
        return
    }
    if (!sheet) {
        Box(Modifier.fillMaxSize().background(heroColor)) {
            StretchRefresh(refreshing, onRefresh, Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxSize().background(heroColor).verticalScroll(scroll)
                        .padding(top = statusTop + 8.dp, start = L.page, end = L.page, bottom = navClearance),
                ) {
                    banner?.let { Box(Modifier.padding(bottom = 12.dp)) { it() } }
                    hero()
                    content()
                }
            }
        }
        return
    }
    com.student.amizoneplus.ui.pets.LocalPetRoute.current?.let { r -> TrackHero(r, scroll) { heroH * 0.45f } } // faded enough that dark icons stop reading
    Box(Modifier.fillMaxSize().background(P.bg)) {
        StretchRefresh(refreshing, onRefresh, Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                // Hero: scrolls at ~1/3 speed (parallax) and eases back; being part of the
                // scroll column, its buttons receive taps.
                Column(
                    heroModifier
                        .fillMaxWidth()
                        .onSizeChanged { heroH = it.height.toFloat() }
                        .graphicsLayer {
                            val k = if (heroH > 0) (scroll.value / heroH).coerceIn(0f, 1f) else 0f
                            translationY = scroll.value * 0.65f
                            alpha = 1f - k * 0.9f
                            val s = 1f - 0.04f * k
                            scaleX = s; scaleY = s
                        }
                        .background(heroColor)
                        .padding(top = statusTop + 8.dp, start = L.page, end = L.page, bottom = overlap + 16.dp),
                    content = hero,
                )
                // Sheet: overlaps the hero's bottom edge; its corners soften as it reaches the top.
                val k = if (heroH > 0) (scroll.value / heroH).coerceIn(0f, 1f) else 0f
                Column(
                    Modifier
                        .layout { m, c ->
                            val p = m.measure(c)
                            val o = overlap.roundToPx()
                            layout(p.width, p.height - o) { p.place(0, -o) }
                        }
                        .pointerInput(Unit) {} // the sheet owns touches over it (none leak to the hero beneath)
                        .fillMaxWidth()
                        .heightIn(min = if (fitSheet && heroH > 0) (screenH - with(d) { heroH.toDp() } + overlap).coerceAtLeast(0.dp) else screenH)
                        .background(P.sheet, SquircleShape(topStart = L.sheetRadius * (1 - 0.4f * k), topEnd = L.sheetRadius * (1 - 0.4f * k)))
                        .padding(start = L.page, end = L.page, top = 18.dp, bottom = navClearance),
                    verticalArrangement = Arrangement.spacedBy(L.block),
                ) {
                    banner?.invoke()
                    content()
                }
            }
        }
    }
}

/** Plain page on the base colour (reference home). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlainPage(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    banner: (@Composable () -> Unit)? = null,
    /** On wide screens, a second column beside the content (phones never get it). */
    aside: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptics = LocalHaptics.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (aside != null && isWide()) {
        StretchRefresh(refreshing, onRefresh, Modifier.fillMaxSize().background(P.bg)) {
            Column(
                Modifier.fillMaxSize().background(P.bg).verticalScroll(rememberScrollState())
                    .padding(top = statusTop + 10.dp, start = maxOf(railInset(), L.page + 8.dp), end = L.page + 8.dp + railEndInset(), bottom = navClearance),
                verticalArrangement = Arrangement.spacedBy(L.block),
            ) {
                banner?.invoke()
                Row(horizontalArrangement = Arrangement.spacedBy(L.block + 8.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(L.block), content = content)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(L.block), content = aside)
                }
            }
        }
        return
    }
    StretchRefresh(refreshing, onRefresh, Modifier.fillMaxSize().background(P.bg)) {
        Column(
            // Opaque page colour: when pulled, its top rounds off like the hero pages.
            Modifier.fillMaxSize().background(P.bg).verticalScroll(rememberScrollState())
                .padding(top = statusTop + 10.dp, start = L.page, end = L.page, bottom = navClearance),
            verticalArrangement = Arrangement.spacedBy(L.block),
        ) {
            banner?.invoke()
            content()
        }
    }
}

/** Old collapsing page, now a neutral [HeroPage] — kept for screens not yet restyled. */
@Composable
fun CollapsingPage(
    title: @Composable () -> Unit,
    extra: (@Composable () -> Unit)? = null,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    banner: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = HeroPage(P.card, refreshing, onRefresh, banner, hero = {
    Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(1f)) { title() }; MenuButton() }
    extra?.invoke()
}, content = content)

/* ───────────── Bottom nav: dark icon pill, sliding sky tile ───────────── */

// Settings/About is reached from the avatar on Home, not a nav tab.
val TABS = listOf(
    Route.Today to Icons.Outlined.Home,
    Route.Schedule to Icons.Outlined.Schedule,
    Route.Subjects to Icons.Outlined.AutoStories,
    Route.Study to Icons.Outlined.FolderOpen,
)

@Composable
fun BottomNav(
    route: Route, onChange: (Route) -> Unit, hazeState: HazeState, modifier: Modifier = Modifier,
    blurAlpha: () -> Float = { 1f }, onBack: (() -> Unit)? = null,
    /** A bar shown just above the nav (e.g. the attendance target on Subjects), outside the blur. */
    accessory: (@Composable () -> Unit)? = null,
    railRight: Boolean = false,
    onFlipRail: () -> Unit = {},
    /** Over a web page: a plain fade, as blurring the page again on every frame makes it scroll badly. */
    plain: Boolean = false,
) {
    if (isWide()) { NavRail(route, onChange, onBack, railRight, onFlipRail); return }
    val haptics = LocalHaptics.current
    val pets = com.student.amizoneplus.ui.pets.LocalPetWorld.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val screenW = LocalConfiguration.current.screenWidthDp.dp
    // One gap all round: the same distance from both sides and from the bottom edge
    // (never less than the gesture bar needs).
    val gap = navBottom.coerceIn(16.dp, 24.dp)
    val pillW = minOf(screenW - gap * 2, 520.dp)
    val pad = 6.dp
    val slot = (pillW - pad * 2) / TABS.size
    // Settings/About has no tab of its own: the pill becomes a small square back button.
    val isBack = TABS.none { it.first == route }
    val idx = TABS.indexOfFirst { it.first == route }.coerceAtLeast(0)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val slotPx = with(density) { slot.toPx() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Tile position (px). Follows the finger while dragging, springs to the tab otherwise.
    val tile = remember { androidx.compose.animation.core.Animatable(slotPx * idx) }
    var dragging by remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(idx, slotPx, isBack) { if (!dragging && !isBack) tile.animateTo(slotPx * idx, androidx.compose.animation.core.spring(0.78f, 420f)) }
    val idxNow by androidx.compose.runtime.rememberUpdatedState(idx)
    val onChangeNow by androidx.compose.runtime.rememberUpdatedState(onChange)
    // Grows while held, but never past the screen edges; bounces back on release.
    val maxGrow = ((screenW - 8.dp) / pillW).coerceIn(1f, 1.07f)
    val grow by androidx.compose.animation.core.animateFloatAsState(
        if (dragging) maxGrow else 1f,
        if (dragging) androidx.compose.animation.core.spring(0.7f, 500f) else androidx.compose.animation.core.spring(0.42f, 380f),
        label = "navgrow",
    )
    val shown = if (dragging) (dragX / slotPx).roundToInt().coerceIn(0, TABS.lastIndex) else idx
    // Shape morph: full pill <-> a small square, on the same bouncy-but-brisk spring as the rest of the app.
    val navW by androidx.compose.animation.core.animateDpAsState(
        if (isBack) L.nav else pillW, androidx.compose.animation.core.spring(dampingRatio = 0.68f, stiffness = 420f), label = "navShape",
    )
    val tabsAlpha by androidx.compose.animation.core.animateFloatAsState(if (isBack) 0f else 1f, tween(if (isBack) 110 else 220), label = "tabsAlpha")
    val backAlpha by androidx.compose.animation.core.animateFloatAsState(
        if (isBack) 1f else 0f, tween(if (isBack) 220 else 110, delayMillis = if (isBack) 90 else 0), label = "backAlpha",
    )

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        // Progressive blur: strongest at the bottom, fading to nothing above the bar.
        Box(
            Modifier.fillMaxWidth().height(L.nav + navBottom + 64.dp)
                .graphicsLayer { alpha = blurAlpha() } // hidden while the quick menu blurs everything
                .then(if (plain) Modifier else Modifier.hazeBlur(
                    HazeInput.Backdrop(hazeState),
                    HazeBlurStyle {
                        blurRadius(20.dp)
                        colorEffects(listOf(HazeColorEffect.tint(P.bg.copy(alpha = 0.35f))))
                        progressive(HazeProgressive.verticalGradient(startIntensity = 0f, endIntensity = 1f))
                    },
                ))
                .background(Brush.verticalGradient(listOf(Color.Transparent, P.bg.copy(alpha = if (plain) 0.92f else 0.5f)))),
        )
        // The accessory bar rides on top of the nav, the same width, sliding up into place.
        var lastAccessory by remember { androidx.compose.runtime.mutableStateOf(accessory) }
        if (accessory != null) lastAccessory = accessory
        androidx.compose.animation.AnimatedVisibility(
            visible = accessory != null && !isBack,
            modifier = Modifier.padding(bottom = maxOf(gap, navBottom) + L.nav + 8.dp).width(pillW),
            enter = androidx.compose.animation.fadeIn(tween(200)) + androidx.compose.animation.slideInVertically(androidx.compose.animation.core.spring(0.8f, 420f)) { it / 2 },
            exit = androidx.compose.animation.fadeOut(tween(120)) + androidx.compose.animation.slideOutVertically(tween(160)) { it / 2 },
        ) { lastAccessory?.invoke() }
        Box(
            Modifier.padding(bottom = maxOf(gap, navBottom)).size(navW, L.nav)
                .onGloballyPositioned { pets?.navTop = it.boundsInWindow().top }
                .graphicsLayer {
                    if (!isBack) {
                        scaleX = grow; scaleY = 1f + (grow - 1f) * 1.4f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) // grows upward, never off the bottom
                    }
                }
                .then(
                    if (isBack) {
                        Modifier.press({ onBack?.invoke() }, Feel.Select, 0.9f)
                    } else {
                        Modifier.pointerInput(slotPx) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragging = true; dragX = slotPx * idxNow; haptics.press() },
                                onDragEnd = { dragging = false; scope.launch { tile.snapTo(dragX); tile.animateTo(slotPx * idxNow, androidx.compose.animation.core.spring(0.6f, 380f)) } },
                                onDragCancel = { dragging = false; scope.launch { tile.animateTo(slotPx * idxNow) } },
                            ) { ch, dx ->
                                ch.consume()
                                dragX = (dragX + dx).coerceIn(0f, slotPx * TABS.lastIndex)
                                val t = (dragX / slotPx).roundToInt().coerceIn(0, TABS.lastIndex)
                                if (t != idxNow) { haptics.tick(); onChangeNow(TABS[t].first) }
                            }
                        }
                    },
                )
                .background(P.nav.copy(alpha = if (plain) 1f else 0.92f), androidx.compose.foundation.shape.RoundedCornerShape(50)).padding(pad), // nav stays a true pill
            contentAlignment = Alignment.Center,
        ) {
            // Tabs: the tile + icons, fading out as the pill shrinks into the back button.
            if (tabsAlpha > 0.01f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = tabsAlpha }) {
                Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(((if (dragging) dragX else tile.value) + 3.dp.toPx()).roundToInt(), 0) }
                    .size(slot - 6.dp, L.nav - pad * 2).background(P.sky, androidx.compose.foundation.shape.RoundedCornerShape(50)))
                Row(Modifier.fillMaxSize()) {
                    TABS.forEachIndexed { i, (r, icon) ->
                        val tint by animateColorAsState(if (i == shown) P.onHero else Color(0xFFDCDCE0), label = "navtint")
                        Box(
                            Modifier.width(slot).fillMaxSize()
                                .onGloballyPositioned { c -> pets?.navTabs?.set(r, c.boundsInWindow()) }
                                .press({ if (r != route) { haptics.select(); onChange(r) } }, Feel.None, 0.9f),
                            contentAlignment = Alignment.Center,
                        ) { NavIcon(icon, tint, r) }
                    }
                }
            }
            // Back arrow, fading in as the pill becomes a square.
            if (backAlpha > 0.01f) Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = backAlpha; val s = 0.7f + 0.3f * backAlpha; scaleX = s; scaleY = s }
                    .background(P.sky, androidx.compose.foundation.shape.RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = P.onHero, modifier = Modifier.size(22.dp)) }
        }
    }
}

@Composable
private fun NavIcon(icon: ImageVector, tint: Color, route: Route) = Icon(icon, when (route) { Route.Today -> "Home"; Route.Study -> "Study material"; else -> route.name }, tint = tint, modifier = Modifier.size(21.dp))

/** A soft progressive blur under the status bar: strongest at the very top, gone below it. */
@Composable
fun StatusBlur(hazeState: HazeState, blurAlpha: () -> Float = { 1f }) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        Modifier.fillMaxWidth().height((top + 28.dp) * 0.7f)
            .graphicsLayer { alpha = blurAlpha() }
            .hazeBlur(
                HazeInput.Backdrop(hazeState),
                HazeBlurStyle {
                    blurRadius(14.dp)
                    colorEffects(listOf(HazeColorEffect.tint(P.bg.copy(alpha = 0.18f))))
                    progressive(HazeProgressive.verticalGradient(startIntensity = 1f, endIntensity = 0f))
                },
            ),
    )
}

/** Kept so the old root compiles until it's replaced. */
@Composable
fun PillNav(route: Route, onChange: (Route) -> Unit, hazeState: HazeState, modifier: Modifier = Modifier) = BottomNav(route, onChange, hazeState, modifier)

/** Keeps a full-screen page's content clear of the camera (or button bar) when a phone is on its side. */
@Composable
fun Modifier.clearOfSides(): Modifier = windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(androidx.compose.foundation.layout.WindowInsetsSides.Horizontal))

/** Width the tablet nav rail takes from the left edge (0 on phones). */
@Composable
fun railInset(): Dp = if (isWide()) sideInset(false) + (if (!LocalRailRight.current) BAY_W + 20.dp else 0.dp) else 0.dp
/** Space the rail takes on the right, when it's been moved there. */
@Composable
fun railEndInset(): Dp = if (isWide()) sideInset(true) + (if (LocalRailRight.current) BAY_W + 20.dp else 0.dp) else 0.dp

/** What a sideways phone loses at one edge: the camera cutout, or the button bar. */
@Composable
private fun sideInset(end: Boolean): Dp {
    val dir = androidx.compose.ui.platform.LocalLayoutDirection.current
    val cut = WindowInsets.displayCutout.asPaddingValues()
    val bar = WindowInsets.navigationBars.asPaddingValues()
    return if (end) maxOf(cut.calculateEndPadding(dir), bar.calculateEndPadding(dir)) else maxOf(cut.calculateStartPadding(dir), bar.calculateStartPadding(dir))
}

/** Which edge the tablet rail sits on (set in AppRoot from Settings). */
val LocalRailRight = androidx.compose.runtime.compositionLocalOf { false }
private val BAY_W = 16.dp + 68.dp + 14.dp
private val RAIL_W = 68.dp

/**
 * Tablets: the nav as a vertical pill on the left edge, centred on the screen height (where
 * your thumb rests holding a tablet in landscape). Same tabs, sliding tile and drag-to-switch
 * as the phone pill; on About it shrinks to a round back button.
 */
@Composable
private fun NavRail(route: Route, onChange: (Route) -> Unit, onBack: (() -> Unit)?, right: Boolean, onFlip: () -> Unit) {
    val haptics = LocalHaptics.current
    val pets = com.student.amizoneplus.ui.pets.LocalPetWorld.current
    val pad = 6.dp
    // Sideways phones are short: everything tightens until the whole rail fits between the bars.
    val barTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val barBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val room = LocalConfiguration.current.screenHeightDp.dp - barTop - barBottom
    val short = room < 480.dp
    val menuSize = if (short) 46.dp else 56.dp
    val gap = if (short) 8.dp else 14.dp
    val bayPad = 16.dp
    val bayEdge = if (short) 10.dp else 16.dp
    val flipSize = if (short) 34.dp else 40.dp
    val slot = ((room - bayEdge * 2 - menuSize - gap * 2 - flipSize - pad * 2) / TABS.size).coerceIn(40.dp, 64.dp)
    val side = sideInset(right)
    val railH = slot * TABS.size + pad * 2
    val isBack = TABS.none { it.first == route }
    val idx = TABS.indexOfFirst { it.first == route }.coerceAtLeast(0)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val slotPx = with(density) { slot.toPx() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val tile = remember { androidx.compose.animation.core.Animatable(slotPx * idx) }
    var dragging by remember { androidx.compose.runtime.mutableStateOf(false) }
    var dragY by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(idx, slotPx, isBack) { if (!dragging && !isBack) tile.animateTo(slotPx * idx, androidx.compose.animation.core.spring(0.78f, 420f)) }
    val idxNow by androidx.compose.runtime.rememberUpdatedState(idx)
    val onChangeNow by androidx.compose.runtime.rememberUpdatedState(onChange)
    val shown = if (dragging) (dragY / slotPx).roundToInt().coerceIn(0, TABS.lastIndex) else idx
    val h by androidx.compose.animation.core.animateDpAsState(
        if (isBack) RAIL_W else railH, androidx.compose.animation.core.spring(dampingRatio = 0.68f, stiffness = 420f), label = "railShape",
    )
    val tabsAlpha by androidx.compose.animation.core.animateFloatAsState(if (isBack) 0f else 1f, tween(if (isBack) 110 else 220), label = "railTabs")
    val backAlpha by androidx.compose.animation.core.animateFloatAsState(
        if (isBack) 1f else 0f, tween(if (isBack) 220 else 110, delayMillis = if (isBack) 90 else 0), label = "railBack",
    )
    LaunchedEffect(Unit) { pets?.navTop = 0f } // pets walk along the bottom of the screen on tablets
    val menu = LocalMenu.current
    val bayH = bayEdge * 2 + menuSize + gap + h + gap + flipSize
    Box(Modifier.fillMaxSize().padding(top = if (short) barTop else 0.dp, bottom = if (short) barBottom else 0.dp), contentAlignment = if (right) Alignment.CenterEnd else Alignment.CenterStart) {
        // The bay: the nav's own dark shape, growing out of the screen's left edge with soft
        // concave flares above and below, so it reads as carved from the edge, not stuck on.
        androidx.compose.foundation.Canvas(Modifier.requiredSize(BAY_W + side, bayH + 64.dp).graphicsLayer { if (right) scaleX = -1f }) {
            val f = 32.dp.toPx()            // flare
            val r = 34.dp.toPx()            // outer corner
            val top = f; val bottom = size.height - f; val wpx = size.width
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, top - f)
                cubicTo(0f, top - f * 0.35f, f * 0.35f, top, f, top)
                lineTo(wpx - r, top)
                cubicTo(wpx - r * 0.2f, top, wpx, top + r * 0.2f, wpx, top + r)
                lineTo(wpx, bottom - r)
                cubicTo(wpx, bottom - r * 0.2f, wpx - r * 0.2f, bottom, wpx - r, bottom)
                lineTo(f, bottom)
                cubicTo(f * 0.35f, bottom, 0f, bottom + f * 0.35f, 0f, bottom + f)
                close()
            }
            drawPath(p, P.nav)
        }
        Column(Modifier.padding(start = if (right) 0.dp else bayPad + side, end = if (right) bayPad + side else 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Menu button, at the top of the rail (the quick menu opens from here).
        Box(
            Modifier.menuAnchor(menu).size(menuSize).press({ menu.toggle() }, Feel.Select, 0.9f).semantics { contentDescription = "Menu" }
                .background(P.cream, com.student.amizoneplus.ui.kit.SquircleShape(50)),
            contentAlignment = Alignment.Center,
        ) { MenuGlyph({ 0f }, P.onCream, Modifier.size(menuSize * 0.42f)) }
        Spacer(Modifier.height(gap))
        Box(
            Modifier.size(RAIL_W, h)
                .then(
                    if (isBack) Modifier.press({ onBack?.invoke() }, Feel.Select, 0.9f)
                    else Modifier.pointerInput(slotPx) {
                        detectVerticalDragGestures(
                            onDragStart = { dragging = true; dragY = slotPx * idxNow; haptics.press() },
                            onDragEnd = { dragging = false; scope.launch { tile.snapTo(dragY); tile.animateTo(slotPx * idxNow, androidx.compose.animation.core.spring(0.6f, 380f)) } },
                            onDragCancel = { dragging = false; scope.launch { tile.animateTo(slotPx * idxNow) } },
                        ) { ch, dy ->
                            ch.consume()
                            dragY = (dragY + dy).coerceIn(0f, slotPx * TABS.lastIndex)
                            val t = (dragY / slotPx).roundToInt().coerceIn(0, TABS.lastIndex)
                            if (t != idxNow) { haptics.tick(); onChangeNow(TABS[t].first) }
                        }
                    },
                )
                .background(Color.White.copy(alpha = 0.04f), androidx.compose.foundation.shape.RoundedCornerShape(50)).padding(pad),
            contentAlignment = Alignment.Center,
        ) {
            if (tabsAlpha > 0.01f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = tabsAlpha }) {
                Box(Modifier.offset { androidx.compose.ui.unit.IntOffset(0, ((if (dragging) dragY else tile.value) + 3.dp.toPx()).roundToInt()) }
                    .size(RAIL_W - pad * 2, slot - 6.dp).background(P.sky, androidx.compose.foundation.shape.RoundedCornerShape(50)))
                Column(Modifier.fillMaxSize()) {
                    TABS.forEachIndexed { i, (r, icon) ->
                        val tint by animateColorAsState(if (i == shown) P.onHero else Color(0xFFDCDCE0), label = "railtint")
                        Box(
                            Modifier.height(slot).fillMaxWidth()
                                .onGloballyPositioned { c -> pets?.navTabs?.set(r, c.boundsInWindow()) }
                                .press({ if (r != route) { haptics.select(); onChange(r) } }, Feel.None, 0.9f),
                            contentAlignment = Alignment.Center,
                        ) { NavIcon(icon, tint, r) }
                    }
                }
            }
            if (backAlpha > 0.01f) Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = backAlpha; val s = 0.7f + 0.3f * backAlpha; scaleX = s; scaleY = s }
                    .background(P.sky, androidx.compose.foundation.shape.RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = P.onHero, modifier = Modifier.size(22.dp)) }
        }
        // Flip the rail to the other edge (for left- or right-thumb use).
        Spacer(Modifier.height(gap))
        Box(
            Modifier.size(flipSize).press({ haptics.select(); onFlip() }, Feel.Select, 0.88f)
                .background(Color.White.copy(alpha = 0.06f), com.student.amizoneplus.ui.kit.SquircleShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (right) Icons.AutoMirrored.Outlined.KeyboardArrowLeft else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                "Move the nav to the other side", tint = Color(0xFFDCDCE0), modifier = Modifier.size(20.dp))
        }
        }
    }
}
