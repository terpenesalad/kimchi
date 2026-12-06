package app.kimchi.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kimchi.data.AppData
import app.kimchi.data.Days
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

private fun fmt1(x: Double) = String.format(Locale.getDefault(), "%.1f", x)

@Composable
fun InsightsScreen(data: AppData) {
    val ranges = listOf(7, 30, 90)
    var range by rememberSaveable { mutableIntStateOf(30) }
    val today = rememberToday()
    val from = today.minusDays(range.toLong() - 1)
    val days = (0 until range).map { from.plusDays(it.toLong()) }
    val fromKey = from.toString()
    val checkIns = data.checkIns.filter { it.date >= fromKey }
    val entries = data.entries.count { it.date >= fromKey }

    // Daily mood average, or null when there is no check-in that day.
    val moodByDay: List<Double?> = days.map { d ->
        val list = checkIns.filter { it.date == d.toString() }
        if (list.isEmpty()) null else list.map { it.mood }.average()
    }

    var scheduled = 0
    var completed = 0
    for (d in days) {
        if (Days.isRest(data, d)) continue
        val goals = Days.goalsFor(data, d)
        val done = data.done[d.toString()].orEmpty()
        scheduled += goals.size
        completed += goals.count { it.id in done }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(PagePadding).padding(bottom = 40.dp)) {
        Text("Insights", style = Type.display, modifier = Modifier.padding(top = 20.dp))
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ranges.forEach { r -> Chip("$r days", selected = r == range, onClick = { range = r }) }
        }

        // Summary numbers
        Row(Modifier.fillMaxWidth().padding(top = 28.dp)) {
            Stat(if (checkIns.isEmpty()) "-" else fmt1(checkIns.map { it.mood }.average()), "average mood", Modifier.weight(1f))
            Stat(checkIns.size.toString(), "check-ins", Modifier.weight(1f))
            Stat(if (scheduled == 0) "-" else "${(100.0 * completed / scheduled).roundToInt()}%", "goals done", Modifier.weight(1f))
            Stat(entries.toString(), "entries", Modifier.weight(1f))
        }

        SectionLabel("Mood")
        if (moodByDay.count { it != null } < 2) {
            Text("Check in on a few days to see your mood over time.", style = Type.bodyMuted)
        } else {
            MoodChart(moodByDay)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(from.format(shortDate), style = Type.small.copy(color = K.faint), modifier = Modifier.weight(1f))
                Text(today.format(shortDate), style = Type.small.copy(color = K.faint))
            }
        }

        // Weekday pattern
        val byWeekday = DayOfWeek.values().map { dow ->
            dow to checkIns.filter { LocalDate.parse(it.date).dayOfWeek == dow }.map { it.mood }
        }
        if (byWeekday.count { it.second.isNotEmpty() } >= 3) {
            SectionLabel("By day of week")
            WeekdayBars(byWeekday.map { (d, l) -> d to (if (l.isEmpty()) null else l.average()) })
        }

        SectionLabel("Consistency")
        ConsistencyGrid(data, today, weekStartsMonday = data.settings.weekStartsMonday)
        Text("Each square is a day. Fuller means more goals done. Outlined days were rest days.", style = Type.small.copy(color = K.faint), modifier = Modifier.padding(top = 10.dp))

        // Per-goal completion
        val goalStats = data.goals.filter { !it.archived }.sortedBy { it.position }.map { g ->
            var s = 0
            var c = 0
            for (d in days) {
                val key = d.toString()
                if (key < g.created || d.dayOfWeek.value !in g.days || Days.isRest(data, d)) continue
                s++
                if (g.id in data.done[key].orEmpty()) c++
            }
            Triple(g.title, c, s)
        }.filter { it.third > 0 }
        if (goalStats.isNotEmpty()) {
            SectionLabel("Goals")
            goalStats.forEach { (title, c, s) ->
                Column(Modifier.padding(vertical = 8.dp)) {
                    Row {
                        Text(title, style = Type.body, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$c of $s", style = Type.small)
                    }
                    Spacer(Modifier.height(6.dp))
                    Bar(c.toFloat() / s)
                }
            }
        }

        // Tags and mood
        val tagStats = checkIns.flatMap { c -> c.tags.map { it to c.mood } }
            .groupBy({ it.first }, { it.second })
            .filter { it.value.size >= 2 }
            .map { (tag, moods) -> Triple(tag, moods.size, moods.average()) }
            .sortedByDescending { it.second }
            .take(10)
        if (tagStats.isNotEmpty()) {
            val overall = checkIns.map { it.mood }.average()
            SectionLabel("Tags")
            Text("Average mood when each tag was present, against your overall ${fmt1(overall)}.", style = Type.small.copy(color = K.faint))
            Spacer(Modifier.height(8.dp))
            tagStats.forEach { (tag, n, avg) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tag, style = Type.body, modifier = Modifier.weight(1f))
                    Text("$n times", style = Type.small, modifier = Modifier.width(72.dp))
                    val diff = avg - overall
                    Text(
                        fmt1(avg) + "  " + when {
                            diff > 0.25 -> "higher"
                            diff < -0.25 -> "lower"
                            else -> "similar"
                        },
                        style = Type.small.copy(color = if (diff > 0.25) K.accent else if (diff < -0.25) K.danger else K.muted),
                        modifier = Modifier.width(92.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = Type.number)
        Text(label, style = Type.small)
    }
}

@Composable
private fun Bar(fraction: Float) {
    Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(K.line)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(K.muted))
    }
}

@Composable
private fun MoodChart(values: List<Double?>) {
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val left = 0f
        val w = size.width
        val h = size.height
        val pad = 8.dp.toPx()
        fun y(m: Double) = (h - pad - (m - 1) / 4.0 * (h - 2 * pad)).toFloat()
        fun x(i: Int) = if (values.size == 1) w / 2 else left + i * (w / (values.size - 1))
        for (level in 1..5) {
            drawLine(K.line.copy(alpha = if (level == 3) 1f else 0.5f), Offset(0f, y(level.toDouble())), Offset(w, y(level.toDouble())), strokeWidth = 1f)
        }
        // Line segments only between consecutive days that both have data.
        val path = Path()
        var penDown = false
        values.forEachIndexed { i, v ->
            if (v == null) { penDown = false; return@forEachIndexed }
            if (!penDown) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v))
            penDown = true
        }
        drawPath(path, K.muted, style = Stroke(1.5.dp.toPx()))
        val r = if (values.size > 40) 2.dp.toPx() else 3.dp.toPx()
        values.forEachIndexed { i, v -> if (v != null) drawCircle(K.text, r, Offset(x(i), y(v))) }
    }
}

@Composable
private fun WeekdayBars(values: List<Pair<DayOfWeek, Double?>>) {
    Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        values.forEach { (dow, v) ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.weight(1f).width(10.dp)) {
                    if (v != null) {
                        val frac = ((v - 1) / 4.0).toFloat().coerceIn(0.04f, 1f)
                        val bh = size.height * frac
                        drawRoundRect(K.muted, Offset(0f, size.height - bh), Size(size.width, bh), CornerRadius(size.width / 2))
                    } else {
                        drawRoundRect(K.line, Offset(0f, size.height - 4.dp.toPx()), Size(size.width, 4.dp.toPx()), CornerRadius(size.width / 2))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(dow.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = Type.small.copy(color = K.faint))
            }
        }
    }
}

/** Last 15 weeks as a grid of days, columns are weeks. */
@Composable
private fun ConsistencyGrid(data: AppData, today: LocalDate, weekStartsMonday: Boolean) {
    val weeks = 15
    val firstDow = if (weekStartsMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
    val start = today.with(TemporalAdjusters.previousOrSame(firstDow)).minusWeeks(weeks - 1L)
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val gap = 4.dp.toPx()
        val cell = minOf((size.width - gap * (weeks - 1)) / weeks, (size.height - gap * 6) / 7)
        val totalW = weeks * cell + (weeks - 1) * gap
        val offsetX = (size.width - totalW) / 2
        for (w in 0 until weeks) for (d in 0 until 7) {
            val date = start.plusDays(w * 7L + d)
            if (date.isAfter(today)) continue
            val topLeft = Offset(offsetX + w * (cell + gap), d * (cell + gap))
            val cs = Size(cell, cell)
            val radius = CornerRadius(cell * 0.25f)
            if (Days.isRest(data, date)) {
                drawRoundRect(K.muted, topLeft, cs, radius, style = Stroke(1.dp.toPx()))
                continue
            }
            val goals = Days.goalsFor(data, date)
            val done = data.done[date.toString()].orEmpty()
            val any = Days.showedUp(data, date)
            val frac = when {
                goals.isNotEmpty() -> goals.count { it.id in done }.toFloat() / goals.size
                any -> 0.35f
                else -> 0f
            }
            val color = if (frac == 0f && !any) K.raised else K.text.copy(alpha = 0.15f + 0.75f * frac)
            drawRoundRect(color, topLeft, cs, radius)
        }
    }
}
