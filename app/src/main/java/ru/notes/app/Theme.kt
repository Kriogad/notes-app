package ru.notes.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NotesLight = lightColorScheme(
    primary = Color(0xFF245A49),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EDE2),
    onPrimaryContainer = Color(0xFF133C30),
    secondary = Color(0xFF52685D),
    onSecondary = Color.White,
    background = Color(0xFFF6F4ED),
    onBackground = Color(0xFF202820),
    surface = Color(0xFFFFFEF8),
    onSurface = Color(0xFF202820),
    surfaceVariant = Color(0xFFE7EAE1),
    onSurfaceVariant = Color(0xFF505D54),
    surfaceContainerLow = Color(0xFFFFFEF8),
    surfaceContainer = Color(0xFFF0F1E9),
    surfaceContainerHigh = Color(0xFFE8ECE2),
    outline = Color(0xFF67766B),
    outlineVariant = Color(0xFFCCD5CA),
    error = Color(0xFFAD312B),
    onError = Color.White,
)

private val NotesDark = darkColorScheme(
    primary = Color(0xFFA8D9C3),
    onPrimary = Color(0xFF133B2F),
    primaryContainer = Color(0xFF224C3E),
    onPrimaryContainer = Color(0xFFC9EFDB),
    secondary = Color(0xFFB5C9BE),
    onSecondary = Color(0xFF263B31),
    background = Color(0xFF171E1A),
    onBackground = Color(0xFFE7EEE7),
    surface = Color(0xFF222C26),
    onSurface = Color(0xFFE7EEE7),
    surfaceVariant = Color(0xFF303E35),
    onSurfaceVariant = Color(0xFFBAC9BF),
    surfaceContainerLow = Color(0xFF222C26),
    surfaceContainer = Color(0xFF26332B),
    surfaceContainerHigh = Color(0xFF303E35),
    outline = Color(0xFFA0B1A5),
    outlineVariant = Color(0xFF49594E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val NotesTypography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = (-0.4).sp),
    displayMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 13.sp),
)

private val NotesShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(20.dp), // диалоги
)

/** Выбор темы: system / light / dark. Хранится в настройках телефона. */
object ThemePrefs {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    private var app: android.content.Context? = null
    val mode = kotlinx.coroutines.flow.MutableStateFlow(SYSTEM)

    fun init(ctx: android.content.Context) {
        app = ctx.applicationContext
        mode.value = ctx.applicationContext
            .getSharedPreferences("theme", android.content.Context.MODE_PRIVATE)
            .getString("mode", SYSTEM) ?: SYSTEM
    }

    fun set(m: String) {
        mode.value = m
        app?.getSharedPreferences("theme", android.content.Context.MODE_PRIVATE)
            ?.edit()?.putString("mode", m)?.apply()
    }
}

@Composable
fun NotesTheme(content: @Composable () -> Unit) {
    val mode by ThemePrefs.mode.collectAsState()
    val dark = when (mode) {
        ThemePrefs.LIGHT -> false
        ThemePrefs.DARK -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) NotesDark else NotesLight,
        typography = NotesTypography,
        shapes = NotesShapes,
        content = content,
    )
}
