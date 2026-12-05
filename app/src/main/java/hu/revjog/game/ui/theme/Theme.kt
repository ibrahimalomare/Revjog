package hu.revjog.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// 1526 Hungarian Renaissance Palette
val CarvedWalnut = Color(0xFF1F1510)
val DeepOak = Color(0xFF2C1E16)
val WarmOakSurface = Color(0xFF3A281E)
val AntiqueBrass = Color(0xFFC59B43)
val BrightBrass = Color(0xFFE0BA63)
val Parchment = Color(0xFFF4EAD5)
val ParchmentMuted = Color(0xFFCBBBA0)
val DanubeSlate = Color(0xFF2E4A59)
val HeraldicCrimson = Color(0xFF8B2635)
val PolishedBone = Color(0xFFF5EFE0)
val EbonyDisc = Color(0xFF1A1411)

private val RevjogColorScheme = darkColorScheme(
    primary = AntiqueBrass,
    onPrimary = CarvedWalnut,
    primaryContainer = Color(0xFF4D3A16),
    onPrimaryContainer = Parchment,
    secondary = DanubeSlate,
    onSecondary = Parchment,
    secondaryContainer = Color(0xFF1E333E),
    onSecondaryContainer = Parchment,
    tertiary = HeraldicCrimson,
    onTertiary = Parchment,
    background = CarvedWalnut,
    onBackground = Parchment,
    surface = DeepOak,
    onSurface = Parchment,
    surfaceVariant = WarmOakSurface,
    onSurfaceVariant = ParchmentMuted,
    outline = Color(0xFF6B5338),
    outlineVariant = Color(0xFF463425)
)

private val RevjogHighContrastScheme = RevjogColorScheme.copy(
    primary = Color(0xFFFFD54F),
    onPrimary = Color.Black,
    background = Color(0xFF0E0A08),
    surface = Color(0xFF19120E),
    onBackground = Color.White,
    onSurface = Color.White,
    outline = Color(0xFFFFD54F)
)

val RevjogTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = 1.5.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.5.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
)

@Composable
fun RevjogTheme(
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (highContrast) RevjogHighContrastScheme else RevjogColorScheme,
        typography = RevjogTypography,
        content = content
    )
}
