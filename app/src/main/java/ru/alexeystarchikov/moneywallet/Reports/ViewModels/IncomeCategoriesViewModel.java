package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;

public class IncomeCategoriesViewModel extends CustomReportViewModel {

    @Inject
    public IncomeCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
