package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import java.util.UUID

interface SharedDataPreferenceAccessor {
    val proVersionStatus: PurchaseStatus
    val proVersionStatusFlow: Flow<PurchaseStatus>
    val isProVersion: Boolean
    val isProVersionFlow: Flow<Boolean>

    var sharedDataEnabled: Boolean
    val sharedDataEnabledFlow: Flow<Boolean>
    var sharedDataDeviceName: String?
    val sharedDataDeviceNameFlow: Flow<String?>
    var sharedDataSubscribers: List<String>
    val sharedDataSubscribersFlow: Flow<List<String>>
}
