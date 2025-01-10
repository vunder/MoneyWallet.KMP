package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

class ReportsViewModel(
    private val enumerator: ReportEnumerator
) : ViewModel() {
    private val _reportsFlow = MutableStateFlow<ImmutableList<ReportPresenter>>(persistentListOf())
    private val _reports: MutableList<ReportPresenter> = ArrayList()
    private val _customReports: MutableList<ReportPresenter> = ArrayList()

    val reports = _reportsFlow.asStateFlow()

    fun addCustomReport(presenter: ReportPresenter) {
        enumerator.addCustomReport(presenter)
        _reports.removeAll(_customReports)
        _customReports.add(presenter)
        _reports.addAll(_customReports.sortedBy { it.name })
        _reportsFlow.update { _reports.toPersistentList() }
    }

    fun deleteCustomReport(presenter: ReportPresenter) = viewModelScope.launch(Dispatchers.IO) {
        enumerator.deleteCustomReport(presenter)
        _customReports.remove(presenter)
        _reports.remove(presenter)
        _reportsFlow.update { _reports.toPersistentList() }
    }

    init {
        _reports.clear()
        _customReports.clear()

        _reports.addAll(enumerator.getStandardReports())
//        _customReports.addAll(enumerator.getCustomReports())
        TODO("Not yet implemented")
        _reports.addAll(_customReports.sortedBy { it.name })

        _reportsFlow.update { _reports.toPersistentList() }
    }
}
