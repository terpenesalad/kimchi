package app.kimchi.data

import kotlinx.serialization.Serializable

/** A recurring goal. [days] uses ISO day-of-week numbers, 1 = Monday ... 7 = Sunday. */
@Serializable
data class Goal(
    val id: String,
    val title: String,
    val note: String = "",
    val days: List<Int> = ALL_DAYS,
    val created: String,
    val archived: Boolean = false,
    val position: Int = 0,
) {
    companion object {
        val ALL_DAYS = listOf(1, 2, 3, 4, 5, 6, 7)
    }
}

/** A moment-in-time mood check-in. Mood and energy are 1..5; 0 means not recorded. */
@Serializable
data class CheckIn(
    val id: String,
    val date: String,
    val time: Long,
    val mood: Int,
    val energy: Int = 0,
    val tags: List<String> = emptyList(),
    val note: String = "",
)

@Serializable
data class Entry(
    val id: String,
    val date: String,
    val created: Long,
    val updated: Long,
    val prompt: String = "",
    val body: String,
)

@Serializable
data class Settings(
    val reminderOn: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val weekStartsMonday: Boolean = true,
    val customTags: List<String> = emptyList(),
)

@Serializable
data class AppData(
    val version: Int = 1,
    val goals: List<Goal> = emptyList(),
    /** date (yyyy-MM-dd) -> ids of goals completed that day */
    val done: Map<String, List<String>> = emptyMap(),
    val checkIns: List<CheckIn> = emptyList(),
    val entries: List<Entry> = emptyList(),
    val restDays: List<String> = emptyList(),
    val settings: Settings = Settings(),
)

object Moods {
    val labels = listOf("Rough", "Low", "Okay", "Good", "Great")
    val energyLabels = listOf("Drained", "Low", "Steady", "Good", "High")
    fun label(mood: Int) = labels.getOrElse(mood - 1) { "" }
    fun energyLabel(energy: Int) = energyLabels.getOrElse(energy - 1) { "" }

    val defaultTags = listOf(
        "Calm", "Anxious", "Tired", "Rested", "Focused", "Scattered",
        "Content", "Stressed", "Grateful", "Lonely", "Connected", "Irritable",
        "Sad", "Hopeful", "Sore", "Motivated", "Overwhelmed", "Proud",
    )
}
