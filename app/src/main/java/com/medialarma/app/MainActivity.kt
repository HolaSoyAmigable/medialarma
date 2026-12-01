package com.medialarma.app

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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

    // Solo debug: permiso de red local de Android 17 para llegar a la API local (ver src/debug/AndroidManifest.xml).
    private val localNetworkPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // La app siempre usa la paleta clara de Figma: iconos oscuros en las barras del sistema, aunque el
        // teléfono esté en modo oscuro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (savedInstanceState == null) handleNotification(intent)
        requestLocalNetworkInDebug()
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

    private fun requestLocalNetworkInDebug() {
        if (!BuildConfig.DEBUG || Build.VERSION.SDK_INT < ANDROID_17) return
        if (checkSelfPermission(ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermission.launch(ACCESS_LOCAL_NETWORK)
        }
    }

    private fun handleNotification(intent: Intent?) {
        val patientId = intent?.getStringExtra(CaregiverAlertNotifier.EXTRA_PATIENT_ID) ?: return
        val type = intent.getStringExtra(CaregiverAlertNotifier.EXTRA_TYPE)
        if (type == null || type == CaregiverAlertNotifier.TYPE_DOSE_NOT_TAKEN) openPatientId = patientId
    }

    private companion object {
        const val ANDROID_17 = 37
        const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
