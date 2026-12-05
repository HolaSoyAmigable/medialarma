package com.medialarma.app.domain.usecase

import com.medialarma.app.domain.model.User
import com.medialarma.app.domain.repository.ProfileRepository
import com.medialarma.app.domain.repository.SyncRepository
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(private val profile: ProfileRepository) {
    suspend operator fun invoke(): Result<User> = profile.getProfile()
}

class UpdateProfileUseCase @Inject constructor(private val profile: ProfileRepository) {
    suspend operator fun invoke(displayName: String, timezone: String, phone: String? = null): Result<User> =
        profile.updateProfile(displayName, timezone, phone)
}

class DeleteAccountUseCase @Inject constructor(private val profile: ProfileRepository) {
    suspend operator fun invoke(): Result<Unit> = profile.deleteAccount()
}

class RequestSyncUseCase @Inject constructor(private val sync: SyncRepository) {
    operator fun invoke() = sync.requestSync()
}
