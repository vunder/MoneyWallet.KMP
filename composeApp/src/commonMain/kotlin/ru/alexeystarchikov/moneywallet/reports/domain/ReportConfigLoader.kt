package ru.alexeystarchikov.moneywallet.reports.domain

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration

interface ReportConfigLoader {
    suspend fun load(type: ReportClassType, configName: String?): ReportConfiguration
    suspend fun save(type: ReportClassType, configName: String?, configuration: ReportConfiguration)
}