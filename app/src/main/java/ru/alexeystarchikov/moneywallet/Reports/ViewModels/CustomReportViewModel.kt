package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.InMemorySharedPreferences.Companion.fromSharedPreferences
import ru.alexeystarchikov.moneywallet.Reports.models.*
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.*
import javax.inject.Inject

open class CustomReportViewModel @Inject constructor(
    protected var database: MoneyWalletDatabase
) : ViewModel() {
    private lateinit var reportItemsData: MutableLiveData<List<ChartItem>>
    private val progressData = MutableLiveData<Int?>()
    lateinit var configuration: ReportConfiguration
        protected set
    protected var preserveDecimals = false
    var presenter: ReportPresenter? = null
        private set
    private val reportTitleData = MutableLiveData<String>()
    private val totalValueTextData = MutableLiveData<String>()
    private val selectedChartItemData = MutableLiveData<ChartItem>()
    private var reportItems: List<ChartItem>? = null
    private var configurationChanged = false
    private var reportJob: Job? = null

    fun setPresenter(presenter: ReportPresenter, context: Context) =
        setPresenter(presenter, context, false)

    fun setPresenter(
        presenter: ReportPresenter,
        context: Context,
        reCreate: Boolean,
        resetSelected: Boolean = false
    ) {
        if (resetSelected)
            selectedChartItemData.postValue(ChartItem(emptyGuid()))

        if (!::reportItemsData.isInitialized || reCreate)
            reportItemsData = MutableLiveData<List<ChartItem>>()
        this.presenter = presenter
        preserveDecimals = PreferencesHelper.getPreserveDecimals(context)
        reportTitleData.postValue(presenter.Name)
        if (!::configuration.isInitialized || reCreate) {
            configuration = ReportConfiguration(
                fromSharedPreferences(
                    context.getSharedPreferences(
                        String.format(
                            "Report_%s_%s",
                            this.javaClass.name,
                            if (presenter.ConfigName.isNullOrBlank()) "Default" else presenter.ConfigName
                        ),
                        Context.MODE_PRIVATE
                    )
                )
            )
            configurationChanged = true
            configuration.setOnChangeListener { configurationChanged = true }
        }
    }

    fun chartItems(): LiveData<List<ChartItem>> = reportItemsData

    fun getItems(): List<ChartItem>? = reportItems

    fun totalValueText(): LiveData<String> = totalValueTextData

    fun reportTitle(): LiveData<String> = reportTitleData

    fun progress(): LiveData<Int?> = progressData

    fun selectedChartItem(): LiveData<ChartItem> = selectedChartItemData

    protected fun setResults(results: List<ChartItem>) {
        reportItems = results
        reportItemsData.postValue(results)
    }

    protected fun setProgress(progress: Int?) {
        progressData.postValue(progress)
    }

    open fun updateInternal(currency: Currency) {}

    fun updateTotalValueText(value: String) =
        totalValueTextData.postValue(value)

    fun refreshIfChanged() {
        if (configurationChanged) {
            reportJob?.cancel()
            reportJob = Job()
            viewModelScope.launch(Dispatchers.IO + reportJob!!) {
                val currencyId = configuration.currencyId
                val currency =
                    if (currencyId.isNotEmpty()) database.currencyDao[currencyId] else database.currencyDao.mainCurrency()
                        .first()
                currency!!.setPreserveDecimals(preserveDecimals)
                progressData.postValue(0)
                try {
                    updateInternal(currency)
                } finally {
                    reportJob = null
                    progressData.postValue(null)
                }
            }
        }
        configurationChanged = false
    }

    fun forceRefresh() {
        configurationChanged = true
        refreshIfChanged()
    }

    fun cancelReport() = reportJob?.cancel()

    //Filters
    fun applyAccountsFilter(query: StringBuilder) {
        val accounts = configuration.accounts
        if (accounts != null && accounts.isNotEmpty()) {
            query
                .append("AND (`Transaction`.AccountAccountID IN (")
                .append(accounts.joinToString(",") { "'${it.asString()}'" })
                .append("))")
                .append("\n")
        }
    }

    fun applyReceiversFilter(query: StringBuilder) {
        applyListCondition(
            query,
            configuration.receivers,
            configuration.considerEmptyReceiver(),
            "`Transaction`.ReceiverReceiverID"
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
        if (includeEmpty && (ids == null || ids.isEmpty())) {
            return false
        }
        query.append(" AND (")
        if (ids != null && ids.isNotEmpty()) {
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

    fun applyConfirmationFilter(query: StringBuilder) {
        val status = configuration.confirmation()
        if (status != ConfirmStatus.AnyTransaction) {
            query.append(" AND (\"Transaction\".IsConfirmed=")
            if (status == ConfirmStatus.ConfirmedTransactions) {
                query.append("1")
            } else {
                query.append("0")
            }
            query.append(")")
        }
    }

    fun applyTagsFilter(query: StringBuilder) {
        val without = configuration.withoutTags()
        val ids = configuration.tags
        if (!without || ids != null) {
            query.append(" AND (")
            query.append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`Transaction`.TransactionID)")
            if (ids != null) {
                query
                    .append("AND (TagTransaction.TagId IN (")
                    .append(ids.joinToString(",") { "'${it.asString()}'" })
                    .append("))")
            }
            query
                .append(")")
                .append(if (without) ">=" else ">")
                .append("0)")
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

    fun reportCurrency(): Currency {
        val currencyId = configuration.currencyId
        val currency =
            if (currencyId.isNotEmpty()) database.currencyDao[currencyId] else database.currencyDao.mainCurrency
        currency!!.setPreserveDecimals(preserveDecimals)
        return currency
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
            if (presenter!!.ConfigName.isNullOrBlank()) "Default" else presenter!!.ConfigName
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
        if (this is ReportItemTransaction) {
            selectedChartItemData.postValue(chartItem)
        }
    }

    companion object {
        const val MAX_PARENT_LEVEL = 128
    }
}
