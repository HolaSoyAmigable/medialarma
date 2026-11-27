package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.repository.ContactRepository
import javax.inject.Inject

class SendContactMessageUseCase @Inject constructor(private val contact: ContactRepository) {
    suspend operator fun invoke(name: String, email: String, message: String): Result<Unit> =
        contact.send(name.trim(), email.trim(), message.trim())
}
