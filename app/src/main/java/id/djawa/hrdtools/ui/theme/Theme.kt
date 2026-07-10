package id.djawa.hrdtools.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CorporateNavy = Color(0xFF1B3B5A)
val CorporateNavyDark = Color(0xFF0F2439)
val SageGreen = Color(0xFF7B9D73)
val SoftGold = Color(0xFFD4AF37)
val SurfaceLight = Color(0xFFFAFAFA)
val SurfaceDark = Color(0xFF121212)

private val LightColors = lightColorScheme(
    primary = CorporateNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8F2),
    onPrimaryContainer = CorporateNavyDark,
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2EBDD),
    onSecondaryContainer = Color(0xFF243B21),
    tertiary = SoftGold,
    onTertiary = CorporateNavyDark,
    tertiaryContainer = Color(0xFFFFF2C8),
    background = Color(0xFFF6F8FA),
    surface = SurfaceLight,
    surfaceVariant = Color(0xFFE8ECEF),
    onBackground = Color(0xFF212121),
    onSurface = Color(0xFF212121),
    onSurfaceVariant = Color(0xFF5F6770),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7CCE0),
    onPrimary = CorporateNavyDark,
    primaryContainer = CorporateNavy,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFAEC7A6),
    onSecondary = Color(0xFF183016),
    tertiary = Color(0xFFE5C965),
    onTertiary = Color(0xFF3B2F00),
    background = SurfaceDark,
    surface = Color(0xFF1B1E22),
    surfaceVariant = Color(0xFF2A3036),
    onBackground = Color(0xFFF4F6F8),
    onSurface = Color(0xFFF4F6F8),
    onSurfaceVariant = Color(0xFFC3CBD2),
    error = Color(0xFFFFB4AB)
)

private val SinergiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )
)

private val SinergiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HrdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SinergiTypography,
        shapes = SinergiShapes,
        content = content
    )
}
