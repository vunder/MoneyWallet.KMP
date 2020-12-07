package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.microsoft.appcenter.crashes.Crashes
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.io.File
import java.util.*
import javax.inject.Inject

class ReportsViewModel @Inject internal constructor(application: Application) : AndroidViewModel(application) {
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

    fun addCustomReport(presenter: ReportPresenter) {
        val preferences = getApplication<Application>().getSharedPreferences(PreferencesHelper.CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
        val oldCount = preferences.getInt("Count", 0)
        preferences.edit()
                .putString("Class$oldCount", presenter.ReportType.name)
                .putString("Name$oldCount", presenter.Name)
                .putString("Description$oldCount", presenter.Description)
                .putString("ConfigName$oldCount", presenter.ConfigName)
                .putInt("Count", oldCount + 1)
                .apply()
        selectReport(presenter)
        mReports.add(mCustomReports.size, presenter)
        mCustomReports.add(presenter)
        mReportsData.postValue(mReports)
    }

    fun deleteCustomReport(presenter: ReportPresenter) {
        val preferences = getApplication<Application>().getSharedPreferences(PreferencesHelper.CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
        val oldCount = preferences.getInt("Count", 0)
        mCustomReports.remove(presenter)
        mReports.remove(presenter)
        for (i in mCustomReports.indices) {
            val p = mCustomReports[i]
            preferences.edit()
                    .putString("Class" + (oldCount - 1), p.ReportType.name)
                    .putString("Name" + (oldCount - 1), p.Name)
                    .putString("Description" + (oldCount - 1), p.Description)
                    .putString("ConfigName" + (oldCount - 1), p.ConfigName)
                    .apply()
        }
        for (i in mCustomReports.size until oldCount) {
            preferences.edit()
                    .remove("Class$i")
                    .remove("Name$i")
                    .remove("Description$i")
                    .remove("ConfigName$i")
                    .apply()
        }
        preferences.edit().putInt("Count", mCustomReports.size).apply()
        val pn = String.format(
                "Report_%s_%s",
                presenter.ReportType.name,
                presenter.ConfigName
        )
        val prefsDir = File(getApplication<Application>().applicationInfo.dataDir, "shared_prefs")
        if (prefsDir.exists() && prefsDir.isDirectory) {
            val prefsFile = File(prefsDir.path, "$pn.xml")
            if (prefsFile.exists()) {
                if (!prefsFile.delete()) {
                    getApplication<Application>().getSharedPreferences(pn, Context.MODE_PRIVATE).edit().clear().apply()
                }
            }
        }
        mReportsData.postValue(mReports)
    }

    init {
        val activity = (application as App).activity
        if (activity != null) {
            val standardPresenters = listOf(
                    ReportPresenter(
                            NetWorthReportViewModel::class.java,
                            activity.getString(R.string.report_net_worth),
                            activity.getString(R.string.report_net_worth_description)
                    ),
                    ReportPresenter(
                            AccountBalanceReportViewModel::class.java,
                            activity.getString(R.string.report_account_balance),
                            activity.getString(R.string.report_account_balance_description)),
                    ReportPresenter(
                            ProfitAndLossReportViewModel::class.java,
                            activity.getString(R.string.report_profit_and_loss),
                            activity.getString(R.string.report_profit_and_loss_description)
                    ),
                    ReportPresenter(
                            ProjectsReportViewModel::class.java,
                            activity.getString(R.string.report_projects),
                            activity.getString(R.string.report_projects_description)
                    ),
                    ReportPresenter(
                            IncomeCategoriesReportViewModel::class.java,
                            activity.getString(R.string.report_income_categories),
                            activity.getString(R.string.report_income_categories_description)
                    ),
                    ReportPresenter(
                            ExpenseCategoriesReportViewModel::class.java,
                            activity.getString(R.string.report_expense_categories),
                            activity.getString(R.string.report_expense_categories_description)
                    ),
                    ReportPresenter(
                            DynamicsInCategoriesReportViewModel::class.java,
                            activity.getString(R.string.report_dynamics_in_categories),
                            activity.getString(R.string.report_dynamics_in_categories_description)
                    ),
                    ReportPresenter(
                            DailyExpensesReportViewModel::class.java,
                            activity.getString(R.string.report_daily_expenses),
                            activity.getString(R.string.report_daily_expenses_description)
                    ),
                    ReportPresenter(
                            ReceiversReportViewModel::class.java,
                            activity.getString(R.string.report_receivers),
                            activity.getString(R.string.report_receivers_description)
                    ),
                    ReportPresenter(
                            TagsReportViewModel::class.java,
                            activity.getString(R.string.report_tags),
                            activity.getString(R.string.report_tags_description)
                    )
            )
            val preferences = application.getSharedPreferences(PreferencesHelper.CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            for (i in 0 until preferences.getInt("Count", 0)) {
                try {
                    mCustomReports.add(ReportPresenter(
                            Class.forName(preferences.getString("Class$i", "")!!).asSubclass(CustomReportViewModel::class.java),
                            preferences.getString("Name$i", "")!!,
                            preferences.getString("Description$i", ""),
                            preferences.getString("ConfigName$i", null)
                    ))
                } catch (e: ClassNotFoundException) {
                    val properties = mutableMapOf<String, String>(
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
            mReports.addAll(mCustomReports)
            mReportsData.postValue(mReports)
        }
    }
}
