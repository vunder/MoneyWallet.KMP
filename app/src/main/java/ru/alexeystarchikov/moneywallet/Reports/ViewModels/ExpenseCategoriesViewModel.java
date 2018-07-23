package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class ExpenseCategoriesViewModel extends CustomReportViewModel {

    @Inject
    public ExpenseCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
