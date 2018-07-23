package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class AccountBalanceViewModel extends CustomReportViewModel {

    @Inject
    public AccountBalanceViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
