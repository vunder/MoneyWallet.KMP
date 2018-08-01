package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class ExpenseCategoriesViewModel extends CustomReportViewModel {

    public ExpenseCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
