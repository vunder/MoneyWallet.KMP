package ru.alexeystarchikov.moneywallet.dagger.modules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import ru.alexeystarchikov.moneywallet.dagger.ViewModelKey
import ru.alexeystarchikov.moneywallet.dialogs.viewModels.CurrencyConvertViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.*
import ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors.*
import ru.alexeystarchikov.moneywallet.viewModels.*

@InstallIn(SingletonComponent::class)
@Module
abstract class ViewModelModule {
    @Binds
    abstract fun bindViewModelFactory(factory: ViewModelFactory): ViewModelProvider.Factory

//    @Binds
//    @IntoMap
//    @ViewModelKey(BudgetDetailsViewModel::class)
//    abstract fun bindBudgetDetailsViewModel(viewModel: BudgetDetailsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(AmountViewModel::class)
//    abstract fun bindAmountViewModel(viewModel: AmountViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(LoanCalculatorViewModel::class)
//    abstract fun bindLoanCalculatorViewModel(viewModel: LoanCalculatorViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(ReportsViewModel::class)
    abstract fun bindReportsViewModel(viewModel: ReportsViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(NetWorthReportViewModel::class)
    abstract fun bindNetWorthReportViewModel(viewModel: NetWorthReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(AccountBalanceReportViewModel::class)
    abstract fun bindAccountBalanceReportViewModel(viewModel: AccountBalanceReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(ProfitAndLossReportViewModel::class)
    abstract fun bindProfitAndLossReportViewModel(viewModel: ProfitAndLossReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(ProjectsReportViewModel::class)
    abstract fun bindProjectsReportViewModel(viewModel: ProjectsReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(IncomeCategoriesReportViewModel::class)
    abstract fun bindIncomeCategoriesReportViewModel(viewModel: IncomeCategoriesReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(ExpenseCategoriesReportViewModel::class)
    abstract fun bindExpenseCategoriesReportViewModel(viewModel: ExpenseCategoriesReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(DynamicsInCategoriesReportViewModel::class)
    abstract fun bindDynamicsInCategoriesReportViewModel(viewModel: DynamicsInCategoriesReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(DailyExpensesReportViewModel::class)
    abstract fun bindDailyExpensesReportViewModel(viewModel: DailyExpensesReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(ReceiversReportViewModel::class)
    abstract fun bindReceiversViewModelReportViewModel(viewModel: ReceiversReportViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(TagsReportViewModel::class)
    abstract fun bindTagsViewModelReportViewModel(viewModel: TagsReportViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(AccountEditViewModel::class)
//    abstract fun bindAccountEditViewModel(viewModel: AccountEditViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(TransactionsListViewModel::class)
//    abstract fun bindTransactionsListViewModel(viewModel: TransactionsListViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(AccountDetailsViewModel::class)
    abstract fun bindAccountDetailsViewModel(viewModel: AccountDetailsViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(CreditCardAccountDetailsViewModel::class)
    abstract fun bindCreditCardAccountDetailsViewModel(viewModel: CreditCardAccountDetailsViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(DepositAccountDetailsViewModel::class)
    abstract fun bindDepositAccountDetailsViewModel(viewModel: DepositAccountDetailsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(ReceiversViewModel::class)
//    abstract fun bindReceiversViewModel(viewModel: ReceiversViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(CategoriesViewModel::class)
//    abstract fun bindCategoriesViewModel(viewModel: CategoriesViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(ProjectsViewModel::class)
//    abstract fun bindProjectsViewModel(viewModel: ProjectsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(CurrencyConvertViewModel::class)
//    abstract fun bindCurrencyConvertViewModel(viewModel: CurrencyConvertViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(AccountGroupEditViewModel::class)
//    abstract fun bindAccountGroupEditViewModel(viewModel: AccountGroupEditViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(TransactionEditViewModel::class)
    abstract fun bindTransactionEditViewModel(viewModel: TransactionEditViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(TagsViewModel::class)
//    abstract fun bindTagsViewModel(viewModel: TagsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(TagEditViewModel::class)
//    abstract fun bindTagEditViewModel(viewModel: TagEditViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(CalendarViewModel::class)
//    abstract fun bindCalendarViewModel(viewModel: CalendarViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(DashboardViewModel::class)
//    abstract fun bindDashboardViewModel(viewModel: DashboardViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(CreditCardExtrasEditViewModel::class)
//    abstract fun bindCreditCardExtrasEditViewModel(viewModel: CreditCardExtrasEditViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(DepositExtrasEditViewModel::class)
//    abstract fun bindDepositExtrasEditViewModel(viewModel: DepositExtrasEditViewModel): ViewModel
}
