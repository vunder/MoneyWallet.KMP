package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.io.File
import java.util.*
import javax.inject.Inject

class ReportsViewModel @Inject constructor() : ViewModel() {
    private val mReportsData = MutableLiveData<List<ReportPresenter>>()
    private val mSelectedReport = MutableLiveData<ReportPresenter>()
    private val mReports: MutableList<ReportPresenter> = ArrayList()
    private val mCustomReports: MutableList<ReportPresenter> = ArrayList()
    val reports: LiveData<List<ReportPresenter>>
        get() = mReportsData
    val selectedReport: LiveData<ReportPresenter>
        get() = mSelectedReport

    fun selectReport(selected: ReportPresenter) {
        mSelectedReport.postValue(selected)
    }

    fun addCustomReport(presenter: ReportPresenter, context: Context) {
        val preferences = context.getSharedPreferences(
            PreferencesHelper.CUSTOM_REPORTS_CONTAINER,
            Context.MODE_PRIVATE
        )
        val oldCount = preferences.getInt("Count", 0)
        preferences.edit()
            .putString("Class$oldCount", presenter.ReportType.name)
            .putString("Name$oldCount", presenter.Name)
            .putString("Description$oldCount", presenter.Description)
            .putString("ConfigName$oldCount", presenter.ConfigName)
            .putInt("Count", oldCount + 1)
            .apply()
        selectReport(presenter)
        mReports.removeAll(mCustomReports)
        mCustomReports.add(presenter)
        mReports.addAll(mCustomReports.sortedBy { it.Name })
        mReportsData.postValue(mReports)
    }

    fun deleteCustomReport(presenter: ReportPresenter, context: Context) {
        val preferences = context.getSharedPreferences(
            PreferencesHelper.CUSTOM_REPORTS_CONTAINER,
            Context.MODE_PRIVATE
        )
        mCustomReports.remove(presenter)
        mReports.remove(presenter)
        for (i in mCustomReports.indices) {
            val p = mCustomReports[i]
            preferences.edit()
                .putString("Class$i", p.ReportType.name)
                .putString("Name$i", p.Name)
                .putString("Description$i", p.Description)
                .putString("ConfigName$i", p.ConfigName)
                .apply()
        }
        preferences.edit()
            .remove("Class${mCustomReports.size}")
            .remove("Name${mCustomReports.size}")
            .remove("Description${mCustomReports.size}")
            .remove("ConfigName${mCustomReports.size}")
            .apply()
        preferences.edit().putInt("Count", mCustomReports.size).apply()
        val pn = String.format(
            "Report_%s_%s",
            presenter.ReportType.name,
            presenter.ConfigName
        )
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        if (prefsDir.exists() && prefsDir.isDirectory) {
            val prefsFile = File(prefsDir.path, "$pn.xml")
            if (prefsFile.exists()) {
                if (!prefsFile.delete()) {
                    context.getSharedPreferences(pn, Context.MODE_PRIVATE)
                        .edit().clear().apply()
                }
            }
        }
        mReportsData.postValue(mReports)
    }

    fun initialize(context: Context) {
            val standardPresenters = listOf(
                ReportPresenter(
                    NetWorthReportViewModel::class.java,
                    context.getString(R.string.report_net_worth),
                    context.getString(R.string.report_net_worth_description)
                ),
                ReportPresenter(
                    AccountBalanceReportViewModel::class.java,
                    context.getString(R.string.report_account_balance),
                    context.getString(R.string.report_account_balance_description)
                ),
                ReportPresenter(
                    ProfitAndLossReportViewModel::class.java,
                    context.getString(R.string.report_profit_and_loss),
                    context.getString(R.string.report_profit_and_loss_description)
                ),
                ReportPresenter(
                    ProjectsReportViewModel::class.java,
                    context.getString(R.string.report_projects),
                    context.getString(R.string.report_projects_description)
                ),
                ReportPresenter(
                    IncomeCategoriesReportViewModel::class.java,
                    context.getString(R.string.report_income_categories),
                    context.getString(R.string.report_income_categories_description)
                ),
                ReportPresenter(
                    ExpenseCategoriesReportViewModel::class.java,
                    context.getString(R.string.report_expense_categories),
                    context.getString(R.string.report_expense_categories_description)
                ),
                ReportPresenter(
                    DynamicsInCategoriesReportViewModel::class.java,
                    context.getString(R.string.report_dynamics_in_categories),
                    context.getString(R.string.report_dynamics_in_categories_description)
                ),
                ReportPresenter(
                    DailyExpensesReportViewModel::class.java,
                    context.getString(R.string.report_daily_expenses),
                    context.getString(R.string.report_daily_expenses_description)
                ),
                ReportPresenter(
                    ReceiversReportViewModel::class.java,
                    context.getString(R.string.report_receivers),
                    context.getString(R.string.report_receivers_description)
                ),
                ReportPresenter(
                    TagsReportViewModel::class.java,
                    context.getString(R.string.report_tags),
                    context.getString(R.string.report_tags_description)
                )
            )
            val preferences = context.getSharedPreferences(
                PreferencesHelper.CUSTOM_REPORTS_CONTAINER,
                Context.MODE_PRIVATE
            )
            for (i in 0 until preferences.getInt("Count", 0)) {
                try {
                    mCustomReports.add(
                        ReportPresenter(
                            Class.forName(preferences.getString("Class$i", "")!!)
                                .asSubclass(CustomReportViewModel::class.java),
                            preferences.getString("Name$i", "")!!,
                            preferences.getString("Description$i", ""),
                            preferences.getString("ConfigName$i", null)
                        )
                    )
                } catch (e: ClassNotFoundException) {
                    val properties = mutableMapOf(
                        "Source" to "ReportsViewModel.ctor",
                        "Class" to (preferences.getString("Class$i", "") ?: ""),
                        "Name" to (preferences.getString("Name$i", null) ?: ""),
                        "Description" to (preferences.getString("Description$i", null) ?: ""),
                        "Config" to (preferences.getString("ConfigName$i", null) ?: "")
                    )
                    CrashesHelper.logError(e, properties)
                }
            }
            mReports.addAll(standardPresenters)
            mReports.addAll(mCustomReports.sortedBy { it.Name })
            mReportsData.postValue(mReports)
    }
}
