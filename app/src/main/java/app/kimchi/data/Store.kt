package app.kimchi.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.Executors

/**
 * All app data lives in one small JSON file in private storage. Reads are served
 * from memory; every change is written to disk on a background thread using a
 * temp file and rename so a crash mid-write can't corrupt the data.
 */
object Store {
    private const val FILE = "kimchi.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }
    private val prettyJson = Json(json) { prettyPrint = true }

    private lateinit var dir: File

    /** Called on the main thread after every change, e.g. to refresh the widget. */
    var onChange: (() -> Unit)? = null
    private val writer = Executors.newSingleThreadExecutor()
    private val _data = MutableStateFlow(AppData())
    val data: StateFlow<AppData> = _data

    @Synchronized
    fun init(context: Context) {
        if (::dir.isInitialized) return
        dir = context.applicationContext.filesDir
        val file = File(dir, FILE)
        if (file.exists()) {
            try {
                _data.value = json.decodeFromString<AppData>(file.readText())
            } catch (e: Exception) {
                // Keep the unreadable file aside instead of overwriting it.
                file.renameTo(File(dir, "kimchi-unreadable-${System.currentTimeMillis()}.json"))
            }
        }
    }

    private fun update(change: (AppData) -> AppData) {
        val next = _data.updateAndGet(change)
        val text = json.encodeToString(next)
        writer.execute {
            val tmp = File(dir, "$FILE.tmp")
            tmp.writeText(text)
            tmp.renameTo(File(dir, FILE))
        }
        onChange?.invoke()
    }

    fun newId(): String = UUID.randomUUID().toString()

    // Goals

    fun saveGoal(goal: Goal) = update { d ->
        val exists = d.goals.any { it.id == goal.id }
        val goals = if (exists) {
            d.goals.map { if (it.id == goal.id) goal else it }
        } else {
            d.goals + goal.copy(position = (d.goals.maxOfOrNull { it.position } ?: -1) + 1)
        }
        d.copy(goals = goals)
    }

    fun deleteGoal(id: String) = update { d ->
        d.copy(
            goals = d.goals.filterNot { it.id == id },
            done = d.done.mapValues { (_, ids) -> ids - id }.filterValues { it.isNotEmpty() },
        )
    }

    /** Swaps a goal with its neighbour among the non-archived goals. */
    fun moveGoal(id: String, delta: Int) = update { d ->
        val normalized = d.goals.sortedBy { it.position }.mapIndexed { index, g -> g.copy(position = index) }
        val active = normalized.filter { !it.archived }
        val i = active.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in active.indices) return@update d
        val a = active[i]
        val b = active[j]
        d.copy(goals = normalized.map {
            when (it.id) {
                a.id -> it.copy(position = b.position)
                b.id -> it.copy(position = a.position)
                else -> it
            }
        })
    }

    fun toggleGoal(date: LocalDate, goalId: String) = update { d ->
        val key = date.toString()
        val current = d.done[key].orEmpty()
        val next = if (goalId in current) current - goalId else current + goalId
        d.copy(done = if (next.isEmpty()) d.done - key else d.done + (key to next))
    }

    fun setRestDay(date: LocalDate, rest: Boolean) = update { d ->
        val key = date.toString()
        d.copy(restDays = if (rest) (d.restDays + key).distinct() else d.restDays - key)
    }

    // Check-ins

    fun saveCheckIn(checkIn: CheckIn) = update { d ->
        val exists = d.checkIns.any { it.id == checkIn.id }
        d.copy(
            checkIns = if (exists) d.checkIns.map { if (it.id == checkIn.id) checkIn else it }
            else d.checkIns + checkIn
        )
    }

    fun deleteCheckIn(id: String) = update { d -> d.copy(checkIns = d.checkIns.filterNot { it.id == id }) }

    // Journal

    fun saveEntry(entry: Entry) = update { d ->
        val exists = d.entries.any { it.id == entry.id }
        d.copy(
            entries = if (exists) d.entries.map { if (it.id == entry.id) entry else it }
            else d.entries + entry
        )
    }

    fun deleteEntry(id: String) = update { d -> d.copy(entries = d.entries.filterNot { it.id == id }) }

    // Settings

    fun updateSettings(change: (Settings) -> Settings) = update { d -> d.copy(settings = change(d.settings)) }

    fun addCustomTag(tag: String) = updateSettings { s ->
        val clean = tag.trim()
        if (clean.isEmpty() || s.customTags.any { it.equals(clean, true) } ||
            Moods.defaultTags.any { it.equals(clean, true) }
        ) s else s.copy(customTags = s.customTags + clean)
    }

    fun removeCustomTag(tag: String) = updateSettings { s -> s.copy(customTags = s.customTags - tag) }

    // Backup

    fun exportJson(): String = prettyJson.encodeToString(_data.value)

    /** Replaces all data with the backup. Throws if the text is not a valid backup. */
    fun importJson(text: String) {
        val imported = json.decodeFromString<AppData>(text)
        update { imported }
    }

    fun exportJournalText(): String = buildString {
        val entries = _data.value.entries.sortedWith(compareBy({ it.date }, { it.created }))
        for (e in entries) {
            append("## ").append(e.date).append('\n').append('\n')
            if (e.prompt.isNotBlank()) append("_").append(e.prompt).append("_\n\n")
            append(e.body.trim()).append("\n\n")
        }
    }

    fun deleteEverything() = update { AppData() }
}

/** Derived queries used by several screens. */
object Days {
    fun goalsFor(data: AppData, date: LocalDate): List<Goal> {
        val key = date.toString()
        val dow = date.dayOfWeek.value
        return data.goals
            .filter { !it.archived && it.created <= key && dow in it.days }
            .sortedBy { it.position }
    }

    fun isRest(data: AppData, date: LocalDate) = date.toString() in data.restDays

    /** A day counts as "showed up" if anything at all was logged, or it was a rest day. */
    fun showedUp(data: AppData, date: LocalDate): Boolean {
        val key = date.toString()
        return key in data.restDays ||
            data.done[key].orEmpty().isNotEmpty() ||
            data.checkIns.any { it.date == key } ||
            data.entries.any { it.date == key }
    }
}
