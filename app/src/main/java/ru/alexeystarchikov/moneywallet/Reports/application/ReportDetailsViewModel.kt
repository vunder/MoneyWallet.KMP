package ru.alexeystarchikov.moneywallet.Reports.application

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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.zip
import ru.alexeystarchikov.moneywallet.Reports.domain.AvailableViews
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigPresenter
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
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
    private val _presenter =
        savedStateHandle.getStateFlow<ReportConfigPresenter?>("presenter", null)
    private val _changes = MutableStateFlow(0)
    private val _progress = MutableStateFlow<Int?>(null)
    private val _selectedItem = MutableStateFlow<ChartItem?>(null)
    private val _configuration = _presenter.filterNotNull()
        .map {
            val reportConfiguration = configLoader.load(it.type, it.configName)
            reportConfiguration.setOnChangeListener {
                // refresh
                _changes.update { x -> x + 1 }
            }
            return@map reportConfiguration
        }
    private val _calculator = _presenter
        .filterNotNull()
        .zip(_configuration) { p, c -> reportCalculatorFactory.createCalculator(p.type, c) }

    val calculator = _calculator

    val reportTitle = _presenter
        .filterNotNull()
        .map { reportEnumerator.getTitle(it.type, it.configName) }
        .stateIn(viewModelScope, SharingStarted.Lazily, "")

    //    val reportDescription = _presenter
//        .filterNotNull()
//        .map { reportEnumerator.getDescription(it.type, it.configName) }
//        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), "")
    val reportType = _presenter.filterNotNull()
        .map { it.type }
        .stateIn(viewModelScope, SharingStarted.Lazily, ReportClassType.None)
    val availableViews = _presenter.filterNotNull()
        .map { reportCalculatorFactory.getAvailableViews(it.type) }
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
        .map { it.reportFrequency(ReportFrequency.Month) }
        .stateIn(viewModelScope, SharingStarted.Lazily, ReportFrequency.Month)

    val items = _calculator
        .flatMapLatest { calculator -> _changes.map { calculator } }
        .flatMapLatest {
            flow {
                val result = CoroutineScope(Dispatchers.IO).async {
                    _progress.update { 0 }
                    val list = it.calculate { x -> _progress.update { x } }
                    _progress.update { null }
                    return@async list.toPersistentList()
                }
                emit(result.await())
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())
    val progress = _progress.asStateFlow()

    val configuration = _configuration
    val configurationChangeCounter = _changes.asStateFlow()

    fun setReport(type: ReportClassType, config: String?) =
        savedStateHandle.set("presenter", ReportConfigPresenter(type, config))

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
}