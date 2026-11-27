package com.medialarma.app.presentation.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.medialarma.app.R
import com.medialarma.app.domain.model.AppException

/**
 * Texto para la interfaz que el ViewModel puede preparar sin un Context: o un recurso de strings.xml
 * (con argumentos) o un texto que ya viene listo (por ejemplo, el mensaje en español de la API).
 */
sealed interface UiText {
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Raw(val value: String) : UiText
}

fun uiText(@StringRes id: Int, vararg args: Any): UiText = UiText.Res(id, args.toList())

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Res -> stringResource(id, *args.toTypedArray())
    is UiText.Raw -> value
}

/**
 * Mensaje para un error. Los de red y los HTTP sin cuerpo usan strings.xml; los de la API ya traen
 * un mensaje en español pensado para el usuario.
 */
fun Throwable.toUiText(): UiText {
    val app = this as? AppException
    return when {
        app?.code == AppException.NETWORK -> uiText(R.string.error_network)
        app != null && app.code.startsWith(AppException.HTTP_PREFIX) ->
            uiText(R.string.error_server, app.code.removePrefix(AppException.HTTP_PREFIX))
        !message.isNullOrBlank() -> UiText.Raw(message.orEmpty())
        else -> uiText(R.string.error_unknown)
    }
}
