package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class DailyExpensesViewModels extends CustomReportViewModel {

    public DailyExpensesViewModels(ReportPresenter presenter, MoneyWalletDatabase database) {
        super(presenter, database);
    }

}
