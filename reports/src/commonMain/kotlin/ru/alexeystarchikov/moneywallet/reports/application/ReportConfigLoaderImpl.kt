package ru.alexeystarchikov.moneywallet.reports.application

import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.ReportConfigurationImpl
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader

class ReportConfigLoaderImpl(
    private val storageProvider: CustomReportStorageProvider,
    private val crashLogger: CrashLogger
) : ReportConfigLoader {
    override suspend fun load(type: ReportClassType, configName: String?): ReportConfiguration {
        val cfgName = if (configName.isNullOrBlank()) "Default" else configName
        val storage = storageProvider.get("Report_${type.name}_${cfgName}")
        val preferences = storage.data.first()
        return ReportConfigurationImpl(preferences.toMutablePreferences(), crashLogger)
    }

    override suspend fun save(
        type: ReportClassType,
        configName: String?,
        configuration: ReportConfiguration
    ) {
        val cfg = configName?.ifBlank { "Default" } ?: "Default"
        val reportKey = "Report_${type.name}_$cfg"
        val preferences = storageProvider.get(reportKey)
        preferences.edit {
            configuration.saveTo(it)
        }
    }
}