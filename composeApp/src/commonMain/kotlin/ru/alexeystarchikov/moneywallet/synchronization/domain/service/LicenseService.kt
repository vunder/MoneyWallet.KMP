package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import kotlinx.coroutines.flow.SharedFlow
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.DataResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.GooglePurchaseModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.RuStorePurchaseModel

interface LicenseService {
    val licenseStatus: SharedFlow<LicenseStatusResponse?>
    val licenseDataStatus: SharedFlow<DataResponse<LicenseStatusResponse>>
    val currentStatus: LicenseCheckState
    val status: SharedFlow<LicenseCheckState>

    suspend fun init()
    suspend fun refreshLicenceStatus()
    suspend fun savedLicense(): LicenseStatusResponse?
    suspend fun resetSavedLicense()
}
