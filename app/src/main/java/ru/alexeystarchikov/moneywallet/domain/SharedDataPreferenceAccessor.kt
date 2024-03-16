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

    var enabled: Boolean
    val enabledFlow: Flow<Boolean>
    var deviceName: String
    val deviceNameFlow: Flow<String>
    var subscribers: List<String>
    val subscribersFlow: Flow<List<String>>
    var wifiOnly: Boolean
    val wifiOnlyFlow: Flow<Boolean>
}
