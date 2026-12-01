package com.medialarma.app.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Colores de la guía de estilo de Figma ("MediAlarma / Color"). Todos los pares texto/fondo cumplen WCAG AA o AAA.

// Primario (acciones principales y selección)
val Teal40 = Color(0xFF00696D)
val Teal90 = Color(0xFFC9EDEE)
val Teal10 = Color(0xFF002022)

// Neutros
val Ink = Color(0xFF161D1D)            // texto principal
val InkVariant = Color(0xFF3B4848)     // texto secundario
val Outline = Color(0xFF5E6E6E)        // borde de campos
val OutlineVariant = Color(0xFFE3EAEA) // borde de tarjetas y barra inferior
val Neutral95 = Color(0xFFE6ECEC)      // contenedor neutro
val Background = Color(0xFFF4F7F7)     // fondo de pantalla
val Surface = Color(0xFFFFFFFF)

// Advertencia (atrasada, permisos)
val Amber40 = Color(0xFF7A4100)
val Amber95 = Color(0xFFFFE2C4)

// Error y acciones destructivas
val Red40 = Color(0xFFA8221A)
val Red95 = Color(0xFFFBE1DE)

// Snackbar
val InkInverse = Color(0xFF2B3232)
val OnInkInverse = Color(0xFFECF2F2)

/** Par de colores (texto e icono sobre fondo) para un estado. */
@Immutable
data class StatusColors(val content: Color, val container: Color)

/** Estados de una toma: siempre se muestran con icono + texto + color. */
@Immutable
data class MediAlarmaStatusColors(
    val taken: StatusColors = StatusColors(Color(0xFF17652B), Color(0xFFD3F2DA)),
    val late: StatusColors = StatusColors(Amber40, Amber95),
    val neutral: StatusColors = StatusColors(Color(0xFF4A5555), Neutral95),
    val missed: StatusColors = StatusColors(Red40, Red95)
)
