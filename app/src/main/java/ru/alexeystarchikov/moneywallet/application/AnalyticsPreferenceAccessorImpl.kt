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
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.models.Option

class AnalyticsPreferenceAccessorImpl(
    context: Context,
    private val appTracerConfigurator: AppTracerConfigurator
) : AnalyticsPreferenceAccessor {
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    CRASH_REPORTS_ENABLED.name,
                    CRASH_REPORTS_AUTO_SEND.name,
                    ANALYTICS_ENABLED.name
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(PREFS_NAME) }
    )

    override suspend fun backup(): List<Option> {
        val data = _preferences.data.first()
        return listOfNotNull(
            data[CRASH_REPORTS_ENABLED]?.let {
                Option("application.crashesenabled", java.lang.Boolean.toString(it))
            },
            data[CRASH_REPORTS_AUTO_SEND]?.let {
                Option("application.crashesautosend", java.lang.Boolean.toString(it))
            },
            data[ANALYTICS_ENABLED]?.let {
                Option("application.analyticsenabled", java.lang.Boolean.toString(it))
            }
        )
    }

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.crashesenabled" }
                ?.let { data[CRASH_REPORTS_ENABLED] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(CRASH_REPORTS_ENABLED) }
            options.firstOrNull { it.name == "application.crashesautosend" }
                ?.let { data[CRASH_REPORTS_AUTO_SEND] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(CRASH_REPORTS_AUTO_SEND) }
            options.firstOrNull { it.name == "application.analyticsenabled" }
                ?.let { data[ANALYTICS_ENABLED] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(ANALYTICS_ENABLED) }
        }
    }

    override suspend fun configureService() {
        val data = _preferences.data.first()
        appTracerConfigurator.setCrashReportEnabled(data[CRASH_REPORTS_ENABLED] ?: true)
        appTracerConfigurator.autoSendCrashReports(data[CRASH_REPORTS_AUTO_SEND] ?: false)
        appTracerConfigurator.setAnalyticsEnabled(data[ANALYTICS_ENABLED] ?: true)
    }

    override suspend fun setCrashReports(value: Boolean) {
        _preferences.edit {
            it[CRASH_REPORTS_ENABLED] = value
            appTracerConfigurator.setCrashReportEnabled(value)
        }
    }

    override val crashReportsFlow: Flow<Boolean> = _preferences.data
        .map { it[CRASH_REPORTS_ENABLED] ?: true }

    override suspend fun setAutoSendCrashReports(value: Boolean) {
        _preferences.edit {
            it[CRASH_REPORTS_AUTO_SEND] = value
            appTracerConfigurator.autoSendCrashReports(value)
        }
    }

    override val autoSendCrashReportsFlow: Flow<Boolean> = _preferences.data
        .map { it[CRASH_REPORTS_AUTO_SEND] ?: false }

    override suspend fun setSendAnalytics(value: Boolean) {
        _preferences.edit {
            it[ANALYTICS_ENABLED] = value
            appTracerConfigurator.setAnalyticsEnabled(value)
        }
    }

    override val sendAnalyticsFlow: Flow<Boolean> = _preferences.data
        .map { it[ANALYTICS_ENABLED] ?: true }

    private companion object {
        val CRASH_REPORTS_ENABLED = booleanPreferencesKey("crash_reports_enabled")
        val CRASH_REPORTS_AUTO_SEND = booleanPreferencesKey("crash_reports_auto_send")
        val ANALYTICS_ENABLED = booleanPreferencesKey("analytics_enabled")

        const val PREFS_NAME = "AnalyticsPreferences"
    }
}