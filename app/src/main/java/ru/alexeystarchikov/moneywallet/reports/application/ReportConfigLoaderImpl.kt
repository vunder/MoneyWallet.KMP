package ru.alexeystarchikov.moneywallet.reports.application

import android.content.Context
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.InMemorySharedPreferences
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader

class ReportConfigLoaderImpl(
    private val storageProvider: CustomReportStorageProvider
) : ReportConfigLoader {
    override suspend fun load(type: ReportClassType, configName: String?): ReportConfiguration =
        ReportConfiguration(
            InMemorySharedPreferences.fromPreferences(
                storageProvider.get(
                    String.format(
                        "Report_%s_%s",
                        type.name,
                        if (configName.isNullOrBlank()) "Default" else configName
                    )
                ).data.first()
            )
        )

    override suspend fun save(type: ReportClassType, configName: String?, configuration: ReportConfiguration) {
        val reportKey = String.format(
            "Report_%s_%s",
            type.name,
            if (configName.isNullOrBlank()) "Default" else configName
        )
        val preferences = storageProvider.get(reportKey)
        preferences.edit {
            configuration.saveTo(it)
        }
    }
}