package com.medialarma.app.domain.model

/** Cuenta de pruebas para entrar sin escribir credenciales. Solo existe en las compilaciones debug. */
data class TesterAccount(
    val email: String,
    val password: String,
    val displayName: String = "Tester"
) {
    override fun toString() = "TesterAccount(email=$email)"

    companion object {
        /** null si la compilación no define una cuenta (release). */
        fun fromBuildConfig(email: String, password: String): TesterAccount? =
            if (email.isBlank() || password.isBlank()) null else TesterAccount(email, password)
    }
}

/** De dónde sale la cuenta de tester (BuildConfig en la app; un valor fijo en las pruebas). */
interface TesterAccountSource {
    val account: TesterAccount?
}
