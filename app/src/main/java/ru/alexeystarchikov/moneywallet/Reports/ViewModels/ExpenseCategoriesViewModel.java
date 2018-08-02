package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class ExpenseCategoriesViewModel extends CustomReportViewModel {

    public ExpenseCategoriesViewModel(ReportPresenter presenter, MoneyWalletDatabase database) {
        super(presenter, database);
    }

}
