package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class DynamicsInCategoriesViewModel extends CustomReportViewModel {

    public DynamicsInCategoriesViewModel(ReportPresenter presenter, MoneyWalletDatabase database) {
        super(presenter, database);
    }
}
