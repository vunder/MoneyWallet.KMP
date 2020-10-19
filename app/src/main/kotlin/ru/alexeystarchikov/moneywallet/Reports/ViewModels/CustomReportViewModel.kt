package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.annotation.SuppressLint
import android.content.Context
import android.os.AsyncTask
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.InMemorySharedPreferences.Companion.fromSharedPreferences
import ru.alexeystarchikov.moneywallet.Reports.Models.*
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper.resetTime
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.*
import javax.inject.Inject

open class CustomReportViewModel @Inject constructor(protected var database: MoneyWalletDatabase) : ViewModel() {
    private val reportItemsData = MutableLiveData<List<ChartItem>>()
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

    fun setPresenter(presenter: ReportPresenter, context: Context) {
        setPresenter(presenter, context, false)
    }

    fun setPresenter(presenter: ReportPresenter, context: Context, reCreate: Boolean) {
        this.presenter = presenter
        preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
        reportTitleData.postValue(presenter.Name)
        if (!::configuration.isInitialized || reCreate) {
            configuration = ReportConfiguration(
                    fromSharedPreferences(
                            context.getSharedPreferences(String.format(
                                    "Report_%s_%s",
                                    this.javaClass.name,
                                    if (isEmpty(presenter.ConfigName)) "Default" else presenter.ConfigName
                            ),
                                    Context.MODE_PRIVATE)
                    )
            )
            configurationChanged = true
            configuration.setOnChangeListener { configurationChanged = true }
        }
    }

    fun chartItems(): LiveData<List<ChartItem>> {
        return reportItemsData
    }

    fun totalValueText(): LiveData<String> {
        return totalValueTextData
    }

    fun reportTitle(): LiveData<String> {
        return reportTitleData
    }

    fun progress(): LiveData<Int?> {
        return progressData
    }

    fun selectedChartItem(): LiveData<ChartItem> {
        return selectedChartItemData
    }

    protected fun setResults(results: List<ChartItem>) {
        reportItems = results
        reportItemsData.postValue(results)
    }

    protected fun setProgress(progress: Int?) {
        progressData.postValue(progress)
    }

    open fun updateInternal() {}
    fun updateTotalValueText(value: String) {
        totalValueTextData.postValue(value)
    }

    @SuppressLint("StaticFieldLeak")
    internal inner class ReportUpdateTask : AsyncTask<Void?, Int?, Void?>() {
        override fun onPreExecute() {
            super.onPreExecute()
            progressData.postValue(0)
        }

        override fun doInBackground(vararg params: Void?): Void? {
            updateInternal()
            return null
        }

        override fun onPostExecute(result: Void?) {
            super.onPostExecute(result)
            progressData.postValue(null)
        }

        override fun onCancelled() {
            super.onCancelled()
            progressData.postValue(null)
        }
    }

    fun refreshIfChanged() {
        if (configurationChanged) ReportUpdateTask().execute()
        configurationChanged = false
    }

    //Filters
    fun applyAccountsFilter(query: StringBuilder) {
        val accounts = configuration.accounts
        if (accounts != null && accounts.isNotEmpty()) {
            query.append("AND (`Transaction`.AccountAccountID IN (")
            for (i in 0 until accounts.size - 1) {
                query.append(accounts[i]).append(", ")
            }
            query.append(accounts[accounts.size - 1]).append("))").append("\n")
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

    private fun applyListCondition(query: StringBuilder, ids: IntArray?, includeEmpty: Boolean, field: String): Boolean {
        if (includeEmpty && (ids == null || ids.isEmpty())) {
            return false
        }
        query.append(" AND (")
        if (ids != null && ids.isNotEmpty()) {
            query
                    .append("(")
                    .append(field)
                    .append(" IN (")
                    .append(Arrays.toString(ids).replace("[", "").replace("]", ""))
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
                        .append(Arrays.toString(ids).replace("[", "").replace("]", ""))
                        .append("))")
            }
            query
                    .append(")")
                    .append(if (without) ">=" else ">")
                    .append("0)")
        }
    }

    fun getAllDateRange(dates: Array<Date?>) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = database.transactionDao.minDate ?: Date()
        resetTime(calendar)
        dates[0] = calendar.time
        calendar.time = database.transactionDao.maxDate ?: Date()
        resetTime(calendar)
        calendar.add(Calendar.DATE, 1)
        calendar.add(Calendar.MILLISECOND, -1)
        dates[1] = calendar.time
    }

    //Settings
     open fun getReportSettings(): Array<ReportSettings?>? {
        return null
    }

    fun reportCurrency(): Currency {
        val currencyId = configuration.currencyId
        val currency = if (currencyId > 0) database.currencyDao[currencyId] else database.currencyDao.mainCurrency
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
                if (isEmpty(presenter!!.ConfigName)) "Default" else presenter!!.ConfigName
        )
        val preferences = context.getSharedPreferences(
                reportKey,
                Context.MODE_PRIVATE
        )
        configuration.saveTo(preferences)
    }

    open val defaultDateRange: ReportDateRange
        get() = ReportDateRange.Months3

    var dateRange: ReportDateRange?
        get() = configuration.getDateRange(defaultDateRange)
        set(value) {
            configuration.setDateRange(value, defaultDateRange)
        }

    fun getDates(dates: Array<Date?>?) {
        configuration.getDateRange(dates, defaultDateRange)
    }

    private val defaultFrequency: ReportFrequency
        get() = ReportFrequency.Month
    val frequency: ReportFrequency
        get() = configuration.reportFrequency(defaultFrequency)

    //View settings
    open fun hasLineView(): Boolean {
        return false
    }

    open fun hasBarView(): Boolean {
        return false
    }

    open fun hasPieView(): Boolean {
        return false
    }

    open fun hasListView(): Boolean {
        return false
    }

    fun setChartItem(chartItem: ChartItem) {
        if (this is ReportItemTransaction) {
            selectedChartItemData.postValue(chartItem)
        }
    }

    companion object {
        const val MAX_PARENT_LEVEL = 128
    }
}
