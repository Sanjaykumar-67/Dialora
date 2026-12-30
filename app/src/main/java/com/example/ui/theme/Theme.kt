package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SkDarkColorScheme = darkColorScheme(
    primary = CallGreen,
    onPrimary = OnCallGreen,
    primaryContainer = IndigoSurfaceHigh,
    onPrimaryContainer = TextPrimaryDark,
    secondary = TextSecondaryDark,
    onSecondary = IndigoBgDeep,
    secondaryContainer = IndigoSurface,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = WarningAmber,
    onTertiary = IndigoBgDeep,
    background = IndigoBg,
    onBackground = TextPrimaryDark,
    surface = IndigoSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = IndigoSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    outline = IndigoOutline,
    outlineVariant = IndigoOutlineSubtle,
    error = DeclineRed,
    onError = Color.White,
    errorContainer = DeclineRedSoft,
    onErrorContainer = Color(0xFFFFB4AB)
)

private val SkLightColorScheme = lightColorScheme(
    primary = CallGreenLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F5E3),
    onPrimaryContainer = TextPrimaryLight,
    secondary = TextSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceHigh,
    onSecondaryContainer = TextPrimaryLight,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightOutline,
    error = DeclineRed,
    onError = Color.White
)

private val SkShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SkDialerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SkDarkColorScheme else SkLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SkShapes,
        content = content
    )
}
