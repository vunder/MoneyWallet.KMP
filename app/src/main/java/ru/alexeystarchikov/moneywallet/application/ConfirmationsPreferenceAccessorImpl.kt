package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.models.Option

class ConfirmationsPreferenceAccessorImpl(
    context: Context
) : ConfirmationsPreferenceAccessor {
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    APP_EXIT_CONFIRMATION.name,
                    SCHEDULE_EXECUTION_CONFIRMATION.name,
                    TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION.name
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(PREFS_NAME) }
    )

    override suspend fun backup(): List<Option> {
        val data = _preferences.data.first()
        return listOfNotNull(
            data[APP_EXIT_CONFIRMATION]?.let {
                Option("application.appexitconfirmation", java.lang.Boolean.toString(it))
            },
            data[SCHEDULE_EXECUTION_CONFIRMATION]?.let {
                Option("application.scheduleexecuteconfirmation", java.lang.Boolean.toString(it))
            },
            data[TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION]?.let {
                Option(
                    "application.transactionchangescancellationconfirmation",
                    java.lang.Boolean.toString(it)
                )
            }
        )
    }

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.appexitconfirmation" }
                ?.let { data[APP_EXIT_CONFIRMATION] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(APP_EXIT_CONFIRMATION) }
            options.firstOrNull { it.name == "application.scheduleexecuteconfirmation" }
                ?.let {
                    data[SCHEDULE_EXECUTION_CONFIRMATION] = java.lang.Boolean.parseBoolean(it.value)
                }
                ?: run { data.safeDelete(SCHEDULE_EXECUTION_CONFIRMATION) }
            options.firstOrNull { it.name == "application.transactionchangescancellationconfirmation" }
                ?.let {
                    data[TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION] =
                        java.lang.Boolean.parseBoolean(it.value)
                }
                ?: run { data.safeDelete(TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION) }
        }
    }

    override suspend fun setExitConfirmation(value: Boolean) {
        _preferences.edit {
            it[APP_EXIT_CONFIRMATION] = value
        }
    }

    override val exitConfirmationFlow: Flow<Boolean> = _preferences.data
        .map { it[APP_EXIT_CONFIRMATION] ?: true }

    override suspend fun setScheduledTransactionExecution(value: Boolean) {
        _preferences.edit {
            it[SCHEDULE_EXECUTION_CONFIRMATION] = value
        }
    }

    override val scheduledTransactionExecutionFlow: Flow<Boolean> = _preferences.data
        .map { it[SCHEDULE_EXECUTION_CONFIRMATION] ?: true }

    override suspend fun setConfirmChangesCancellation(value: Boolean) {
        _preferences.edit {
            it[TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION] = value
        }
    }

    override val confirmChangesCancellationFlow: Flow<Boolean> = _preferences.data
        .map { it[TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION] ?: true }

    private companion object {
        val APP_EXIT_CONFIRMATION = booleanPreferencesKey("app_exit_confirmation")
        val SCHEDULE_EXECUTION_CONFIRMATION =
            booleanPreferencesKey("schedule_execution_confirmation")
        val TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION =
            booleanPreferencesKey("transaction_changes_cancellation_confirmation")

        const val PREFS_NAME = "ConfirmationsPreferences"
    }
}