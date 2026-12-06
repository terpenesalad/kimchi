package app.kimchi.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.kimchi.data.AppData
import app.kimchi.data.CheckIn
import app.kimchi.data.Moods
import app.kimchi.data.Store
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun CheckInScreen(data: AppData, page: Page.CheckInPage, onDone: () -> Unit) {
    val existing = page.existing
    var mood by remember { mutableStateOf(existing?.mood ?: page.initialMood) }
    var energy by remember { mutableStateOf(existing?.energy?.takeIf { it > 0 }) }
    var tags by remember { mutableStateOf(existing?.tags.orEmpty().toSet()) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }
    var addingTag by remember { mutableStateOf(false) }
    var newTag by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var editTags by remember { mutableStateOf(false) }

    fun save() {
        val m = mood ?: return
        val time = existing?.time ?: run {
            // For a past day, record the check-in at the current clock time on that date.
            if (page.date == LocalDate.now()) System.currentTimeMillis()
            else page.date.atTime(LocalTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
        Store.saveCheckIn(
            CheckIn(
                id = existing?.id ?: Store.newId(),
                date = page.date.toString(),
                time = time,
                mood = m,
                energy = energy ?: 0,
                tags = tags.toList(),
                note = note.trim(),
            )
        )
        onDone()
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        EditorBar(
            left = "Cancel", onLeft = onDone,
            title = if (existing == null) "Check-in" else "Edit check-in",
            right = "Save", rightEnabled = mood != null, onRight = ::save,
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(PagePadding).padding(bottom = 40.dp)
        ) {
            SectionLabel("Mood")
            MoodScale(selected = mood, onSelect = { mood = it })

            SectionLabel("Energy")
            EnergyScale(selected = energy, onSelect = { energy = if (energy == it) null else it })

            val allTags = Moods.defaultTags + data.settings.customTags
            SectionLabel("What's present", trailing = {
                if (data.settings.customTags.isNotEmpty()) {
                    TextAction(if (editTags) "Done" else "Edit", color = K.muted, onClick = { editTags = !editTags })
                }
            })
            if (editTags) {
                Text("Tap a custom tag to remove it.", style = Type.small)
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.settings.customTags.forEach { t ->
                        Chip("$t  ×", selected = false, onClick = {
                            Store.removeCustomTag(t)
                            tags = tags - t
                        })
                    }
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allTags.forEach { t ->
                        Chip(t, selected = t in tags, onClick = { tags = if (t in tags) tags - t else tags + t })
                    }
                    if (!addingTag) Chip("Add tag", selected = false, onClick = { addingTag = true })
                }
                if (addingTag) {
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        UnderlineField(newTag, { newTag = it.take(24) }, "New tag", Modifier.weight(1f), style = Type.body)
                        TextAction("Add", enabled = newTag.isNotBlank(), onClick = {
                            val t = newTag.trim()
                            Store.addCustomTag(t)
                            tags = tags + (allTags.firstOrNull { it.equals(t, true) } ?: t)
                            newTag = ""
                            addingTag = false
                        })
                    }
                }
            }

            SectionLabel("Note")
            PlainField(note, { note = it }, "Anything you want to remember about right now", Modifier.fillMaxWidth(), minLines = 3)

            if (existing != null) {
                Spacer(Modifier.height(48.dp))
                TextAction("Delete check-in", color = K.danger, onClick = { confirmDelete = true })
            }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            "Delete check-in?", "This can't be undone.", "Delete",
            onConfirm = { Store.deleteCheckIn(existing.id); onDone() },
            onDismiss = { confirmDelete = false },
        )
    }
}
