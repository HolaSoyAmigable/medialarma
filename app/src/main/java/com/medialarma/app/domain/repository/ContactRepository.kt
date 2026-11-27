package com.medialarma.app.domain.repository

interface ContactRepository {
    suspend fun send(name: String, email: String, message: String): Result<Unit>
}
