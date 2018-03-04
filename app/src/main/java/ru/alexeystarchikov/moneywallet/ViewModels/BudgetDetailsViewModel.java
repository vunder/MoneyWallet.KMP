package ru.alexeystarchikov.moneywallet.ViewModels;

import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.ViewModel;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Budget;


public class BudgetDetailsViewModel extends ViewModel {

    @Inject
    BudgetDetailsViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    private MoneyWalletDatabase mDatabase;
    private int mBudgetId;

    public void setBudgetId(int budgetId) {
        mBudgetId = budgetId;
    }

    public LiveData<Budget> getBudget() {
        return mDatabase.getBudgetDao().getLive(mBudgetId);
    }

}
