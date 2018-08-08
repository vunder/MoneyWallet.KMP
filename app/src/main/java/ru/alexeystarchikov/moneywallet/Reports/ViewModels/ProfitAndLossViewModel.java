package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class ProfitAndLossViewModel extends CustomReportViewModel {

    @Inject
    public ProfitAndLossViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
