package com.empa.facturasrapidas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val FacturasColorScheme = lightColorScheme(
    primary = Color(0xFF176B87),
    onPrimary = Color.White,
    secondary = Color(0xFF477D75),
    background = Color(0xFFF7F9FA),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEAF1F4)
)

@Composable
fun FacturasRapidasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FacturasColorScheme,
        content = content
    )
}
