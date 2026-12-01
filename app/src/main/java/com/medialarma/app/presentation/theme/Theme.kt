package com.medialarma.app.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Paleta fija de Figma. No se usan los colores dinámicos de Android 12+ ni el modo oscuro: el diseño y los
 * contrastes se verificaron solo con esta paleta clara.
 */
private val ColorScheme = lightColorScheme(
    primary = Teal40,
    onPrimary = Surface,
    primaryContainer = Teal90,
    onPrimaryContainer = Teal10,
    inversePrimary = Teal90,
    secondary = Teal40,
    onSecondary = Surface,
    secondaryContainer = Teal90,
    onSecondaryContainer = Teal10,
    tertiary = Amber40,
    onTertiary = Surface,
    tertiaryContainer = Amber95,
    onTertiaryContainer = Amber40,
    background = Background,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Neutral95,
    onSurfaceVariant = InkVariant,
    surfaceTint = Teal40,
    inverseSurface = InkInverse,
    inverseOnSurface = OnInkInverse,
    error = Red40,
    onError = Surface,
    errorContainer = Red95,
    onErrorContainer = Red40,
    outline = Outline,
    outlineVariant = OutlineVariant,
    scrim = Ink,
    surfaceBright = Surface,
    surfaceDim = Background,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = Neutral95 // pista del interruptor apagado y carátula del reloj
)

private val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),  // chips de estado
    small = RoundedCornerShape(12.dp),      // campos de texto
    medium = RoundedCornerShape(16.dp),     // botones y tarjetas
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)  // diálogos
)

private val LocalStatusColors = staticCompositionLocalOf { MediAlarmaStatusColors() }

/** Acceso a los colores de estado: `MediAlarmaTheme.status.taken`, etc. */
object MediAlarmaTheme {
    val status: MediAlarmaStatusColors
        @Composable @ReadOnlyComposable get() = LocalStatusColors.current
}

@Composable
fun MediAlarmaTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalStatusColors provides MediAlarmaStatusColors()) {
        MaterialTheme(
            colorScheme = ColorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content
        )
    }
}
