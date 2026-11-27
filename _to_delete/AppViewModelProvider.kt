package com.medialarma.app.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medialarma.app.MediAlarmaApp
import com.medialarma.app.data.alarm.DoseRef
import com.medialarma.app.presentation.auth.LoginViewModel
import com.medialarma.app.presentation.auth.RegisterViewModel
import com.medialarma.app.presentation.history.HistoryViewModel
import com.medialarma.app.presentation.medications.MedicationDetailViewModel
import com.medialarma.app.presentation.medications.MedicationFormViewModel
import com.medialarma.app.presentation.medications.MedicationListViewModel
import com.medialarma.app.presentation.profile.ProfileViewModel
import com.medialarma.app.presentation.schedules.ScheduleFormViewModel
import com.medialarma.app.presentation.session.SessionViewModel
import com.medialarma.app.presentation.today.TodayViewModel

private fun CreationExtras.container(): AppContainer = (this[APPLICATION_KEY] as MediAlarmaApp).container

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { SessionViewModel(container().tokenStore, container().authRepository) }
        initializer { LoginViewModel(container().authRepository, container().testerAccount) }
        initializer { RegisterViewModel(container().authRepository) }

        initializer {
            val c = container()
            TodayViewModel(
                medications = c.medicationRepository,
                schedules = c.scheduleRepository,
                intakes = c.intakeRepository,
                onDoseHandled = { dose ->
                    // Si la notificación de esa toma sigue visible, se quita.
                    c.doseNotifier.cancel(DoseRef(dose.medication.id, dose.scheduleId, dose.scheduledAt.toEpochMilli()))
                }
            )
        }

        initializer { MedicationListViewModel(container().medicationRepository) }
        initializer {
            MedicationDetailViewModel(createSavedStateHandle(), container().medicationRepository, container().scheduleRepository)
        }
        initializer { MedicationFormViewModel(createSavedStateHandle(), container().medicationRepository) }
        initializer { ScheduleFormViewModel(createSavedStateHandle(), container().scheduleRepository) }

        initializer {
            HistoryViewModel(container().intakeRepository, container().medicationRepository, container().statsRepository)
        }
        initializer {
            val c = container()
            ProfileViewModel(c.profileRepository, requestSync = c.syncScheduler::requestSync)
        }
    }
}
