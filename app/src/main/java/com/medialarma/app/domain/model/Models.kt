package com.medialarma.app.domain.model

/** Roles de MediAlarma (los mismos de la API). */
enum class Role {
    PATIENT,
    CAREGIVER;

    companion object {
        fun fromText(text: String?): Role? = entries.firstOrNull { it.name.equals(text?.trim(), ignoreCase = true) }
    }
}

data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val timezone: String = "",
    val role: Role = Role.PATIENT,
    /** Teléfono opcional; solo lo ven sus cuentas vinculadas. */
    val phone: String? = null
)

/** Error de la API o de red, ya con mensaje listo para mostrar al usuario. */
class AppException(
    val code: String,
    override val message: String,
    val fieldErrors: Map<String, String> = emptyMap()
) : Exception(message) {
    companion object {
        /** Sin conexión con el servidor. */
        const val NETWORK = "NETWORK"
        /** Error HTTP sin cuerpo con el formato de la API (por ejemplo, "HTTP_502"). */
        const val HTTP_PREFIX = "HTTP_"
    }
}
