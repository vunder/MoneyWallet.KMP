package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

import kotlinx.datetime.LocalDateTime

sealed interface SyncLicenseStatus {
    data object NoData : SyncLicenseStatus
    data class FreeSubscription(val expirationDate: LocalDateTime, val store: String) :
        SyncLicenseStatus

    data class Subscription(val expirationDate: LocalDateTime, val store: String) :
        SyncLicenseStatus
    data object InvalidNotApproved : SyncLicenseStatus
    data object InvalidExpired : SyncLicenseStatus
    data object InvalidInactive : SyncLicenseStatus
    data object Invalid : SyncLicenseStatus
}
