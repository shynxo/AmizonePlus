package com.student.amizoneplus.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.student.amizoneplus.data.Course
import com.student.amizoneplus.logic.Nexacad
import com.student.amizoneplus.logic.shortCourseName
import com.student.amizoneplus.ui.AppViewModel
import com.student.amizoneplus.ui.UiState
import com.student.amizoneplus.ui.kit.Caps
import com.student.amizoneplus.ui.kit.CircleButton
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.FitText
import com.student.amizoneplus.ui.kit.SearchPill
import com.student.amizoneplus.ui.kit.Segmented
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.StickerWall
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.shell.MenuButton
import com.student.amizoneplus.ui.shell.isWide
import com.student.amizoneplus.ui.shell.railEndInset
import com.student.amizoneplus.ui.shell.railInset
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type

/** Where the Study Material tab is looking. */
enum class StudySource(val label: String) { Lms("LMS"), Nexacad("Nexacad") }

/** The Study Material tab: the college LMS and Nexacad, side by side. */
@Composable
fun StudyScreen(
    vm: AppViewModel, s: UiState, source: StudySource, onSource: (StudySource) -> Unit,
    nexacad: NexacadState, onFile: (String) -> Unit,
    focusCode: String?, onFocusHandled: () -> Unit, openWeb: (String, String) -> Unit,
) {
    val header: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FitText("STUDY MATERIAL", Type.display, P.onHero, Modifier.weight(1f), min = 24f)
            MenuButton()
        }
        Segmented(StudySource.entries.map { it to it.label }, source, onSource, Modifier.padding(top = 16.dp),
            bg = P.onHero.copy(alpha = 0.1f), active = P.cream, idle = P.onHero.copy(alpha = 0.7f))
    }
    AnimatedContent(source, transitionSpec = { fadeIn(tween(260, 60, Motion.emphasized)) togetherWith fadeOut(tween(140)) }, label = "study") { src ->
        when (src) {
            StudySource.Lms -> LmsScreen(vm, s, focusCode, onFocusHandled, openWeb, header)
            StudySource.Nexacad -> NexacadScreen(s, nexacad, onFile, focusCode, onFocusHandled, header)
        }
    }
}

/**
 * Nexacad in its own window: the search box filters its live list of subjects, your own subjects are
 * one tap away, and inside a subject the top shrinks to a title so its files get the room.
 */
@Composable
private fun NexacadScreen(s: UiState, st: NexacadState, onFile: (String) -> Unit, focusCode: String?, onFocusHandled: () -> Unit, header: @Composable () -> Unit) {
    val focus = LocalFocusManager.current
    val courses = s.data?.courses.orEmpty()
    val wide = isWide()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp

    fun open(c: Course) {
        focus.clearFocus()
        st.query = Nexacad.words(c.name) // what the list shows if this code isn't its page
        st.open(Nexacad.course(c.code), c.name)
    }

    LaunchedEffect(focusCode, courses) {
        val c = courses.firstOrNull { it.code.equals(focusCode ?: return@LaunchedEffect, true) } ?: return@LaunchedEffect
        open(c); onFocusHandled()
    }
    BackHandler(enabled = !st.onList) { st.back() }

    val search: @Composable () -> Unit = {
        Column(Modifier.padding(top = 12.dp)) {
            SearchPill(st.query, { st.query = it }, "Search a subject or code", bg = P.cream, fg = P.onCream, onSearch = { focus.clearFocus() })
        }
    }
    val inside: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircleButton(Icons.AutoMirrored.Outlined.ArrowBack, { st.back() }, 48.dp)
            T(pageName(st, courses).uppercase(), Type.title, color = P.onHero, maxLines = 2, modifier = Modifier.weight(1f))
            MenuButton()
        }
    }
    val chip: @Composable (Course) -> Unit = { c ->
        Box(Modifier.press({ open(c) }, Feel.Tap, 0.94f).background(P.onHero.copy(alpha = 0.1f), SquircleShape(50)).padding(horizontal = 16.dp, vertical = 10.dp)) {
            T(shortCourseName(c.name), Type.label, color = P.onHero, maxLines = 1)
        }
    }

    if (wide) Row(Modifier.fillMaxSize().background(P.sky)) {
        Column(Modifier.weight(0.36f).fillMaxHeight().verticalScroll(rememberScrollState())
            .padding(top = top, start = maxOf(railInset(), L.page + 8.dp), end = L.page, bottom = 24.dp)) {
            header(); search()
            if (courses.isNotEmpty()) {
                Caps("YOUR SUBJECTS", P.onHero.copy(alpha = 0.7f), Modifier.padding(top = 22.dp, bottom = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { courses.forEach { chip(it) } }
            }
            StickerWall(listOf("PYQ OR CRY", "NOTES PLS", "EXAM TMRW", "ONE NIGHT STUDY", "NO CAP"), P.lilac, Modifier.padding(top = 24.dp), height = 420.dp)
        }
        NexacadWindow(st, onFile, Modifier.weight(0.64f).fillMaxHeight().padding(top = top, end = railEndInset())
            .clip(SquircleShape(topStart = L.sheetRadius, bottomStart = L.sheetRadius)))
    } else Column(Modifier.fillMaxSize().background(P.sky).padding(top = top)) {
        AnimatedContent(st.onList, Modifier.fillMaxWidth().padding(start = L.page, end = L.page, bottom = 14.dp),
            transitionSpec = { fadeIn(tween(240, 60, Motion.emphasized)) togetherWith fadeOut(tween(120)) using SizeTransform { _, _ -> tween(320, easing = Motion.emphasized) } }, label = "nexacad") { list ->
            if (list) Column {
                header(); search()
                if (courses.isNotEmpty()) Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(SquircleShape(50)).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { courses.forEach { chip(it) } }
            } else inside()
        }
        NexacadWindow(st, onFile, Modifier.fillMaxWidth().weight(1f).clip(SquircleShape(topStart = L.sheetRadius, topEnd = L.sheetRadius)))
    }
}

/** The open page's name: your own subject's if it's one of yours, else what the site calls it. */
private fun pageName(st: NexacadState, courses: List<Course>): String =
    courses.firstOrNull { st.url.substringBefore('#').substringBefore('?') == Nexacad.course(it.code) }?.name
        ?: st.title.replace(Regex("^[A-Z]+[0-9]+ "), "").substringBefore(" Notes &").substringBefore(" | ").substringBefore(" - Nexacad").ifBlank { "Nexacad" }
