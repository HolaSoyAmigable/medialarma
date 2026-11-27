package com.medialarma.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.medialarma.app.data.push.CaregiverAlertNotifier
import com.medialarma.app.presentation.navigation.AppNavHost
import com.medialarma.app.presentation.theme.MediAlarmaTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * FragmentActivity (y no solo ComponentActivity) porque el diálogo biométrico del sistema lo necesita.
 * Al tocar un aviso push "Toma no realizada", llega el id del paciente y se abre su detalle.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private var openPatientId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleNotification(intent)
        setContent {
            MediAlarmaTheme {
                AppNavHost(openPatientId = openPatientId, onPatientOpened = { openPatientId = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotification(intent)
    }

    private fun handleNotification(intent: Intent?) {
        val patientId = intent?.getStringExtra(CaregiverAlertNotifier.EXTRA_PATIENT_ID) ?: return
        val type = intent.getStringExtra(CaregiverAlertNotifier.EXTRA_TYPE)
        if (type == null || type == CaregiverAlertNotifier.TYPE_DOSE_NOT_TAKEN) openPatientId = patientId
    }
}
