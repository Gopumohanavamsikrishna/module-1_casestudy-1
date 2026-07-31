package com.example.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = BentoPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = BentoPurpleContainer,
    onPrimaryContainer = BentoPurpleOnContainer,
    secondary = BentoBluePrimary,
    onSecondary = Color.White,
    secondaryContainer = BentoBlueContainer,
    onSecondaryContainer = BentoBlueOnContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    background = BentoBackgroundDark,
    onBackground = Color(0xFFE6E1E5),
    surface = BentoSurfaceDark,
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = BentoSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = BentoOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = BentoPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = BentoPurpleContainer,
    onPrimaryContainer = BentoPurpleOnContainer,
    secondary = BentoBluePrimary,
    onSecondary = Color.White,
    secondaryContainer = BentoBlueContainer,
    onSecondaryContainer = BentoBlueOnContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberOnContainer,
    background = BentoBackgroundLight,
    onBackground = Color(0xFF1D1B20),
    surface = BentoSurfaceLight,
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = BentoSurfaceVariantLight,
    onSurfaceVariant = Color(0xFF49454F),
    outline = BentoOutlineLight
)

@Composable
fun AgentWorkflowTheme(
    darkTheme: Boolean = false, // Light mode by default for Bento Grid M3 aesthetic
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    AgentWorkflowTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}
