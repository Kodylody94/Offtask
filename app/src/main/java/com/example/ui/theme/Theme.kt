package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// Exact Off Task Podcast brand palette from index.css
val Paper = Color(0xFFFFF6E7)
val CardCream = Color(0xFFFFFDF8)
val Ink50 = Color(0xFFF5EFFB)
val Ink100 = Color(0xFFEEE3F7)
val Ink200 = Color(0xFFE3D6EF)
val Ink300 = Color(0xFFD3C1E3)
val Ink400 = Color(0xFFB9A7CE)
val Ink500 = Color(0xFF6E587F)
val Ink600 = Color(0xFF5C456F)
val Ink700 = Color(0xFF4C3460)
val Ink800 = Color(0xFF39234F)
val Ink900 = Color(0xFF28173E)
val Ink950 = Color(0xFF1B0F2E)
val StageGlow = Color(0xFF55237E)
val StageEnd = Color(0xFF301550)

val Brand50 = Color(0xFFF1E7FF)
val Brand300 = Color(0xFFDBBAFF)
val Brand400 = Color(0xFFB987FF)
val Brand500 = Color(0xFF7B2FF7)
val Brand600 = Color(0xFF6920DF)
val Brand700 = Color(0xFF5415B7)
val Brand800 = Color(0xFF42108F)

val VibePink = Color(0xFFFF3FB4)
val RetroLime = Color(0xFFC8FF3D)
val ElectricTeal = Color(0xFF21E6E0)
val Tangie = Color(0xFFFF8A32)
val SmileyYellow = Color(0xFFFFE13F)

val ErrorBgLight = Color(0xFFFEF2F2)
val ErrorBorderLight = Color(0xFFFECACA)
val ErrorTextLight = Color(0xFFB91C1C)
val ErrorBgDark = Color(0xFF450A0A)
val ErrorBorderDark = Color(0xFF7F1D1D)
val ErrorTextDark = Color(0xFFFCA5A5)

@Immutable
data class OffTaskPalette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val subtleSurface: Color,
    val border: Color,
    val mutedText: Color,
    val strongText: Color,
    val brandPrimary: Color,
    val brandAccent: Color,
    val brandTint: Color,
    val brandOnTint: Color,
    val stageInk: Color,
    val stagePaper: Color,
    val stageGlow: Color,
    val stageEnd: Color,
    val vibePink: Color,
    val retroLime: Color,
    val electricTeal: Color,
    val tangie: Color,
    val smileyYellow: Color,
    val errorBg: Color,
    val errorBorder: Color,
    val errorText: Color,
    val progressTrack: Color,
    val navSelectedBg: Color,
    val navSelectedText: Color,
    val navUnselectedText: Color,
    val activePillBg: Color,
    val activePillText: Color,
    val inactivePillBg: Color,
    val inactivePillText: Color,
)

private val LightOffTaskPalette = OffTaskPalette(
    isDark = false,
    background = Paper,
    card = CardCream,
    subtleSurface = Ink50,
    border = Ink200,
    mutedText = Ink500,
    strongText = Ink900,
    brandPrimary = Brand600,
    brandAccent = Brand500,
    brandTint = Brand50,
    brandOnTint = Brand700,
    stageInk = Ink950,
    stagePaper = Paper,
    stageGlow = StageGlow,
    stageEnd = StageEnd,
    vibePink = VibePink,
    retroLime = RetroLime,
    electricTeal = ElectricTeal,
    tangie = Tangie,
    smileyYellow = SmileyYellow,
    errorBg = ErrorBgLight,
    errorBorder = ErrorBorderLight,
    errorText = ErrorTextLight,
    progressTrack = Ink100,
    navSelectedBg = Brand50,
    navSelectedText = Brand700,
    navUnselectedText = Ink600,
    activePillBg = Ink900,
    activePillText = Color.White,
    inactivePillBg = Ink100,
    inactivePillText = Ink600,
)

private val DarkOffTaskPalette = OffTaskPalette(
    isDark = true,
    background = Ink950,
    card = Ink900,
    subtleSurface = Ink800,
    border = Ink800,
    mutedText = Ink400,
    strongText = Ink100,
    brandPrimary = Brand500,
    brandAccent = Brand400,
    brandTint = Ink800,
    brandOnTint = Brand300,
    stageInk = Ink950,
    stagePaper = Paper,
    stageGlow = StageGlow,
    stageEnd = StageEnd,
    vibePink = VibePink,
    retroLime = RetroLime,
    electricTeal = ElectricTeal,
    tangie = Tangie,
    smileyYellow = SmileyYellow,
    errorBg = ErrorBgDark,
    errorBorder = ErrorBorderDark,
    errorText = ErrorTextDark,
    progressTrack = Ink800,
    navSelectedBg = Ink800,
    navSelectedText = Brand300,
    navUnselectedText = Ink300,
    activePillBg = CardCream,
    activePillText = Ink900,
    inactivePillBg = Ink800,
    inactivePillText = Ink300,
)

val LocalOffTaskPalette = staticCompositionLocalOf { LightOffTaskPalette }

val BungeeFontFamily = FontFamily(
    Font(R.font.bungee, FontWeight.Normal),
)

val PoppinsFontFamily = FontFamily(
    Font(R.font.poppins, FontWeight.Normal),
    Font(R.font.poppins, FontWeight.SemiBold),
    Font(R.font.poppins, FontWeight.Bold),
)

val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat, FontWeight.Normal),
    Font(R.font.montserrat, FontWeight.Medium),
    Font(R.font.montserrat, FontWeight.SemiBold),
    Font(R.font.montserrat, FontWeight.Bold),
)

private val OffTaskTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = BungeeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = BungeeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = BungeeFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = MontserratFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.8.sp,
    ),
)

private val OffTaskShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

private val LightColors = lightColorScheme(
    primary = Brand600,
    onPrimary = Color.White,
    primaryContainer = Brand50,
    onPrimaryContainer = Brand700,
    secondary = ElectricTeal,
    onSecondary = Ink950,
    tertiary = VibePink,
    onTertiary = Color.White,
    background = Paper,
    onBackground = Ink900,
    surface = CardCream,
    onSurface = Ink900,
    surfaceVariant = Ink50,
    onSurfaceVariant = Ink500,
    outline = Ink200,
    outlineVariant = Ink100,
    error = ErrorTextLight,
    onError = Color.White,
    errorContainer = ErrorBgLight,
    onErrorContainer = ErrorTextLight,
)

private val DarkColors = darkColorScheme(
    primary = Brand400,
    onPrimary = Ink950,
    primaryContainer = Ink800,
    onPrimaryContainer = Brand300,
    secondary = ElectricTeal,
    onSecondary = Ink950,
    tertiary = VibePink,
    onTertiary = Color.White,
    background = Ink950,
    onBackground = Ink100,
    surface = Ink900,
    onSurface = Ink100,
    surfaceVariant = Ink800,
    onSurfaceVariant = Ink400,
    outline = Ink700,
    outlineVariant = Ink800,
    error = ErrorTextDark,
    onError = Ink950,
    errorContainer = ErrorBgDark,
    onErrorContainer = ErrorTextDark,
)

object OffTaskTheme {
    val palette: OffTaskPalette
        @Composable get() = LocalOffTaskPalette.current
}

@Composable
fun OffTaskTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkOffTaskPalette else LightOffTaskPalette
    val colorScheme = if (darkTheme) DarkColors else LightColors

    CompositionLocalProvider(LocalOffTaskPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OffTaskTypography,
            shapes = OffTaskShapes,
            content = content,
        )
    }
}
