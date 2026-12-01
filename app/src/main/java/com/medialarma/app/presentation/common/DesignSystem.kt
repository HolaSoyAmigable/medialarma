package com.medialarma.app.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.medialarma.app.R
import com.medialarma.app.presentation.theme.MediAlarmaTheme
import com.medialarma.app.presentation.theme.StatusColors

/*
 * Componentes de la página "🧩 Componentes" de Figma. Medidas de la guía de estilo:
 * objetivos táctiles de 56 dp, márgenes laterales de 24 dp y 16 dp entre elementos.
 */

/** Margen lateral de todas las pantallas. */
val ScreenPadding = 24.dp

/** Separación entre elementos. */
val ItemSpacing = 16.dp

/** Alto mínimo de botones e iconos tocables. */
val TouchTarget = 56.dp

// ---------------------------------------------------------------- Barra superior

/**
 * Título de 28 sp y, si hay [onBack], botón Atrás de 56 × 56 dp. Respeta la barra de estado del sistema.
 */
@Composable
fun MaTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .heightIn(min = 72.dp)
                .padding(start = if (onBack == null) ScreenPadding else 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(TouchTarget)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
    }
}

// ---------------------------------------------------------------- Botones

enum class MaButtonStyle { Primary, Secondary, Tonal, Text, Danger, DangerOutline }

/**
 * Botón de 56 dp de alto, radio 16 y texto de 18 sp. Variantes de Figma: Primario, Secundario, Tonal, Texto
 * y Peligro. [loading] muestra un indicador y desactiva el botón.
 */
@Composable
fun MaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: MaButtonStyle = MaButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val sized = modifier.heightIn(min = TouchTarget)
    val padding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    val content: @Composable RowScope.() -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 3.dp,
                color = buttonContentColor(style)
            )
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
    val active = enabled && !loading
    when (style) {
        MaButtonStyle.Primary, MaButtonStyle.Danger, MaButtonStyle.Tonal -> Button(
            onClick = onClick,
            enabled = active,
            shape = shape,
            contentPadding = padding,
            colors = when (style) {
                MaButtonStyle.Danger -> ButtonDefaults.buttonColors(
                    containerColor = colors.error, contentColor = colors.onError
                )
                MaButtonStyle.Tonal -> ButtonDefaults.buttonColors(
                    containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer
                )
                else -> ButtonDefaults.buttonColors()
            },
            modifier = sized,
            content = content
        )
        MaButtonStyle.Secondary, MaButtonStyle.DangerOutline -> {
            val tint = if (style == MaButtonStyle.Secondary) colors.primary else colors.error
            OutlinedButton(
                onClick = onClick,
                enabled = active,
                shape = shape,
                contentPadding = padding,
                border = BorderStroke(2.dp, if (active) tint else colors.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface, contentColor = tint),
                modifier = sized,
                content = content
            )
        }
        MaButtonStyle.Text -> TextButton(
            onClick = onClick,
            enabled = active,
            shape = shape,
            contentPadding = padding,
            modifier = sized,
            content = content
        )
    }
}

@Composable
private fun buttonContentColor(style: MaButtonStyle): Color = when (style) {
    MaButtonStyle.Primary -> MaterialTheme.colorScheme.onPrimary
    MaButtonStyle.Danger -> MaterialTheme.colorScheme.onError
    MaButtonStyle.Tonal -> MaterialTheme.colorScheme.onPrimaryContainer
    MaButtonStyle.DangerOutline -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.primary
}

// ---------------------------------------------------------------- Campo de texto

/**
 * Etiqueta siempre visible arriba, caja de 60 dp con borde de 1.5 dp (3 dp enfocado o con error) y, debajo,
 * texto de ayuda o error con icono.
 */
@Composable
fun MaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    helper: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val isError = error != null
    val borderColor = when {
        isError -> colors.error
        focused -> colors.primary
        else -> colors.outline
    }
    val borderWidth: Dp = if (isError || focused) 3.dp else 1.5.dp
    val shape = MaterialTheme.shapes.small

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isError) colors.error else colors.onSurface
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle.copy(color = colors.onSurface),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .background(colors.surface, shape)
                        .border(borderWidth, borderColor, shape)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
                ) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = textStyle, color = colors.onSurfaceVariant)
                    }
                    inner()
                }
            }
        )
        when {
            error != null -> Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.padding(top = 2.dp).size(18.dp)
                )
                Text(error, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
            helper != null -> Text(
                helper,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------- Tarjetas y avisos

/** Tarjeta blanca, radio 16, borde suave. Si tiene [onClick], toda la tarjeta es tocable. */
@Composable
fun MaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    val inner: @Composable () -> Unit = {
        Column(Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = border,
            shadowElevation = 1.dp,
            content = inner
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = border,
            shadowElevation = 1.dp,
            content = inner
        )
    }
}

enum class BannerKind { Info, Warning, Error }

/**
 * Aviso con icono, título opcional, texto y acción. Info usa el contenedor primario (permisos, sugerencias),
 * Warning el ámbar y Error el rojo claro.
 */
@Composable
fun MaBanner(
    text: String,
    modifier: Modifier = Modifier,
    kind: BannerKind = BannerKind.Info,
    icon: ImageVector? = null,
    title: String? = null,
    actionText: String? = null,
    actionIcon: ImageVector? = null,
    actionStyle: MaButtonStyle = MaButtonStyle.Primary,
    onAction: (() -> Unit)? = null
) {
    val status = MediAlarmaTheme.status
    val (container, accent) = when (kind) {
        BannerKind.Info -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        BannerKind.Warning -> status.late.container to status.late.content
        BannerKind.Error -> status.missed.container to status.missed.content
    }
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = container) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                val shownIcon = icon ?: if (kind == BannerKind.Info) null else Icons.Filled.Warning
                if (shownIcon != null) {
                    Icon(shownIcon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (title != null) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = accent)
                    }
                    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            if (actionText != null && onAction != null) {
                MaButton(
                    text = actionText,
                    onClick = onAction,
                    style = actionStyle,
                    icon = actionIcon,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Estados y etiquetas

/** Etiqueta de estado: icono + texto + color (nunca solo color). */
@Composable
fun StatusChip(text: String, icon: ImageVector, colors: StatusColors, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(colors.container, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = colors.content)
    }
}

/** Encabezado de sección (22 sp). */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Círculo con las iniciales de una persona. */
@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }
    Box(
        modifier
            .size(size)
            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/** Icono dentro de un cuadro de color (listas) o un círculo grande (pantallas de estado). */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    circle: Boolean = false
) {
    Box(
        modifier
            .size(size)
            .background(container, if (circle) CircleShape else MaterialTheme.shapes.small),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(size * 0.5f))
    }
}

/** Fila de ajuste dentro de una tarjeta: icono, título, ayuda y un interruptor. Toda la fila es tocable. */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = TouchTarget)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Dato con etiqueta a la izquierda y valor a la derecha (detalle del medicamento). */
@Composable
fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

// ---------------------------------------------------------------- Diálogo de confirmación

/**
 * Confirmación antes de una acción irreversible (Figma 4.5): icono, pregunta, consecuencia, botón de peligro
 * a lo ancho y "Cancelar" debajo.
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector? = null,
    danger: Boolean = true
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (icon != null) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(
                    message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                MaButton(
                    text = confirmText,
                    onClick = onConfirm,
                    style = if (danger) MaButtonStyle.Danger else MaButtonStyle.Primary,
                    icon = icon.takeIf { danger },
                    modifier = Modifier.fillMaxWidth()
                )
                MaButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = onDismiss,
                    style = MaButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
