package ru.alexeystarchikov.moneywallet.Reports.domain

import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

interface ReportConfigLoader {
    fun load(type: ReportClassType, configName: String?): ReportConfiguration
    fun loadPresenter(type: ReportClassType, configName: String?): ReportPresenter
    fun save(type: ReportClassType, configName: String?, configuration: ReportConfiguration)
}