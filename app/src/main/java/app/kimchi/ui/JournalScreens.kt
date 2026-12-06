package app.kimchi.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kimchi.data.AppData
import app.kimchi.data.Entry
import app.kimchi.data.Prompts
import app.kimchi.data.Store
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
private val dowShort = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
private val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())

@Composable
fun JournalScreen(data: AppData, nav: Nav) {
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    val q = query.trim()
    val entries = data.entries
        .filter { q.isEmpty() || it.body.contains(q, ignoreCase = true) || it.prompt.contains(q, ignoreCase = true) }
        .sortedWith(compareByDescending<Entry> { it.date }.thenByDescending { it.created })
    val grouped = entries.groupBy { LocalDate.parse(it.date).withDayOfMonth(1) }

    Column(Modifier.fillMaxSize()) {
        Row(PagePadding.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Journal", style = Type.display, modifier = Modifier.weight(1f))
            Icon(
                Icons.Outlined.Search, "Search", tint = if (searching) K.text else K.muted,
                modifier = Modifier.size(40.dp).clickable { searching = !searching; if (!searching) query = "" }.padding(9.dp),
            )
        }
        if (searching) {
            UnderlineField(query, { query = it }, "Search entries", PagePadding.padding(top = 12.dp), style = Type.body)
        }
        Row(PagePadding.fillMaxWidth().padding(top = 16.dp)) {
            PillButton("New entry", filled = true) { nav.open(Page.EntryPage(null, LocalDate.now(), "")) }
            Spacer(Modifier.width(12.dp))
            PillButton("With a prompt") { nav.open(Page.EntryPage(null, LocalDate.now(), Prompts.random())) }
        }
        if (entries.isEmpty()) {
            Text(
                if (q.isNotEmpty()) "Nothing matches \"$q\"." else "Your entries will appear here. They stay on this device.",
                style = Type.bodyMuted,
                modifier = PagePadding.padding(top = 40.dp),
            )
        }
        LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
            grouped.forEach { (month, list) ->
                item(key = "m$month") {
                    SectionLabel(month.format(monthYear), PagePadding)
                }
                items(list, key = { it.id }) { e ->
                    EntryRow(e) { nav.open(Page.EntryPage(e, LocalDate.parse(e.date), e.prompt)) }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun EntryRow(e: Entry, onClick: () -> Unit) {
    val date = LocalDate.parse(e.date)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).then(PagePadding).padding(vertical = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.width(44.dp)) {
            Text(date.dayOfMonth.toString(), style = Type.title.copy(color = K.text))
            Text(date.format(dowShort), style = Type.small)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (e.prompt.isNotBlank()) {
                Text(e.prompt, style = Type.small.copy(color = K.faint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
            }
            Text(e.body.trim(), style = Type.body.copy(color = K.text.copy(alpha = 0.85f)), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun EntryEditor(page: Page.EntryPage, onDone: () -> Unit) {
    val existing = page.existing
    var body by remember { mutableStateOf(existing?.body.orEmpty()) }
    var prompt by remember { mutableStateOf(existing?.prompt ?: page.prompt) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun saveAndClose() {
        val text = body.trimEnd()
        val now = System.currentTimeMillis()
        if (text.isNotBlank()) {
            if (existing == null || existing.body != text || existing.prompt != prompt) {
                Store.saveEntry(
                    Entry(
                        id = existing?.id ?: Store.newId(),
                        date = page.date.toString(),
                        created = existing?.created ?: now,
                        updated = now,
                        prompt = prompt,
                        body = text,
                    )
                )
            }
        }
        onDone()
    }

    // Back saves, the same as tapping Done.
    androidx.activity.compose.BackHandler { saveAndClose() }

    Column(Modifier.fillMaxSize().imePadding()) {
        EditorBar(left = "Done", onLeft = ::saveAndClose, title = page.date.format(fullDate))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).then(PagePadding)) {
            if (prompt.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(prompt, style = Type.serif.copy(color = K.muted))
                Row {
                    TextAction("Another prompt", color = K.faint, onClick = { prompt = Prompts.random(prompt) })
                    TextAction("Remove", color = K.faint, onClick = { prompt = "" })
                }
            } else if (body.isEmpty()) {
                TextAction("Use a prompt", color = K.faint, onClick = { prompt = Prompts.random() }, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(12.dp))
            PlainField(body, { body = it }, "Write freely.", Modifier.fillMaxWidth().padding(bottom = 40.dp), style = Type.serif, minLines = 8)
        }
        Hairline()
        Row(PagePadding.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val words = body.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
            Text(if (words == 1) "1 word" else "$words words", style = Type.small, modifier = Modifier.weight(1f))
            if (existing != null) TextAction("Delete", color = K.danger, onClick = { confirmDelete = true })
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            "Delete entry?", "This can't be undone.", "Delete",
            onConfirm = { Store.deleteEntry(existing.id); onDone() },
            onDismiss = { confirmDelete = false },
        )
    }
}
