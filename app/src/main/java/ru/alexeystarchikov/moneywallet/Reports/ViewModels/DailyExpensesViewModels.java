package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class DailyExpensesViewModels extends CustomReportViewModel {

    public DailyExpensesViewModels(MoneyWalletDatabase database) {
        super(database);
    }

}
