package ru.alexeystarchikov.moneywallet.Reports.application

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigPresenter
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportEnumerator
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportDetailsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val configLoader: ReportConfigLoader,
    private val reportEnumerator: ReportEnumerator,
    private val reportCalculatorFactory: ReportCalculatorFactory
) : ViewModel() {
    private val _presenter =
        savedStateHandle.getStateFlow<ReportConfigPresenter?>("presenter", null)
    private val _changes = MutableStateFlow(0)

    lateinit var configuration: ReportConfiguration
        private set

    val reportTitle = _presenter
        .filterNotNull()
        .map { reportEnumerator.getTitle(it.type, it.configName) }
    val reportDescription = _presenter
        .filterNotNull()
        .map { reportEnumerator.getDescription(it.type, it.configName) }
    val items = _presenter
        .filterNotNull()
        .map { reportCalculatorFactory.createCalculator(it.type, configuration) }
        .flatMapLatest { calculator -> _changes.map { calculator } }
        .map { it.calculate { } }
        .map { it.toPersistentList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    fun setReport(type: ReportClassType, config: String?) =
        savedStateHandle.set("presenter", ReportConfigPresenter(type, config))

    init {
        viewModelScope.launch {
            _presenter.filterNotNull().collect {
                Log.d("", "collect ${it.type} ${it.configName}")
                val reportConfiguration = configLoader.load(it.type, it.configName)
                configuration = reportConfiguration
                reportConfiguration.setOnChangeListener {
                    // refresh
                    _changes.update { x -> x + 1 }
                }
            }
        }
    }
}