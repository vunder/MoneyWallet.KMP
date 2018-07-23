package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.arch.lifecycle.ViewModel;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class CustomReportViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;

    public CustomReportViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

}
