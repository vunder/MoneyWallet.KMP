package ru.alexeystarchikov.moneywallet.reports.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

interface ReportEnumerator {
    fun getStandardReports(): List<ReportPresenter>
    fun getCustomReports(): Flow<List<ReportPresenter>>
    fun addCustomReport(presenter: ReportPresenter)
    suspend fun deleteCustomReport(presenter: ReportPresenter)
    fun getTitle(reportClassType: ReportClassType, configName: String?): Flow<String>
    fun getDescription(reportClassType: ReportClassType, configName: String?): Flow<String>
}