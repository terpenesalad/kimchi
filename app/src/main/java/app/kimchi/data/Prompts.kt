package app.kimchi.data

import java.time.LocalDate

object Prompts {
    val all = listOf(
        "What took more energy than you expected today?",
        "What is one thing you would like to put down before tomorrow?",
        "When did you feel most like yourself this week?",
        "What are you avoiding, and what would make it smaller?",
        "What did your body need today that it did or didn't get?",
        "Describe a small moment from today in detail.",
        "What would you tell a friend who had the day you had?",
        "What is taking up space in your head right now?",
        "What went better than you expected recently?",
        "Who did you think about today, and why?",
        "What does a good enough day look like right now?",
        "What is one thing you can stop doing, or do less of?",
        "What have you been putting off saying, to someone or to yourself?",
        "What drained you this week, and what restored you?",
        "Where did you spend your attention today?",
        "What are you looking forward to, even slightly?",
        "What is something you handled better than you would have a year ago?",
        "What is one decision you have been sitting on?",
        "What felt heavy today? What felt light?",
        "If tomorrow went well, what would have happened?",
        "What do you need more of this week? Less of?",
        "What is a belief about yourself you'd like to question?",
        "What did you learn today, about anything?",
        "What are you grateful for that you usually overlook?",
        "Which conversation from today is still on your mind?",
        "What would rest actually look like for you this week?",
        "What made you laugh or smile recently?",
        "What is outside your control right now, and what isn't?",
        "Write about a place where you feel at ease.",
        "What is something you want to remember about this period of your life?",
        "What standard are you holding yourself to that might be too high?",
        "How did you look after yourself today, even in a small way?",
        "What is one thing you'd like to try this month?",
        "What did you do today that past you would be glad about?",
        "What is unresolved from today?",
        "When did you last feel calm? What was around you?",
        "What do you keep coming back to lately?",
        "What would you do with an unplanned free hour tomorrow?",
        "What is one boundary you'd like to keep better?",
        "What is going well that you haven't acknowledged?",
    )

    /** A stable prompt for a given date so the suggestion doesn't change on every visit. */
    fun forDate(date: LocalDate): String = all[Math.floorMod(date.toEpochDay(), all.size.toLong()).toInt()]

    fun random(except: String? = null): String {
        val pool = if (except == null) all else all.filter { it != except }
        return pool.random()
    }
}
