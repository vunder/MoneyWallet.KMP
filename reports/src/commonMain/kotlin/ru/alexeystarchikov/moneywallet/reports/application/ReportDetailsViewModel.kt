package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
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
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.minus
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.reports.domain.AvailableViews
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.CategoryChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.reports.models.IExcludableChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ProjectChartItem
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.reports.models.TagChartItem
import ru.alexeystarchikov.moneywallet.toImmutableList

@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
class ReportDetailsViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val configLoader: ReportConfigLoader,
    private val reportEnumerator: ReportEnumerator,
    private val reportCalculatorFactory: ReportCalculatorFactory,
    private val database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    private val platform: Platform
) : ViewModel() {
    private val _reportType =
        savedStateHandle.getStateFlow("reportType", ReportClassType.None.name)
            .map { ReportClassType.valueOf(it) }
    private val _reportConfig =
        savedStateHandle.getStateFlow<String?>("configName", null)

    private val _totalText = MutableStateFlow("")
    private val _presenter = _reportType
        .filter { it != ReportClassType.None }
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
        .flatMapLatest { (reportType, configName) ->
            reportEnumerator.getTitle(
                reportType,
                configName
            )
        }
        .map { it.getText() }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            savedStateHandle.get<String>("reportTitle") ?: ""
        )

    val reportDescription = _presenter
        .flatMapLatest { (reportType, configName) ->
            reportEnumerator.getDescription(
                reportType,
                configName
            )
        }
        .map { it.getText() }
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
                database.currencyDao.get(it)
            currency ?: Currency.UNKNOWN
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, Currency.UNKNOWN)
    val reportFrequency = _configuration
        .flatMapLatest { config -> _changes.map { config } }
        .map { it.reportFrequency(ReportFrequency.Month) }
        .stateIn(viewModelScope, SharingStarted.Lazily, ReportFrequency.Month)

    val canExpandLeft = _configuration
        .flatMapLatest { config -> _changes.map { config } }
        .combine(_calculator) { config, calculator ->
            !config.isAllTheTime(calculator.defaultDateRange)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun expandLeftBorder() = viewModelScope.launch(Dispatchers.IO) {
        val config = _configuration.first()
        val calculator = _calculator.first()
        val defaultRange = calculator.defaultDateRange
        val frequency = config.reportFrequency(ReportFrequency.Month)

        val dates = Array(2) { currentLocalDateTime() }
        config.getDateRange(dates, defaultRange)

        val unit: DateTimeUnit.DateBased = when (frequency) {
            ReportFrequency.Day -> DateTimeUnit.DAY
            ReportFrequency.Week -> DateTimeUnit.WEEK
            ReportFrequency.Month -> DateTimeUnit.MONTH
            ReportFrequency.Year, ReportFrequency.CustomYear -> DateTimeUnit.YEAR
        }
        dates[0] = dates[0].date.minus(3, unit).atTime(0, 0)

        config.setDateRange(ReportDateRange.Custom, defaultRange)
        config.setDates(dates)
    }

    val items = _calculator
        .flatMapLatest { calculator -> _changes.map { calculator } }
        .flatMapLatest {
            flow {
                val result = CoroutineScope(Dispatchers.IO).async {
                    _progress.update { 0 }
                    val result = it.calculate { x -> _progress.update { x } }
                    _progress.update { null }
                    _totalText.update { result.total }
                    return@async result.items.toImmutableList()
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
                        val dateFormat = preferenceAccessor.dateFormatFlow.first().let { fmt ->
                            LocalDateTime.Format { byUnicodePattern(fmt) }
                        }
                        val timeFormat =
                            LocalDateTime.Format { byUnicodePattern(preferenceAccessor.timeFormat) }
                        val dateProvider: ((LocalDateTime) -> String) = { it.format(dateFormat) }
                        val timeProvider: ((LocalDateTime) -> String) =
                            if (preferenceAccessor.showTimeFlow.first()) { date ->
                                timeFormat.format(date)
                            } else { _ -> "" }
                        val currentYear = currentLocalDateTime().year
                        val yearProvider: ((LocalDateTime) -> Int?) = {
                            val yearValue = it.year
                            if (yearValue != currentYear)
                                yearValue
                            else
                                null
                        }

                        val fields = preferenceAccessor.transactionTemplateFieldsFlow.first()
                        val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
                        val hasProjectField = fields.contains(TransactionTemplateFields.Project)
                        val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
                        val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

                        val groupTransactions = preferenceAccessor.groupTransactionsFlow.first()
                        val preserveDecimals = preferenceAccessor.preserveDecimalsFlow.first()

                        list.map {
                            TransactionUiModel.DataUiModel.from(
                                it,
                                it.transaction.amount.formatWith(
                                    platform,
                                    it.currency,
                                    preserveDecimals
                                ),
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
                                if (groupTransactions
                                    && after != null
                                    && before?.date?.value?.date != after.date.value.date
                                )
                                    TransactionUiModel.SeparatorUiModel(after.date.value.date.toString())
                                else
                                    null
                            }
                    }
                    emit(result.await())
                }
            }
            .cachedIn(viewModelScope)

    fun saveNewReport(presenter: ReportPresenter) = viewModelScope.launch(Dispatchers.IO) {
        configLoader.save(
            presenter.reportType,
            presenter.configName,
            _configuration.first()
        )
        savedStateHandle["reportType"] = presenter.reportType.name
        savedStateHandle["configName"] = presenter.configName
        _changes.update { 0 }
    }

    fun saveCurrentConfiguration() = viewModelScope.launch(Dispatchers.IO) {
        val presenter = _presenter.first()
        val config = _configuration.first()
        configLoader.save(presenter.first, presenter.second, config)
        _changes.update { 0 }
    }

    fun dataChanged() = _changes.update { it + 1 }

    fun exclude(item: IExcludableChartItem) = viewModelScope.launch {
        val config = configuration.first()
        when (item) {
            is CategoryChartItem -> {
                Log.d("", "Trying to exclude category: ${item.Id}, ${item.Title}")
                val structure = database.categoryDao.getStructured().first()
                structure.find { it.id == item.Id }?.let { firstItem ->
                    val itemsToExclude = mutableSetOf(firstItem.id)
                    var index = structure.indexOf(firstItem) + 1
                    while (index < structure.size && structure[index].level > firstItem.level) {
                        itemsToExclude.add(structure[index].id)
                        ++index
                    }
                    val type = _reportType.first()
                    val isIncome = type == ReportClassType.IncomeCategory
                    Log.d(
                        "",
                        "Will exclude isIncome=$isIncome items: ${itemsToExclude.joinToString(", ")}"
                    )
                    if (config.categories == null) {
                        config.categories = structure.filter { it.isIncome == isIncome }
                            .map { it.id } - itemsToExclude
                    } else {
                        config.categories = config.categories!! - itemsToExclude
                    }
                }
            }

            is ProjectChartItem -> {
                Log.d("", "Trying to exclude project: ${item.Id}, ${item.Title}")
                val structure = database.projectDao.getStructured().first()
                structure.find { it.id == item.Id }?.let { firstItem ->
                    val itemsToExclude = mutableSetOf(firstItem.id)
                    var index = structure.indexOf(firstItem) + 1
                    while (index < structure.size && structure[index].level > firstItem.level) {
                        itemsToExclude.add(structure[index].id)
                        ++index
                    }
                    Log.d("", "Will exclude projects: ${itemsToExclude.joinToString(", ")}")
                    if (config.projects == null) {
                        config.projects = structure.map { it.id } - itemsToExclude
                    } else {
                        config.projects = config.projects!! - itemsToExclude
                    }
                }
            }

            is TagChartItem -> {
                Log.d("", "Trying to exclude tag: ${item.Id}, ${item.Title}")
                if (config.tags == null) {
                    val allTags = database.tagDao.allFlow().first().map { it.id }
                    config.tags = allTags - setOf(item.Id)
                } else {
                    config.tags = config.tags!! - setOf(item.Id)
                }
            }
        }
    }
}
