package ru.alexeystarchikov.moneywallet.Dagger.Modules;

import android.arch.lifecycle.ViewModel;
import android.arch.lifecycle.ViewModelProvider;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoMap;
import ru.alexeystarchikov.moneywallet.Dagger.ViewModelKey;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory;

@Module
public abstract class ViewModelModule {
    @Binds
    @IntoMap
    @ViewModelKey(BudgetDetailsViewModel.class)
    abstract ViewModel bindUserViewModel(BudgetDetailsViewModel budgetDetailsViewModel);

    @Binds
    abstract ViewModelProvider.Factory bindViewModelFactory(ViewModelFactory factory);
}
