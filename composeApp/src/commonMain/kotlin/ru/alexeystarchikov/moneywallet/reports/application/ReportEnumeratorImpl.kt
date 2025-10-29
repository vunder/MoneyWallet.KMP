package ru.alexeystarchikov.moneywallet.reports.application

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.report_account_balance
import moneywallet.composeapp.generated.resources.report_account_balance_description
import moneywallet.composeapp.generated.resources.report_daily_expenses
import moneywallet.composeapp.generated.resources.report_daily_expenses_description
import moneywallet.composeapp.generated.resources.report_dynamics_in_categories
import moneywallet.composeapp.generated.resources.report_dynamics_in_categories_description
import moneywallet.composeapp.generated.resources.report_expense_categories
import moneywallet.composeapp.generated.resources.report_expense_categories_description
import moneywallet.composeapp.generated.resources.report_income_categories
import moneywallet.composeapp.generated.resources.report_income_categories_description
import moneywallet.composeapp.generated.resources.report_net_worth
import moneywallet.composeapp.generated.resources.report_net_worth_description
import moneywallet.composeapp.generated.resources.report_profit_and_loss
import moneywallet.composeapp.generated.resources.report_profit_and_loss_description
import moneywallet.composeapp.generated.resources.report_projects
import moneywallet.composeapp.generated.resources.report_projects_description
import moneywallet.composeapp.generated.resources.report_receivers
import moneywallet.composeapp.generated.resources.report_receivers_description
import moneywallet.composeapp.generated.resources.report_tags
import moneywallet.composeapp.generated.resources.report_tags_description
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.reports.models.UIText

class ReportEnumeratorImpl(
    private val storageProvider: CustomReportStorageProvider
) : ReportEnumerator {
    private val _preferences = storageProvider.get()
    private val _standardReports = listOf(
        ReportPresenter(
            ReportClassType.NetWorth,
            UIText.Resource(Res.string.report_net_worth),
            UIText.Resource(Res.string.report_net_worth_description)
        ),
        ReportPresenter(
            ReportClassType.AccountBalance,
            UIText.Resource(Res.string.report_account_balance),
            UIText.Resource(Res.string.report_account_balance_description)
        ),
        ReportPresenter(
            ReportClassType.ProfitAndLoss,
            UIText.Resource(Res.string.report_profit_and_loss),
            UIText.Resource(Res.string.report_profit_and_loss_description)
        ),
        ReportPresenter(
            ReportClassType.Projects,
            UIText.Resource(Res.string.report_projects),
            UIText.Resource(Res.string.report_projects_description)
        ),
        ReportPresenter(
            ReportClassType.IncomeCategory,
            UIText.Resource(Res.string.report_income_categories),
            UIText.Resource(Res.string.report_income_categories_description)
        ),
        ReportPresenter(
            ReportClassType.ExpenseCategory,
            UIText.Resource(Res.string.report_expense_categories),
            UIText.Resource(Res.string.report_expense_categories_description)
        ),
        ReportPresenter(
            ReportClassType.DynamicsInCategories,
            UIText.Resource(Res.string.report_dynamics_in_categories),
            UIText.Resource(Res.string.report_dynamics_in_categories_description)
        ),
        ReportPresenter(
            ReportClassType.DailyExpenses,
            UIText.Resource(Res.string.report_daily_expenses),
            UIText.Resource(Res.string.report_daily_expenses_description)
        ),
        ReportPresenter(
            ReportClassType.Receivers,
            UIText.Resource(Res.string.report_receivers),
            UIText.Resource(Res.string.report_receivers_description)
        ),
        ReportPresenter(
            ReportClassType.Tags,
            UIText.Resource(Res.string.report_tags),
            UIText.Resource(Res.string.report_tags_description)
        )
    )

    override val standardReports: Flow<List<ReportPresenter>> =
        storageProvider.get("reports_order").data
            .map { data ->
                if (data.asMap().isEmpty())
                    return@map _standardReports

                _standardReports.sortedBy {
                    val key = intPreferencesKey(it.reportType.name)
                    if (data.contains(key))
                        data[key]
                    else
                        _standardReports.indexOf(it)
                }
            }

    override fun getStandardReports(): List<ReportPresenter> = _standardReports

    override val customReports: Flow<List<ReportPresenter>> =
        _preferences.data
            .map { data ->
                val descriptors = getDescriptors(data)
                val customReports = descriptors
                    .map {
                        ReportPresenter(
                            it.type,
                            UIText.Text(it.name),
                            UIText.Text(it.description),
                            it.config
                        )
                    }

                return@map customReports
            }

    override suspend fun addCustomReport(presenter: ReportPresenter) {
        _preferences.edit {
            val descriptor = ReportDescriptor(
                type = presenter.reportType,
                config = presenter.configName ?: "",
                name = presenter.name.getText(),
                description = presenter.description.getText(),
                order = it.asMap().size
            )
            it[stringPreferencesKey(getRecordName(presenter))] =
                Json.encodeToString(descriptor)
        }
    }

    override suspend fun deleteCustomReport(presenter: ReportPresenter) {
        _preferences.edit { data ->
            data -= stringPreferencesKey(getRecordName(presenter))
            val descriptors = getDescriptors(data)
            val orderedDescriptor = descriptors
                .mapIndexed { index, reportDescriptor -> reportDescriptor.copy(order = index) }
            orderedDescriptor.forEach {
                data[stringPreferencesKey("${it.type.name}_${it.config}")] =
                    Json.encodeToString(it)
            }
        }
        val pn = "Report_${presenter.reportType.name}_${presenter.configName}"
        storageProvider.delete(pn)
    }

    override fun getTitle(
        reportClassType: ReportClassType,
        configName: String?
    ): Flow<UIText> {
        val flow = if (configName.isNullOrBlank() || configName == "Default") {
            flowOf(getStandardReports().firstOrNull { it.reportType == reportClassType }?.name)
        } else {
            customReports
                .map { it.firstOrNull { i -> i.reportType == reportClassType && i.configName == configName } }
                .map { it?.name }
        }
        return flow.map { it ?: UIText.Text("<not found>") }
    }

    override fun getDescription(
        reportClassType: ReportClassType,
        configName: String?
    ): Flow<UIText> {
        val flow = if (configName.isNullOrBlank() || configName == "Default") {
            flowOf(getStandardReports().firstOrNull { it.reportType == reportClassType }?.description)
        } else {
            customReports
                .map { it.firstOrNull { i -> i.reportType == reportClassType && i.configName == configName } }
                .map { it?.description }
        }
        return flow.map { it ?: UIText.Text("<not found>") }
    }

    private fun getDescriptors(data: Preferences): List<ReportDescriptor> {
        val keys = data.asMap().keys
        val descriptors = keys
            .map { Json.decodeFromString<ReportDescriptor>(data[it].toString()) }
            .sortedBy { it.order }

        return descriptors
    }

    private fun getRecordName(presenter: ReportPresenter) =
        "${presenter.reportType.name}_${presenter.configName}"
}
