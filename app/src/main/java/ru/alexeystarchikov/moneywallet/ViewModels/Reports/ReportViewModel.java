package ru.alexeystarchikov.moneywallet.ViewModels.Reports;

import android.arch.lifecycle.ViewModel;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class ReportViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;

    @Inject
    public ReportViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

}
