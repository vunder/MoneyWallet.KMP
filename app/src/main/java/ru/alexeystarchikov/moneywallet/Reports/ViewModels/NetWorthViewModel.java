package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class NetWorthViewModel extends CustomReportViewModel {

    @Inject
    public NetWorthViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
