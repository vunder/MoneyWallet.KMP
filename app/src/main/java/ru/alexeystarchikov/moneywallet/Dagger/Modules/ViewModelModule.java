package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoMap;
import ru.alexeystarchikov.moneywallet.Dagger.ViewModelKey;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.AccountBalanceReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DailyExpensesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DynamicsInCategoriesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ExpenseCategoriesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.IncomeCategoriesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.NetWorthReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProfitAndLossReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProjectsReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReceiversReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.TagsReportViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountDetailsViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.AmountViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.LoanCalculatorViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionsListViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory;

@Module
public abstract class ViewModelModule {
    @Binds
    abstract ViewModelProvider.Factory bindViewModelFactory(ViewModelFactory factory);

    @Binds
    @IntoMap
    @ViewModelKey(BudgetDetailsViewModel.class)
    abstract ViewModel bindBudgetDetailsViewModel(BudgetDetailsViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(AmountViewModel.class)
    abstract ViewModel bindAmountViewModel(AmountViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(LoanCalculatorViewModel.class)
    abstract ViewModel bindLoanCalculatorViewModel(LoanCalculatorViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ReportsViewModel.class)
    abstract ViewModel bindReportsViewModel(ReportsViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(NetWorthReportViewModel.class)
    abstract ViewModel bindNetWorthReportViewModel(NetWorthReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(AccountBalanceReportViewModel.class)
    abstract ViewModel bindAccountBalanceReportViewModel(AccountBalanceReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ProfitAndLossReportViewModel.class)
    abstract ViewModel bindProfitAndLossReportViewModel(ProfitAndLossReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ProjectsReportViewModel.class)
    abstract ViewModel bindProjectsReportViewModel(ProjectsReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(IncomeCategoriesReportViewModel.class)
    abstract ViewModel bindIncomeCategoriesReportViewModel(IncomeCategoriesReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ExpenseCategoriesReportViewModel.class)
    abstract ViewModel bindExpenseCategoriesReportViewModel(ExpenseCategoriesReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(DynamicsInCategoriesReportViewModel.class)
    abstract ViewModel bindDynamicsInCategoriesReportViewModel(DynamicsInCategoriesReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(DailyExpensesReportViewModel.class)
    abstract ViewModel bindDailyExpensesReportViewModel(DailyExpensesReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ReceiversReportViewModel.class)
    abstract ViewModel bindReceiversViewModelReportViewModel(ReceiversReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(TagsReportViewModel.class)
    abstract ViewModel bindTagsViewModelReportViewModel(TagsReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(AccountEditViewModel.class)
    abstract ViewModel bindAccountEditViewModel(AccountEditViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(TransactionsListViewModel.class)
    abstract ViewModel bindTransactionsListViewModel(TransactionsListViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(AccountDetailsViewModel.class)
    abstract ViewModel bindAccountDetailsViewModel(AccountDetailsViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.ReceiversViewModel.class)
    abstract ViewModel bindReceiversViewModel(ru.alexeystarchikov.moneywallet.ViewModels.ReceiversViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.CategoriesViewModel.class)
    abstract ViewModel bindCategoriesViewModel(ru.alexeystarchikov.moneywallet.ViewModels.CategoriesViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.ProjectsViewModel.class)
    abstract ViewModel bindProjectsViewModel(ru.alexeystarchikov.moneywallet.ViewModels.ProjectsViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.CurrencyConvertViewModel.class)
    abstract ViewModel bindCurrencyConvertViewModel(ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.CurrencyConvertViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.AccountGroupEditViewModel.class)
    abstract ViewModel bindAccountGroupEditViewModel(ru.alexeystarchikov.moneywallet.ViewModels.AccountGroupEditViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel.class)
    abstract ViewModel bindTransactionEditViewModel(ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.MapViewModel.class)
    abstract ViewModel bindMapViewModel(ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.MapViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.TagsViewModel.class)
    abstract ViewModel bindTagsViewModel(ru.alexeystarchikov.moneywallet.ViewModels.TagsViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.TagEditViewModel.class)
    abstract ViewModel bindTagEditViewModel(ru.alexeystarchikov.moneywallet.ViewModels.TagEditViewModel viewModel);
}
