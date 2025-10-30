package ru.alexeystarchikov.moneywallet.reports.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.reports.models.UIText

interface ReportEnumerator {
    fun getStandardReports(): List<ReportPresenter>
    val standardReports: Flow<List<ReportPresenter>>
    val customReports: Flow<List<ReportPresenter>>
    suspend fun addCustomReport(presenter: ReportPresenter)
    suspend fun deleteCustomReport(presenter: ReportPresenter)
    fun getTitle(reportClassType: ReportClassType, configName: String?): Flow<UIText>
    fun getDescription(reportClassType: ReportClassType, configName: String?): Flow<UIText>
}
