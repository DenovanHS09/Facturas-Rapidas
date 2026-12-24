package com.empa.facturasrapidas.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.empa.facturasrapidas.R

// Tonal Material You fallback for Android 6–11.
// Android 12+ uses the wallpaper-derived system palette in every theme mode.
private val YouLightFallback = lightColorScheme(
    primary = Color(0xFF5146A8), onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DFFF), onPrimaryContainer = Color(0xFF180B55),
    secondary = Color(0xFF625B71), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8), onSecondaryContainer = Color(0xFF1E192B),
    tertiary = Color(0xFF80546C), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8E8), onTertiaryContainer = Color(0xFF321124),
    error = Color(0xFFBA1A1A),
    background = Color(0xFFF8F7FC), onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFF8F7FC), onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE7E1EC), onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F0F8),
    surfaceContainer = Color(0xFFEFEAF4),
    surfaceContainerHigh = Color(0xFFE9E4EF),
    surfaceContainerHighest = Color(0xFFE3DEE9),
    outline = Color(0xFF79747E), outlineVariant = Color(0xFFCAC4D0)
)

private val YouDarkFallback = darkColorScheme(
    primary = Color(0xFFC9BEFF), onPrimary = Color(0xFF2D216F),
    primaryContainer = Color(0xFF493D88), onPrimaryContainer = Color(0xFFE7DFFF),
    secondary = Color(0xFFCCC2DC), onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF494257), onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFF0B8D2), onTertiary = Color(0xFF4A2539),
    tertiaryContainer = Color(0xFF633B50), onTertiaryContainer = Color(0xFFFFD8E8),
    background = Color(0xFF141318), onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF141318), onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF49454F), onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1C1B20),
    surfaceContainer = Color(0xFF201F26),
    surfaceContainerHigh = Color(0xFF2A2930),
    surfaceContainerHighest = Color(0xFF35343B),
    outline = Color(0xFF938F99), outlineVariant = Color(0xFF49454F)
)

private val YouShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
)

private val PlexSans = FontFamily(
    Font(R.font.ibm_plex_sans_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_semibold, FontWeight.SemiBold)
)

val PlexMonoFontFamily = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal)
)

private val YouTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = PlexSans, fontWeight = FontWeight.Normal, letterSpacing = (-0.5).sp),
        displayMedium = displayMedium.copy(fontFamily = PlexSans),
        displaySmall = displaySmall.copy(fontFamily = PlexSans),
        headlineLarge = headlineLarge.copy(fontFamily = PlexSans, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.25).sp),
        headlineMedium = headlineMedium.copy(fontFamily = PlexSans, fontWeight = FontWeight.SemiBold),
        headlineSmall = headlineSmall.copy(fontFamily = PlexSans),
        titleLarge = titleLarge.copy(fontFamily = PlexSans, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleMedium = titleMedium.copy(fontFamily = PlexSans, fontWeight = FontWeight.Medium),
        titleSmall = titleSmall.copy(fontFamily = PlexSans),
        bodyLarge = bodyLarge.copy(fontFamily = PlexSans, lineHeight = 24.sp),
        bodyMedium = bodyMedium.copy(fontFamily = PlexSans, lineHeight = 20.sp),
        bodySmall = bodySmall.copy(fontFamily = PlexSans),
        labelLarge = labelLarge.copy(fontFamily = PlexSans, fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontFamily = PlexSans),
        labelSmall = labelSmall.copy(fontFamily = PlexSans)
    )
}

@Composable
fun FacturasRapidasTheme(
    themeMode: String = "adaptivo",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode.lowercase()) {
        "claro" -> false
        "oscuro" -> true
        else -> systemDark
    }

    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        darkTheme -> YouDarkFallback
        else -> YouLightFallback
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = YouTypography,
        shapes = YouShapes,
        content = content
    )
}
