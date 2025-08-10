package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import ru.alexeystarchikov.moneywallet.synchronization.getCauseException

sealed class SyncNotification {
    data object SigningIn : SyncNotification()
    data object NeedToSignInError : SyncNotification()
    data class AuthError(val error: String?) : SyncNotification()
    data object GettingLicenseInformation : SyncNotification()
    data class LicenseCheckError(val userId: String, val error: String) : SyncNotification()
    data class LicenseValidityError(val userId: String, val error: String, val validity: Validity) :
        SyncNotification()

    data class LicenseError(val userId: String, val error: String, val hasLicense: Boolean) :
        SyncNotification()

    data class NetworkError(val cause: String, val message: String) : SyncNotification() {
        companion object {
            fun from(exception: Throwable) =
                NetworkError(
                    cause = exception.getCauseException().message
                        ?: exception.message
                        ?: exception::class.simpleName
                        ?: "",
                    message = exception.message ?: ""
                )
        }
    }

    data object Cancel : SyncNotification()
}