package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.AnalyticsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.AppTracerConfigurator
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.models.Option

class AnalyticsPreferenceAccessorImpl(
    dataStoreFactory: DataStoreFactory,
    private val appTracerConfigurator: AppTracerConfigurator
) : AnalyticsPreferenceAccessor {
    private val _preferences = dataStoreFactory.create(PREFS_NAME)

//    override suspend fun backup(): List<Option> {
//        val data = _preferences.data.first()
//        return listOfNotNull(
//            data[CRASH_REPORTS_ENABLED]?.let {
//                Option("application.crashesenabled", it.toString())
//            },
//            data[ANALYTICS_ENABLED]?.let {
//                Option("application.analyticsenabled", it.toString())
//            }
//        )
//    }
//
//    override suspend fun restore(options: List<Option>) {
//        _preferences.edit { data ->
//            options.firstOrNull { it.name == "application.crashesenabled" }
//                ?.let { data[CRASH_REPORTS_ENABLED] = it.value.toBoolean() }
//                ?: run { data.safeDelete(CRASH_REPORTS_ENABLED) }
//            options.firstOrNull { it.name == "application.analyticsenabled" }
//                ?.let { data[ANALYTICS_ENABLED] = it.value.toBoolean() }
//                ?: run { data.safeDelete(ANALYTICS_ENABLED) }
//        }
//    }

    override suspend fun setEverAskedForTracking(value: Boolean) {
        _preferences.edit {
            it[EVER_ASKED] = value
        }
    }

    override val everAskedForTracking: Flow<Boolean> = _preferences.data
        .map { it[EVER_ASKED] ?: false }

    override suspend fun setCrashReports(value: Boolean) {
        _preferences.edit {
            it[CRASH_REPORTS_ENABLED] = value
            appTracerConfigurator.setCrashReportEnabled(value)
            if (value)
                it[ANALYTICS_ENABLED]?.let { x -> appTracerConfigurator.setAnalyticsEnabled(x) }
        }
    }

    override val crashReportsFlow: Flow<Boolean> = _preferences.data
        .map { it[CRASH_REPORTS_ENABLED] ?: true }

    override suspend fun setSendAnalytics(value: Boolean) {
        _preferences.edit {
            it[ANALYTICS_ENABLED] = value
            appTracerConfigurator.setAnalyticsEnabled(value)
        }
    }

    override val sendAnalyticsFlow: Flow<Boolean> = _preferences.data
        .map { it[ANALYTICS_ENABLED] ?: true }

    private companion object {
        val EVER_ASKED = booleanPreferencesKey("ever_asked")
        val CRASH_REPORTS_ENABLED = booleanPreferencesKey("crash_reports_enabled")
        val ANALYTICS_ENABLED = booleanPreferencesKey("analytics_enabled")

        const val PREFS_NAME = "AnalyticsPreferences"
    }
}
