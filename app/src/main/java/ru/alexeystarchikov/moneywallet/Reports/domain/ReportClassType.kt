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
    None, NetWorth, AccountBalance, ProfitAndLoss, Projects, IncomeCategory, ExpenseCategory, DynamicsInCategories, DailyExpenses, Receivers, Tags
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
