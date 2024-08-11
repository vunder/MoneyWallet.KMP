package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import androidx.paging.insertSeparators
import androidx.paging.map
import androidx.sqlite.db.SupportSQLiteQuery
import com.kizitonwose.calendar.core.atStartOfMonth
import com.kizitonwose.calendar.core.yearMonth
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigPresenter
import ru.alexeystarchikov.moneywallet.Reports.domain.toReportType
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Currency
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@Stable
open class CustomReportViewModel @Inject constructor(
    val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val configLoader: ReportConfigLoader
) : ViewModel() {
    private val _configPresenter = MutableStateFlow<ReportConfigPresenter?>(null)
    private val _reportType = MutableStateFlow<ReportClassType>(ReportClassType.None)
    private val _reportClassType = MutableStateFlow<Class<out CustomReportViewModel>?>(null)
    private val _configName = MutableStateFlow<String?>(null)

    val reportTitle =
        combine(_reportType.filter { it != ReportClassType.None }, _configName) { type, config ->
            val classType = when (type) {
                ReportClassType.NetWorth -> NetWorthReportViewModel::class.java
                ReportClassType.AccountBalance -> AccountBalanceReportViewModel::class.java
                ReportClassType.ProfitAndLoss -> ProfitAndLossReportViewModel::class.java
                ReportClassType.Projects -> ProjectsReportViewModel::class.java
                ReportClassType.IncomeCategory -> IncomeCategoriesReportViewModel::class.java
                ReportClassType.ExpenseCategory -> ExpenseCategoriesReportViewModel::class.java
                ReportClassType.DynamicsInCategories -> DynamicsInCategoriesReportViewModel::class.java
                ReportClassType.DailyExpenses -> DailyExpensesReportViewModel::class.java
                ReportClassType.Receivers -> ReceiversReportViewModel::class.java
                ReportClassType.Tags -> TagsReportViewModel::class.java
                else -> throw ClassNotFoundException(type.name)
            }
            configuration = configLoader.load(classType, config)
            _selectedChartItemFlow.update { ChartItem(emptyGuid()) }
            _reportItemsFlow = MutableStateFlow(persistentListOf())
            _presenter = configLoader.loadPresenter(classType, config)
//            _reportTitleFlow.update { _presenter!!.name }
            // No configuration change when applying new config
            _needToRefreshReport = true
            _configurationChangeCounter.update { 0 }
            configuration.setOnChangeListener {
                _needToRefreshReport = true
                _configurationChangeCounter.update { it + 1 }
            }

            return@combine _presenter!!.name
        }

    fun load(reportType: ReportClassType, configName: String?) {
        _reportType.update { reportType }
        _configName.update { configName }
    }

    private var _reportItemsFlow = MutableStateFlow<PersistentList<ChartItem>>(persistentListOf())
    private val _progressFlow = MutableStateFlow<Int?>(null)
    lateinit var configuration: ReportConfiguration
        protected set
    private var _presenter: ReportPresenter? = null
    private val _reportTitleFlow = MutableStateFlow("")
    private val _totalValueTextFlow = MutableStateFlow("")
    private val _selectedChartItemFlow = MutableStateFlow(ChartItem(emptyGuid()))
    private var reportItems: List<ChartItem>? = null
    private var _needToRefreshReport = false
    val needToRefreshReport
        get() = _needToRefreshReport
    private var reportJob: Job? = null

    private val _configurationChangeCounter = MutableStateFlow(0)
    val configurationChangeCounter = _configurationChangeCounter.asStateFlow()

    val preserveDecimals
        get() = preferenceAccessor.preserveDecimals

    fun setPresenter(presenter: ReportPresenter) =
        setPresenter(presenter, false)

    fun setPresenter(
        presenter: ReportPresenter,
        reCreate: Boolean,
        resetSelected: Boolean = false
    ) {
        load(presenter.reportType.toReportType(), presenter.configName)
        return

        if (resetSelected)
            _selectedChartItemFlow.update { ChartItem(emptyGuid()) }

        if (reCreate)
            _reportItemsFlow = MutableStateFlow(persistentListOf())
        _presenter = presenter
        Log.d("", "setPresenter $presenter")
        _reportTitleFlow.update { presenter.name }
        if (!::configuration.isInitialized || reCreate) {
            configuration = configLoader.load(presenter.reportType, presenter.configName)
            // No configuration change when applying new config
            _needToRefreshReport = true
            _configurationChangeCounter.update { 0 }
            configuration.setOnChangeListener {
                _needToRefreshReport = true
                _configurationChangeCounter.update { it + 1 }
            }
        }
    }

    fun chartItems() = _reportItemsFlow.asStateFlow()

    fun totalValueText() = _totalValueTextFlow.asStateFlow()

    //    fun reportTitle() = _reportTitleFlow.asStateFlow()
    fun progress() = _progressFlow.asStateFlow()

    protected fun setResults(results: List<ChartItem>) {
        _reportItemsFlow.update { results.toPersistentList() }
    }

    protected suspend fun setProgress(progress: Int?) =
        _progressFlow.emit(progress)

    open suspend fun updateInternal(currency: Currency) {}

    fun updateTotalValueText(value: String) =
        _totalValueTextFlow.update { value }

    fun refreshIfChanged() {
        if (_needToRefreshReport) {
            Log.d("report", "Refreshing report")
            if (_selectedChartItemFlow.value.Id.isNotEmpty())
                _selectedChartItemFlow.update { ChartItem(emptyGuid()) }
            _reportItemsFlow.update { persistentListOf() }
            reportJob?.cancel()
            reportJob = Job()
            viewModelScope.launch(Dispatchers.IO + reportJob!!) {
                setProgress(0)
                try {
                    val currency = reportCurrency.first()
                    updateInternal(currency)
                } finally {
                    reportJob = null
                    setProgress(null)
                }
            }
        }
        _needToRefreshReport = false
    }

    fun forceRefresh() {
        _needToRefreshReport = true
        refreshIfChanged()
    }

    fun dataChanged() {
        _needToRefreshReport = true
    }

    fun cancelReport() = reportJob?.cancel()

    //Filters
    fun applyAccountsFilter(query: StringBuilder, table: String = "Transaction") {
        val accounts = configuration.accounts
        if (!accounts.isNullOrEmpty()) {
            query
                .append("AND (`$table`.AccountAccountID IN (")
                .append(accounts.joinToString(",") { "'${it.asString()}'" })
                .append("))")
                .append("\n")
        }
    }

    fun applyReceiversFilter(query: StringBuilder, table: String = "Transaction") {
        applyListCondition(
            query,
            configuration.receivers,
            configuration.considerEmptyReceiver(),
            "`$table`.ReceiverReceiverID"
        )
    }

    fun applyCategoriesFilter(query: StringBuilder, table: String): Boolean {
        return applyListCondition(
            query,
            configuration.categories,
            configuration.considerEmptyCategory(),
            "`$table`.CategoryCategoryID"
        )
    }

    fun applyProjectsFilter(query: StringBuilder, table: String): Boolean {
        return applyListCondition(
            query,
            configuration.projects,
            configuration.considerEmptyProject(),
            "`$table`.ProjectProjectID"
        )
    }

    private fun applyListCondition(
        query: StringBuilder,
        ids: List<UUID>?,
        includeEmpty: Boolean,
        field: String
    ): Boolean {
        if (includeEmpty && ids.isNullOrEmpty()) {
            return false
        }
        query.append(" AND (")
        if (!ids.isNullOrEmpty()) {
            query
                .append("(")
                .append(field)
                .append(" IN (")
                .append(ids.joinToString(",") { "'${it.asString()}'" })
                .append("))")
            if (includeEmpty) {
                query
                    .append(" OR (")
                    .append(field)
                    .append(" IS NULL)")
            }
        } else {
//            if (includeEmpty) {
//                query.append("(").append(field).append(" IS NULL)");
//            } else {
            query.append("(NOT ").append(field).append(" IS NULL)")
            //            }
        }
        query.append(")\n")
        return true
    }

    fun applyConfirmationFilter(query: StringBuilder, table: String = "Transaction") {
        val status = configuration.confirmation()
        if (status != ConfirmStatus.AnyTransaction) {
            query.append(" AND (`$table`.IsConfirmed=")
            if (status == ConfirmStatus.ConfirmedTransactions) {
                query.append("1")
            } else {
                query.append("0")
            }
            query.append(")")
        }
    }

    fun applyTagsFilter(query: StringBuilder, table: String = "Transaction") {
        val without = configuration.withoutTags()
        val ids = configuration.tags
        if (without && ids == null)
            return

        when {
            without && ids != null && ids.isEmpty() -> {
                // Transaction without any tag
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") = 0)")
            }

            !without && ids == null -> {
                // Transactions only with any tag
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") > 0)")
            }

            !without && ids!!.isNotEmpty() -> {
                // Transaction with some tags only
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(" AND (TagTransaction.TagId IN (")
                    .append(ids.joinToString(",") { "'${it.asString()}'" })
                    .append("))")
                    .append(") > 0)")
            }

            without && ids!!.isNotEmpty() -> {
                // Transaction with some tags or without tags
                query
                    .append(" AND (")
                    .append("((SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(" AND (TagTransaction.TagId IN (")
                    .append(ids.joinToString(",") { "'${it.asString()}'" })
                    .append("))")
                    .append(") > 0)")
                    .append(" OR (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") = 0))")
            }
        }
    }

    fun getDateRange(dates: Array<Date?>) {
        if (!configuration.isAllTheTime(dateRange)) {
            configuration.getDateRange(dates, dateRange)
        } else {
            getAllDateRange(dates)
        }
    }

    fun increaseDate(calendar: Calendar, period: ReportFrequency) {
        when (period) {
            ReportFrequency.Day -> calendar.add(Calendar.DATE, 1)
            ReportFrequency.Week -> {
                val fdow = calendar.firstDayOfWeek
                if (calendar.get(Calendar.DAY_OF_WEEK) != fdow) {
                    val dow = calendar.get(Calendar.DAY_OF_WEEK)
                    if (fdow == Calendar.SUNDAY) {
                        calendar.add(Calendar.DATE, dow - 7)
                    } else {
                        calendar.add(Calendar.DATE, -dow + fdow)
                    }
                }
                calendar.add(Calendar.DATE, 7)
            }

            ReportFrequency.Month -> {
                if (calendar.get(Calendar.DAY_OF_MONTH) != 1)
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.add(Calendar.MONTH, 1)
            }

            ReportFrequency.Year -> {
                if (calendar.get(Calendar.DAY_OF_MONTH) != 1)
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                if (calendar.get(Calendar.MONTH) != Calendar.JANUARY)
                    calendar.set(Calendar.MONTH, Calendar.JANUARY)
                calendar.add(Calendar.YEAR, 1)
            }

            ReportFrequency.CustomYear -> {
                if (calendar.get(Calendar.DAY_OF_MONTH) != 1)
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                val month = configuration.yearStartMonth.monthValue - 1
                if (calendar.get(Calendar.MONTH) != month)
                    calendar.set(Calendar.MONTH, month)
                calendar.add(Calendar.YEAR, 1)
            }
        }
    }

    private fun getAllDateRange(dates: Array<Date?>) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = database.transactionDao.minDate() ?: Date()
        calendar.resetTime()
        dates[0] = calendar.time
        calendar.time = database.transactionDao.maxDate() ?: Date()
        calendar.resetTime()
        calendar.add(Calendar.DATE, 1)
        calendar.add(Calendar.MILLISECOND, -1)
        dates[1] = calendar.time
    }

    //Settings
    open fun getReportSettings(): Array<ReportSettings> =
        emptyArray()

    val reportCurrency: Flow<Currency>
        get() {
            if (!::configuration.isInitialized) {
                Log.e("", "configuration.isInitialized ${this.javaClass.name}")
                return flowOf(Currency.UNKNOWN)
            }
            val currencyId = configuration.currencyId
            val currencyFlow =
                if (currencyId.isNotEmpty()) database.currencyDao.byId(currencyId)
                    .filterNotNull() else database.currencyRepo.mainCurrency
            return currencyFlow
                .onEach { it.setPreserveDecimals(preferenceAccessor.preserveDecimals) }
        }

    fun saveNewReport(context: Context, presenter: ReportPresenter) {
        _presenter = presenter
        saveCurrentConfiguration(context)
        setPresenter(presenter, reCreate = true, resetSelected = true)
    }

    fun saveCurrentConfiguration(context: Context) {
        val reportKey = String.format(
            "Report_%s_%s",
            this.javaClass.name,
            if (_presenter!!.configName.isNullOrBlank()) "Default" else _presenter!!.configName
        )
        val preferences = context.getSharedPreferences(
            reportKey,
            Context.MODE_PRIVATE
        )
        configuration.saveTo(preferences)
        _needToRefreshReport = false
        _configurationChangeCounter.update { 0 }
    }

    open val defaultDateRange: ReportDateRange
        get() = ReportDateRange.Months3

    var dateRange: ReportDateRange
        get() = configuration.getDateRange(defaultDateRange)
        set(value) = configuration.setDateRange(value, defaultDateRange)

    fun getDates(dates: Array<Date?>) {
        configuration.getDateRange(dates, defaultDateRange)
    }

    private val defaultFrequency: ReportFrequency
        get() = ReportFrequency.Month
    val frequency: ReportFrequency
        get() = if (::configuration.isInitialized) configuration.reportFrequency(defaultFrequency) else defaultFrequency
    var customYearDate: LocalDate
        get() = configuration.yearStartMonth.atStartOfMonth()
        set(value) {
            configuration.yearStartMonth = value.yearMonth
        }

    //View settings
    open fun hasLineView(): Boolean = false

    open fun hasBarView(): Boolean = false

    open fun hasPieView(): Boolean = false

    open fun hasListView(): Boolean = false

    fun setChartItem(chartItem: ChartItem) {
        Log.d("report", "setChartItem ${chartItem.Id} ${chartItem.Title}")
        if (this is ReportItemTransaction) {
            _selectedChartItemFlow.update { chartItem }
        }
    }

    open fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        TODO("Not implemented")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val getTransactionsList = _selectedChartItemFlow
        .flatMapLatest {
            Log.d("report", "getTransactionsList.flatMapLatest")
            val factory =
                database.transactionDao.getTransactionsDetails(createTransactionsQuery(it))
                    .asPagingSourceFactory()
            val config = PagingConfig(
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50,
                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(config = config, pagingSourceFactory = factory).flow
        }
        .map { list ->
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
        .cachedIn(viewModelScope)

    companion object {
        const val MAX_PARENT_LEVEL = 128
    }
}
