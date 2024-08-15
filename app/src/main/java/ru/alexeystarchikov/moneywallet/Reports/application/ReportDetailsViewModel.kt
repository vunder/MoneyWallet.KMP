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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.domain.AvailableViews
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigPresenter
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportDetailsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val configLoader: ReportConfigLoader,
    private val reportEnumerator: ReportEnumerator,
    private val reportCalculatorFactory: ReportCalculatorFactory,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val _presenter =
        savedStateHandle.getStateFlow<ReportConfigPresenter?>("presenter", null)
    private val _changes = MutableStateFlow(0)
    private val _progress = MutableStateFlow<Int?>(null)

    private val _configuration = _presenter.filterNotNull()
        .map {
            val reportConfiguration = configLoader.load(it.type, it.configName)
            reportConfiguration.setOnChangeListener {
                // refresh
                _changes.update { x -> x + 1 }
            }
            return@map reportConfiguration
        }

    val reportTitle = _presenter
        .filterNotNull()
        .map { reportEnumerator.getTitle(it.type, it.configName) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), "")

    //    val reportDescription = _presenter
//        .filterNotNull()
//        .map { reportEnumerator.getDescription(it.type, it.configName) }
//        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), "")
    val availableViews = _presenter.filterNotNull()
        .map { reportCalculatorFactory.getAvailableViews(it.type) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(1000),
            AvailableViews(
                lineView = false,
                barView = false,
                pieView = false,
                listView = false,
                transactionsView = false
            )
        )
    val reportCurrency = _configuration
        .map { it.currencyId }
        .distinctUntilChanged()
        .map {
            val currency = if (it.isEmpty())
                database.currencyDao.main()
            else
                database.currencyDao[it]
            currency ?: Currency.UNKNOWN
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), Currency.UNKNOWN)

    val items = _presenter
        .filterNotNull()
        .zip(_configuration) { p, c -> reportCalculatorFactory.createCalculator(p.type, c) }
        .flatMapLatest { calculator -> _changes.map { calculator } }
        .map {
            _progress.update { 0 }
            val result = it.calculate { x -> _progress.update { x } }
            _progress.update { null }
            return@map result
        }
        .map { it.toPersistentList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())
    val progress = _progress.asStateFlow()

    fun setReport(type: ReportClassType, config: String?) =
        savedStateHandle.set("presenter", ReportConfigPresenter(type, config))

    init {
        viewModelScope.launch {
            _presenter.filterNotNull().collect {
                Log.d("", "collect ${it.type} ${it.configName}")
            }
        }
    }
}