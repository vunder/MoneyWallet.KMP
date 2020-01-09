package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.sqlite.db.SimpleSQLiteQuery;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.BudgetType;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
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
    private MutableLiveData<String> mSpendHeaderObservable = new MutableLiveData<>();
    private MutableLiveData<String> mSpendObservable = new MutableLiveData<>();
    private MutableLiveData<String> mLeftHeaderObservable = new MutableLiveData<>();
    private MutableLiveData<String> mLeftObservable = new MutableLiveData<>();
    private MutableLiveData<Integer> mProgressObservable = new MutableLiveData<>();

    public void setBudget(Budget budget) {
        if (budget.getBalance() == null) {
            budget.setBalance(BudgetBalanceHelper.getBudgetBalance(budget.getId(), mDatabase));
            mDatabase.getBudgetDao().update(budget);
        } else {
            mBudgetObservable.postValue(budget);
            updateBudgetPeriodTitle(budget);
            BigDecimal amount = budget.getLimit().subtract(budget.getBalance());
            if (budget.getLimit().compareTo(BigDecimal.ZERO) < 0) {
                mSpendHeaderObservable.postValue(getApplication().getString(R.string.budget_details_spend));
                if (amount.compareTo(BigDecimal.ZERO) > 0) {
                    mLeftHeaderObservable.postValue(getApplication().getString(R.string.budget_details_spend_overdraft));
                } else {
                    mLeftHeaderObservable.postValue(getApplication().getString(R.string.budget_details_left));
                }
            } else {
                mSpendHeaderObservable.postValue(getApplication().getString(R.string.budget_details_earned));
                if (amount.compareTo(BigDecimal.ZERO) < 0) {
                    mLeftHeaderObservable.postValue(getApplication().getString(R.string.budget_details_over_earned));
                } else {
                    mLeftHeaderObservable.postValue(getApplication().getString(R.string.budget_details_not_earned));
                }
            }
            mLimitObservable.postValue(mCurrency.amountToText(budget.getLimit().abs()));
            mSpendObservable.postValue(mCurrency.amountToText(budget.getBalance().abs()));
            mLeftObservable.postValue(mCurrency.amountToText(amount.abs()));
            mProgressObservable.postValue(
                    budget.getLimit().compareTo(BigDecimal.ZERO) != 0
                            ? budget.getBalance()
                            .divide(budget.getLimit(), MathContext.DECIMAL128)
                            .multiply(BigDecimal.valueOf(100))
                            .abs()
                            .max(BigDecimal.valueOf(100))
                            .intValue()
                            : 0
            );
        }
    }

    public LiveData<String> period() {
        return mPeriodObservable;
    }

    public LiveData<String> limit() {
        return mLimitObservable;
    }

    public LiveData<String> spendHeader() {
        return mSpendHeaderObservable;
    }

    public LiveData<String> spend() {
        return mSpendObservable;
    }

    public LiveData<String> leftHeader() {
        return mLeftHeaderObservable;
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
            StringBuilder builder = new StringBuilder();

            String categoryIds = "";
            for (Category category : mDatabase.getBudgetDao().getCategories(budget.getId())) {
                categoryIds += category.getId() + ",";
            }
            categoryIds = categoryIds.substring(0, categoryIds.length() - 1);

            StringBuilder receiversBuilder = new StringBuilder();
            String receiverIds = "";
            for (Receiver receiver : mDatabase.getBudgetDao().getReceivers(budget.getId())) {
                if (receiver != null) {
                    receiverIds += receiver.getId() + ",";
//                } else {
//                    receiversBuilder.append("(ReceiverReceiverID IS NULL)");
                }
            }
            if (mDatabase.getBudgetDao().hasNullReceiver(budget.getId())) {
                receiversBuilder.append("(ReceiverReceiverID IS NULL)");
            }
            if (!StringUtils.isEmpty(receiverIds)) {
                receiverIds = receiverIds.substring(0, receiverIds.length() - 1);
                boolean flag = false;
                if (receiversBuilder.length() > 0) {
                    receiversBuilder
                            .insert(0, "(")
                            .append(" OR");
                    flag = true;
                }
                receiversBuilder.append(" (ReceiverReceiverID IN (")
                        .append(receiverIds)
                        .append("))");
                if (flag) {
                    receiversBuilder.append(")");
                }
            }

            StringBuilder projectsBuilder = new StringBuilder();
            String projectIds = "";
            for (Project project : mDatabase.getBudgetDao().getProjects(budget.getId())) {
                if (project != null) {
                    projectIds += project.getId() + ",";
//                } else {
//                    projectsBuilder.append("(ProjectProjectID IS NULL)");
                }
            }
            if (mDatabase.getBudgetDao().hasNullProject(budget.getId())) {
                projectsBuilder.append("(ProjectProjectID IS NULL)");
            }
            if (!StringUtils.isEmpty(projectIds) || (projectsBuilder.length() > 0)) {
                projectIds = projectIds.substring(0, projectIds.length() - 1);
                boolean flag = false;
                if (projectsBuilder.length() > 0) {
                    projectsBuilder
                            .insert(0, "(")
                            .append(" OR");
                    flag = true;
                }
                projectsBuilder
                        .append(" (ProjectProjectID IN (")
                        .append(projectIds)
                        .append("))");
                if (flag) {
                    projectsBuilder.append(")");
                }
            }

            StringBuilder accountsBuilder = new StringBuilder();
            String accountIds = "";
            for (Account account : mDatabase.getBudgetDao().getAccounts(budget.getId())) {
                if (account != null) {
                    accountIds += account.getId() + ",";
                }
            }
            if (!StringUtils.isEmpty(accountIds)) {
                accountIds = accountIds.substring(0, accountIds.length() - 1);
                accountsBuilder
                        .append(" (AccountAccountID IN (")
                        .append(accountIds)
                        .append("))");
            }

            //Transactions query
            builder
                    .append("SELECT \"Transaction\".* FROM \"Transaction\"")
                    .append(" JOIN Account ON (Account.AccountID=AccountAccountID)")
                    .append(" WHERE (Date>=?) AND (Date<?) AND (CategoryCategoryID IN (")
                    .append(categoryIds)
                    .append(")) AND (Account.ConsiderBalance=1)");
            if (receiversBuilder.length() > 0) {
                builder.append(" AND ").append(receiversBuilder);
            }
            if (projectsBuilder.length() > 0) {
                builder.append(" AND ").append(projectsBuilder);
            }
            if (accountsBuilder.length() > 0) {
                builder.append(" AND ").append(accountsBuilder);
            }

            //Splits query
            builder
                    .append(" UNION")
                    .append(" SELECT \"Transaction\".* FROM \"Transaction\"")
                    .append(" JOIN Split ON Split.ParentTransactionTransactionID=\"Transaction\".TransactionID")
                    .append(" JOIN Account ON (Account.AccountID=AccountAccountID)")
                    .append(" WHERE (Date>=?) AND (Date<?) AND (Split.CategoryCategoryID IN (")
                    .append(categoryIds)
                    .append(")) AND (Account.ConsiderBalance=1)");
            if (receiversBuilder.length() > 0) {
                builder
                        .append(" AND ")
                        .append(receiversBuilder.toString().replace("ReceiverReceiverID", "Splits.ReceiverReceiverID"));
            }
            if (projectsBuilder.length() > 0) {
                builder
                        .append(" AND ")
                        .append(projectsBuilder.toString().replace("ProjectProjectID", "Split.ProjectProjectID"));
            }
            if (accountsBuilder.length() > 0) {
                builder.append(" AND ").append(accountsBuilder);
            }

            //Grouping to get rid of duplicates
            builder
                    .append(" GROUP BY \"Transaction\".TransactionID")
                    .append(" ORDER BY \"Transaction\".Date DESC");

            return mDatabase.getBudgetDao().getBudgetTransactions(
                    new SimpleSQLiteQuery(builder.toString(),
                            new Object[]{
                                    DateTypeConverter.toString(budgetTypeHelper.getDateStart()),
                                    DateTypeConverter.toString(budgetTypeHelper.getDateEnd()),
                                    DateTypeConverter.toString(budgetTypeHelper.getDateStart()),
                                    DateTypeConverter.toString(budgetTypeHelper.getDateEnd())
                            }
                    )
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
