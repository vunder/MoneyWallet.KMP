package ru.alexeystarchikov.moneywallet.Reports.application

import android.content.Context
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.AccountBalanceReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DailyExpensesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DynamicsInCategoriesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ExpenseCategoriesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.IncomeCategoriesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.NetWorthReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProfitAndLossReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProjectsReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReceiversReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.TagsReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.io.File

class ReportEnumeratorImpl(
    private val context: Context
) : ReportEnumerator {
    override fun getStandardReports(): List<ReportPresenter> = listOf(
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

    override fun getCustomReports(): List<ReportPresenter> {
        val preferences = context.getSharedPreferences(
            PreferencesHelper.CUSTOM_REPORTS_CONTAINER,
            Context.MODE_PRIVATE
        )
        val count = preferences.getInt("Count", 0)
        val customReports = ArrayList<ReportPresenter>(count)
        for (i in 0 until count) {
            try {
                customReports.add(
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
        return customReports
    }

    override fun addCustomReport(presenter: ReportPresenter) {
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
    }

    override fun deleteCustomReport(presenter: ReportPresenter) {
        val preferences = context.getSharedPreferences(
            PreferencesHelper.CUSTOM_REPORTS_CONTAINER,
            Context.MODE_PRIVATE
        )
        val customReports = getCustomReports().toMutableList()
        customReports.removeIf { it.reportType == presenter.reportType && it.configName == presenter.configName }
        for (i in customReports.indices) {
            val p = customReports[i]
            preferences.edit()
                .putString("Class$i", p.reportType.name)
                .putString("Name$i", p.name)
                .putString("Description$i", p.description)
                .putString("ConfigName$i", p.configName)
                .apply()
        }
        preferences.edit()
            .remove("Class${customReports.size}")
            .remove("Name${customReports.size}")
            .remove("Description${customReports.size}")
            .remove("ConfigName${customReports.size}")
            .apply()
        preferences.edit().putInt("Count", customReports.size).apply()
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
    }
}