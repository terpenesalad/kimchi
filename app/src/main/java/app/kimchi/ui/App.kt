package app.kimchi.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.kimchi.data.CheckIn
import app.kimchi.data.Entry
import app.kimchi.data.Goal
import app.kimchi.data.Store
import java.time.LocalDate

enum class Tab(val label: String) { Today("Today"), Journal("Journal"), Breathe("Breathe"), Insights("Insights") }

/** Full-screen pages that open on top of the tabs. */
sealed interface Page {
    data class CheckInPage(val date: LocalDate, val existing: CheckIn?, val initialMood: Int?) : Page
    data class GoalPage(val existing: Goal?) : Page
    data object ManageGoals : Page
    data class EntryPage(val existing: Entry?, val date: LocalDate, val prompt: String) : Page
    data object SettingsPage : Page
}

class Nav {
    var stack by mutableStateOf(listOf<Page>())
        private set

    fun open(page: Page) { stack = stack + page }
    fun back() { if (stack.isNotEmpty()) stack = stack.dropLast(1) }
}

@Composable
fun App() {
    val data by Store.data.collectAsState()
    val nav = remember { Nav() }
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var breathingActive by remember { mutableStateOf(false) }

    BackHandler(enabled = nav.stack.isNotEmpty()) { nav.back() }
    BackHandler(enabled = nav.stack.isEmpty() && tab != Tab.Today && !breathingActive) { tab = Tab.Today }

    Box(Modifier.fillMaxSize().background(K.bg)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).windowInsetsPadding(WindowInsets.statusBars)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tab",
                ) { t ->
                    when (t) {
                        Tab.Today -> TodayScreen(data, date, onDateChange = { date = it }, nav = nav)
                        Tab.Journal -> JournalScreen(data, nav)
                        Tab.Breathe -> BreatheScreen(onActiveChange = { breathingActive = it })
                        Tab.Insights -> InsightsScreen(data)
                    }
                }
            }
            if (!breathingActive) {
                BottomBar(tab) {
                    if (it == tab && it == Tab.Today) date = LocalDate.now()
                    tab = it
                }
            }
        }

        val top = nav.stack.lastOrNull()
        AnimatedContent(
            targetState = top,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "page",
        ) { page ->
            if (page != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(K.bg)
                        // Swallow touches so the tab underneath can't be tapped.
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    when (page) {
                        is Page.CheckInPage -> CheckInScreen(data, page, onDone = nav::back)
                        is Page.GoalPage -> GoalEditor(page.existing, onDone = nav::back)
                        is Page.ManageGoals -> ManageGoalsScreen(data, nav)
                        is Page.EntryPage -> EntryEditor(page, onDone = nav::back)
                        is Page.SettingsPage -> SettingsScreen(data, onDone = nav::back)
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(K.bg).windowInsetsPadding(WindowInsets.navigationBars)) {
        Hairline()
        Row(Modifier.fillMaxWidth().height(60.dp)) {
            for (t in Tab.entries) {
                val active = t == current
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(t) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Text(t.label, style = Type.small.copy(color = if (active) K.text else K.faint))
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(if (active) K.accent else K.bg)
                    )
                }
            }
        }
    }
}

/** Standard horizontal page padding. */
val PagePadding = Modifier.padding(horizontal = 24.dp)
