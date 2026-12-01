package com.medialarma.app.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Escala ampliada de la guía de estilo (Roboto, la fuente del sistema). El texto base es de 18 sp y ningún
 * estilo baja de 16 sp. Al usar sp, la app respeta el tamaño de letra que la persona elija en Android.
 */
private fun style(size: Int, weight: FontWeight, lineHeight: Int, letterSpacing: Double = 0.0) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

val Typography = Typography(
    // Hora grande del formulario de horario
    displayMedium = style(56, FontWeight.Bold, 64),
    // Porcentaje de cumplimiento
    displaySmall = style(40, FontWeight.Bold, 48),
    // Hora de cada toma en "Hoy"
    headlineLarge = style(32, FontWeight.Bold, 40),
    // Título de pantalla
    headlineMedium = style(28, FontWeight.Bold, 36),
    headlineSmall = style(24, FontWeight.Bold, 32),
    // Encabezado: nombre del medicamento, secciones
    titleLarge = style(22, FontWeight.SemiBold, 28),
    // Cuerpo con énfasis: estados y datos importantes
    titleMedium = style(18, FontWeight.SemiBold, 26),
    titleSmall = style(16, FontWeight.SemiBold, 22),
    // Cuerpo grande: texto base de toda la app
    bodyLarge = style(18, FontWeight.Normal, 26),
    // Secundario: ayudas y datos complementarios (tamaño mínimo)
    bodyMedium = style(16, FontWeight.Normal, 24),
    bodySmall = style(16, FontWeight.Normal, 22),
    // Botón
    labelLarge = style(18, FontWeight.SemiBold, 24),
    // Etiqueta de campos y navegación
    labelMedium = style(16, FontWeight.Medium, 22),
    labelSmall = style(16, FontWeight.Medium, 20)
)
