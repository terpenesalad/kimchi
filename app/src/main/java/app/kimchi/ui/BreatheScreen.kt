package app.kimchi.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PhaseKind { In, Hold, Out }

data class Phase(val kind: PhaseKind, val millis: Long, val label: String) {
    /** Target size of the circle at the end of this phase (0..1). */
    val target: Float? get() = when (kind) { PhaseKind.In -> 1f; PhaseKind.Out -> 0.42f; PhaseKind.Hold -> null }
}

data class Pattern(val name: String, val description: String, val phases: List<Phase>)

private fun inhale(s: Double, label: String = "Breathe in") = Phase(PhaseKind.In, (s * 1000).toLong(), label)
private fun hold(s: Double) = Phase(PhaseKind.Hold, (s * 1000).toLong(), "Hold")
private fun exhale(s: Double) = Phase(PhaseKind.Out, (s * 1000).toLong(), "Breathe out")

val patterns = listOf(
    Pattern("Even", "5.5 in, 5.5 out. A steady rhythm of about six breaths a minute.", listOf(inhale(5.5), exhale(5.5))),
    Pattern("Longer exhale", "4 in, 6 out. A slower out-breath tends to help settle.", listOf(inhale(4.0), exhale(6.0))),
    Pattern("Box", "4 in, 4 hold, 4 out, 4 hold.", listOf(inhale(4.0), hold(4.0), exhale(4.0), hold(4.0))),
    Pattern("4-7-8", "4 in, 7 hold, 8 out. Often used before sleep.", listOf(inhale(4.0), hold(7.0), exhale(8.0))),
    Pattern(
        "Double inhale",
        "A breath in, a short second sip, then a long slow exhale.",
        listOf(inhale(2.5), Phase(PhaseKind.In, 1000, "A little more"), exhale(6.5)),
    ),
)

private val durations = listOf(1, 3, 5, 10)

@Composable
fun BreatheScreen(onActiveChange: (Boolean) -> Unit) {
    var patternIndex by rememberSaveable { mutableIntStateOf(0) }
    var minutes by rememberSaveable { mutableIntStateOf(3) }
    var running by remember { mutableStateOf(false) }
    var finishedMinutes by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(running) { onActiveChange(running) }
    DisposableEffect(Unit) { onDispose { onActiveChange(false) } }

    if (running) {
        BreathingSession(
            pattern = patterns[patternIndex],
            totalMillis = minutes * 60_000L,
            onFinish = { completed ->
                running = false
                finishedMinutes = if (completed) minutes else null
            },
        )
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(PagePadding).padding(bottom = 32.dp)) {
        Text("Breathe", style = Type.display, modifier = Modifier.padding(top = 20.dp))
        finishedMinutes?.let {
            Spacer(Modifier.height(8.dp))
            Text(if (it == 1) "Finished one minute." else "Finished $it minutes.", style = Type.small.copy(color = K.accent))
        }

        SectionLabel("Rhythm")
        patterns.forEachIndexed { i, p ->
            if (i > 0) Hairline()
            val sel = i == patternIndex
            Row(
                Modifier.fillMaxWidth().clickable { patternIndex = i }.padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = Type.body.copy(color = if (sel) K.text else K.muted))
                    Text(p.description, style = Type.small.copy(color = if (sel) K.muted else K.faint))
                }
                Spacer(Modifier.width(12.dp))
                Canvas(Modifier.size(10.dp)) {
                    if (sel) drawCircle(K.accent) else drawCircle(K.line, style = Stroke(1.dp.toPx()))
                }
            }
        }

        SectionLabel("Length")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            durations.forEach { m -> Chip("$m min", selected = m == minutes, onClick = { minutes = m }) }
        }

        Spacer(Modifier.height(40.dp))
        PillButton("Begin", filled = true, modifier = Modifier.fillMaxWidth()) {
            finishedMinutes = null
            running = true
        }
    }
}

@Composable
private fun BreathingSession(pattern: Pattern, totalMillis: Long, onFinish: (completed: Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val scale = remember { Animatable(0.42f) }
    var label by remember { mutableStateOf("Get comfortable") }
    var phaseSecondsLeft by remember { mutableIntStateOf(0) }
    var remaining by remember { mutableLongStateOf(totalMillis) }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { onFinish(false) }

    LaunchedEffect(pattern, totalMillis) {
        delay(1500)
        val start = System.currentTimeMillis()
        var i = 0
        // Always finish on a complete cycle rather than cutting a breath short.
        while (isActive) {
            val elapsed = System.currentTimeMillis() - start
            if (elapsed >= totalMillis && i % pattern.phases.size == 0) break
            val phase = pattern.phases[i % pattern.phases.size]
            label = phase.label
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val phaseStart = System.currentTimeMillis()
            val anim = launch {
                phase.target?.let {
                    scale.animateTo(it, tween(phase.millis.toInt(), easing = FastOutSlowInEasing))
                }
            }
            while (isActive) {
                val now = System.currentTimeMillis()
                val left = phase.millis - (now - phaseStart)
                if (left <= 0) break
                phaseSecondsLeft = ((left + 999) / 1000).toInt()
                remaining = (totalMillis - (now - start)).coerceAtLeast(0)
                delay(100)
            }
            anim.join()
            i++
        }
        onFinish(true)
    }

    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "%d:%02d".format(remaining / 60_000, (remaining / 1000) % 60),
            style = Type.small,
            modifier = Modifier.padding(top = 12.dp),
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(280.dp)) {
                val maxR = size.minDimension / 2
                drawCircle(K.line, radius = maxR, style = Stroke(1.dp.toPx()))
                drawCircle(K.text.copy(alpha = 0.07f + 0.10f * scale.value), radius = maxR * scale.value)
                drawCircle(K.accent.copy(alpha = 0.7f), radius = maxR * scale.value, style = Stroke(1.5.dp.toPx()))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = Type.title)
                if (phaseSecondsLeft > 0) Text(phaseSecondsLeft.toString(), style = Type.small)
            }
        }
        PillButton("End", modifier = Modifier.padding(bottom = 24.dp)) { onFinish(false) }
    }
}
