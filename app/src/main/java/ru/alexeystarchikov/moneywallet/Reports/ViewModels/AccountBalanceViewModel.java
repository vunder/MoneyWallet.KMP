package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class AccountBalanceViewModel extends CustomReportViewModel {

    public AccountBalanceViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
