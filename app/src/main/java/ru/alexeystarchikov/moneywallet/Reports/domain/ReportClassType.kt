package ru.alexeystarchikov.moneywallet.Reports.domain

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

enum class ReportClassType {
    None,
    NetWorth,
    AccountBalance,
    ProfitAndLoss,
    Projects,
    IncomeCategory,
    ExpenseCategory,
    DynamicsInCategories,
    DailyExpenses,
    Receivers,
    Tags;

    fun toClass() =
        when (this) {
            NetWorth -> NetWorthReportViewModel::class.java
            AccountBalance -> AccountBalanceReportViewModel::class.java
            ProfitAndLoss -> ProfitAndLossReportViewModel::class.java
            Projects -> ProjectsReportViewModel::class.java
            IncomeCategory -> IncomeCategoriesReportViewModel::class.java
            ExpenseCategory -> ExpenseCategoriesReportViewModel::class.java
            DynamicsInCategories -> DynamicsInCategoriesReportViewModel::class.java
            DailyExpenses -> DailyExpensesReportViewModel::class.java
            Receivers -> ReceiversReportViewModel::class.java
            Tags -> TagsReportViewModel::class.java
            else -> throw ClassNotFoundException(this.name)
        }
}

fun Class<out CustomReportViewModel>.toReportType(): ReportClassType =
    when (this) {
        NetWorthReportViewModel::class.java -> ReportClassType.NetWorth
        AccountBalanceReportViewModel::class.java -> ReportClassType.AccountBalance
        ProfitAndLossReportViewModel::class.java -> ReportClassType.ProfitAndLoss
        ProjectsReportViewModel::class.java -> ReportClassType.Projects
        IncomeCategoriesReportViewModel::class.java -> ReportClassType.IncomeCategory
        ExpenseCategoriesReportViewModel::class.java -> ReportClassType.ExpenseCategory
        DynamicsInCategoriesReportViewModel::class.java -> ReportClassType.DynamicsInCategories
        DailyExpensesReportViewModel::class.java -> ReportClassType.DailyExpenses
        ReceiversReportViewModel::class.java -> ReportClassType.Receivers
        TagsReportViewModel::class.java -> ReportClassType.Tags
        else -> ReportClassType.None
    }
