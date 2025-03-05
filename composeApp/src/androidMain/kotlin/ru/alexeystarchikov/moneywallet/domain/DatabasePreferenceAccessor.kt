package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.preferences.database.application.DaysEnum
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

interface DatabasePreferenceAccessor : PreferenceBackupRestore {
    suspend fun setAutoBackup(value: Boolean)
    val autoBackupFlow: Flow<Boolean>
    suspend fun setAutoBackupPeriod(value: DaysEnum)
    val autoBackupPeriodFlow: Flow<DaysEnum>
    suspend fun setAutoBackupAuthProvider(value: AuthProvider)
    val autoBackupAuthProviderFlow: Flow<AuthProvider>
    suspend fun setAutoRunDatabaseCheck(value: Boolean)
    val autoRunDatabaseCheckFlow: Flow<Boolean>
    suspend fun setResetDatabaseSettings(value: String?)
    val resetDatabaseSettingsFlow: Flow<String?>
}
