package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class ProfitAndLossViewModel extends CustomReportViewModel {

    public ProfitAndLossViewModel(ReportPresenter presenter, MoneyWalletDatabase database) {
        super(presenter, database);
    }

}
