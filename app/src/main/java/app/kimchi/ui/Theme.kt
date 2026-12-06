package app.kimchi.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** A deliberately small palette: near-black, a few greys, one quiet accent. */
object K {
    val bg = Color(0xFF0E0E0F)
    val surface = Color(0xFF161617)
    val raised = Color(0xFF1E1E20)
    val line = Color(0xFF2A2A2D)
    val text = Color(0xFFE7E5E0)
    val muted = Color(0xFF8E8C86)
    val faint = Color(0xFF5A5954)
    val accent = Color(0xFFB7C2AC)
    val danger = Color(0xFFC98F86)
}

private val scheme = darkColorScheme(
    primary = K.text,
    onPrimary = K.bg,
    secondary = K.accent,
    onSecondary = K.bg,
    tertiary = K.accent,
    background = K.bg,
    onBackground = K.text,
    surface = K.surface,
    onSurface = K.text,
    surfaceVariant = K.raised,
    onSurfaceVariant = K.muted,
    surfaceContainer = K.surface,
    surfaceContainerHigh = K.raised,
    surfaceContainerHighest = K.raised,
    surfaceContainerLow = K.surface,
    surfaceContainerLowest = K.bg,
    outline = K.line,
    outlineVariant = K.line,
    error = K.danger,
    onError = K.bg,
)

private val base = TextStyle(fontFamily = FontFamily.Default, color = K.text)

object Type {
    val display = base.copy(fontSize = 34.sp, fontWeight = FontWeight.Light, letterSpacing = (-0.5).sp, lineHeight = 40.sp)
    val title = base.copy(fontSize = 22.sp, fontWeight = FontWeight.Normal, lineHeight = 28.sp)
    val body = base.copy(fontSize = 16.sp, lineHeight = 24.sp)
    val bodyMuted = body.copy(color = K.muted)
    val small = base.copy(fontSize = 13.sp, lineHeight = 18.sp, color = K.muted)
    val label = base.copy(fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Medium, color = K.muted)
    val number = base.copy(fontSize = 28.sp, fontWeight = FontWeight.Light, lineHeight = 32.sp)
    val serif = base.copy(fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 27.sp)
}

@Composable
fun KimchiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            bodyLarge = Type.body,
            bodyMedium = Type.body.copy(fontSize = 14.sp),
            labelLarge = Type.body.copy(fontSize = 14.sp),
        ),
        content = content,
    )
}
