package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.GsonBuilder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService

class LicenseServiceImpl : LicenseService {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
            name = PREFS_NAME,
    )

    private suspend fun saveLicense(context: Context, license: LicenseStatusResponse) {
        context.dataStore.edit {
            it[stringPreferencesKey(LICENSE_STATUS)] = GsonBuilder().create().toJson(license)
        }
    }

    private suspend fun loadLicense(context: Context): LicenseStatusResponse? =
            context.dataStore.data.map {
                val string = it[stringPreferencesKey(LICENSE_STATUS)] ?: ""
                if (string.isNotBlank())
                    GsonBuilder().create().fromJson(string, LicenseStatusResponse::class.java)
                else
                    null
            }.firstOrNull()

    companion object {
        val PREFS_NAME = LicenseService::class.simpleName!!
        const val LICENSE_STATUS = "LicenseStatus"
    }
}
