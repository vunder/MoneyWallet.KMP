package ru.alexeystarchikov.moneywallet.Reports.domain

import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter

interface ReportEnumerator {
    fun getStandardReports(): List<ReportPresenter>
    fun getCustomReports(): List<ReportPresenter>
    fun addCustomReport(presenter: ReportPresenter)
    fun deleteCustomReport(presenter: ReportPresenter)
    fun getTitle(reportClassType: ReportClassType, configName: String?): String
    fun getDescription(reportClassType: ReportClassType, configName: String?):String
}