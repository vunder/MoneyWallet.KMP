package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.InMemorySharedPreferences.Companion.fromSharedPreferences
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.Reports.useCases.GetFiscalYearRangeUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Currency
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@Stable
open class CustomReportViewModel @Inject constructor(
    protected var database: MoneyWalletDatabase
) : ViewModel() {
    private var _reportItemsFlow = MutableStateFlow<PersistentList<ChartItem>>(persistentListOf())
    private val _progressFlow = MutableStateFlow<Int?>(null)
    lateinit var configuration: ReportConfiguration
        protected set
    protected var preserveDecimals = false
    var presenter: ReportPresenter? = null
        private set
    private val _reportTitleFlow = MutableStateFlow("")
    private val _totalValueTextFlow = MutableStateFlow("")
    private val _selectedChartItemFlow = MutableStateFlow(ChartItem(emptyGuid()))
    private var reportItems: List<ChartItem>? = null
    private var configurationChanged = false
    private var reportJob: Job? = null

    private val _configurationChangeFlow = MutableStateFlow(false)
    val configurationChange = _configurationChangeFlow.asStateFlow()

    fun setPresenter(presenter: ReportPresenter, context: Context) =
        setPresenter(presenter, context, false)

    fun setPresenter(
        presenter: ReportPresenter,
        context: Context,
        reCreate: Boolean,
        resetSelected: Boolean = false
    ) {
        if (resetSelected)
            _selectedChartItemFlow.update { ChartItem(emptyGuid()) }

        if (reCreate)
            _reportItemsFlow = MutableStateFlow(persistentListOf())
        this.presenter = presenter
        preserveDecimals = PreferencesHelper.getPreserveDecimals(context)
        _reportTitleFlow.update { presenter.name }
        if (!::configuration.isInitialized || reCreate) {
            configuration = ReportConfiguration(
                fromSharedPreferences(
                    context.getSharedPreferences(
                        String.format(
                            "Report_%s_%s",
                            this.javaClass.name,
                            if (presenter.configName.isNullOrBlank()) "Default" else presenter.configName
                        ),
                        Context.MODE_PRIVATE
                    )
                )
            )
            updateConfigurationChangeState(true)
            configuration.setOnChangeListener { updateConfigurationChangeState(true) }
        }
    }

    private fun updateConfigurationChangeState(value: Boolean) {
        configurationChanged = value
        _configurationChangeFlow.update { value }
    }

    fun chartItems() = _reportItemsFlow.asStateFlow()

    fun totalValueText() = _totalValueTextFlow.asStateFlow()
    fun reportTitle() = _reportTitleFlow.asStateFlow()
    fun progress() = _progressFlow.asStateFlow()

    fun selectedChartItem() = _selectedChartItemFlow.asStateFlow()

    protected fun setResults(results: List<ChartItem>) {
        _reportItemsFlow.update { results.toPersistentList() }
    }

    protected suspend fun setProgress(progress: Int?) =
        _progressFlow.emit(progress)

    open suspend fun updateInternal(currency: Currency) {}

    fun updateTotalValueText(value: String) =
        _totalValueTextFlow.update { value }

    fun refreshIfChanged() {
        if (configurationChanged) {
            Log.d("report", "Refreshing report")
            if (_selectedChartItemFlow.value.Id.isNotEmpty())
                _selectedChartItemFlow.update { ChartItem(emptyGuid()) }
            _reportItemsFlow.update { persistentListOf() }
            reportJob?.cancel()
            reportJob = Job()
            viewModelScope.launch(Dispatchers.IO + reportJob!!) {
                setProgress(0)
                try {
                    val currency = reportCurrency().first()
                    updateInternal(currency)
                } finally {
                    reportJob = null
                    setProgress(null)
                }
            }
        }
        updateConfigurationChangeState(false)
    }

    fun forceRefresh() {
        updateConfigurationChangeState(true)
        refreshIfChanged()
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

            ReportFrequency.FiscalYear -> {
                val dates = arrayOfNulls<Date>(2)
                val yearMonth = YearMonth.of(calendar[Calendar.YEAR], calendar[Calendar.MONTH] + 1)
                GetFiscalYearRangeUseCase().invoke(yearMonth, dates)
                calendar.time = dates[1]!!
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

    fun reportCurrency(): Flow<Currency> {
        val currencyId = configuration.currencyId
        val currencyFlow =
            if (currencyId.isNotEmpty()) database.currencyDao.byId(currencyId)
                .filterNotNull() else database.currencyRepo.mainCurrency
        return currencyFlow.onEach { it.setPreserveDecimals(preserveDecimals) }
    }

    fun saveNewReport(context: Context, presenter: ReportPresenter) {
        this.presenter = presenter
        saveCurrentConfiguration(context)
        setPresenter(presenter, context, true)
    }

    fun saveCurrentConfiguration(context: Context) {
        val reportKey = String.format(
            "Report_%s_%s",
            this.javaClass.name,
            if (presenter!!.configName.isNullOrBlank()) "Default" else presenter!!.configName
        )
        val preferences = context.getSharedPreferences(
            reportKey,
            Context.MODE_PRIVATE
        )
        configuration.saveTo(preferences)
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
        get() = configuration.reportFrequency(defaultFrequency)

    //View settings
    open fun hasLineView(): Boolean = false

    open fun hasBarView(): Boolean = false

    open fun hasPieView(): Boolean = false

    open fun hasListView(): Boolean = false

    fun setChartItem(chartItem: ChartItem) {
        Log.d("report", "setChartItem ${chartItem.Id}")
        if (this is ReportItemTransaction) {
            _selectedChartItemFlow.update { chartItem }
        }
    }

    open fun createTransactionsQuery(chartItem: ChartItem): SupportSQLiteQuery {
        TODO("Not implemented")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getTransactions() = selectedChartItem()
        .flatMapLatest {
            val factory =
                database.transactionDao.getTransactionsDetails(createTransactionsQuery(it))
            val config = PagingConfig(
                enablePlaceholders = true,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            return@flatMapLatest Pager(
                config,
                pagingSourceFactory = factory.asPagingSourceFactory()
            ).flow
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getTransactionsList() = selectedChartItem()
        .flatMapLatest {
            Log.d("report", "getTransactionsList.flatMapLatest")
            database.transactionDao.getTransactionsDetailsList(createTransactionsQuery(it))
        }

    companion object {
        const val MAX_PARENT_LEVEL = 128
    }
}
