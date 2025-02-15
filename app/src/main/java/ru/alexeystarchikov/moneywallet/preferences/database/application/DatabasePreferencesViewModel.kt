package ru.alexeystarchikov.moneywallet.preferences.database.application

import android.app.Activity
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.disableSync
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.io.File
import java.text.SimpleDateFormat
import kotlin.uuid.ExperimentalUuidApi

enum class DaysEnum(val days: Int) {
    `1day`(1), `3days`(3), `7days`(7)
}

@OptIn(ExperimentalUuidApi::class)
class DatabasePreferencesViewModel(
    private val dbPreferenceAccessor: DatabasePreferenceAccessor,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val authenticator: AuthLayerWrapper,
    val database: MoneyWalletDatabase,
    workDb: WorkDatabase,
    private val dashboardStorage: DashboardTotalsStorage
) : ViewModel() {
    val dbRestoreError = MutableStateFlow(DatabaseHelper.Error.NoError)

    val hasAccounts = database.accountDao.hasItems()

    val autoBackup = dbPreferenceAccessor.autoBackupFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setAutoBackup(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackup(value)
    }

    val authProvider = dbPreferenceAccessor.autoBackupAuthProviderFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, AuthProvider.Microsoft)
    val signedIn = authenticator.state
        .onEach {
            Log.d("", "sign-in state=$it")
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun setAuthProvider(value: AuthProvider) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackupAuthProvider(value)
    }

    val autoBackupPeriod = dbPreferenceAccessor.autoBackupPeriodFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, DaysEnum.`3days`)

    fun setAutoBackupPeriod(value: DaysEnum) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackupPeriod(value)
    }

    val lastFinishedWorkFlow = workDb.workDao.lastTaskWork(BackupWorker::class.java.name)
        .map { lastFinishedWork ->
            lastFinishedWork?.let {
                SimpleDateFormat.getDateTimeInstance().format(it.startDate.toDate())
            }
        }

    suspend fun initCloudStorage(activity: Activity, forceSignIn: Boolean = true): Boolean {
        val channel = Channel<Boolean>()
        authenticator.initialize(activity, forceSignIn)
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            authenticator.state
                .filter { it.isDeterministic() }
                .map { it == AuthState.SignedIn }
                .take(1)
                .catch { channel.send(false) }
                .collect { channel.send(it) }
        }

        return channel.receive()
    }

    suspend fun cloudSignOut() = authenticator.signOut().firstOrNull()

    fun launchDatabaseBackup(context: Context) {
        BackupWorker.cancelAllSingle(context)
        BackupWorker.launchOnce(context, authenticator.authHeader)
    }

    val autoRunDatabaseCheck = dbPreferenceAccessor.autoRunDatabaseCheckFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setAutoRunDatabaseCheck(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoRunDatabaseCheck(value)
    }

    fun restoreDatabase(context: Context, path: String): Boolean {
        val error = DatabaseHelper.checkDatabase(context, path)
        if (error == DatabaseHelper.Error.NoError) {
            viewModelScope.launch(Dispatchers.IO + SupervisorJob()) {
                doDatabaseRestore(context, path)
            }
        }
        dbRestoreError.update { error }
        return error == DatabaseHelper.Error.NoError
    }

    private suspend fun doDatabaseRestore(context: Context, path: String) {
        syncPreferenceAccessor.setAutoSyncEnabled(false)
        syncPreferenceAccessor.setSyncEnabled(false)
        database.close()
        SQLiteDatabase.deleteDatabase(context.getDatabasePath("moneywallet.sqlite"))
        context.getDatabasePath(path)
            .renameTo(context.getDatabasePath("moneywallet.sqlite"))
        appPreferenceAccessor.readyToRestore()
        Toast.makeText(
            context,
            R.string.prefs_restore_restore_success,
            Toast.LENGTH_LONG
        ).show()
        dashboardStorage.reset()
        AppHelper.triggerRebirth(context, MainActivity::class.java)
        SQLiteDatabase.deleteDatabase(context.getDatabasePath("temp.sqlite"))
    }

    private val _savedBackupsFlow = MutableStateFlow(persistentListOf<SavedBackupModel>())
    val savedBackups = _savedBackupsFlow.asStateFlow()

    fun refreshSavedBackups(context: Context) {
        val savedFilesDir = File(context.filesDir.path + "/Copies")
        if (savedFilesDir.exists()) {
            _savedBackupsFlow.update {
                savedFilesDir.list()?.map { name ->
                    val file = File(savedFilesDir, name)
                    SavedBackupModel(
                        name,
                        file.path,
                        file.length()
                    )
                }
                    ?.toImmutableList() ?: persistentListOf()
            }
        } else {
            _savedBackupsFlow.update { persistentListOf() }
        }
    }

    fun launchSavedBackupUpload(context: Context, filename: String) =
        BackupWorker.launchOnce(context, filename, authenticator.authHeader)

    fun shrinkDatabase() = database.openHelper.writableDatabase.execSQL("VACUUM;")

    fun setResetSettings(value: String?) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setResetDatabaseSettings(value)
    }

    val resetSettings = dbPreferenceAccessor.resetDatabaseSettingsFlow

    fun resetDatabase(helper: DatabaseResetHelper, context: Context) =
        viewModelScope.launch(Dispatchers.IO) {
            syncPreferenceAccessor.setSyncEnabled(false)
            syncPreferenceAccessor.setSyncEnabled(false)

            if (helper.allData) {
                database.close()
                SQLiteDatabase.deleteDatabase(context.getDatabasePath("moneywallet.sqlite"))
            } else {
                try {
                    DatabaseHelper.DbHelper(
                        context,
                        context.getDatabasePath("moneywallet.sqlite").path,
                        null,
                        DB_VERSION
                    )
                        .use { it.disableSync() }
                } catch (e: Exception) {
                    CrashesHelper.logError(
                        e,
                        "DatabaseResetPreferenceDialogFragmentCompat.deprovision"
                    )
                }

                val db = database.openHelper.writableDatabase
                db.beginTransaction()
                if (helper.budgetsData) {
                    clearTable(db, "BudgetCategory")
                    clearTable(db, "BudgetAccount")
                    clearTable(db, "BudgetProject")
                    clearTable(db, "BudgetReceiver")
                    clearTable(db, "BudgetTag")
                    clearTable(db, "Budget")
                    appPreferenceAccessor.setBudgetsOrder(emptyList())
                }
                if (helper.categoriesData || helper.projectsData || helper.receiversData) {
                    if (!helper.transactionsData) {
                        val sb = StringBuilder()
                        if (helper.categoriesData) {
                            sb.append("CategoryCategoryID=NULL")
                        }
                        if (helper.projectsData) {
                            if (sb.isNotEmpty()) {
                                sb.append(", ")
                            }
                            sb.append("ProjectProjectID=NULL")
                        }
                        if (sb.isNotEmpty()) {
                            db.execSQL(String.format("Update Split SET %s", sb.toString()))
                        }
                        if (helper.receiversData) {
                            if (sb.isNotEmpty()) {
                                sb.append(", ")
                            }
                            sb.append("ReceiverReceiverID=NULL")
                        }
                        db.execSQL(String.format("Update `Transaction` SET %s", sb.toString()))
                    }
                    if (helper.scheduleData) {
                        val sb = StringBuilder()
                        if (helper.categoriesData) {
                            sb.append("CategoryCategoryID=NULL")
                        }
                        if (helper.projectsData) {
                            if (sb.isNotEmpty()) {
                                sb.append(", ")
                            }
                            sb.append("ProjectProjectID=NULL")
                        }
                        if (sb.isNotEmpty()) {
                            db.execSQL(String.format("Update ScheduledSplit SET %s", sb.toString()))
                        }
                        if (helper.receiversData) {
                            if (sb.isNotEmpty()) {
                                sb.append(", ")
                            }
                            sb.append("ReceiverReceiverID=NULL")
                        }
                        db.execSQL(
                            String.format(
                                "Update ScheduledTransaction SET %s",
                                sb.toString()
                            )
                        )
                    }
                }
                if (helper.receiversData) {
                    clearTable(db, "Receiver")
                }
                if (helper.categoriesData) {
                    db.execSQL("UPDATE Category SET ParentCategoryCategoryID=NULL")
                    clearTable(db, "Category")
                }
                if (helper.projectsData) {
                    db.execSQL("UPDATE Project SET ParentProjectProjectID=NULL")
                    clearTable(db, "Project")
                }
                if (helper.transactionsData) {
                    clearTable(db, "TransactionImage")
                    clearTable(db, "TransactionLocation")
                    clearTable(db, "Split")
                    db.execSQL("UPDATE `Transaction` SET OtherTransactionTransactionID=NULL")
                    clearTable(db, "Transaction")
                } else {
                    if (helper.imagesData) {
                        clearTable(db, "TransactionImage")
                    }
                }
                if (helper.scheduleData) {
                    clearTable(db, "HistoryScheduledSplit")
                    clearTable(db, "HistoryScheduledTransaction")
                    clearTable(db, "ScheduledSplit")
                    clearTable(db, "ScheduledTransaction")
                }
                if (helper.groupsData) {
                    clearTable(db, "AccountGroupPair")
                    clearTable(db, "AccountsGroup")
                }
                if (helper.accountsData) {
                    clearTable(db, "Account")
                    appPreferenceAccessor.setAccountsOrder(emptyList())
                }
                if (helper.currenciesData) {
                    clearTable(db, "CurrencyRate")
                    clearTable(db, "Currency")
                }
                if (helper.transactionsData && !helper.accountsData) {
                    db.execSQL("UPDATE Account SET Balance=NULL;")
                }
                if (helper.transactionsData || helper.budgetsData) {
                    db.execSQL("UPDATE Budget SET Balance=NULL,BalanceLastUpdate=NULL;")
                }
                db.endTransaction()
                db.execSQL("VACUUM;")
            }
            appPreferenceAccessor.readyToRestore()
            Toast.makeText(
                context,
                R.string.prefs_database_reset_complete,
                Toast.LENGTH_LONG
            ).show()
            AppHelper.triggerRebirth(context, MainActivity::class.java)
        }

    private fun clearTable(db: SupportSQLiteDatabase, tableName: String) {
        db.execSQL(String.format("DELETE FROM `%s`", tableName))
        db.query("SELECT * FROM sqlite_sequence WHERE name=?", arrayOf<Any>(tableName))
            .use { cursor ->
                if (cursor.moveToNext()) db.execSQL(
                    "UPDATE sqlite_sequence SET seq=0 WHERE name=?",
                    arrayOf<Any>(tableName)
                ) else db.execSQL(
                    "INSERT INTO sqlite_sequence (name, seq) VALUES (?, 0)",
                    arrayOf<Any>(tableName)
                )
            }
    }
}
