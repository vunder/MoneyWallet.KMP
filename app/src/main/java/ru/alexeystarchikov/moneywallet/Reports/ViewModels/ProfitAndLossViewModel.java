package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class ProfitAndLossViewModel extends CustomReportViewModel {

    public ProfitAndLossViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
