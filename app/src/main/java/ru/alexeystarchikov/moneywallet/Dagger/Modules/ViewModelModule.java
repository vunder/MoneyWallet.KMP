package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import android.arch.lifecycle.ViewModel;
import android.arch.lifecycle.ViewModelProvider;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoMap;
import ru.alexeystarchikov.moneywallet.Dagger.ViewModelKey;
import ru.alexeystarchikov.moneywallet.ViewModels.AmountViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory;

@Module
public abstract class ViewModelModule {
    @Binds
    @IntoMap
    @ViewModelKey(BudgetDetailsViewModel.class)
    abstract ViewModel bindBudgetDetailsViewModel(BudgetDetailsViewModel budgetDetailsViewModel);

    @Binds
    @IntoMap
    @ViewModelKey(AmountViewModel.class)
    abstract ViewModel bindAmountViewModel(AmountViewModel amountViewModel);

    @Binds
    abstract ViewModelProvider.Factory bindViewModelFactory(ViewModelFactory factory);
}
