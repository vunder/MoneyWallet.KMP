package ru.alexeystarchikov.moneywallet.Reports.application

import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.AvailableViews
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper

class ReportCalculatorFactoryImpl(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor
) : ReportCalculatorFactory {
    override fun createCalculator(
        reportClassType: ReportClassType,
        configuration: ReportConfiguration
    ): ReportCalculator =
        when (reportClassType) {
            ReportClassType.NetWorth -> NetWorthReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.AccountBalance -> AccountBalabceReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.ProfitAndLoss -> ProfitAndLossReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.Projects -> ProjectsReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.IncomeCategory -> IncomeCategoriesReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.ExpenseCategory -> ExpenseCategoriesReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.DynamicsInCategories -> DynamicsInCategoriesReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.DailyExpenses -> DailyExpensesReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.Receivers -> ReceiversReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            ReportClassType.Tags -> TagsReportCalculator(
                configuration,
                database,
                preferenceAccessor
            )

            else -> TODO("Not yet implemented")
        }

    override fun getAvailableViews(reportClassType: ReportClassType): AvailableViews =
        when (reportClassType) {
            ReportClassType.NetWorth -> AvailableViews(
                lineView = true,
                barView = false,
                pieView = false,
                listView = true,
                transactionsView = false
            )

            ReportClassType.AccountBalance -> AvailableViews(
                lineView = true,
                barView = false,
                pieView = false,
                listView = false,
                transactionsView = false
            )

            ReportClassType.ProfitAndLoss -> AvailableViews(
                lineView = false,
                barView = true,
                pieView = false,
                listView = true,
                transactionsView = true
            )

            ReportClassType.Projects -> AvailableViews(
                lineView = false,
                barView = false,
                pieView = true,
                listView = true,
                transactionsView = true
            )

            ReportClassType.IncomeCategory -> AvailableViews(
                lineView = false,
                barView = false,
                pieView = true,
                listView = true,
                transactionsView = true
            )

            ReportClassType.ExpenseCategory -> AvailableViews(
                lineView = false,
                barView = false,
                pieView = true,
                listView = true,
                transactionsView = true
            )

            ReportClassType.DynamicsInCategories -> AvailableViews(
                lineView = false,
                barView = true,
                pieView = false,
                listView = false,
                transactionsView = false
            )

            ReportClassType.DailyExpenses -> AvailableViews(
                lineView = true,
                barView = false,
                pieView = false,
                listView = true,
                transactionsView = true
            )

            ReportClassType.Receivers -> AvailableViews(
                lineView = false,
                barView = false,
                pieView = true,
                listView = true,
                transactionsView = true
            )

            ReportClassType.Tags -> AvailableViews(
                lineView = false,
                barView = false,
                pieView = true,
                listView = true,
                transactionsView = true
            )

            else -> {
                CrashesHelper.logError(
                    Throwable(),
                    "Unknown report type",
                    mutableMapOf("type" to reportClassType.name)
                )
                AvailableViews(
                    lineView = false,
                    barView = false,
                    pieView = false,
                    listView = false,
                    transactionsView = false
                )
            }
        }
}