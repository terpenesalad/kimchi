package app.kimchi.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.kimchi.data.AppData
import app.kimchi.data.Goal
import app.kimchi.data.Store
import java.time.LocalDate

private val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

fun describeDays(days: List<Int>): String {
    val set = days.toSet()
    return when {
        set.size == 7 -> "Every day"
        set == setOf(1, 2, 3, 4, 5) -> "Weekdays"
        set == setOf(6, 7) -> "Weekends"
        else -> set.sorted().joinToString(" ") { listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")[it - 1] }
    }
}

@Composable
fun GoalEditor(existing: Goal?, onDone: () -> Unit) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var days by remember { mutableStateOf(existing?.days?.toSet() ?: Goal.ALL_DAYS.toSet()) }
    var confirmDelete by remember { mutableStateOf(false) }

    val canSave = title.isNotBlank() && days.isNotEmpty()
    fun save() {
        if (!canSave) return
        Store.saveGoal(
            (existing ?: Goal(id = Store.newId(), title = "", created = LocalDate.now().toString()))
                .copy(title = title.trim(), note = note.trim(), days = days.sorted())
        )
        onDone()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        EditorBar(
            left = "Cancel", onLeft = onDone,
            title = if (existing == null) "New goal" else "Edit goal",
            right = "Save", rightEnabled = canSave, onRight = ::save,
        )
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(PagePadding).padding(bottom = 40.dp)) {
            Spacer(Modifier.height(16.dp))
            UnderlineField(title, { title = it.take(80) }, "Drink water, stretch, step outside")
            Spacer(Modifier.height(20.dp))
            PlainField(note, { note = it.take(200) }, "Optional note: why it matters, or how small it can be", Modifier.fillMaxWidth(), style = Type.bodyMuted.copy(color = K.text))

            SectionLabel("Repeat", trailing = { Text(describeDays(days.toList()), style = Type.small) })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (d in 1..7) {
                    val on = d in days
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .then(if (on) Modifier.background(K.raised).border(1.dp, K.muted, CircleShape) else Modifier.border(1.dp, K.line, CircleShape))
                            .clickable { days = if (on) days - d else days + d },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(dayLetters[d - 1], style = Type.small.copy(color = if (on) K.text else K.faint))
                    }
                }
            }
            Row(Modifier.padding(top = 12.dp)) {
                TextAction("Every day", color = K.muted, onClick = { days = (1..7).toSet() })
                TextAction("Weekdays", color = K.muted, onClick = { days = (1..5).toSet() })
                TextAction("Weekends", color = K.muted, onClick = { days = setOf(6, 7) })
            }

            if (existing != null) {
                Spacer(Modifier.height(48.dp))
                TextAction(
                    if (existing.archived) "Restore goal" else "Archive goal",
                    color = K.muted,
                    onClick = { Store.saveGoal(existing.copy(archived = !existing.archived)); onDone() },
                )
                Text(
                    "Archived goals leave your day but keep their history.",
                    style = Type.small.copy(color = K.faint),
                    modifier = Modifier.padding(start = 8.dp, bottom = 16.dp),
                )
                TextAction("Delete goal", color = K.danger, onClick = { confirmDelete = true })
            }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            "Delete goal?", "Its history will be removed too. Archive it instead if you want to keep the record.", "Delete",
            onConfirm = { Store.deleteGoal(existing.id); onDone() },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
fun ManageGoalsScreen(data: AppData, nav: Nav) {
    val sorted = data.goals.sortedBy { it.position }
    val active = sorted.filter { !it.archived }
    val archived = sorted.filter { it.archived }
    Column(Modifier.fillMaxSize()) {
        EditorBar(left = "Done", onLeft = nav::back, title = "Goals", right = "Add", onRight = { nav.open(Page.GoalPage(null)) })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(PagePadding).padding(bottom = 40.dp)) {
            SectionLabel("Active")
            if (active.isEmpty()) Text("No active goals.", style = Type.bodyMuted)
            active.forEachIndexed { i, g ->
                if (i > 0) Hairline()
                GoalRow(g, onClick = { nav.open(Page.GoalPage(g)) }) {
                    IconButton(onClick = { Store.moveGoal(g.id, -1) }, enabled = i > 0) {
                        Icon(Icons.Outlined.KeyboardArrowUp, "Move up", tint = if (i > 0) K.muted else K.line)
                    }
                    IconButton(onClick = { Store.moveGoal(g.id, 1) }, enabled = i < active.lastIndex) {
                        Icon(Icons.Outlined.KeyboardArrowDown, "Move down", tint = if (i < active.lastIndex) K.muted else K.line)
                    }
                }
            }
            if (archived.isNotEmpty()) {
                SectionLabel("Archived")
                archived.forEachIndexed { i, g ->
                    if (i > 0) Hairline()
                    GoalRow(g, onClick = { nav.open(Page.GoalPage(g)) }) {}
                }
            }
        }
    }
}

@Composable
private fun GoalRow(goal: Goal, onClick: () -> Unit, actions: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(goal.title, style = Type.body.copy(color = if (goal.archived) K.muted else K.text))
            Text(describeDays(goal.days), style = Type.small)
        }
        actions()
    }
}
