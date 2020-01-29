package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.lifecycle.ViewModel;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class TransactionEditViewModel extends ViewModel {
    private MoneyWalletDatabase mDatabase;

    @Inject
    TransactionEditViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }
}
