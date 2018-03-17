package ru.alexeystarchikov.moneywallet.ViewModels;

import android.arch.lifecycle.ViewModel;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;


public class AmountViewModel extends ViewModel {

    @Inject
    AmountViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
        //LiveDataReactiveStreams.toPublisher
    }

    private MoneyWalletDatabase mDatabase;

}
