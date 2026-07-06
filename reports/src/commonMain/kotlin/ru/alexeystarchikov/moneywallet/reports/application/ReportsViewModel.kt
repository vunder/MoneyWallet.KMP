package ru.alexeystarchikov.moneywallet.reports.application

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.toImmutableList

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val enumerator: ReportEnumerator,
    private val storageProvider: CustomReportStorageProvider
) : ViewModel() {
    val reports = enumerator.customReports
        .flatMapLatest { customReports -> enumerator.standardReports.map { it + customReports } }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    fun addCustomReport(presenter: ReportPresenter) = viewModelScope.launch(Dispatchers.IO) {
        enumerator.addCustomReport(presenter)
    }

    fun deleteCustomReport(presenter: ReportPresenter) = viewModelScope.launch(Dispatchers.IO) {
        enumerator.deleteCustomReport(presenter)
    }

    fun setReportsOrder(list: List<ReportClassType>) = viewModelScope.launch(Dispatchers.IO) {
        storageProvider.get("reports_order").edit { preferences ->
            list.forEachIndexed { index, type -> preferences[intPreferencesKey(type.name)] = index }
        }
    }
}
