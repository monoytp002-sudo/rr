package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = Color.White,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = OnSaffronContainer,
    secondary = VegGreen,
    onSecondary = Color.White,
    secondaryContainer = VegGreenContainer,
    onSecondaryContainer = VegGreen,
    tertiary = StatusPreparing,
    onTertiary = Color.White,
    tertiaryContainer = StatusPreparingContainer,
    onTertiaryContainer = Color(0xFF4A2A00),
    background = IvoryCanvas,
    onBackground = EspressoInk,
    surface = CrispCard,
    onSurface = EspressoInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = SlateCharcoal,
    outline = WarmBorder,
    outlineVariant = Color(0xFFEDE6DA),
    error = NonVegRed,
    onError = Color.White,
    errorContainer = NonVegRedContainer,
    onErrorContainer = NonVegRed,
    surfaceContainerLowest = CrispCard,
    surfaceContainerLow = SoftCream,
    surfaceContainer = WarmSurfaceVariant,
    surfaceContainerHigh = Color(0xFFECE4D8),
    surfaceContainerHighest = Color(0xFFE5DBCD)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Color(0xFF7ADBA5),
    onSecondary = Color(0xFF003920),
    secondaryContainer = Color(0xFF0D4E32),
    onSecondaryContainer = Color(0xFFBDF5D3),
    tertiary = Color(0xFFFFC86B),
    onTertiary = Color(0xFF422C00),
    tertiaryContainer = Color(0xFF5D3F00),
    onTertiaryContainer = Color(0xFFFFDFAA),
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF332B25),
    error = Color(0xFFFF897D),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF100E0C),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = Color(0xFF352D27),
    surfaceContainerHighest = Color(0xFF413730)
)

val BistroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BistroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = BistroShapes,
        content = content
    )
}
