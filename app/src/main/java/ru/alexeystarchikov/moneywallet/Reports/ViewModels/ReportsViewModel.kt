package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.EmptyReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.io.File
import javax.inject.Inject

class ReportsViewModel @Inject constructor() : ViewModel() {
    private val _reportsFlow = MutableStateFlow(persistentListOf<ReportPresenter>())
    private val _selectedReportFlow = MutableStateFlow(EmptyReportPresenter)
    private val _reports: MutableList<ReportPresenter> = ArrayList()
    private val _customReports: MutableList<ReportPresenter> = ArrayList()

    val reports = _reportsFlow.asStateFlow()
    val selectedReport = _selectedReportFlow.asStateFlow()

    fun selectReport(selected: ReportPresenter) {
        Log.d(
            "reports",
            "selectReport ${selected.reportType.name} with config=${selected.configName}"
        )
        _selectedReportFlow.update { selected }
    }

    fun addCustomReport(presenter: ReportPresenter, context: Context) {
        val preferences = context.getSharedPreferences(
            PreferencesHelper.CUSTOM_REPORTS_CONTAINER,
            Context.MODE_PRIVATE
        )
        val oldCount = preferences.getInt("Count", 0)
        preferences.edit()
            .putString("Class$oldCount", presenter.reportType.name)
            .putString("Name$oldCount", presenter.name)
            .putString("Description$oldCount", presenter.description)
            .putString("ConfigName$oldCount", presenter.configName)
            .putInt("Count", oldCount + 1)
            .apply()
        selectReport(presenter)
        _reports.removeAll(_customReports)
        _customReports.add(presenter)
        _reports.addAll(_customReports.sortedBy { it.name })
        _reportsFlow.update { _reports.toPersistentList() }
    }

    fun deleteCustomReport(presenter: ReportPresenter, context: Context) {
        val preferences = context.getSharedPreferences(
            PreferencesHelper.CUSTOM_REPORTS_CONTAINER,
            Context.MODE_PRIVATE
        )
        _customReports.remove(presenter)
        _reports.remove(presenter)
        for (i in _customReports.indices) {
            val p = _customReports[i]
            preferences.edit()
                .putString("Class$i", p.reportType.name)
                .putString("Name$i", p.name)
                .putString("Description$i", p.description)
                .putString("ConfigName$i", p.configName)
                .apply()
        }
        preferences.edit()
            .remove("Class${_customReports.size}")
            .remove("Name${_customReports.size}")
            .remove("Description${_customReports.size}")
            .remove("ConfigName${_customReports.size}")
            .apply()
        preferences.edit().putInt("Count", _customReports.size).apply()
        val pn = String.format(
            "Report_%s_%s",
            presenter.reportType.name,
            presenter.configName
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
        _reportsFlow.update { _reports.toPersistentList() }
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
                _customReports.add(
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
        _reports.addAll(standardPresenters)
        _reports.addAll(_customReports.sortedBy { it.name })
        _reportsFlow.update { _reports.toPersistentList() }
    }
}
