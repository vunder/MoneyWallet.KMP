package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.reports.domain.AvailableViews
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReportDetailsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val configLoader: ReportConfigLoader,
    private val reportEnumerator: ReportEnumerator,
    private val reportCalculatorFactory: ReportCalculatorFactory,
    private val database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
) : ViewModel() {
    private val _reportType =
        savedStateHandle.getStateFlow("reportType", ReportClassType.None)
    private val _reportConfig =
        savedStateHandle.getStateFlow<String?>("configName", null)

    private val _totalText = MutableStateFlow("")
    private val _presenter = _reportType.filter { it != ReportClassType.None }
        .zip(_reportConfig.filterNotNull()) { type, config -> Pair(type, config) }
    private val _changes = MutableStateFlow(0)
    private val _progress = MutableStateFlow<Int?>(null)
    private val _selectedItem = MutableStateFlow<ChartItem?>(null)
    private val _configuration = _presenter
        .map { (reportType, configName) ->
            val reportConfiguration = configLoader.load(reportType, configName)
            reportConfiguration.addOnChangeListener {
                // refresh
                _changes.update { x -> x + 1 }
            }
            return@map reportConfiguration
        }
        .shareIn(viewModelScope, SharingStarted.Lazily, 1)
    private val _calculator = _presenter.map { (reportType, _) -> reportType }
        .zip(_configuration) { t, c -> reportCalculatorFactory.createCalculator(t, c) }

    val calculator = _calculator

    val reportTitle = _presenter
        .map { (reportType, configName) -> reportEnumerator.getTitle(reportType, configName) }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    val reportDescription = _presenter
        .filterNotNull()
        .map { (reportType, configName) -> reportEnumerator.getDescription(reportType, configName) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), "")

    val reportType = _reportType
    val availableViews = _presenter
        .map { (reportType, _) -> reportCalculatorFactory.getAvailableViews(reportType) }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            AvailableViews(
                lineView = false,
                barView = false,
                pieView = false,
                listView = false,
                transactionsView = false
            )
        )
    val reportCurrency = _configuration
        .flatMapLatest { config -> _changes.map { config } }
        .map { it.currencyId }
        .distinctUntilChanged()
        .map {
            val currency = if (it.isEmpty())
                database.currencyDao.main()
            else
                database.currencyDao[it]
            currency ?: Currency.UNKNOWN
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, Currency.UNKNOWN)
    val reportFrequency = _configuration
        .flatMapLatest { config -> _changes.map { config } }
        .map { it.reportFrequency(ReportFrequency.Month) }
        .stateIn(viewModelScope, SharingStarted.Lazily, ReportFrequency.Month)

    val items = _calculator
        .flatMapLatest { calculator -> _changes.map { calculator } }
        .flatMapLatest {
            flow {
                val result = CoroutineScope(Dispatchers.IO).async {
                    _progress.update { 0 }
                    val result = it.calculate { x -> _progress.update { x } }
                    _progress.update { null }
                    _totalText.update { result.total }
                    return@async result.items.toPersistentList()
                }
                emit(result.await())
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())
    val totalText = _totalText.asStateFlow()
    val progress = _progress.asStateFlow()

    val configuration = _configuration
    val configurationChangeCounter = _changes.asStateFlow()

    fun setSelected(item: ChartItem) = _selectedItem.update { item }

    val selectedItem = _selectedItem.asStateFlow()

    val transactions =
        combine(_calculator, _selectedItem.filterNotNull()) { calc, item -> Pair(calc, item) }
            .flatMapLatest { (calc, item) -> calc.getChartItemTransactions(item) }
            .flatMapLatest { list ->
                flow {
                    val result = CoroutineScope(Dispatchers.IO).async {
                        val dateFormat = SimpleDateFormat(
                            preferenceAccessor.dateFormat,
                            Locale.getDefault()
                        )
                        val timeFormat = SimpleDateFormat(
                            preferenceAccessor.timeFormat,
                            Locale.getDefault()
                        )
                        val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
                        val timeProvider: ((Date) -> String) =
                            if (preferenceAccessor.showTime) { date ->
                                timeFormat.format(date)
                            } else { _ -> "" }
                        val currentYear = YearMonth.now().year
                        val yearProvider: ((LocalDate) -> Int?) = {
                            val yearValue = it.year
                            if (yearValue != currentYear)
                                yearValue
                            else
                                null
                        }
                        val dayMonthProvider: ((Date) -> LocalDate) = {
                            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                                time = it
                            }

                            LocalDate.of(
                                calendar[Calendar.YEAR],
                                calendar[Calendar.MONTH] + 1,
                                calendar[Calendar.DAY_OF_MONTH]
                            )
                        }

                        val fields = preferenceAccessor.transactionTemplateFields
                        val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
                        val hasProjectField = fields.contains(TransactionTemplateFields.Project)
                        val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
                        val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

                        list.map {
                            TransactionUiModel.DataUiModel.from(
                                it,
                                dayMonthProvider,
                                yearProvider,
                                dateProvider,
                                timeProvider,
                                hasReceiver = hasReceiverField,
                                hasProject = hasProjectField,
                                hasMemo = hasMemoField,
                                hasTags = hasTagsField
                            )
                        }
                            .insertSeparators { before: TransactionUiModel.DataUiModel?, after: TransactionUiModel.DataUiModel? ->
                                if (preferenceAccessor.groupTransactions
                                    && after != null
                                    && before?.date?.dayMonth != after.date.dayMonth
                                )
                                    TransactionUiModel.SeparatorUiModel(after.date.dayMonth.toString())
                                else
                                    null
                            }
                    }
                    emit(result.await())
                }
            }
            .cachedIn(viewModelScope)

    fun saveNewReport(presenter: ReportPresenter) {
        configLoader.save(presenter.reportType, presenter.configName, _configuration.replayCache.last())
        savedStateHandle["reportType"] = ReportClassType.None
        savedStateHandle["reportType"] = presenter.reportType
        savedStateHandle["configName"] = presenter.configName
        _changes.update { 0 }
    }

    fun saveCurrentConfiguration() {
        viewModelScope.launch {
            val presenter = _presenter.first()
            val config = _configuration.first()
            configLoader.save(presenter.first, presenter.second, config)
            _changes.update { 0 }
        }
    }

    fun dataChanged() = _changes.update { it + 1 }
}