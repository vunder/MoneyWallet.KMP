package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.toImmutableList

class ReportsViewModel(
    private val enumerator: ReportEnumerator
) : ViewModel() {
    val reports = enumerator.customReports
        .map { enumerator.getStandardReports() + it }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    fun addCustomReport(presenter: ReportPresenter) = viewModelScope.launch(Dispatchers.IO) {
        enumerator.addCustomReport(presenter)
    }

    fun deleteCustomReport(presenter: ReportPresenter) = viewModelScope.launch(Dispatchers.IO) {
        enumerator.deleteCustomReport(presenter)
    }
}
