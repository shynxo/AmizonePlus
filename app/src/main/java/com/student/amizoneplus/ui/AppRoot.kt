package com.student.amizoneplus.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.student.amizoneplus.data.AmizoneClient
import com.student.amizoneplus.logic.badgeShelf
import com.student.amizoneplus.ui.screens.AuthedWebPage
import com.student.amizoneplus.ui.screens.BadgeGallery
import com.student.amizoneplus.ui.screens.Celebration
import com.student.amizoneplus.ui.screens.StudyScreen
import com.student.amizoneplus.ui.screens.StudySource
import com.student.amizoneplus.ui.screens.LoginScreen
import com.student.amizoneplus.ui.screens.MoreScreen
import com.student.amizoneplus.ui.screens.QuickMenuOverlay
import com.student.amizoneplus.ui.screens.ScheduleScreen
import com.student.amizoneplus.ui.screens.SubjectsScreen
import com.student.amizoneplus.ui.screens.TodayScreen
import com.student.amizoneplus.ui.screens.WebLoginSheet
import com.student.amizoneplus.ui.shell.ErrorBanner
import com.student.amizoneplus.ui.shell.LocalMenu
import com.student.amizoneplus.ui.shell.MenuController
import com.student.amizoneplus.ui.shell.BottomNav
import com.student.amizoneplus.ui.shell.Route
import com.student.amizoneplus.ui.theme.Haptics
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

@Composable
fun AppRoot(vm: AppViewModel) {
    // Light/dark follows the phone; a change recreates the activity, so this runs first.
    com.student.amizoneplus.ui.theme.P.applyTheme(androidx.compose.foundation.isSystemInDarkTheme())
    val s by vm.state.collectAsStateWithLifecycle()
    val view = LocalView.current
    val haptics = remember { Haptics(view) { vm.state.value.settings.haptics } }

    CompositionLocalProvider(LocalHaptics provides haptics) {
        LaunchedEffect(Unit) {
            vm.feedback.collect {
                when (it) {
                    Feedback.Success -> haptics.success()
                    Feedback.Warning -> haptics.warning()
                    Feedback.Error -> haptics.error()
                }
            }
        }

        // Before you're signed in the top of the screen is always a bright colour: dark icons.
        val window = androidx.activity.compose.LocalActivity.current?.window
        if (s.status == Status.SignedOut) androidx.compose.runtime.SideEffect {
            window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = true }
        }
        Box(Modifier.fillMaxSize().background(P.canvas)) {
            when (s.status) {
                Status.Booting -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = P.skyInk) }
                // The first-install tour hands over to the login screen: same colour, same cat.
                Status.SignedOut -> AnimatedContent(s.intro, transitionSpec = {
                    (fadeIn(tween(420, 60)) + slideInVertically(tween(620, easing = Motion.emphasized)) { it / 14 }) togetherWith fadeOut(tween(300))
                }, label = "intro") { intro ->
                    if (intro) com.student.amizoneplus.ui.screens.Onboarding(vm::introDone) else LoginScreen(vm, s.error)
                }
                Status.SignedIn -> Main(vm, s)
            }
            if (s.webLoginOpen) {
                val c = vm.pendingCredentials()
                WebLoginSheet(c?.username, c?.password, onDone = vm::webLoginFinished, onClose = vm::closeWebLogin)
            }
        }
    }
}

@Composable
private fun Main(vm: AppViewModel, s: UiState) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    var route by remember { mutableStateOf(Route.Today) }
    var studyFocus by remember { mutableStateOf<String?>(null) } // a course code to open on the Study tab
    var study by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(StudySource.Lms) }
    val nexacad = remember { com.student.amizoneplus.ui.screens.NexacadState() }
    var file by remember { mutableStateOf<String?>(null) } // a Nexacad file being read
    var lastFile by remember { mutableStateOf<String?>(null) }
    var web by remember { mutableStateOf<Pair<String, String>?>(null) }
    var gallery by remember { mutableStateOf(false) }
    var studio by remember { mutableStateOf<com.student.amizoneplus.ui.pets.Species?>(null) } // the pet being dressed up
    var lastStudio by remember { mutableStateOf(com.student.amizoneplus.ui.pets.Species.Cat) }
    var scheduleFocus by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf(false) }
    var resultsAt by remember { mutableStateOf<Int?>(null) } // the semester to open at; null = the latest
    var lastWeb by remember { mutableStateOf<Pair<String, String>?>(null) }
    val hazeState = rememberHazeState()
    // The pets live across the whole app; this is their world.
    val pets = remember { com.student.amizoneplus.ui.pets.PetWorld() }

    // Quick menu: one progress value (0 = closed, 1 = open) drives the whole choreography.
    var menuMounted by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val m = remember { Animatable(0f) }
    // The screen's ease-back and the blur run on their own smooth curve (the rows' timer is linear).
    val z = remember { Animatable(0f) }
    // The menu blurs everything below it: screens, status bar and nav.
    val menuHaze = rememberHazeState()
    // Where the menu button that opened the menu sits (the close button lands exactly there).
    var menuAnchor by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    // Backdrop (blur + slight ease-back of the screen) on one soft, no-overshoot spring;
    // the rows bounce in on their own springs inside the overlay.
    fun openMenu() {
        if (menuOpen) return
        haptics.expand(); menuMounted = true; menuOpen = true
        scope.launch { z.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.82f, stiffness = 360f)) }
    }
    fun closeMenu(after: (() -> Unit)? = null) {
        if (!menuOpen) { after?.invoke(); return }
        haptics.collapse(); menuOpen = false
        scope.launch {
            // Rows fold back first (~0.2 s), the backdrop follows and settles; then unmount.
            z.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 420f))
            if (!menuOpen) menuMounted = false
            after?.invoke()
        }
    }
    BackHandler(enabled = menuOpen) { closeMenu() }

    // Settings / About is an overlay, not a tab: it grows out of the avatar you tapped
    // (a yellow squircle that expands to fill the screen, then the page fades in) and
    // shrinks back into it. `aboutOpen` is where we're heading; `aboutShown` stays true
    // until the closing animation has finished.
    var aboutOpen by remember { mutableStateOf(false) }
    var aboutShown by remember { mutableStateOf(false) }
    var aboutOrigin by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val reveal = remember { Animatable(0f) }
    fun openAbout(origin: androidx.compose.ui.geometry.Rect? = null) {
        if (origin != null) aboutOrigin = origin
        if (aboutOpen) return
        aboutOpen = true; aboutShown = true; haptics.expand()
        scope.launch { reveal.animateTo(1f, tween(600, easing = androidx.compose.animation.core.CubicBezierEasing(0.45f, 0f, 0.2f, 1f))) } // even growth, soft landing (like Telegram)
    }
    fun closeAbout() {
        if (!aboutOpen) return
        aboutOpen = false; haptics.collapse()
        scope.launch {
            reveal.animateTo(0f, tween(480, easing = androidx.compose.animation.core.CubicBezierEasing(0.3f, 0f, 0.2f, 1f)))
            if (!aboutOpen) aboutShown = false
        }
    }
    pets.route = if (aboutShown) Route.More else route

    fun go(r: Route) {
        if (menuOpen) closeMenu()
        if (r == Route.More) openAbout() else { closeAbout(); route = r }
    }
    BackHandler(enabled = aboutOpen && !menuOpen) { closeAbout() }
    val openWeb: (String, String) -> Unit = { url, title -> web = url to title }

    val banner: (@Composable () -> Unit)? = s.error?.let { err ->
        if (s.humanCheck) { { com.student.amizoneplus.ui.shell.HumanCheckBanner { vm.openWebLogin() } } }
        else { { ErrorBanner(err, if (s.needsWebLogin) "Sign in →" else "Retry") { if (s.needsWebLogin) vm.openWebLogin() else vm.refresh(true) } } }
    }

    // Pets hit the books while you're in class.
    pets.inClass = remember(s.data, route) {
        val now = System.currentTimeMillis()
        s.data?.schedule.orEmpty().any { now in it.startMs until it.endMs }
    }

    pets.switchTab = { r -> go(r) }

    // Updates from GitHub Releases: checked quietly on launch (every few hours at most),
    // or on demand from More → About.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var update by remember { mutableStateOf<com.student.amizoneplus.data.Updater.Release?>(null) }
    LaunchedEffect(Unit) {
        val u = com.student.amizoneplus.data.Updater
        if (u.enabled && u.shouldAutoCheck(ctx)) {
            kotlinx.coroutines.delay(2500) // let the first refresh go first
            runCatching { u.check() }.onSuccess { r ->
                u.markChecked(ctx)
                if (r != null && !u.snoozed(ctx, r.version)) update = r
            }
        }
    }
    val checkUpdates: () -> Unit = {
        val u = com.student.amizoneplus.data.Updater
        if (!u.enabled) android.widget.Toast.makeText(ctx, "Updates aren't set up in this build.", android.widget.Toast.LENGTH_SHORT).show()
        else scope.launch {
            runCatching { u.check() }
                .onSuccess { r ->
                    u.markChecked(ctx)
                    if (r != null) update = r
                    else android.widget.Toast.makeText(ctx, "You're on the latest version (v${u.current}).", android.widget.Toast.LENGTH_SHORT).show()
                }
                .onFailure { android.widget.Toast.makeText(ctx, it.message ?: "Couldn't check for updates.", android.widget.Toast.LENGTH_SHORT).show() }
        }
    }
    CompositionLocalProvider(
        LocalMenu provides MenuController(menuOpen, ::openMenu, { closeMenu() }) { r -> if (!menuMounted) menuAnchor = r },
        com.student.amizoneplus.ui.pets.LocalPetWorld provides pets,
        com.student.amizoneplus.ui.shell.LocalRailRight provides s.settings.railRight,
    ) {
        Box(Modifier.fillMaxSize()) {
          // Everything here (screens + status bar + nav) is what the quick menu blurs.
          // (Not over Nexacad's page: re-capturing it on every frame is what made it scroll badly.)
          val onWeb = route == Route.Study && study == StudySource.Nexacad && !aboutShown
          Box(Modifier.fillMaxSize().then(if (onWeb && !menuMounted) Modifier else Modifier.hazeSource(menuHaze))) {
            // Everything under the nav is a blur source for the nav's progressive blur.
            Box(Modifier.fillMaxSize().then(if (onWeb) Modifier else Modifier.hazeSource(hazeState))) {
                // Swipe left / right on any free space to move between tabs. Rows that scroll
                // sideways (day chips, the Timetable/Exams toggle, the nav) keep their own swipes.
                val swipe = remember { Animatable(0f) }
                val routeNow by androidx.compose.runtime.rememberUpdatedState(route)
                val swipeEnabled = !menuMounted && web == null && file == null && !gallery && !results && studio == null && !aboutShown
                Box(Modifier.fillMaxSize()
                    .pointerInput(swipeEnabled) {
                        if (!swipeEnabled) return@pointerInput
                        var total = 0f
                        val threshold = 72.dp.toPx()
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragCancel = { scope.launch { swipe.animateTo(0f, androidx.compose.animation.core.spring(0.8f, 320f)) } },
                            onDragEnd = {
                                val tabs = com.student.amizoneplus.ui.shell.TABS.map { it.first }
                                val i = tabs.indexOf(routeNow)
                                val next = when {
                                    total < -threshold && i < tabs.lastIndex -> tabs[i + 1]
                                    total > threshold && i > 0 -> tabs[i - 1]
                                    else -> null
                                }
                                if (next != null) { haptics.select(); go(next) }
                                scope.launch { swipe.animateTo(0f, androidx.compose.animation.core.spring(0.8f, 320f)) }
                            },
                        ) { ch, dx ->
                            ch.consume()
                            total += dx
                            val navTabs = com.student.amizoneplus.ui.shell.TABS.map { it.first }
                            val i = navTabs.indexOf(routeNow)
                            val atEdge = (i <= 0 && total > 0) || (i == navTabs.lastIndex && total < 0)
                            scope.launch { swipe.snapTo(total * (if (atEdge) 0.1f else 0.28f)) }
                        }
                    }
                    .graphicsLayer {
                        // (No ease-back under the menu: its close button must sit exactly on the page's menu button.)
                        translationX = swipe.value
                    }) {
                    AnimatedContent(
                        route,
                        transitionSpec = {
                            // Slides the way the tabs are laid out: right-hand tabs come in from the right.
                            val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (fadeIn(tween(240, easing = Motion.emphasized)) + slideInHorizontally(tween(420, easing = Motion.emphasized)) { dir * it / 7 }) togetherWith
                                (fadeOut(tween(160)) + slideOutHorizontally(tween(320, easing = Motion.emphasized)) { -dir * it / 10 })
                        },
                        label = "route",
                    ) { r ->
                        CompositionLocalProvider(com.student.amizoneplus.ui.pets.LocalPetRoute provides r) {
                        when (r) {
                            Route.Today -> TodayScreen(s, ::go, { vm.refresh(true) }, { gallery = true }, banner, vm::emailPassword, vm::clashDone) { rect -> openAbout(rect) }
                            Route.Subjects -> SubjectsScreen(s, { vm.refresh(true) }, { code -> studyFocus = code; go(Route.Study) }, vm::updateSettings, banner)
                            Route.Study -> StudyScreen(vm, s, study, { study = it }, nexacad, { file = it }, studyFocus, { studyFocus = null }, openWeb)
                            Route.Schedule -> ScheduleScreen(s, { vm.refresh(true) }, banner, scheduleFocus) { scheduleFocus = null }
                            Route.More -> Unit // shown as an overlay (below)
                        }
                        }
                    }
                }
                if (aboutShown) AboutReveal({ reveal.value }, aboutOrigin) {
                    CompositionLocalProvider(com.student.amizoneplus.ui.pets.LocalPetRoute provides Route.More) {
                        MoreScreen(s, { vm.refresh(true) }, vm::updateSettings, { gallery = true }, openWeb, vm::signOut, banner, { resultsAt = it; results = true }, vm::showWhatsNew, checkUpdates, vm::emailPassword, onClose = { closeAbout() }, onPet = { studio = it; lastStudio = it })
                    }
                }
            }
            if (!onWeb) com.student.amizoneplus.ui.shell.StatusBlur(hazeState)
            com.student.amizoneplus.ui.shell.BottomNav(if (aboutOpen) Route.More else route, ::go, hazeState, onBack = { closeAbout() }, plain = onWeb,
                railRight = s.settings.railRight, onFlipRail = { vm.updateSettings { it.copy(railRight = !it.railRight) } })
          }
            // Pets roam above the screens and the nav (so they can be carried onto a tab).
            com.student.amizoneplus.ui.pets.PetLayer(pets, s.settings, active = !menuMounted && web == null && file == null && !gallery && studio == null && s.celebrate.isEmpty() && !s.whatsNew)

            if (menuMounted) QuickMenuOverlay(menuOpen, { z.value }, menuAnchor, menuHaze, { closeMenu() }) { path, title ->
                // Sections the app already shows natively open in the app's own UI.
                when (path.lowercase()) {
                    "/examination/examschedule" -> { scheduleFocus = "exams"; go(Route.Schedule) }
                    "/timetable/home" -> { scheduleFocus = "classes"; go(Route.Schedule) }
                    "/examination/examination" -> { resultsAt = null; results = true }
                    else -> web = (AmizoneClient.BASE + path) to title
                }
            }

            // Status-bar icons: light over the dark home, dark over bright hero colours.
            val window = androidx.activity.compose.LocalActivity.current?.window
            val view = androidx.compose.ui.platform.LocalView.current
            val shown = if (aboutOpen) Route.More else route
            val overlay = web != null || file != null || gallery || results || studio != null || s.whatsNew || s.celebrate.isNotEmpty()
            val lightBars = if (if (web != null || file != null) true else if (overlay) com.student.amizoneplus.ui.shell.overlayDark.value else shown == Route.Today || com.student.amizoneplus.ui.shell.heroScrolledAway[shown] == true) !P.cur.dark else true
            androidx.compose.runtime.SideEffect {
                window?.let { androidx.core.view.WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = lightBars }
            }

            AnimatedVisibility(web != null, enter = slideInVertically(tween(380, easing = Motion.emphasized)) { it } + fadeIn(), exit = slideOutVertically(tween(260)) { it } + fadeOut()) {
                // Keep the last page drawn while it slides away.
                web?.let { lastWeb = it }
                lastWeb?.let { (url, title) -> androidx.compose.runtime.key(url) { AuthedWebPage(url, title, vm::relogin) { web = null } } }
            }
            AnimatedVisibility(file != null, enter = slideInVertically(tween(380, easing = Motion.emphasized)) { it } + fadeIn(), exit = slideOutVertically(tween(260)) { it } + fadeOut()) {
                file?.let { lastFile = it }
                lastFile?.let { url -> androidx.compose.runtime.key(url) { com.student.amizoneplus.ui.screens.DriveFile(url) { file = null } } }
            }
            AnimatedVisibility(studio != null, enter = slideInVertically(tween(420, easing = Motion.emphasized)) { it } + fadeIn(tween(200)), exit = slideOutVertically(tween(280, easing = Motion.standard)) { it } + fadeOut(tween(260))) {
                com.student.amizoneplus.ui.screens.PetStudio(s.settings, lastStudio, vm::updateSettings) { haptics.collapse(); studio = null }
            }
            AnimatedVisibility(results, enter = slideInVertically(tween(420, easing = Motion.emphasized)) { it } + fadeIn(tween(200)), exit = slideOutVertically(tween(280, easing = Motion.standard)) { it } + fadeOut(tween(260))) {
                com.student.amizoneplus.ui.screens.ResultsScreen(s, resultsAt, { vm.refresh(true) }) { haptics.collapse(); results = false }
            }
            AnimatedVisibility(gallery, enter = slideInVertically(tween(420, easing = Motion.emphasized)) { it } + fadeIn(tween(200)), exit = slideOutVertically(tween(280, easing = Motion.standard)) { it } + fadeOut(tween(260))) {
                val shelf = remember(s.data, s.settings.threshold, s.earnedBadges) { badgeShelf(s.data, s.settings.threshold, s.earnedBadges) }
                BadgeGallery(shelf) { gallery = false }
            }
            AnimatedVisibility(s.whatsNew, enter = slideInVertically(tween(520, easing = Motion.emphasized)) { it } + fadeIn(tween(200)), exit = slideOutVertically(tween(420, easing = Motion.standard)) { it } + fadeOut(tween(380))) {
                com.student.amizoneplus.ui.screens.WhatsNew(s.settings, vm::introDone)
            }
            // (New badges wait until you've seen what's new.)
            if (s.celebrate.isNotEmpty() && !s.whatsNew) Celebration(s.celebrate, vm::dismissCelebration) { vm.dismissCelebration(); gallery = true }
            update?.takeIf { !s.whatsNew }?.let { r ->
                com.student.amizoneplus.ui.screens.UpdateSheet(r) {
                    com.student.amizoneplus.data.Updater.snooze(ctx, r.version); update = null
                }
            }
        }
    }
}

/**
 * The Settings / About reveal, after Telegram's theme switch: the page appears inside a
 * circle that grows out of the avatar you tapped, its rim a wide soft feather rather than
 * a hard edge, until it covers the screen. Closing shrinks it back into the avatar.
 */
@Composable
private fun AboutReveal(progress: () -> Float, origin: androidx.compose.ui.geometry.Rect?, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                val c = origin?.center ?: androidx.compose.ui.geometry.Offset(size.width - 48.dp.toPx(), 140.dp.toPx())
                val feather = 140.dp.toPx()
                // Far enough to clear the furthest corner, rim included.
                val far = listOf(Offset(0f, 0f), Offset(size.width, 0f), Offset(0f, size.height), Offset(size.width, size.height))
                    .maxOf { (it - c).getDistance() } + feather
                val r = (far * progress()).coerceAtLeast(0.01f)
                val inner = ((r - feather) / r).coerceIn(0f, 1f)
                drawContent()
                drawRect(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        0f to Color.Black, inner to Color.Black, 1f to Color.Transparent,
                        center = c, radius = r,
                    ),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                )
            },
    ) { content() }
}
