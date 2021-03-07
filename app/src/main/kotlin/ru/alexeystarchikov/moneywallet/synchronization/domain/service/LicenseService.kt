package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import android.content.Context
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse

interface LicenseService {
    val licenseStatus: SharedFlow<LicenseStatusResponse?>
    val status: SharedFlow<LicenseCheckState>
    suspend fun init(context: Context)
    suspend fun refreshLicenceStatus(context: Context)
    suspend fun savedLicense(context: Context): LicenseStatusResponse?
}
