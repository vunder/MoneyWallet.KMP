package ru.alexeystarchikov.moneywallet.Reports.domain

import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

interface ReportConfigLoader {
    fun load(type: Class<out CustomReportViewModel>, configName: String?): ReportConfiguration
    fun loadPresenter(type: Class<out CustomReportViewModel>, configName: String?): ReportPresenter
    fun save(type: Class<out CustomReportViewModel>, configName: String?, configuration: ReportConfiguration)
}