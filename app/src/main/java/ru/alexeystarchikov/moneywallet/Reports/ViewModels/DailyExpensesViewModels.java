package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class DailyExpensesViewModels extends CustomReportViewModel {

    @Inject
    public DailyExpensesViewModels(MoneyWalletDatabase database) {
        super(database);
    }

}
