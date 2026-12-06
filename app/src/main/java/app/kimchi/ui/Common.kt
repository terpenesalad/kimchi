package app.kimchi.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.kimchi.data.Moods

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = 32.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text.uppercase(), style = Type.label, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(K.line))
}

/** Plain text action. Muted by default; no ripple-heavy button chrome. */
@Composable
fun TextAction(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = K.text,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Text(
        text,
        style = Type.body.copy(fontSize = 15.sp, color = if (enabled) color else K.faint),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    )
}


/** Outlined pill used for primary actions. */
@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, filled: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .then(if (filled) Modifier.background(if (enabled) K.text else K.raised) else Modifier.border(1.dp, K.line, shape))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = Type.body.copy(
                fontSize = 15.sp,
                color = when {
                    !enabled -> K.faint
                    filled -> K.bg
                    else -> K.text
                },
            ),
        )
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(K.raised).border(1.dp, K.muted, shape)
                else Modifier.border(1.dp, K.line, shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(text, style = Type.small.copy(color = if (selected) K.text else K.muted, fontSize = 14.sp))
    }
}


/** A five-step scale drawn as circles of increasing weight, instead of faces or emoji. */
@Composable
fun MoodScale(
    selected: Int?,
    onSelect: (Int) -> Unit,
    labels: List<String> = Moods.labels,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (level in 1..5) {
            val isSel = selected == level
            Column(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(level) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MoodDot(level, size = 30.dp, selected = isSel)
                Spacer(Modifier.height(8.dp))
                Text(labels[level - 1], style = Type.small.copy(color = if (isSel) K.text else K.muted))
            }
        }
    }
}

@Composable
fun MoodDot(level: Int, size: Dp, selected: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        val fillAlpha = when (level) { 1 -> 0.10f; 2 -> 0.28f; 3 -> 0.48f; 4 -> 0.70f; else -> 0.92f }
        drawCircle(K.text.copy(alpha = fillAlpha), radius = r * 0.78f)
        if (selected) drawCircle(K.accent, radius = r - 1.dp.toPx(), style = Stroke(1.5.dp.toPx()))
    }
}

/** Energy shown as five bars of increasing height. */
@Composable
fun EnergyScale(selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (level in 1..5) {
            val isSel = selected == level
            Column(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(level) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.size(30.dp)) {
                    val w = 6.dp.toPx()
                    val h = this.size.height * (0.2f + 0.16f * level)
                    drawRoundRect(
                        color = if (isSel) K.accent else K.text.copy(alpha = 0.18f + 0.14f * level),
                        topLeft = Offset((this.size.width - w) / 2, this.size.height - h),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(w / 2),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(Moods.energyLabels[level - 1], style = Type.small.copy(color = if (isSel) K.text else K.muted))
            }
        }
    }
}

/** Round check mark used for goals. */
@Composable
fun CheckCircle(checked: Boolean, size: Dp = 22.dp, dimmed: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        val stroke = 1.5.dp.toPx()
        if (checked) {
            drawCircle(if (dimmed) K.muted else K.accent, radius = r)
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(r * 0.55f, r * 1.02f)
                lineTo(r * 0.88f, r * 1.34f)
                lineTo(r * 1.48f, r * 0.70f)
            }
            drawPath(p, K.bg, style = Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        } else {
            drawCircle(if (dimmed) K.line else K.faint, radius = r - stroke / 2, style = Stroke(stroke))
        }
    }
}

/** Borderless text field with a placeholder, for a calm writing surface. */
@Composable
fun PlainField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Type.body,
    singleLine: Boolean = false,
    minLines: Int = 1,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style,
        singleLine = singleLine,
        minLines = minLines,
        cursorBrush = SolidColor(K.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = K.faint))
                inner()
            }
        },
    )
}

/** Field with a thin underline, for short single values such as titles. */
@Composable
fun UnderlineField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, style: TextStyle = Type.title) {
    Column(modifier) {
        PlainField(value, onValueChange, placeholder, Modifier.fillMaxWidth().padding(vertical = 8.dp), style = style, singleLine = true)
        Hairline()
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = K.raised,
        shape = RoundedCornerShape(12.dp),
        title = { Text(title, style = Type.title) },
        text = { Text(text, style = Type.bodyMuted) },
        confirmButton = { TextAction(confirm, color = K.danger, onClick = { onDismiss(); onConfirm() }) },
        dismissButton = { TextAction("Cancel", color = K.muted, onClick = onDismiss) },
    )
}

/** Top bar for full-screen editors: a left action, a centred title, and a right action. */
@Composable
fun EditorBar(
    left: String,
    onLeft: () -> Unit,
    title: String = "",
    right: String? = null,
    rightEnabled: Boolean = true,
    onRight: () -> Unit = {},
) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        TextAction(left, color = K.muted, onClick = onLeft, modifier = Modifier.align(Alignment.CenterStart))
        if (title.isNotEmpty()) Text(title, style = Type.body.copy(color = K.muted), modifier = Modifier.align(Alignment.Center))
        if (right != null) TextAction(right, enabled = rightEnabled, onClick = onRight, modifier = Modifier.align(Alignment.CenterEnd))
    }
}

