package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class ExpenseCategoriesViewModel extends CustomReportViewModel {

    @Inject
    public ExpenseCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
