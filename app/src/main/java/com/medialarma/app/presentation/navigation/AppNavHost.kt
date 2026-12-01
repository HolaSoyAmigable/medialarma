package com.medialarma.app.presentation.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.medialarma.app.R
import com.medialarma.app.domain.model.Role
import com.medialarma.app.presentation.auth.LoginScreen
import com.medialarma.app.presentation.auth.RegisterScreen
import com.medialarma.app.presentation.camera.CameraScreen
import com.medialarma.app.presentation.caregiver.PatientDetailScreen
import com.medialarma.app.presentation.caregiver.PatientsScreen
import com.medialarma.app.presentation.common.LoadingState
import com.medialarma.app.presentation.contact.ContactScreen
import com.medialarma.app.presentation.history.HistoryScreen
import com.medialarma.app.presentation.lock.LockScreen
import com.medialarma.app.presentation.medications.MedicationDetailScreen
import com.medialarma.app.presentation.medications.MedicationFormScreen
import com.medialarma.app.presentation.medications.MedicationListScreen
import com.medialarma.app.presentation.profile.ProfileScreen
import com.medialarma.app.presentation.schedules.ScheduleFormScreen
import com.medialarma.app.presentation.session.SessionViewModel
import com.medialarma.app.presentation.today.TodayScreen

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CONTACT = "contact"

    // Paciente (pestañas)
    const val TODAY = "today"
    const val LIST = "medications"
    const val HISTORY = "history"
    const val PROFILE = "profile"

    const val DETAIL = "medications/{id}"
    const val FORM = "medication_form?id={id}"
    const val SCHEDULE_FORM = "schedule_form/{medicationId}?id={id}"
    const val CAMERA = "camera/{medicationId}"

    // Cuidador
    const val PATIENTS = "patients"
    const val PATIENT_DETAIL = "patients/{patientId}"

    fun detail(id: String) = "medications/$id"
    fun form(id: String? = null) = if (id == null) "medication_form" else "medication_form?id=$id"
    fun scheduleForm(medicationId: String, id: String? = null) =
        if (id == null) "schedule_form/$medicationId" else "schedule_form/$medicationId?id=$id"
    fun camera(medicationId: String) = "camera/$medicationId"
    fun patientDetail(patientId: String) = "patients/$patientId"
}

private data class Tab(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val PATIENT_TABS = listOf(
    Tab(Routes.TODAY, R.string.tab_today, Icons.Filled.Home),
    Tab(Routes.LIST, R.string.tab_medications, Icons.Filled.Medication),
    Tab(Routes.HISTORY, R.string.tab_history, Icons.Filled.CalendarMonth),
    Tab(Routes.PROFILE, R.string.tab_profile, Icons.Filled.Person)
)

private val CAREGIVER_TABS = listOf(
    Tab(Routes.PATIENTS, R.string.tab_patients, Icons.Filled.Groups),
    Tab(Routes.PROFILE, R.string.tab_profile, Icons.Filled.Person)
)

/**
 * Navegación según la sesión: sin sesión → login; paciente → sus 4 pestañas; cuidador → pacientes y perfil.
 * Cada caso es un NavHost nuevo (key(role)): al entrar, salir o tras un 401, la pila anterior desaparece y
 * "Atrás" no puede regresar a pantallas de otra sesión.
 *
 * [openPatientId] llega al tocar un aviso push; se abre el detalle de ese paciente y se llama a [onPatientOpened].
 */
@Composable
fun AppNavHost(
    openPatientId: String? = null,
    onPatientOpened: () -> Unit = {},
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val role by sessionViewModel.role.collectAsStateWithLifecycle()
    val lockEnabled by sessionViewModel.lockEnabled.collectAsStateWithLifecycle()
    val unlocked by sessionViewModel.unlocked.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { sessionViewModel.onAppStopped() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { sessionViewModel.onAppStarted() }

    val currentRole = role
    when {
        currentRole != null && lockEnabled == null -> LoadingState()
        currentRole != null && lockEnabled == true && !unlocked -> LockScreen(
            onUnlocked = sessionViewModel::onUnlocked,
            onLogout = sessionViewModel::logout
        )
        else -> key(currentRole) {
            val navController = rememberNavController()
            when (currentRole) {
                null -> NavHost(navController, startDestination = Routes.LOGIN) { authGraph(navController) }
                Role.PATIENT -> TabsScaffold(navController, PATIENT_TABS) { modifier ->
                    NavHost(navController, startDestination = Routes.TODAY, modifier = modifier) {
                        patientGraph(navController, onLogout = sessionViewModel::logout)
                    }
                }
                Role.CAREGIVER -> {
                    LaunchedEffect(openPatientId) {
                        if (openPatientId != null) {
                            navController.navigate(Routes.patientDetail(openPatientId)) { launchSingleTop = true }
                            onPatientOpened()
                        }
                    }
                    TabsScaffold(navController, CAREGIVER_TABS) { modifier ->
                        NavHost(navController, startDestination = Routes.PATIENTS, modifier = modifier) {
                            caregiverGraph(navController, onLogout = sessionViewModel::logout)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabsScaffold(
    navController: NavHostController,
    tabs: List<Tab>,
    content: @Composable (Modifier) -> Unit
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    Scaffold(
        // Cada pantalla maneja la barra de estado con su propio Scaffold; aquí solo va la barra inferior.
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (tabs.any { it.route == currentRoute }) BottomBar(navController, tabs, currentRoute)
        }
    ) { padding -> content(Modifier.padding(padding)) }
}

private fun NavGraphBuilder.authGraph(navController: NavHostController) {
    composable(Routes.LOGIN) {
        LoginScreen(
            onGoToRegister = { navController.navigate(Routes.REGISTER) },
            onGoToContact = { navController.navigate(Routes.CONTACT) }
        )
    }
    composable(Routes.REGISTER) {
        RegisterScreen(onGoToLogin = { navController.popBackStack() })
    }
    composable(Routes.CONTACT) {
        ContactScreen(onBack = { navController.popBackStack() })
    }
}

private fun NavGraphBuilder.patientGraph(navController: NavHostController, onLogout: () -> Unit) {
    composable(Routes.TODAY) { TodayScreen() }
    composable(Routes.LIST) {
        MedicationListScreen(
            onAdd = { navController.navigate(Routes.form()) },
            onOpen = { id -> navController.navigate(Routes.detail(id)) }
        )
    }
    composable(Routes.HISTORY) { HistoryScreen() }
    composable(Routes.PROFILE) {
        ProfileScreen(onLogout = onLogout, onContact = { navController.navigate(Routes.CONTACT) })
    }
    composable(Routes.CONTACT) { ContactScreen(onBack = { navController.popBackStack() }) }

    composable(
        route = Routes.DETAIL,
        arguments = listOf(navArgument("id") { type = NavType.StringType })
    ) {
        MedicationDetailScreen(
            onBack = { navController.popBackStack() },
            onEdit = { id -> navController.navigate(Routes.form(id)) },
            onAddSchedule = { medicationId -> navController.navigate(Routes.scheduleForm(medicationId)) },
            onEditSchedule = { medicationId, scheduleId ->
                navController.navigate(Routes.scheduleForm(medicationId, scheduleId))
            },
            onTakePhoto = { medicationId -> navController.navigate(Routes.camera(medicationId)) }
        )
    }
    composable(
        route = Routes.FORM,
        arguments = listOf(
            navArgument("id") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        MedicationFormScreen(
            onBack = { navController.popBackStack() },
            onSaved = { navController.popBackStack() },
            // El formulario se reemplaza por la cámara: al terminar la foto se vuelve a la lista.
            onSavedTakePhoto = { id ->
                navController.navigate(Routes.camera(id)) { popUpTo(Routes.FORM) { inclusive = true } }
            }
        )
    }
    composable(
        route = Routes.SCHEDULE_FORM,
        arguments = listOf(
            navArgument("medicationId") { type = NavType.StringType },
            navArgument("id") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) {
        ScheduleFormScreen(
            onBack = { navController.popBackStack() },
            onSaved = { navController.popBackStack() }
        )
    }
    composable(
        route = Routes.CAMERA,
        arguments = listOf(navArgument("medicationId") { type = NavType.StringType })
    ) {
        CameraScreen(onBack = { navController.popBackStack() })
    }
}

private fun NavGraphBuilder.caregiverGraph(navController: NavHostController, onLogout: () -> Unit) {
    composable(Routes.PATIENTS) {
        PatientsScreen(onOpenPatient = { id -> navController.navigate(Routes.patientDetail(id)) })
    }
    composable(
        route = Routes.PATIENT_DETAIL,
        arguments = listOf(navArgument("patientId") { type = NavType.StringType })
    ) {
        PatientDetailScreen(onBack = { navController.popBackStack() })
    }
    composable(Routes.PROFILE) {
        ProfileScreen(onLogout = onLogout, onContact = { navController.navigate(Routes.CONTACT) })
    }
    composable(Routes.CONTACT) { ContactScreen(onBack = { navController.popBackStack() }) }
}

/** Barra inferior de Figma: iconos de 28 dp, etiqueta siempre visible y pestaña activa con indicador y negritas. */
@Composable
private fun BottomBar(navController: NavHostController, tabs: List<Tab>, currentRoute: String?) {
    val root = tabs.first().route
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = colors.outlineVariant)
        NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        navController.navigate(tab.route) {
                            // Al cambiar de pestaña no se acumula la pila y se conserva el estado de cada una.
                            popUpTo(root) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(28.dp)) },
                    label = {
                        Text(
                            stringResource(tab.label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.onPrimaryContainer,
                        selectedTextColor = colors.onSurface,
                        indicatorColor = colors.primaryContainer,
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant
                    )
                )
            }
        }
    }
}
