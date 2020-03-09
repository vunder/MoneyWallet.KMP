package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import javax.inject.Singleton;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoMap;
import ru.alexeystarchikov.moneywallet.Dagger.ViewModelKey;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.AccountBalanceViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DailyExpensesViewModels;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DynamicsInCategoriesViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ExpenseCategoriesViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.IncomeCategoriesViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.NetWorthViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProfitAndLossViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProjectsReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReceiversViewModel;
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
    @ViewModelKey(NetWorthViewModel.class)
    abstract ViewModel bindNetWorthReportViewModel(NetWorthViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(AccountBalanceViewModel.class)
    abstract ViewModel bindAccountBalanceReportViewModel(AccountBalanceViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ProfitAndLossViewModel.class)
    abstract ViewModel bindProfitAndLossReportViewModel(ProfitAndLossViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ProjectsReportViewModel.class)
    abstract ViewModel bindProjectsReportViewModel(ProjectsReportViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(IncomeCategoriesViewModel.class)
    abstract ViewModel bindIncomeCategoriesReportViewModel(IncomeCategoriesViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ExpenseCategoriesViewModel.class)
    abstract ViewModel bindExpenseCategoriesReportViewModel(ExpenseCategoriesViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(DynamicsInCategoriesViewModel.class)
    abstract ViewModel bindDynamicsInCategoriesReportViewModel(DynamicsInCategoriesViewModel viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(DailyExpensesViewModels.class)
    abstract ViewModel bindDailyExpensesReportViewModel(DailyExpensesViewModels viewModel);

    @Binds
    @IntoMap
    @ViewModelKey(ReceiversViewModel.class)
    abstract ViewModel bindReceiversViewModelReportViewModel(ReceiversViewModel viewModel);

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
    @Singleton
    @ViewModelKey(ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel.class)
    abstract ViewModel bindTransactionEditViewModel(ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel viewModel);
}
