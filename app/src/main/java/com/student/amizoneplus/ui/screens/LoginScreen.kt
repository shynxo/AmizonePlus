package com.student.amizoneplus.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.student.amizoneplus.data.AmizoneException
import com.student.amizoneplus.data.Credentials
import com.student.amizoneplus.data.PetLook
import com.student.amizoneplus.ui.AppViewModel
import com.student.amizoneplus.ui.kit.Caps
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.FitText
import com.student.amizoneplus.ui.kit.Rise
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.pets.PetSprites
import com.student.amizoneplus.ui.pets.Species
import com.student.amizoneplus.ui.pets.drawPetArt
import com.student.amizoneplus.ui.pets.petArt
import com.student.amizoneplus.ui.shell.clearOfSides
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What the cat on the login screen is up to. */
private enum class Mood { Waiting, Watching, Peeking, NotLooking, Busy, Oops }

private fun Mood.frames(): List<String> = when (this) {
    Mood.Waiting -> listOf("sit0", "sit0", "sit0", "sit_blink", "sit0", "sit1", "sit0", "sit0")
    Mood.Watching -> listOf("sit_up", "sit_up", "sit_up", "sit_up", "sit0")
    Mood.Peeking -> listOf("sit_happy")
    Mood.NotLooking -> listOf("sit_blink") // eyes shut while you type your password
    Mood.Busy -> listOf("run0", "run1")
    Mood.Oops -> listOf("meow", "sit0", "meow", "sit0")
}

/**
 * Sign in: the app's colour hero and sheet, with the cat waiting on the sheet's edge. It shuts
 * its eyes while your password is being typed. Short, wide screens put the two side by side.
 */
@Composable
fun LoginScreen(vm: AppViewModel, ctxError: String?) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val focus = LocalFocusManager.current
    // (Your ID survives turning the phone; the password is never put in saved state.)
    var user by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var inUser by remember { mutableStateOf(false) }
    var inPass by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }

    fun fail(m: String) {
        error = m
        scope.launch { for (a in listOf(-10f, 9f, -6f, 4f, 0f)) shake.animateTo(a, tween(70, easing = Motion.standard)) }
    }
    fun submit() {
        if (busy) return
        if (user.isBlank() || pass.isEmpty()) { fail("Enter your Amizone ID and password."); haptics.warning(); return }
        busy = true; error = null; focus.clearFocus()
        scope.launch {
            try {
                vm.signIn(Credentials(user.trim(), pass))
            } catch (e: AmizoneException) {
                fail(e.message ?: "Sign in failed."); haptics.error()
            } catch (e: Exception) {
                fail(e.message ?: "Sign in failed."); haptics.error()
            } finally {
                busy = false
            }
        }
    }

    val problem = error ?: ctxError
    val mood = when {
        busy -> Mood.Busy
        inPass -> if (show) Mood.Peeking else Mood.NotLooking
        inUser -> Mood.Watching
        problem != null -> Mood.Oops
        else -> Mood.Waiting
    }

    val form: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(L.block)) {
            Rise(1) {
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { translationX = shake.value * density }.background(P.card, SquircleShape(L.radius)).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Field("Amizone ID", user, { user = it; error = null }, Icons.Outlined.Person, { inUser = it }, inUser,
                        KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next), KeyboardActions(onNext = { focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }))
                    Field("Password", pass, { pass = it; error = null }, Icons.Outlined.Lock, { inPass = it }, inPass,
                        KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go), KeyboardActions(onGo = { submit() }),
                        if (show) VisualTransformation.None else PasswordVisualTransformation()) {
                        Box(Modifier.size(48.dp).semantics { contentDescription = if (show) "Hide password" else "Show password" }.press({ show = !show }, Feel.Select, 0.88f), contentAlignment = Alignment.Center) {
                            Icon(if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null, tint = P.sub, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
            AnimatedVisibility(problem != null, enter = fadeIn(tween(220)) + expandVertically(tween(320, easing = Motion.emphasized)), exit = fadeOut(tween(120)) + shrinkVertically(tween(220))) {
                var last by remember { mutableStateOf("") }
                problem?.let { last = it }
                Row(Modifier.fillMaxWidth().background(P.badSoft, SquircleShape(20.dp)).padding(horizontal = 16.dp, vertical = 13.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.ErrorOutline, null, tint = P.bad, modifier = Modifier.size(20.dp))
                    T(last, Type.body.copy(lineHeight = 20.sp), modifier = Modifier.weight(1f), maxLines = 12)
                }
            }
            Rise(2) {
                Row(
                    Modifier.fillMaxWidth().height(58.dp).press(if (busy) null else ::submit, Feel.Press).background(P.sun, SquircleShape(50)),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (busy) CircularProgressIndicator(color = P.onHero, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    else T("Sign in", Type.label, color = P.onHero)
                }
            }
            Rise(3) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).press({
                        if (user.isBlank() || pass.isEmpty()) { fail("Enter your Amizone ID and password first so the app can remember them."); haptics.warning() }
                        else vm.openWebLogin(Credentials(user.trim(), pass))
                    }).border(1.2.dp, P.line, SquircleShape(50)).padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) { FitText("Use the Amizone website instead", Type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)) }
            }
            Rise(4) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Lock, null, tint = P.faint, modifier = Modifier.padding(top = 1.dp).size(14.dp))
                    T("Your password is encrypted on this phone (Android Keystore) and sent only to s.amizone.net.", Type.caption, faint = true)
                }
            }
        }
    }

    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    BoxWithConstraints(Modifier.fillMaxSize().background(P.sun)) {
        if (maxWidth > maxHeight) Row(Modifier.fillMaxSize().clearOfSides()) {
            Box(Modifier.weight(1f).fillMaxHeight().padding(top = top)) {
                Greeting(typing, Modifier.align(Alignment.CenterStart).padding(start = 32.dp, end = 16.dp, bottom = 72.dp))
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(26.dp).background(P.onHero.copy(alpha = 0.12f)))
                Cat(mood, Modifier.align(Alignment.BottomEnd).padding(bottom = 26.dp, end = 36.dp))
            }
            Column(
                Modifier.weight(1f).fillMaxHeight().background(P.sheet, SquircleShape(topStart = L.sheetRadius, bottomStart = L.sheetRadius))
                    .imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = top + 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) { form(Modifier.widthIn(max = 460.dp)) }
        } else {
            val h = maxHeight
            val d = LocalDensity.current
            var greetH by remember { mutableIntStateOf(0) }
            var formH by remember { mutableIntStateOf(0) }
            // One scroll for everything, so the fields stay reachable over the keyboard. The hero
            // takes whatever the form leaves, and tightens while the keyboard is up.
            Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
                val space = if (typing) 0.dp else (h - with(d) { (greetH + formH).toDp() } - top - 22.dp - 66.dp).coerceIn(0.dp, h * 0.3f)
                val gap by androidx.compose.animation.core.animateDpAsState(space, Motion.soft(), label = "gap")
                Box(Modifier.fillMaxWidth().padding(top = top + 22.dp)) {
                    Greeting(typing, Modifier.padding(start = 26.dp, end = 26.dp, bottom = 66.dp + gap).onSizeChanged { greetH = it.height })
                    Cat(mood, Modifier.align(Alignment.BottomEnd).padding(end = 34.dp))
                }
                Column(
                    Modifier.fillMaxWidth().onSizeChanged { formH = it.height }.background(P.sheet, SquircleShape(topStart = L.sheetRadius, topEnd = L.sheetRadius))
                        .navigationBarsPadding().padding(start = L.page, end = L.page, top = 22.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { form(Modifier.widthIn(max = 520.dp)) }
            }
        }
    }
}

@Composable
private fun Greeting(small: Boolean, modifier: Modifier) {
    @Composable
    fun away(content: @Composable () -> Unit) =
        AnimatedVisibility(!small, enter = fadeIn(tween(260, 80)) + expandVertically(tween(360, easing = Motion.emphasized)), exit = fadeOut(tween(120)) + shrinkVertically(tween(300, easing = Motion.emphasized))) { content() }
    Column(modifier) {
        away { Rise(0) {
            Box(Modifier.padding(bottom = 18.dp).size(64.dp).background(P.onHero, SquircleShape(21.dp)), contentAlignment = Alignment.Center) {
                T("A+", Type.headline, color = P.sun)
            }
        } }
        Rise(1) { FitText("WELCOME", Type.hero, P.onHero) }
        away { Column { Rise(2) {
            T("Sign in with your Amizone account. You'll only need to do this once.", Type.body, color = P.onHero.copy(alpha = 0.78f), modifier = Modifier.padding(top = 4.dp))
        }
        Rise(3) { T("a Shynxo production ✦", Type.caption, color = P.onHero.copy(alpha = 0.6f), modifier = Modifier.padding(top = 10.dp)) } } }
    }
}

private const val CAT_PX = 2.6f * PetSprites.FINE

@Composable
private fun Cat(mood: Mood, modifier: Modifier) {
    var n by remember(mood) { mutableIntStateOf(0) }
    LaunchedEffect(mood) { while (true) { delay(if (mood == Mood.Busy) 120 else 340); n++ } }
    val frames = mood.frames()
    Canvas(modifier.size(width = (PetSprites.W * CAT_PX).dp, height = (PetSprites.H * CAT_PX).dp)) {
        drawPetArt(petArt(Species.Cat, frames[n % frames.size], PetLook()), CAT_PX * density, flip = mood != Mood.Busy, at = Offset(0f, 1f))
    }
}

/** One box of the form: icon, a small label that stays put, and what you type under it. */
@Composable
private fun Field(
    label: String, value: String, onChange: (String) -> Unit, icon: ImageVector, onFocus: (Boolean) -> Unit, on: Boolean,
    keys: KeyboardOptions, actions: KeyboardActions, mask: VisualTransformation = VisualTransformation.None, end: (@Composable () -> Unit)? = null,
) {
    val ring by androidx.compose.animation.animateColorAsState(if (on) P.sun else Color.Transparent, tween(220), label = "ring")
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().onFocusChanged { onFocus(it.isFocused) }.semantics { contentDescription = label },
        singleLine = true, textStyle = Type.label.copy(color = P.text, fontSize = 17.sp, lineHeight = 22.sp), cursorBrush = SolidColor(P.text),
        keyboardOptions = keys, keyboardActions = actions, visualTransformation = mask,
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 68.dp).background(P.cardRaised, SquircleShape(21.dp)).border(1.6.dp, ring, SquircleShape(21.dp))
                    .padding(start = 18.dp, end = if (end != null) 8.dp else 18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(icon, null, tint = if (on) P.text else P.sub, modifier = Modifier.size(22.dp))
                Column(Modifier.weight(1f).padding(vertical = 11.dp)) {
                    Caps(label, P.sub)
                    Box(Modifier.padding(top = 3.dp)) { inner() }
                }
                end?.invoke()
            }
        },
    )
}
