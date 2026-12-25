package com.student.amizoneplus.ui.screens

import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.drawText
import com.student.amizoneplus.ui.kit.SquircleShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.student.amizoneplus.data.Settings
import com.student.amizoneplus.ui.UiState
import com.student.amizoneplus.ui.kit.Btn
import com.student.amizoneplus.ui.kit.BtnKind
import com.student.amizoneplus.ui.kit.Caps
import com.student.amizoneplus.ui.kit.CountUp
import com.student.amizoneplus.ui.kit.Feel
import com.student.amizoneplus.ui.kit.Fused
import com.student.amizoneplus.ui.kit.Ink
import com.student.amizoneplus.ui.kit.PairCards
import com.student.amizoneplus.ui.kit.Rise
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.kit.press
import com.student.amizoneplus.ui.shell.HeroPage
import com.student.amizoneplus.ui.kit.StatTile
import com.student.amizoneplus.ui.theme.L
import com.student.amizoneplus.ui.theme.LocalHaptics
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type

@Composable
private fun SettingRow(icon: ImageVector, label: String, danger: Boolean = false, onClick: (() -> Unit)? = null, right: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).press(onClick, Feel.Tap, 0.98f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, null, tint = if (danger) P.badOnInk else P.onInkSub, modifier = Modifier.size(22.dp))
        T(label, Type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), ink = true, color = if (danger) P.badOnInk else null, modifier = Modifier.weight(1f))
        if (right != null) right() else if (onClick != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = P.onInkFaint)
    }
}

@Composable
internal fun Toggle(value: Boolean, onChange: (Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    Switch(
        value, { haptics.select(); onChange(it) },
        colors = SwitchDefaults.colors(checkedTrackColor = P.lav, checkedThumbColor = P.onHero, uncheckedTrackColor = P.inkRaised, uncheckedThumbColor = P.onInkSub, uncheckedBorderColor = Color.Transparent),
    )
}

/** One pet in settings: its face and name (tap to customise), and whether it's out. */
@Composable
private fun PetRow(species: com.student.amizoneplus.ui.pets.Species, look: com.student.amizoneplus.data.PetLook, fallback: String, on: Boolean, onOpen: () -> Unit, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).press(onOpen, Feel.Tap, 0.98f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(52.dp).background(if (species == com.student.amizoneplus.ui.pets.Species.Cat) P.periSoft else P.coralSoft, SquircleShape(17.dp)), contentAlignment = Alignment.Center) {
                com.student.amizoneplus.ui.pets.PetFace(species, look, Modifier.size(40.dp))
            }
            Column(Modifier.weight(1f)) {
                // (Shrinks instead of ending in "…": cut-off text takes the tap to open itself.)
                com.student.amizoneplus.ui.kit.FitText(look.name.trim().ifEmpty { fallback }, Type.label)
                com.student.amizoneplus.ui.kit.FitText("Customise →", Type.caption, P.sub, min = 9f)
            }
        }
        Box(Modifier.padding(start = 12.dp)) { Toggle(on, onToggle) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choice(values: List<Int>, value: Int, fmt: (Int) -> String, onChange: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { v ->
            Box(Modifier.press({ onChange(v) }, Feel.Select, 0.92f).background(if (v == value) P.lav else P.inkRaised, SquircleShape(50)).padding(horizontal = 14.dp, vertical = 11.dp)) {
                Caps(fmt(v), if (v == value) P.onHero else P.onInkSub)
            }
        }
    }
}

@Composable
fun MoreScreen(
    s: UiState,
    onRefresh: () -> Unit,
    updateSettings: ((Settings) -> Settings) -> Unit,
    onBadges: () -> Unit,
    openWeb: (String, String) -> Unit,
    signOut: () -> Unit,
    banner: (@Composable () -> Unit)?,
    onResults: (Int?) -> Unit = {}, // a semester to open at, or the latest
    onWhatsNew: () -> Unit = {},
    checkUpdates: () -> Unit = {},
    getPassword: () -> String? = { null },
    onClose: (() -> Unit)? = null,
    onPet: (com.student.amizoneplus.ui.pets.Species) -> Unit = {},
) {
    val haptics = LocalHaptics.current
    var confirmOut by remember { mutableStateOf(false) }
    val p = s.data?.profile
    val sems = s.data?.results?.semesters.orEmpty()
    val latest = sems.lastOrNull()
    val st = s.settings

    val wide = com.student.amizoneplus.ui.shell.isWide()
    val shortcuts: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        SettingRow(Icons.Outlined.MilitaryTech, "Badges", onClick = onBadges)
        SettingRow(Icons.Outlined.School, "Results", onClick = { onResults(null) })
        SettingRow(Icons.Outlined.Language, "Open Amizone website", onClick = { openWeb(com.student.amizoneplus.data.AmizoneClient.BASE + "/Home", "Amizone") })
    }
    val feel: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        Caps("Feel", P.onInkFaint, Modifier.padding(bottom = 4.dp))
        SettingRow(Icons.Outlined.Vibration, "Haptic feedback", right = { Toggle(st.haptics) { v -> updateSettings { it.copy(haptics = v) } } })
        StaySignedInRow()
    }
    val notifications: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        Caps("Notifications", P.onInkFaint, Modifier.padding(top = if (wide) 0.dp else 20.dp, bottom = 4.dp))
        SettingRow(Icons.Outlined.ErrorOutline, "Low attendance alerts", right = { Toggle(st.lowAttendanceAlerts) { v -> updateSettings { it.copy(lowAttendanceAlerts = v) } } })
        SettingRow(Icons.Outlined.Alarm, "Class reminders", right = { Toggle(st.classReminders) { v -> updateSettings { it.copy(classReminders = v) } } })
        if (st.classReminders) Box(Modifier.padding(start = 38.dp, bottom = 8.dp)) {
            Choice(listOf(5, 10, 15, 30), st.reminderMinutes, { "$it min" }) { v -> updateSettings { it.copy(reminderMinutes = v) } }
        }
        SettingRow(Icons.Outlined.Description, "Exam reminders", right = { Toggle(st.examReminders) { v -> updateSettings { it.copy(examReminders = v) } } })
    }
    val targetAndPets: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
        Caps("Attendance target", P.onInkFaint, Modifier.padding(top = if (wide) 0.dp else 20.dp, bottom = 12.dp))
        Choice(com.student.amizoneplus.logic.TARGETS, st.threshold, { "$it%" }) { v -> updateSettings { it.copy(threshold = v) } }
        Caps("Pets", P.onInkFaint, Modifier.padding(top = 20.dp, bottom = 4.dp))
        PetRow(com.student.amizoneplus.ui.pets.Species.Cat, st.cat, "The cat", st.catOn, { onPet(com.student.amizoneplus.ui.pets.Species.Cat) }) { v -> updateSettings { it.withPets(cat = v) } }
        PetRow(com.student.amizoneplus.ui.pets.Species.Dog, st.dog, "The dog", st.dogOn, { onPet(com.student.amizoneplus.ui.pets.Species.Dog) }) { v -> updateSettings { it.withPets(dog = v) } }
    }
    HeroPage(
        heroColor = P.sun,
        refreshing = s.refreshing,
        onRefresh = onRefresh,
        banner = banner,
        hero = {
            // Same spot and size as the avatar on Home (52dp, statusTop + 14dp), so the
            // reveal grows out of — and shrinks back into — exactly the same square.
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Your initials take you back, just like the back button below.
                Box(Modifier.press(onClose, Feel.Select, 0.88f)) { com.student.amizoneplus.ui.kit.Avatar(p?.name ?: s.username ?: "?", P.cream, 52.dp) }
                Box(Modifier.weight(1f))
                com.student.amizoneplus.ui.shell.MenuButton()
            }
            T((p?.name ?: s.username ?: "").uppercase(), Type.display, color = P.onHero, maxLines = 2, modifier = Modifier.padding(top = 18.dp))
            T(listOfNotNull(p?.program?.ifEmpty { null }, p?.batch?.ifEmpty { null }, p?.enrollmentNo?.ifEmpty { null } ?: s.username).joinToString(" · "),
                Type.body, color = P.onHero.copy(alpha = 0.75f), modifier = Modifier.padding(top = 6.dp))
            Row(Modifier.padding(top = 18.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(latest?.let { "%.2f".format(it.cgpa) } ?: "—", "CGPA", P.onHero.copy(alpha = 0.08f), onClick = { onResults(null) })
                StatTile(latest?.let { "%.2f".format(it.sgpa) } ?: "—", "SGPA", P.onHero.copy(alpha = 0.08f), onClick = { onResults(null) })
            }
            if (wide) {
                // Tablets: your semesters as a chart, the app card, and a sticker wall.
                if (sems.isNotEmpty()) SemesterChart(sems, null, { onResults(it) }, Modifier.padding(top = 14.dp))
                Box(Modifier.padding(top = 14.dp)) { AboutCard(checkUpdates, onWhatsNew, p?.enrollmentNo, s.username, p?.email, getPassword, onHero = true) }
                com.student.amizoneplus.ui.kit.StickerWall(listOf("CGPA COPE", "RELAX", "LIT", "VIVA WHAT VIVA", "NO CAP"), P.coral,
                    Modifier.padding(top = 14.dp), height = 300.dp)
            }
        },
    ) {
      if (wide) {
        // Tablets: settings in two columns; one when the pane is too narrow for that (a phone on its side).
        val two = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 1100
        if (!two) {
            Ink(padding = 20.dp) { shortcuts() }
            Ink { feel(); Box(Modifier.height(20.dp)); notifications() }
            Ink { targetAndPets() }
            Ink(padding = 20.dp) { SettingRow(Icons.AutoMirrored.Outlined.Logout, "Sign out", danger = true, onClick = { haptics.warning(); confirmOut = true }) }
        } else Row(horizontalArrangement = Arrangement.spacedBy(L.block), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(L.block)) {
                Ink(padding = 20.dp) { shortcuts() }
                Ink { feel() }
                Ink(padding = 20.dp) { SettingRow(Icons.AutoMirrored.Outlined.Logout, "Sign out", danger = true, onClick = { haptics.warning(); confirmOut = true }) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(L.block)) {
                Ink { notifications() }
                Ink { targetAndPets() }
            }
        }
      } else {
        Rise(1) { Ink(padding = 20.dp) { shortcuts() } }
        Rise(2) {
            Ink { feel(); notifications(); targetAndPets() }
        }
        Rise(3) {
            Ink(padding = 20.dp) { SettingRow(Icons.AutoMirrored.Outlined.Logout, "Sign out", danger = true, onClick = { haptics.warning(); confirmOut = true }) }
        }
        Rise(4) { AboutCard(checkUpdates, onWhatsNew, p?.enrollmentNo, s.username, p?.email, getPassword) }
      }
    }

    if (confirmOut) AlertDialog(
        onDismissRequest = { confirmOut = false },
        title = { Text("Sign out?") },
        text = { Text("This removes your saved login and cached data from this phone.") },
        confirmButton = { TextButton({ confirmOut = false; signOut() }) { Text("Sign out", color = P.bad) } },
        dismissButton = { TextButton({ confirmOut = false }) { Text("Cancel") } },
    )
}

/**
 * Amizone now asks for a human check at every new sign-in, so the app keeps your
 * session alive in the background instead. Phones (OnePlus especially) pause that to
 * save battery unless the app is allowed to run in the background.
 */
@Composable
private fun StaySignedInRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pm = remember { ctx.getSystemService(android.os.PowerManager::class.java) }
    var allowed by remember { mutableStateOf(pm.isIgnoringBatteryOptimizations(ctx.packageName)) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { allowed = pm.isIgnoringBatteryOptimizations(ctx.packageName) }
    }
    SettingRow(
        Icons.Outlined.Alarm, "Stay signed in",
        onClick = if (allowed) null else ({
            runCatching {
                ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:" + ctx.packageName)))
            }
        }),
        right = { T(if (allowed) "On" else "Allow", Type.caption, ink = true, sub = allowed, color = if (allowed) null else P.skyInk) },
    )
    if (!allowed) T("Lets the app keep your Amizone session alive in the background, so you don't get the human check again.",
        Type.caption, ink = true, faint = true, modifier = Modifier.padding(start = 38.dp, bottom = 8.dp))
}

@Composable
private fun AboutCard(checkUpdates: () -> Unit, onWhatsNew: () -> Unit, enrollmentNo: String?, username: String?, email: String?, getPassword: () -> String?, onHero: Boolean = false) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val haptics = LocalHaptics.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "2" }
    var taps by remember { mutableStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    Ink {
        Caps("About", P.onInkFaint, Modifier.padding(bottom = 14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(52.dp).background(P.sun, SquircleShape(17.dp)), contentAlignment = Alignment.Center) {
                T("A+", Type.title, color = P.onHero)
            }
            Column(Modifier.weight(1f).press({
                taps++
                haptics.select()
                val msg = when {
                    taps >= 7 -> "You are now a developer. Just kidding. Shynxo is the developer. 🛠️"
                    taps >= 4 -> "${7 - taps} more…"
                    else -> null
                }
                if (msg != null) android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show()
                if (taps >= 7) taps = 0
            }, Feel.Select, 0.97f)) {
                T("AMIZONE+", Type.title, ink = true)
                T("Version $version · native", Type.caption, ink = true, sub = true)
            }
        }
        T("A faster, friendlier window into Amizone. Your login stays on this phone and goes only to Amizone. Nexacad's study material opens from its own website.",
            Type.body, ink = true, sub = true, modifier = Modifier.padding(top = 16.dp))
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp).press(checkUpdates, Feel.Tap, 0.98f)
                .background(P.cardRaised, SquircleShape(50)).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(androidx.compose.material.icons.Icons.Outlined.SystemUpdate, null, tint = P.text, modifier = Modifier.size(20.dp))
            T("Check for updates", Type.label, modifier = Modifier.weight(1f).padding(start = 12.dp))
            T("v$version", Type.caption, sub = true)
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).press(onWhatsNew, Feel.Tap, 0.98f)
                .background(P.cardRaised, SquircleShape(50)).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(androidx.compose.material.icons.Icons.Outlined.AutoAwesome, null, tint = P.text, modifier = Modifier.size(20.dp))
            T("See what's new", Type.label, modifier = Modifier.weight(1f).padding(start = 12.dp))
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = P.sub)
        }
        Caps("Amizone account", P.onInkFaint, Modifier.padding(top = 22.dp, bottom = 10.dp))
        Column(
            Modifier.fillMaxWidth().background(P.cardRaised, SquircleShape(20.dp)).padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            // The Amizone ID stands in until the first refresh has read the enrollment number.
            val known = !enrollmentNo.isNullOrEmpty()
            SettingRow(Icons.Outlined.School, if (known) "Enrollment no." else "Amizone ID",
                right = { T((if (known) enrollmentNo else username) ?: "—", Type.caption, ink = true, sub = true) })
        }
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            T("Unofficial app · not affiliated with Amity University", Type.caption, ink = true, sub = true)
        }
        Box(Modifier.fillMaxWidth().padding(top = 22.dp).height(1.dp).background(P.line))
        T("Brought to existence by Shynxo", Type.headline.copy(fontSize = androidx.compose.ui.unit.TextUnit(24f, androidx.compose.ui.unit.TextUnitType.Sp)),
            ink = true, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 20.dp))
        T("✦", Type.caption, ink = true, sub = true, align = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}
