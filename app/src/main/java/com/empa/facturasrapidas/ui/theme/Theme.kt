package com.empa.facturasrapidas.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Shapes

private val MaterialYouLight = lightColorScheme(
    primary = Color(0xFF4935C8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5DEFF),
    onPrimaryContainer = Color(0xFF18006B),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1E192B),
    tertiary = Color(0xFF7D5260),
    background = Color(0xFFF8F6FF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFFFFBFF),
    onSurface = Color(0xFF1C1B20),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    surfaceContainer = Color(0xFFF0ECF6),
    surfaceContainerHigh = Color(0xFFEAE6F0),
    outline = Color(0xFF79747E)
)

private val MaterialYouDark = darkColorScheme(
    primary = Color(0xFFB9A8FF),
    onPrimary = Color(0xFF261080),
    primaryContainer = Color(0xFF4935C8),
    onPrimaryContainer = Color(0xFFE5DEFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF494257),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8),
    background = Color(0xFF111018),
    onBackground = Color(0xFFE7E1EB),
    surface = Color(0xFF171620),
    onSurface = Color(0xFFE7E1EB),
    surfaceVariant = Color(0xFF302D3A),
    onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color(0xFF100F17),
    surfaceContainerLow = Color(0xFF1B1A24),
    surfaceContainer = Color(0xFF201F2A),
    surfaceContainerHigh = Color(0xFF292733),
    surfaceContainerHighest = Color(0xFF34313F),
    outline = Color(0xFF938D9A)
)

private val MaterialYouShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
)

@Composable
fun FacturasRapidasTheme(
    themeMode: String = "adaptivo",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        "claro" -> false
        "oscuro" -> true
        else -> systemDark
    }
    val dynamicColor = themeMode == "adaptivo"
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> MaterialYouDark
        else -> MaterialYouLight
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = MaterialYouShapes,
        content = content
    )
}
