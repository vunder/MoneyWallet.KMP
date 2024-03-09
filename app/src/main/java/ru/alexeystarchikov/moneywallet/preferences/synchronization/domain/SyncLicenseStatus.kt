package ru.alexeystarchikov.moneywallet.preferences.synchronization.domain

import java.util.Date

sealed interface SyncLicenseStatus {
    data object NoData : SyncLicenseStatus
    data class FreeSubscription(val expirationDate: Date, val store: String) : SyncLicenseStatus
    data class Subscription(val expirationDate: Date, val store: String) : SyncLicenseStatus
    data object InvalidNotApproved : SyncLicenseStatus
    data object InvalidExpired : SyncLicenseStatus
    data object InvalidInactive : SyncLicenseStatus
    data object Invalid : SyncLicenseStatus
}
