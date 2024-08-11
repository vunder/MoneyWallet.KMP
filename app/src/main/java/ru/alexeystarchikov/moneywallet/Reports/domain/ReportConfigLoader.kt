package ru.alexeystarchikov.moneywallet.Reports.domain

import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel

interface ReportConfigLoader {
    fun load(type: Class<out CustomReportViewModel>, configName: String?): ReportConfiguration
}