package vn.antiscam.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val SafeSurface = Color(0xFFE6F6EC)
val SafeOnSurface = Color(0xFF0A3D20)
val CautionSurface = Color(0xFFFFF7E0)
val CautionOnSurface = Color(0xFF5C3400)
val HighSurface = Color(0xFFFFEEE2)
val HighOnSurface = Color(0xFF7A2400)
val CriticalRed = Color(0xFFC62828)
val CriticalOnRed = Color.White
val PrimaryShieldBlue = Color(0xFF1246A6)
val HighContrastText = Color(0xFF0F172A)

val HeroBlueStart = Color(0xFF0F3D91)
val HeroBlueEnd = Color(0xFF1D63DC)
val HeroGreenStart = Color(0xFF0B6B3A)
val HeroGreenEnd = Color(0xFF169954)
val HeroAmberStart = Color(0xFFB45309)
val HeroAmberEnd = Color(0xFFD97706)
val CardBorder = Color(0xFFDCE4F0)
val MutedText = Color(0xFF475569)

private val AntiScamLightColors = lightColorScheme(
    primary = PrimaryShieldBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF07245E),
    secondary = Color(0xFF0F7A3E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F6EC),
    onSecondaryContainer = Color(0xFF0A3D20),
    background = Color(0xFFF2F5FA),
    onBackground = HighContrastText,
    surface = Color.White,
    onSurface = HighContrastText,
    surfaceVariant = Color(0xFFE8EEF7),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = CriticalRed,
    onError = CriticalOnRed
)

private val AntiScamShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun AntiScamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AntiScamLightColors,
        typography = ElderlyTypography,
        shapes = AntiScamShapes,
        content = content
    )
}
