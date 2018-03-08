package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;
import android.arch.lifecycle.AndroidViewModel;
import android.arch.lifecycle.LiveData;
import android.arch.lifecycle.MutableLiveData;
import android.arch.lifecycle.Transformations;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.BudgetType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper;
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper;


public class BudgetDetailsViewModel extends AndroidViewModel {

    @Inject
    BudgetDetailsViewModel(Application application, MoneyWalletDatabase database) {
        super(application);
        mDatabase = database;
        mCurrency = mDatabase.getCurrencyDao().getMainCurrency();
    }

    private MoneyWalletDatabase mDatabase;
    private Currency mCurrency;
    private MutableLiveData<Budget> mBudgetObservable = new MutableLiveData<>();
    private MutableLiveData<String> mPeriodObservable = new MutableLiveData<>();
    private MutableLiveData<String> mLimitObservable = new MutableLiveData<>();
    private MutableLiveData<String> mSpendObservable = new MutableLiveData<>();
    private MutableLiveData<String> mLeftObservable = new MutableLiveData<>();
    private MutableLiveData<Integer> mProgressObservable = new MutableLiveData<>();

    public void setBudget(Budget budget) {
        if (budget.getBalance() == null) {
            budget.setBalance(BudgetBalanceHelper.getBudgetBalance(budget.getId(), mDatabase));
            mDatabase.getBudgetDao().update(budget);
        } else {
            mBudgetObservable.postValue(budget);
            updateBudgetPeriodTitle(budget);
            mLimitObservable.postValue(mCurrency.amountToText(budget.getLimit()));
            mSpendObservable.postValue(mCurrency.amountToText(budget.getBalance()));
            mLeftObservable.postValue(mCurrency.amountToText(budget.getLimit().subtract(budget.getBalance())));
            mProgressObservable.postValue(
                    budget.getBalance()
                            .divide(budget.getLimit(), MathContext.DECIMAL128)
                            .multiply(BigDecimal.valueOf(100))
                            .intValue()
            );
        }
    }

    public LiveData<String> period() {
        return mPeriodObservable;
    }

    public LiveData<String> limit() {
        return mLimitObservable;
    }

    public LiveData<String> spend() {
        return mSpendObservable;
    }

    public LiveData<String> left() {
        return mLeftObservable;
    }

    public LiveData<Integer> progress() {
        return mProgressObservable;
    }

    public LiveData<List<Transaction>> transactions() {
        return Transformations.switchMap(mBudgetObservable, budget ->
        {
            BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(budget.getType(), budget.getStartDate(), budget.getEndDate());
            return mDatabase.getBudgetDao().getBudgetTransactions(
                    budget.getId(),
                    DateTypeConverter.toString(budgetTypeHelper.getDateStart()),
                    DateTypeConverter.toString(budgetTypeHelper.getDateEnd())
            );
        });
    }

    private void updateBudgetPeriodTitle(Budget budget) {
        BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(budget.getType(), budget.getStartDate(), budget.getEndDate());
        if (budget.getType() == BudgetType.Weekly) {
            SimpleDateFormat sdf = new SimpleDateFormat("EEEE", Locale.getDefault());
            mPeriodObservable.postValue(String.format(
                    Locale.getDefault(),
                    getApplication().getString(R.string.budget_details_period),
                    sdf.format(budgetTypeHelper.getDateStart()),
                    sdf.format(budgetTypeHelper.getBudgetDateEnd())
            ));
        } else if (budget.getType() == BudgetType.Monthly) {
            if (budget.getStartDate() == null && budget.getEndDate() == null) {
                SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
                mPeriodObservable.postValue(sdf.format(budgetTypeHelper.getDateStart()));
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM", Locale.getDefault());
                mPeriodObservable.postValue(String.format(
                        Locale.getDefault(),
                        getApplication().getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.getDateStart()),
                        sdf.format(budgetTypeHelper.getBudgetDateEnd())
                ));
            }
        } else if (budget.getType() == BudgetType.Yearly) {
            if (budget.getStartDate() == null && budget.getEndDate() == null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy", Locale.getDefault());
                mPeriodObservable.postValue(sdf.format(budgetTypeHelper.getDateStart()));
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
                mPeriodObservable.postValue(String.format(
                        Locale.getDefault(),
                        getApplication().getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.getDateStart()),
                        sdf.format(budgetTypeHelper.getBudgetDateEnd())
                ));
            }
        }
    }

}
