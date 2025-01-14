package ru.alexeystarchikov.moneywallet.reports.domain

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

interface ReportConfigLoader {
    suspend fun load(type: ReportClassType, configName: String?): ReportConfiguration
    suspend fun save(type: ReportClassType, configName: String?, configuration: ReportConfiguration)
}