package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class IncomeCategoriesViewModel extends CustomReportViewModel {

    @Inject
    public IncomeCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
