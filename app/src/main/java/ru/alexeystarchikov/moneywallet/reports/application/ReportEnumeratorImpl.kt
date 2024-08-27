package ru.alexeystarchikov.moneywallet.reports.application

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.io.File

class ReportEnumeratorImpl(
    private val context: Context
) : ReportEnumerator {
    override fun getStandardReports(): List<ReportPresenter> = listOf(
        ReportPresenter(
            ReportClassType.NetWorth,
            context.getString(R.string.report_net_worth),
            context.getString(R.string.report_net_worth_description)
        ),
        ReportPresenter(
            ReportClassType.AccountBalance,
            context.getString(R.string.report_account_balance),
            context.getString(R.string.report_account_balance_description)
        ),
        ReportPresenter(
            ReportClassType.ProfitAndLoss,
            context.getString(R.string.report_profit_and_loss),
            context.getString(R.string.report_profit_and_loss_description)
        ),
        ReportPresenter(
            ReportClassType.Projects,
            context.getString(R.string.report_projects),
            context.getString(R.string.report_projects_description)
        ),
        ReportPresenter(
            ReportClassType.IncomeCategory,
            context.getString(R.string.report_income_categories),
            context.getString(R.string.report_income_categories_description)
        ),
        ReportPresenter(
            ReportClassType.ExpenseCategory,
            context.getString(R.string.report_expense_categories),
            context.getString(R.string.report_expense_categories_description)
        ),
        ReportPresenter(
            ReportClassType.DynamicsInCategories,
            context.getString(R.string.report_dynamics_in_categories),
            context.getString(R.string.report_dynamics_in_categories_description)
        ),
        ReportPresenter(
            ReportClassType.DailyExpenses,
            context.getString(R.string.report_daily_expenses),
            context.getString(R.string.report_daily_expenses_description)
        ),
        ReportPresenter(
            ReportClassType.Receivers,
            context.getString(R.string.report_receivers),
            context.getString(R.string.report_receivers_description)
        ),
        ReportPresenter(
            ReportClassType.Tags,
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
                val type = ReportClassType.valueOf(preferences.getString("Type$i", "")!!)
                customReports.add(
                    ReportPresenter(
                        type,
                        preferences.getString("Name$i", "")!!,
                        preferences.getString("Description$i", "")!!,
                        preferences.getString("ConfigName$i", null)
                    )
                )
            } catch (e: Throwable) {
                val properties = mutableMapOf(
                    "Source" to "Loading custom report name/description",
                    "Type" to (preferences.getString("Tyoe$i", "") ?: ""),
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
            .putString("Type$oldCount", presenter.reportType.name)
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

    override fun getTitle(reportClassType: ReportClassType, configName: String?): String {
        val reportDescriptor = if (configName.isNullOrBlank() || configName == "Default") {
            getStandardReports().firstOrNull { it.reportType == reportClassType }
        } else {
            getCustomReports().firstOrNull { it.reportType == reportClassType && it.configName == configName }
        }

        return reportDescriptor?.name ?: run {
            CrashesHelper.logError(
                Throwable(),
                "ReportEnumeratorImpl.getTitle",
                mutableMapOf(
                    "reportClassType" to reportClassType.name,
                    "configName" to (configName ?: ""),
                    "StandardReports" to Json.encodeToString(getStandardReports()),
                    "CustomReports" to Json.encodeToString(getCustomReports())
                )
            )
            "<not found>"
        }
    }

    override fun getDescription(reportClassType: ReportClassType, configName: String?): String {
        val reportDescriptor = if (configName.isNullOrBlank() || configName == "Default") {
            getStandardReports().firstOrNull { it.reportType == reportClassType }
        } else {
            getCustomReports().firstOrNull { it.reportType == reportClassType && it.configName == configName }
        }

        return reportDescriptor?.description ?: run {
            CrashesHelper.logError(
                Throwable(),
                "ReportEnumeratorImpl.getDescription",
                mutableMapOf(
                    "reportClassType" to reportClassType.name,
                    "configName" to (configName ?: ""),
                    "StandardReports" to Json.encodeToString(getStandardReports()),
                    "CustomReports" to Json.encodeToString(getCustomReports())
                )
            )
            "<not found>"
        }
    }
}