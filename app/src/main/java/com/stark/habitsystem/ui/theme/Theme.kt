package com.stark.habitsystem.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.stark.habitsystem.data.Difficulty

/** The System palette: deep navy, glowing blue lines, white text. Single theme by design. */
object Sys {
    val Bg0 = Color(0xFF04070F)
    val Bg1 = Color(0xFF0A1530)
    val Bg2 = Color(0xFF0C1B3D)
    val Panel = Color(0xE60C1B3D)
    val Panel2 = Color(0xEB081128)
    val Line = Color(0xFF4FA3FF)
    val LineDim = Color(0x594FA3FF)
    val Glow = Color(0x734FA3FF)
    val Text = Color(0xFFF2F7FF)
    val Muted = Color(0xFF9DB4D8)
    val Faint = Color(0xFF5C7AA8)
    val Xp = Color(0xFF4FA3FF)
    val Hp = Color(0xFFFF4D5E)
    val Mp = Color(0xFF8B7CFF)
    val Ok = Color(0xFF39D98A)
    val Warn = Color(0xFFFFB020)

    fun difficultyColor(d: Difficulty): Color = when (d) {
        Difficulty.EASY -> Ok
        Difficulty.NORMAL -> Xp
        Difficulty.HARD -> Warn
        Difficulty.EXTREME -> Hp
    }
}

/** Roboto Condensed ships on every Android device; uppercase + tracking gives the System look. */
val DisplayFamily: FontFamily = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), weight = FontWeight.Bold),
    Font(DeviceFontFamilyName("sans-serif-condensed"), weight = FontWeight.Normal)
)

val SystemTypography = Typography(
    displayLarge = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 44.sp, letterSpacing = 1.sp),
    displayMedium = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = 2.sp),
    headlineMedium = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 4.sp),
    titleLarge = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.sp),
    titleMedium = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.5.sp),
    labelLarge = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 2.sp),
    labelMedium = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.5.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp)
)

private val SystemColorScheme = darkColorScheme(
    primary = Sys.Line,
    onPrimary = Sys.Bg0,
    secondary = Sys.Mp,
    onSecondary = Sys.Bg0,
    tertiary = Sys.Ok,
    background = Sys.Bg0,
    onBackground = Sys.Text,
    surface = Sys.Bg1,
    onSurface = Sys.Text,
    surfaceVariant = Sys.Bg2,
    onSurfaceVariant = Sys.Muted,
    outline = Sys.LineDim,
    error = Sys.Hp,
    onError = Sys.Bg0,
    surfaceContainer = Sys.Bg2,
    surfaceContainerHigh = Sys.Bg2,
    surfaceContainerHighest = Sys.Bg2,
    surfaceContainerLow = Sys.Bg1,
    surfaceContainerLowest = Sys.Bg0
)

@Composable
fun HabitSystemTheme(content: @Composable () -> Unit) {
    // The System is always dark, whatever the device theme says.
    MaterialTheme(colorScheme = SystemColorScheme, typography = SystemTypography, content = content)
}
