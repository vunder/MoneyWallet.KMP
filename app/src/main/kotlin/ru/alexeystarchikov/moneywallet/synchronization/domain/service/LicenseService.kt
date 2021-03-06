package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import android.content.Context
import kotlinx.coroutines.flow.StateFlow
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse

interface LicenseService {
    val licenseStatus: StateFlow<LicenseStatusResponse?>
    suspend fun refreshLicenceStatus(context: Context)
}
