package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

interface DatabasePreferenceAccessor {
    var autoBackup: Boolean
    val autoBackupFlow: Flow<Boolean>
    var autoBackupPeriod: String
    val autoBackupPeriodFlow: Flow<String>
    var autoBackupAuthProvider: AuthProvider
    val autoBackupAuthProviderFlow: Flow<AuthProvider>
    var autoRunDatabaseCheck: Boolean
    val autoRunDatabaseCheckFlow: Flow<Boolean>
    var resetDatabaseSettings: String?
    val resetDatabaseSettingsFlow: Flow<String?>
}
