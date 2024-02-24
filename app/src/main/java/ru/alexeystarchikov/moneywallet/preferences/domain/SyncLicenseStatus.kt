package ru.alexeystarchikov.moneywallet.preferences.domain

sealed interface SyncLicenseStatus {
    data object NotSignedIn : SyncLicenseStatus
    data object SigningIn : SyncLicenseStatus
    data object SignedIn : SyncLicenseStatus
    data object SigningOut : SyncLicenseStatus
    data object SignedOut : SyncLicenseStatus
    data object GettingLicense : SyncLicenseStatus
    data object HasLicense : SyncLicenseStatus
    data object NoLicense : SyncLicenseStatus
    data object Unauthorized : SyncLicenseStatus
}
