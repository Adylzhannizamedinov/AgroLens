package com.agrolens.agroanalytics.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AgroColors = lightColorScheme(
    primary = Color(0xFF24613E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEEDC),
    onPrimaryContainer = Color(0xFF153D2A),
    secondary = Color(0xFFB17A3D),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F7F2),
    onBackground = Color(0xFF17251B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17251B),
    surfaceVariant = Color(0xFFEDF1E9),
    onSurfaceVariant = Color(0xFF59665B),
    outline = Color(0xFFD8E0D5),
    error = Color(0xFFB3261E)
)

@Composable
fun AgroLensTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AgroColors, content = content)
}
