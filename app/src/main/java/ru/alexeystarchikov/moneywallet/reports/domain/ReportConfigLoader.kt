package ru.alexeystarchikov.moneywallet.reports.domain

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

interface ReportConfigLoader {
    fun load(type: ReportClassType, configName: String?): ReportConfiguration
    fun loadPresenter(type: ReportClassType, configName: String?): ReportPresenter
    fun save(type: ReportClassType, configName: String?, configuration: ReportConfiguration)
}