package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GooglePlusColorScheme = lightColorScheme(
    primary = GPlusRed,
    onPrimary = PureWhite,
    primaryContainer = GPlusRedSoft,
    onPrimaryContainer = GPlusRedDark,
    secondary = GPlusBlue,
    onSecondary = PureWhite,
    secondaryContainer = GPlusBluePillBg,
    onSecondaryContainer = GPlusBlueLabel,
    tertiary = GPlusGreen,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftCanvas,
    onSurfaceVariant = InkSecondary,
    outline = BevelBorder,
    outlineVariant = HairlineDivider,
    error = GPlusRedDark,
    onError = PureWhite
)

private val GooglePlusShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun GooglePlusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GooglePlusColorScheme,
        typography = GooglePlusTypography,
        shapes = GooglePlusShapes,
        content = content
    )
}
