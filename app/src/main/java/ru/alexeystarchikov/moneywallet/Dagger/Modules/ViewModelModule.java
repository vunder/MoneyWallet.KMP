package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import android.arch.lifecycle.ViewModel;
import android.arch.lifecycle.ViewModelProvider;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoMap;
import ru.alexeystarchikov.moneywallet.Dagger.ViewModelKey;
import ru.alexeystarchikov.moneywallet.ViewModels.AmountViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.LoanCalculatorViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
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
}
