package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum

interface DatabasePreferenceAccessor : PreferenceBackupRestore {
    suspend fun setAutoBackup(value: Boolean)
    val autoBackupFlow: Flow<Boolean>
    suspend fun setAutoBackupPeriod(value: DaysEnum)
    val autoBackupPeriodFlow: Flow<DaysEnum>
    suspend fun setAutoBackupAuthProvider(value: CloudStorageAuthProvider)
    val autoBackupAuthProviderFlow: Flow<CloudStorageAuthProvider>
    suspend fun setAutoBackupFailures(value: Int)
    val autoBackupFailuresFlow: Flow<Int>
    suspend fun setLastBackupDate(value: LocalDateTime)

    /** When the last successful backup finished; null if none was recorded. */
    val lastBackupDateFlow: Flow<LocalDateTime?>
    suspend fun setAutoRunDatabaseCheck(value: Boolean)
    val autoRunDatabaseCheckFlow: Flow<Boolean>
    suspend fun setResetDatabaseSettings(value: String?)
    val resetDatabaseSettingsFlow: Flow<String?>
}
