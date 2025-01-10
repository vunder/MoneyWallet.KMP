package ru.alexeystarchikov.moneywallet.reports.application

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor
import ru.alexeystarchikov.moneywallet.reports.models.ReportPresenter

class ReportEnumeratorImpl(
    private val context: Context
) : ReportEnumerator {
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                context,
                PreferencesHelper.CUSTOM_REPORTS_CONTAINER
            ),
            object : DataMigration<Preferences> {
                override suspend fun cleanUp() {
//                        TODO("Not yet implemented")
                }

                override suspend fun migrate(currentData: Preferences): Preferences {
                    val count = currentData[intPreferencesKey("Count")] ?: 0
                    val configs = (0..<count).map { i ->
                        ReportDescriptor(
                            type = ReportClassType.valueOf(
                                currentData[stringPreferencesKey("Type$i")] ?: ""
                            ),
                            config = currentData[stringPreferencesKey("ConfigName$i")]
                                ?: "",
                            name = currentData[stringPreferencesKey("Name$i")] ?: "",
                            description = currentData[stringPreferencesKey("Description$i")]
                                ?: "",
                            order = i
                        )
                    }
                    val mutableData = currentData.toMutablePreferences()
                    mutableData.clear()
                    configs.forEach { config ->
                        mutableData[stringPreferencesKey("${config.type}_${config.config}")] =
                            Json.encodeToString(config)
                    }
                    return mutableData.toPreferences()
                }

                override suspend fun shouldMigrate(currentData: Preferences): Boolean =
                    currentData.contains(intPreferencesKey("Count"))
            }
        ),
        produceFile = {
            context.preferencesDataStoreFile(PreferencesHelper.CUSTOM_REPORTS_CONTAINER)
        }
    )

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

    override val customReports: Flow<List<ReportPresenter>> =
        _preferences.data
            .map { data ->
                val descriptors = getDescriptors(data)
                val customReports = descriptors
                    .map { ReportPresenter(it.type, it.name, it.description, it.config) }

                return@map customReports
            }

    override suspend fun addCustomReport(presenter: ReportPresenter) {
        _preferences.edit {
            val descriptor = ReportDescriptor(
                type = presenter.reportType,
                config = presenter.configName ?: "",
                name = presenter.name,
                description = presenter.description,
                order = it.asMap().size
            )
            it[stringPreferencesKey(getRecordName(presenter))] = Json.encodeToString(descriptor)
        }
    }

    override suspend fun deleteCustomReport(presenter: ReportPresenter) {
        _preferences.edit {data ->
            data -= stringPreferencesKey(getRecordName(presenter))
            val descriptors = getDescriptors(data)
            val orderedDescriptor = descriptors
                .mapIndexed { index, reportDescriptor -> reportDescriptor.copy(order = index) }
            orderedDescriptor.forEach {
                data[stringPreferencesKey("${it.type.name}_${it.config}")] = Json.encodeToString(it)
            }
        }
        val pn = String.format(
            "Report_%s_%s",
            presenter.reportType.name,
            presenter.configName
        )
        val prefsFile = context.preferencesDataStoreFile(pn)
        prefsFile.delete()
    }

    override fun getTitle(reportClassType: ReportClassType, configName: String?): Flow<String> {
        val flow = if (configName.isNullOrBlank() || configName == "Default") {
            flowOf(getStandardReports().firstOrNull { it.reportType == reportClassType }?.name)
        } else {
            customReports
                .map { it.firstOrNull { i -> i.reportType == reportClassType && i.configName == configName } }
                .map { it?.name }
        }
        return flow.map { it ?: "<not found>" }
    }

    override fun getDescription(
        reportClassType: ReportClassType,
        configName: String?
    ): Flow<String> {
        val flow = if (configName.isNullOrBlank() || configName == "Default") {
            flowOf(getStandardReports().firstOrNull { it.reportType == reportClassType }?.description)
        } else {
            customReports
                .map { it.firstOrNull { i -> i.reportType == reportClassType && i.configName == configName } }
                .map { it?.description }
        }
        return flow.map { it ?: "<not found>" }
    }

    private fun getDescriptors(data: Preferences): List<ReportDescriptor> {
        val keys = data.asMap().keys as Set<Preferences.Key<String>>
        val descriptors = keys
            .map { Json.decodeFromString<ReportDescriptor>(data[it] ?: "") }
            .sortedBy { it.order }

        return descriptors
    }

    private fun getRecordName(presenter: ReportPresenter) =
        "${presenter.reportType.name}_${presenter.configName}"
}