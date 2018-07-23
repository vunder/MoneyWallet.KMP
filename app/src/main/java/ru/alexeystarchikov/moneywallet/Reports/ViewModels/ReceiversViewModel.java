package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class ReceiversViewModel extends CustomReportViewModel {

    @Inject
    public ReceiversViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
