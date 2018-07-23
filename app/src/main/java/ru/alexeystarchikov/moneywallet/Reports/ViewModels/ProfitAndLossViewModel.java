package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class ProfitAndLossViewModel extends CustomReportViewModel {

    @Inject
    public ProfitAndLossViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
