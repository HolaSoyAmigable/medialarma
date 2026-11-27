package com.medialarma.app.domain.repository

import com.medialarma.app.domain.model.Role
import kotlinx.coroutines.flow.StateFlow

/** Sesión actual: el rol del usuario o null si no hay sesión. */
interface SessionRepository {
    val role: StateFlow<Role?>
}
