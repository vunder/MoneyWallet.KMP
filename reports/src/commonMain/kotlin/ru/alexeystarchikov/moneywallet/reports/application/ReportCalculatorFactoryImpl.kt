package ru.alexeystarchikov.moneywallet.reports.application

import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.AvailableViews
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilderFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter

class ReportCalculatorFactoryImpl(
    private val queryConditionBuilderFactory: ReportQueryConditionBuilderFactory,
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val platform: Platform,
    private val crashLogger: CrashLogger
) : ReportCalculatorFactory {
    override fun createCalculator(
        reportClassType: ReportClassType,
        configuration: ReportConfiguration
    ): ReportCalculator =
        when (reportClassType) {
            ReportClassType.NetWorth -> NetWorthReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.AccountBalance -> AccountBalanceReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.ProfitAndLoss -> ProfitAndLossReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.Projects -> ProjectsReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.IncomeCategory -> IncomeCategoriesReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.ExpenseCategory -> ExpenseCategoriesReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.DynamicsInCategories -> DynamicsInCategoriesReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.DailyExpenses -> DailyExpensesReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.Receivers -> ReceiversReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            ReportClassType.Tags -> TagsReportCalculator(
                configuration,
                queryConditionBuilderFactory,
                database,
                preferenceAccessor,
                platform
            )

            else -> TODO("Not yet implemented")
        }

    override fun getAvailableViews(reportClassType: ReportClassType): AvailableViews =
        when (reportClassType) {
            ReportClassType.NetWorth -> AvailableViews(
                views = setOf(ReportViewPresenter.LineChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            ReportClassType.AccountBalance -> AvailableViews(
                views = setOf(ReportViewPresenter.LineChartView),
                transactionsView = false
            )

            ReportClassType.ProfitAndLoss -> AvailableViews(
                views = setOf(ReportViewPresenter.BarChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            ReportClassType.Projects -> AvailableViews(
                views = setOf(ReportViewPresenter.PieChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            ReportClassType.IncomeCategory -> AvailableViews(
                views = setOf(ReportViewPresenter.PieChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            ReportClassType.ExpenseCategory -> AvailableViews(
                views = setOf(ReportViewPresenter.PieChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            ReportClassType.DynamicsInCategories -> AvailableViews(
                views = setOf(ReportViewPresenter.LineChartView, ReportViewPresenter.BarChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true,
                defaultView = ReportViewPresenter.BarChartView
            )

            ReportClassType.DailyExpenses -> AvailableViews(
                views = setOf(ReportViewPresenter.LineChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            ReportClassType.Receivers -> AvailableViews(
                views = setOf(ReportViewPresenter.PieChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            ReportClassType.Tags -> AvailableViews(
                views = setOf(ReportViewPresenter.PieChartView, ReportViewPresenter.ListItemsView),
                transactionsView = true
            )

            else -> {
                crashLogger.logError(
                    Throwable(),
                    "Unknown report type",
                    mutableMapOf("type" to reportClassType.name)
                )
                AvailableViews(
                    views = emptySet(),
                    transactionsView = false
                )
            }
        }
}
