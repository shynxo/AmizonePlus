package com.student.amizoneplus.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.student.amizoneplus.logic.Clash
import com.student.amizoneplus.logic.shortCourseName
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.SquircleShape
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.Motion
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun dayWord(ms: Long, now: Long) = when {
    sameDay(ms, now) -> "today"
    sameDay(ms, now + 86_400_000L) -> "tomorrow"
    else -> "on " + SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(ms))
}

private fun short(name: String) = shortCourseName(name).replace("OOPS", "OOPs")

/**
 * Pops in when two or more classes sit in the same slot: which ones, how they overlap (one bar
 * per class on a shared time axis), and what to do about it. "Message the CR" opens Android's
 * share sheet with the details filled in; nothing is sent until you pick someone and send it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClashBanner(clash: Clash, now: Long, onDismiss: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val haptics = LocalHaptics.current
    val pop = remember(clash.id) { Animatable(0f) }
    val shake = remember(clash.id) { Animatable(0f) }
    LaunchedEffect(clash.id) {
        kotlinx.coroutines.delay(320)
        haptics.warning()
        pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f))
        for (a in listOf(-14f, 12f, -8f, 5f, 0f)) shake.animateTo(a, tween(80, easing = Motion.standard))
    }
    val names = clash.classes.map { short(it.name) }.distinct()
    val list = if (names.size <= 2) names.joinToString(" and ") else names.dropLast(1).joinToString(", ") + " and " + names.last()
    val day = dayWord(clash.from, now)
    Column(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                val k = pop.value
                alpha = (k * 1.6f).coerceIn(0f, 1f)
                val sc = 0.86f + 0.14f * k; scaleX = sc; scaleY = sc
                translationY = -26.dp.toPx() * (1f - k)
            }
            .background(P.coral, SquircleShape(28.dp)).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(38.dp).graphicsLayer { rotationZ = shake.value }.background(P.onHero, SquircleShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.PriorityHigh, null, tint = P.coral, modifier = Modifier.size(21.dp))
            }
            T(if (clash.classes.size == 2) "TWO CLASSES, ONE SLOT" else "${clash.classes.size} CLASSES, ONE SLOT", Type.title, color = P.onHero, modifier = Modifier.weight(1f))
        }
        T("$list overlap $day, and you can't be in both rooms. Contact your CR immediately so it gets fixed before class.",
            Type.body, color = P.onHero.copy(alpha = 0.85f), modifier = Modifier.padding(top = 10.dp))
        // One bar per class on the same time axis: where they stack is the problem.
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val span = (clash.to - clash.from).coerceAtLeast(1L).toFloat()
            clash.classes.forEachIndexed { i, c ->
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        T(short(c.name), Type.label, color = P.onHero, maxLines = 1, modifier = Modifier.weight(1f).padding(end = 10.dp))
                        T(hm(c.startMs) + " – " + hm(c.endMs), Type.caption, color = P.onHero.copy(alpha = 0.75f), maxLines = 1)
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 5.dp).height(8.dp).background(P.onHero.copy(alpha = 0.12f), SquircleShape(50))) {
                        val x = maxWidth * ((c.startMs - clash.from) / span)
                        val w = maxWidth * ((c.endMs - c.startMs) / span)
                        Box(Modifier.offset(x = x).width((w * pop.value.coerceIn(0f, 1f)).coerceAtLeast(8.dp)).height(8.dp)
                            .background(if (i % 2 == 0) P.onHero else P.cream, SquircleShape(50)))
                    }
                }
            }
        }
        FlowRow(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.press({
                val when_ = SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(clash.from))
                val lines = clash.classes.joinToString("\n") { c -> "• ${c.name} (${c.code}), ${hm(c.startMs)} – ${hm(c.endMs)}" + (if (c.room.isNotBlank()) ", room ${c.room}" else "") }
                val text = "Hi! Amizone has these classes at the same time on $when_:\n$lines\nCould you please get this sorted with the faculty?"
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
                runCatching { ctx.startActivity(android.content.Intent.createChooser(send, "Message your CR")) }
            }, Feel.Press, 0.95f).background(P.onHero, SquircleShape(50)).padding(horizontal = 20.dp, vertical = 12.dp)) {
                T("Message the CR →", Type.label, color = P.coralSoft, maxLines = 1)
            }
            if (onDismiss != null) Box(Modifier.press(onDismiss, Feel.Select, 0.95f).background(P.onHero.copy(alpha = 0.12f), SquircleShape(50)).padding(horizontal = 20.dp, vertical = 12.dp)) {
                T("Already did", Type.label, color = P.onHero, maxLines = 1)
            }
        }
    }
}
