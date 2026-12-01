package com.medialarma.app.presentation.contact

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medialarma.app.R
import com.medialarma.app.presentation.common.BannerKind
import com.medialarma.app.presentation.common.ItemSpacing
import com.medialarma.app.presentation.common.MaBanner
import com.medialarma.app.presentation.common.MaButton
import com.medialarma.app.presentation.common.MaTextField
import com.medialarma.app.presentation.common.MaTopBar
import com.medialarma.app.presentation.common.ScreenPadding
import com.medialarma.app.presentation.common.asString

/** Figma 1.4: formulario corto y tres accesos directos grandes (correo, llamada y WhatsApp). */
@Composable
fun ContactScreen(
    onBack: () -> Unit,
    viewModel: ContactViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val email = stringResource(R.string.contact_email)
    val phone = stringResource(R.string.contact_phone)
    val whatsapp = stringResource(R.string.contact_whatsapp)
    val subject = stringResource(R.string.contact_email_subject)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { MaTopBar(stringResource(R.string.contact_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(ItemSpacing)
        ) {
            Text(
                stringResource(R.string.contact_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            MaTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = stringResource(R.string.field_display_name),
                error = state.nameError?.asString()
            )
            MaTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.field_email),
                placeholder = stringResource(R.string.field_email_placeholder),
                error = state.emailError?.asString(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            MaTextField(
                value = state.message,
                onValueChange = viewModel::onMessageChange,
                label = stringResource(R.string.field_message),
                error = state.messageError?.asString(),
                singleLine = false,
                minLines = 4
            )
            if (state.sent) {
                MaBanner(text = stringResource(R.string.contact_sent), icon = Icons.Filled.CheckCircle)
            }
            state.error?.let { MaBanner(text = it.asString(), kind = BannerKind.Error) }
            MaButton(
                text = stringResource(R.string.action_send),
                onClick = viewModel::onSendClick,
                loading = state.isSending,
                icon = Icons.Filled.Mail,
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.contact_direct), style = MaterialTheme.typography.labelMedium)

            // Intents implícitos: abren la app de correo, el marcador o WhatsApp del teléfono.
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ContactTile(stringResource(R.string.contact_by_email), Icons.Filled.Mail, Modifier.weight(1f)) {
                    context.launch(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                            .putExtra(Intent.EXTRA_SUBJECT, subject)
                    )
                }
                ContactTile(stringResource(R.string.contact_by_phone), Icons.Filled.Call, Modifier.weight(1f)) {
                    context.launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                }
                ContactTile(stringResource(R.string.contact_by_whatsapp), Icons.AutoMirrored.Filled.Chat, Modifier.weight(1f)) {
                    val text = Uri.encode(context.getString(R.string.contact_whatsapp_text))
                    context.launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$whatsapp?text=$text")))
                }
            }
        }
    }
}

/** Acceso directo tonal: icono arriba y etiqueta abajo, 80 dp de alto. */
@Composable
private fun ContactTile(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.heightIn(min = 80.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

/** Si el teléfono no tiene una app para ese Intent (por ejemplo, ninguna de correo), se avisa en vez de fallar. */
private fun Context.launch(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.contact_no_app, Toast.LENGTH_SHORT).show()
    }
}
