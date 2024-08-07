package ru.alexeystarchikov.moneywallet.Reports

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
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

@Composable
fun reportsViewModelFactory(
    reportClass: Class<out CustomReportViewModel>,
    viewModelStoreOwner: ViewModelStoreOwner = LocalViewModelStoreOwner.current!!
): CustomReportViewModel {
    return when (reportClass) {
        AccountBalanceReportViewModel::class.java -> hiltViewModel<AccountBalanceReportViewModel>(
            viewModelStoreOwner
        )

        DailyExpensesReportViewModel::class.java -> hiltViewModel<DailyExpensesReportViewModel>(
            viewModelStoreOwner
        )

        DynamicsInCategoriesReportViewModel::class.java -> hiltViewModel<DynamicsInCategoriesReportViewModel>(
            viewModelStoreOwner
        )

        ExpenseCategoriesReportViewModel::class.java -> hiltViewModel<ExpenseCategoriesReportViewModel>(
            viewModelStoreOwner
        )

        IncomeCategoriesReportViewModel::class.java -> hiltViewModel<IncomeCategoriesReportViewModel>(
            viewModelStoreOwner
        )

        NetWorthReportViewModel::class.java -> hiltViewModel<NetWorthReportViewModel>(
            viewModelStoreOwner
        )

        ProfitAndLossReportViewModel::class.java -> hiltViewModel<ProfitAndLossReportViewModel>(
            viewModelStoreOwner
        )

        ProjectsReportViewModel::class.java -> hiltViewModel<ProjectsReportViewModel>(
            viewModelStoreOwner
        )

        ReceiversReportViewModel::class.java -> hiltViewModel<ReceiversReportViewModel>(
            viewModelStoreOwner
        )

        TagsReportViewModel::class.java -> hiltViewModel<TagsReportViewModel>(
            viewModelStoreOwner
        )

        else -> throw ClassNotFoundException(reportClass.name)
    }
}