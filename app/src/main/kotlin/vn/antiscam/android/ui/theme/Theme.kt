package vn.antiscam.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SafeSurface = Color(0xFFE8F5E9)
val SafeOnSurface = Color(0xFF0D3B16)
val CautionSurface = Color(0xFFFFF8E1)
val CautionOnSurface = Color(0xFF4E2A00)
val HighSurface = Color(0xFFFFF0E5)
val HighOnSurface = Color(0xFF6E1F00)
val CriticalRed = Color(0xFFB71C1C)
val CriticalOnRed = Color.White
val PrimaryShieldBlue = Color(0xFF1D4ED8)
val HighContrastText = Color(0xFF111827)

private val AntiScamLightColors = lightColorScheme(
    primary = PrimaryShieldBlue,
    onPrimary = Color.White,
    background = Color(0xFFF5F7FA),
    onBackground = HighContrastText,
    surface = Color.White,
    onSurface = HighContrastText,
    error = CriticalRed,
    onError = CriticalOnRed
)

@Composable
fun AntiScamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AntiScamLightColors,
        typography = ElderlyTypography,
        content = content
    )
}
