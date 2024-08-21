package ru.alexeystarchikov.moneywallet.reports.domain

import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

interface ReportEnumerator {
    fun getStandardReports(): List<ReportPresenter>
    fun getCustomReports(): List<ReportPresenter>
    fun addCustomReport(presenter: ReportPresenter)
    fun deleteCustomReport(presenter: ReportPresenter)
    fun getTitle(reportClassType: ReportClassType, configName: String?): String
    fun getDescription(reportClassType: ReportClassType, configName: String?):String
}