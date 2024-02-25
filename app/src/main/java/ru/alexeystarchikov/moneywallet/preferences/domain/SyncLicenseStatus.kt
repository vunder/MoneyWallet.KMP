package ru.alexeystarchikov.moneywallet.preferences.domain

import java.util.Date

sealed interface SyncLicenseStatus {
    data object NoData : SyncLicenseStatus
    data class FreeSubscription(val expirationDate: Date) : SyncLicenseStatus
    data class Subscription(val expirationDate: Date) : SyncLicenseStatus
    data object InvalidNotApproved : SyncLicenseStatus
    data object InvalidExpired : SyncLicenseStatus
    data object InvalidInactive : SyncLicenseStatus
    data object Invalid : SyncLicenseStatus
}
