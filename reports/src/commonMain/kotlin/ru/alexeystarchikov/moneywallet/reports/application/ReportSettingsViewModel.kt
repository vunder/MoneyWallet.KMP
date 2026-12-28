package ru.alexeystarchikov.moneywallet.reports.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.zip
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.application.observeAccountPickerItems
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ReportSettingsViewModel(
    private val database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : ViewModel() {
    private val _type = MutableStateFlow(ReportClassType.None)
    private val _configuration = MutableStateFlow<ReportConfiguration?>(null)
    private val _calculator = MutableStateFlow<ReportCalculator?>(null)
    private val _changes = MutableStateFlow(0)

    fun setConfiguration(
        type: ReportClassType,
        config: ReportConfiguration,
        calculator: ReportCalculator
    ) {
        _type.update { type }
        _configuration.update { config }
        config.addOnChangeListener {
            // refresh
            _changes.update { x -> x + 1 }
        }
        _calculator.update { calculator }
    }

    val settings = _type
        .filter { it != ReportClassType.None }
        .map {
            when (it) {
                ReportClassType.NetWorth -> listOf(
                    ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                    ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                    ReportSettings.Tags
                )

                ReportClassType.AccountBalance -> listOf(
                    ReportSettings.Dates,
                    ReportSettings.ReportFrequency,
                    ReportSettings.SeveralAccounts,
                    ReportSettings.Receivers,
                    ReportSettings.Categories,
                    ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus,
                    ReportSettings.ReportCurrency,
                    ReportSettings.Tags
                )

                ReportClassType.ProfitAndLoss -> listOf(
                    ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                    ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                    ReportSettings.Tags
                )

                ReportClassType.Projects -> listOf(
                    ReportSettings.AtLeastOneProject,
                    ReportSettings.SplitProjects,
                    ReportSettings.Dates,
                    ReportSettings.Accounts,
                    ReportSettings.Receivers,
                    ReportSettings.Categories,
                    ReportSettings.TransactionConfirmStatus,
                    ReportSettings.ReportCurrency,
                    ReportSettings.Tags
                )

                ReportClassType.IncomeCategory -> listOf(
                    ReportSettings.IncomeCategories,
                    ReportSettings.SplitCategories,
                    ReportSettings.Dates,
                    ReportSettings.Accounts,
                    ReportSettings.Receivers,
                    ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus,
                    ReportSettings.ReportCurrency,
                    ReportSettings.ReportFrequency,
                    ReportSettings.Tags
                )

                ReportClassType.ExpenseCategory -> listOf(
                    ReportSettings.ExpenseCategories,
                    ReportSettings.SplitCategories,
                    ReportSettings.Dates,
                    ReportSettings.Accounts,
                    ReportSettings.Receivers,
                    ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus,
                    ReportSettings.ReportCurrency,
                    ReportSettings.ReportFrequency,
                    ReportSettings.Tags
                )

                ReportClassType.DynamicsInCategories -> listOf(
                    ReportSettings.SeveralCategories,
                    ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                    ReportSettings.Receivers, ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                    ReportSettings.Tags
                )

                ReportClassType.DailyExpenses -> listOf(
                    ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                    ReportSettings.Receivers, ReportSettings.Categories, ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency,
                    ReportSettings.Tags
                )

                ReportClassType.Receivers -> listOf(
                    ReportSettings.AtLeastOneReceiver,
                    ReportSettings.SplitReceivers,
                    ReportSettings.Dates,
                    ReportSettings.Accounts,
                    ReportSettings.Categories,
                    ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus,
                    ReportSettings.ReportCurrency,
                    ReportSettings.Tags
                )

                ReportClassType.Tags -> listOf(
                    ReportSettings.Dates,
                    ReportSettings.ReportFrequency,
                    ReportSettings.AtLeastOneTag,
                    ReportSettings.Accounts,
                    ReportSettings.Receivers,
                    ReportSettings.Categories,
                    ReportSettings.Projects,
                    ReportSettings.TransactionConfirmStatus,
                    ReportSettings.ReportCurrency
                )

                else -> emptyList()
            }
        }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val allAccounts = database.accountRepo.all
    val accountPickerItems =
        database.observeAccountPickerItems(platform, preferenceAccessor.preserveDecimalsFlow)
    val allCategories = database.categoryDao.getStructured()
    val allProjects = database.projectDao.getStructured()
    val allReceivers = database.receiverDao.getStructured().map { it.toImmutableList() }
    val allCurrencies = database.currencyRepo.observeAll
    val mainCurrency = database.currencyRepo.mainCurrency
    val allTags = database.tagDao.allFlow()

    private fun configurationSetter() = _configuration.filterNotNull().take(1)
    private val _configurationGetter = _configuration.filterNotNull()
        .flatMapLatest { c -> _changes.map { c } }

    val dates =
        combine(_configurationGetter, _calculator.filterNotNull()) { configuration, calculator ->
            val dates = Array(2) { currentLocalDateTime() }
            configuration.getDateRange(dates, calculator.defaultDateRange)
            dates
        }.stateIn(viewModelScope, SharingStarted.Lazily, Array(2) { currentLocalDateTime() })

    fun setDates(dates: Array<LocalDateTime>) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setDates(dates)
        }

    val dateRange =
        combine(_configurationGetter, _calculator.filterNotNull()) { configuration, calculator ->
            configuration.getDateRange(calculator.defaultDateRange)
        }.stateIn(viewModelScope, SharingStarted.Lazily, ReportDateRange.Months3)

    fun setDateRange(range: ReportDateRange) =
        viewModelScope.launch {
            configurationSetter()
                .zip(_calculator.filterNotNull().take(1)) { configuration, calculator ->
                    configuration.setDateRange(range, calculator.defaultDateRange)
                }.collect {}
        }

    val selectedAccounts = _configurationGetter.map { it.accounts }

    fun setAccounts(value: List<Uuid>?) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.accounts = value
        }

    val categories = _configurationGetter.map { it.categories }
    val severalCategories = _configurationGetter
        .map { it.categories }
        .map { list ->
            if (list == null) {
                val threeMonthAgoDate = currentLocalDateTime().let {
                    it.date.minus(90, DateTimeUnit.DAY).atTime(it.time)
                }
                database.categoryDao.getTopFrequentCategories(threeMonthAgoDate, 5)
                    .map { it.id }
            } else {
                list
            }
        }
    val considerEmptyCategory = _configurationGetter.map { it.considerEmptyCategory() }
    val severalCategoriesText = combine(allCategories, severalCategories) { all, selected ->
        var value = all
            .filter { selected.contains(it.id) }
            .map { it.name }
            .take(3)
            .joinToString(", ")
        if (selected.size > 3) {
            value += ", ..."
        }
        value
    }

    fun setCategories(value: List<Uuid>?) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.categories = value
        }

    fun setConsiderEmptyCategory(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setConsiderEmptyCategory(value)
        }

    val projects = _configurationGetter.map { it.projects }
    val considerEmptyProject = _configurationGetter.map { it.considerEmptyProject() }

    fun setProjects(value: List<Uuid>?) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.projects = value
        }

    fun setConsiderEmptyProject(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setConsiderEmptyProject(value)
        }


    val receivers = _configurationGetter.map { it.receivers?.toImmutableList() }
    val considerEmptyReceiver = _configurationGetter.map { it.considerEmptyReceiver() }

    fun setReceivers(value: List<Uuid>?) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.receivers = value
        }

    fun setConsiderEmptyReceiver(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setConsiderEmptyReceiver(value)
        }

    val confirmationStatus = _configurationGetter.map { it.confirmation() }

    fun setConfirmationStatus(value: ConfirmStatus) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setConfirmStatus(value)
        }

    val currency = _configurationGetter.map {
        val currencyId = it.currencyId
        if (currencyId.isNotEmpty())
            database.currencyDao.get(currencyId)
        else
            database.currencyDao.main()
    }

    fun setCurrencyId(value: Uuid) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.currencyId = value
        }

    val frequency = _configurationGetter
        .map { it.reportFrequency(ReportFrequency.Month) }
        .stateIn(viewModelScope, SharingStarted.Lazily, ReportFrequency.Month)
    val customYearDate = _configurationGetter
        .map { it.yearStartMonth }
        .stateIn(viewModelScope, SharingStarted.Lazily, currentLocalDateTime().date)

    fun setReportFrequency(value: ReportFrequency) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setReportFrequency(value)
        }

    fun setCustomYearDate(value: LocalDate) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.yearStartMonth = value
        }

    val splitCategories = _configurationGetter
        .map { it.splitCategories() }

    fun setSplitCategories(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setSplitCategories(value)
        }

    val includeSubcategories = _configurationGetter
        .map { it.includeSubcategories() }

    fun setIncludeSubcategories(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setIncludeSubcategories(value)
        }

    val splitProjects = _configurationGetter
        .map { it.splitProjects() }

    fun setSplitProjects(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setSplitProjects(value)
        }

    val splitReceivers = _configurationGetter
        .map { it.splitReceivers() }

    fun setSplitReceivers(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setSplitReceivers(value)
        }

    val tags = _configurationGetter
        .map { it.tags }
    val withoutTags = _configurationGetter
        .map { it.withoutTags() }

    fun setTags(value: List<Uuid>?) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.tags = value
        }

    fun setWithoutTags(value: Boolean) =
        viewModelScope.launch {
            configurationSetter().firstOrNull()?.setWithoutTags(value)
        }
}
