package app.kimchi.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kimchi.data.AppData
import app.kimchi.data.Days
import app.kimchi.data.Moods
import app.kimchi.data.Prompts
import app.kimchi.data.Store
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dayMonth = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())
private val clock = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

fun timeOf(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime().format(clock)

@Composable
fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            val now = LocalDate.now()
            if (now != today) today = now
        }
    }
    return today
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(data: AppData, date: LocalDate, onDateChange: (LocalDate) -> Unit, nav: Nav) {
    val today = rememberToday()
    val isToday = date == today
    val key = date.toString()
    val checkIns = data.checkIns.filter { it.date == key }.sortedBy { it.time }
    val goals = Days.goalsFor(data, date)
    val done = data.done[key].orEmpty()
    val rest = Days.isRest(data, date)
    val entriesToday = data.entries.count { it.date == key }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .then(PagePadding)
            .padding(bottom = 32.dp)
    ) {
        // Header
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        isToday -> "Today"
                        date == today.minusDays(1) -> "Yesterday"
                        else -> date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    },
                    style = Type.display,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    (if (isToday || date == today.minusDays(1)) date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()) + ", " else "") +
                        date.format(dayMonth),
                    style = Type.small,
                )
            }
            IconButton(onClick = { nav.open(Page.SettingsPage) }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = K.muted, modifier = Modifier.size(22.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onDateChange(date.minusDays(1)) }) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous day", tint = K.muted)
            }
            IconButton(onClick = { onDateChange(date.plusDays(1)) }, enabled = !isToday) {
                Icon(
                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "Next day",
                    tint = if (isToday) K.line else K.muted,
                )
            }
            Spacer(Modifier.weight(1f))
            if (!isToday) TextAction("Back to today", color = K.accent, onClick = { onDateChange(today) })
        }

        // Check-in
        SectionLabel("Check-in")
        if (checkIns.isEmpty()) {
            Text(if (isToday) "How are you right now?" else "No check-in this day.", style = Type.body)
            Spacer(Modifier.height(16.dp))
            MoodScale(selected = null, onSelect = { nav.open(Page.CheckInPage(date, null, it)) })
        } else {
            checkIns.forEachIndexed { i, c ->
                if (i > 0) Hairline()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { nav.open(Page.CheckInPage(date, c, null)) }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    MoodDot(c.mood, 22.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(Moods.label(c.mood), style = Type.body, modifier = Modifier.weight(1f))
                            Text(timeOf(c.time), style = Type.small)
                        }
                        val detail = buildList {
                            if (c.energy > 0) add("${Moods.energyLabel(c.energy)} energy")
                            addAll(c.tags)
                        }.joinToString(", ")
                        if (detail.isNotEmpty()) Text(detail, style = Type.small)
                        if (c.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(c.note, style = Type.small.copy(color = K.text.copy(alpha = 0.75f)), maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            TextAction("Add another check-in", color = K.muted, modifier = Modifier.padding(top = 4.dp)) {
                nav.open(Page.CheckInPage(date, null, null))
            }
        }

        // Goals
        SectionLabel("Goals", trailing = {
            if (goals.isNotEmpty() && !rest) {
                Text("${goals.count { it.id in done }} of ${goals.size}", style = Type.small)
            }
        })
        if (rest) {
            Text("Rest day. Nothing is expected of you today.", style = Type.bodyMuted)
            Spacer(Modifier.height(8.dp))
        }
        if (goals.isEmpty()) {
            Text(
                if (data.goals.none { !it.archived }) "No goals yet. Start with one small thing you'd like to do most days."
                else "Nothing scheduled for this day.",
                style = Type.bodyMuted,
            )
        } else {
            goals.forEach { g ->
                val checked = g.id in done
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .combinedClickable(
                            onClick = { Store.toggleGoal(date, g.id) },
                            onLongClick = { nav.open(Page.GoalPage(g)) },
                        )
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CheckCircle(checked, dimmed = rest)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            g.title,
                            style = Type.body.copy(color = if (checked || rest) K.muted else K.text),
                        )
                        if (g.note.isNotBlank()) Text(g.note, style = Type.small, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextAction("Add goal", color = K.muted, onClick = { nav.open(Page.GoalPage(null)) })
            if (data.goals.isNotEmpty()) TextAction("Edit goals", color = K.muted, onClick = { nav.open(Page.ManageGoals) })
            Spacer(Modifier.weight(1f))
            TextAction(if (rest) "Undo rest day" else "Rest day", color = K.muted, onClick = { Store.setRestDay(date, !rest) })
        }
        if (goals.isNotEmpty()) Text("Tap to complete. Hold to edit.", style = Type.small.copy(color = K.faint), modifier = Modifier.padding(start = 8.dp))

        // Reflect
        SectionLabel("Reflect")
        val prompt = Prompts.forDate(date)
        Text(prompt, style = Type.serif)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PillButton("Write") { nav.open(Page.EntryPage(null, date, prompt)) }
            Spacer(Modifier.width(12.dp))
            PillButton("Free write") { nav.open(Page.EntryPage(null, date, "")) }
            Spacer(Modifier.weight(1f))
            if (entriesToday > 0) {
                Text(if (entriesToday == 1) "1 entry" else "$entriesToday entries", style = Type.small)
            }
        }

        // A gentle consistency note instead of a streak that can break.
        val window = 7L
        val shown = (0 until window).count { Days.showedUp(data, today.minusDays(it)) }
        if (shown > 0) {
            Spacer(Modifier.height(40.dp))
            Hairline()
            Spacer(Modifier.height(16.dp))
            Text(
                "You showed up $shown of the last $window days." +
                    if (shown < window) " Rest days count." else "",
                style = Type.small,
            )
        }
    }
}
