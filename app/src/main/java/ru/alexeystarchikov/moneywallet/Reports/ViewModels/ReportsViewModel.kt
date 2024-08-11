package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.util.Log
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.Reports.models.EmptyReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import javax.inject.Inject

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val enumerator: ReportEnumerator
) : ViewModel() {
    private val _reportsFlow = MutableStateFlow(persistentListOf<ReportPresenter>())
    private val _selectedReportFlow = MutableStateFlow(EmptyReportPresenter)
    private val _reports: MutableList<ReportPresenter> = ArrayList()
    private val _customReports: MutableList<ReportPresenter> = ArrayList()

    val reports = _reportsFlow.asStateFlow()
    val selectedReport = _selectedReportFlow.asStateFlow()

    fun selectReport(selected: ReportPresenter) {
        Log.d(
            "reports",
            "selectReport ${selected.reportType.name} with config=${selected.configName}"
        )
        _selectedReportFlow.update { selected }
    }

    fun addCustomReport(presenter: ReportPresenter) {
        enumerator.addCustomReport(presenter)
        selectReport(presenter)
        _reports.removeAll(_customReports)
        _customReports.add(presenter)
        _reports.addAll(_customReports.sortedBy { it.name })
        _reportsFlow.update { _reports.toPersistentList() }
    }

    fun deleteCustomReport(presenter: ReportPresenter) {
        enumerator.deleteCustomReport(presenter)
        _customReports.remove(presenter)
        _reports.remove(presenter)
        _reportsFlow.update { _reports.toPersistentList() }
    }

    init {
        _reports.clear()
        _customReports.clear()

        _reports.addAll(enumerator.getStandardReports())
        _customReports.addAll(enumerator.getCustomReports())
        _reports.addAll(_customReports.sortedBy { it.name })

        _reportsFlow.update { _reports.toPersistentList() }
    }
}
