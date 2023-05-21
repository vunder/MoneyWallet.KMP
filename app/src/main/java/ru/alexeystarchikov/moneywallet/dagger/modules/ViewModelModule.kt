package ru.alexeystarchikov.moneywallet.dagger.modules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import ru.alexeystarchikov.moneywallet.dagger.ViewModelKey
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.*
import ru.alexeystarchikov.moneywallet.accounts.accountExtrasEditors.*
import ru.alexeystarchikov.moneywallet.viewModels.*

@InstallIn(SingletonComponent::class)
@Module
abstract class ViewModelModule {
    @Binds
    abstract fun bindViewModelFactory(factory: ViewModelFactory): ViewModelProvider.Factory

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
//    @ViewModelKey(AccountDetailsViewModel::class)
//    abstract fun bindAccountDetailsViewModel(viewModel: AccountDetailsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(CreditCardAccountDetailsViewModel::class)
//    abstract fun bindCreditCardAccountDetailsViewModel(viewModel: CreditCardAccountDetailsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(DepositAccountDetailsViewModel::class)
//    abstract fun bindDepositAccountDetailsViewModel(viewModel: DepositAccountDetailsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(DebitCardAccountDetailsViewModel::class)
//    abstract fun bindDebitCardAccountDetailsViewModel(viewModel: DebitCardAccountDetailsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(BankAccountAccountDetailsViewModel::class)
//    abstract fun bindBankAccountAccountDetailsViewModel(viewModel: BankAccountAccountDetailsViewModel): ViewModel

//    @Binds
//    @IntoMap
//    @ViewModelKey(CashAccountDetailsViewModel::class)
//    abstract fun bindCashAccountDetailsViewModel(viewModel: CashAccountDetailsViewModel): ViewModel
}
