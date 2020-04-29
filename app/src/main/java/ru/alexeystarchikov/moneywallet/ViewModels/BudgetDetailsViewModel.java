package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.paging.DataSource;
import androidx.preference.PreferenceManager;
import androidx.sqlite.db.SimpleSQLiteQuery;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.BigDecimalUtils;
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
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class BudgetDetailsViewModel extends AndroidViewModel {
    @Inject
    BudgetDetailsViewModel(Application application, MoneyWalletDatabase database) {
        super(application);
        this.database = database;
        currency = this.database.getCurrencyDao().getMainCurrency();
        currency.setPreserveDecimals(PreferenceManager.getDefaultSharedPreferences(getApplication()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false));
    }

    private MoneyWalletDatabase database;
    private Currency currency;
    private Budget budget;
    private MutableLiveData<Budget> budgetData = new MutableLiveData<>();
    private MutableLiveData<String> periodData = new MutableLiveData<>();
    private MutableLiveData<String> limitData = new MutableLiveData<>();
    private MutableLiveData<String> spendHeaderData = new MutableLiveData<>();
    private MutableLiveData<String> spendData = new MutableLiveData<>();
    private MutableLiveData<String> leftHeaderData = new MutableLiveData<>();
    private MutableLiveData<String> leftData = new MutableLiveData<>();
    private MutableLiveData<Double> progressData = new MutableLiveData<>();
    private MutableLiveData<List<PeriodInfo>> statisticsData = new MutableLiveData<>();
    private MutableLiveData<String> leftWithPeriodsHeaderData = new MutableLiveData<>();
    private MutableLiveData<String> leftWithPeriodsValueData = new MutableLiveData<>();

    public void setBudget(Budget budget) {
        this.budget = budget;
        BigDecimal budgetBalance = BudgetBalanceHelper.getBudgetBalance(budget, database);
        boolean budgetChanged = BigDecimalUtils.valueChanged(budget.getBalance(), budgetBalance);
        budget.setBalance(budgetBalance);
        if (budgetChanged) {
            database.getBudgetDao().update(budget);
        } else {
            budgetData.postValue(budget);
            updateBudgetPeriodTitle(budget);
            BigDecimal amount = budget.getLimit().subtract(budget.getBalance());
            if (budget.getLimit().compareTo(BigDecimal.ZERO) < 0) {
                spendHeaderData.postValue(getApplication().getString(R.string.budget_details_spend));
                if (amount.compareTo(BigDecimal.ZERO) > 0) {
                    leftHeaderData.postValue(getApplication().getString(R.string.budget_details_spend_overdraft));
                } else {
                    leftHeaderData.postValue(getApplication().getString(R.string.budget_details_left));
                }
            } else {
                spendHeaderData.postValue(getApplication().getString(R.string.budget_details_earned));
                if (amount.compareTo(BigDecimal.ZERO) < 0) {
                    leftHeaderData.postValue(getApplication().getString(R.string.budget_details_over_earned));
                } else {
                    leftHeaderData.postValue(getApplication().getString(R.string.budget_details_not_earned));
                }
            }
            limitData.postValue(currency.amountToText(budget.getLimit().abs()));
            spendData.postValue(currency.amountToText(budget.getBalance().abs()));
            leftData.postValue(currency.amountToText(amount.abs()));
            progressData.postValue(
                    budget.getLimit().compareTo(BigDecimal.ZERO) != 0
                            ? budget.getBalance()
                            .divide(budget.getLimit(), MathContext.DECIMAL128)
                            .multiply(BigDecimal.valueOf(100))
                            .abs()
                            .doubleValue()
                            : 0
            );
            refreshPeriods();
        }
    }

    public LiveData<String> period() {
        return periodData;
    }

    public LiveData<String> limit() {
        return limitData;
    }

    public LiveData<String> spendHeader() {
        return spendHeaderData;
    }

    public LiveData<String> spend() {
        return spendData;
    }

    public LiveData<String> leftHeader() {
        return leftHeaderData;
    }

    public LiveData<String> left() {
        return leftData;
    }

    public LiveData<Double> progress() {
        return progressData;
    }

    public LiveData<List<PeriodInfo>> statistics() {
        return statisticsData;
    }

    public LiveData<String> leftWithPeriodsHeader() {
        return leftWithPeriodsHeaderData;
    }

    public LiveData<String> leftWithPeriodsValue() {
        return leftWithPeriodsValueData;
    }

    public LiveData<DataSource.Factory<Integer, Transaction>> transactions() {
        return Transformations.map(budgetData, budget ->
        {
            BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(budget.getType(), budget.getStartDate(), budget.getEndDate());
            return database.getTransactionDao().getTransactions(
                    new SimpleSQLiteQuery(
                            getBudgetTransactionsQuery(budget.getId()),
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
            periodData.postValue(String.format(
                    Locale.getDefault(),
                    getApplication().getString(R.string.budget_details_period),
                    sdf.format(budgetTypeHelper.getDateStart()),
                    sdf.format(budgetTypeHelper.getBudgetDateEnd())
            ));
        } else if (budget.getType() == BudgetType.Monthly) {
            if (budget.getStartDate() == null && budget.getEndDate() == null) {
                SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
                periodData.postValue(sdf.format(budgetTypeHelper.getDateStart()));
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM", Locale.getDefault());
                periodData.postValue(String.format(
                        Locale.getDefault(),
                        getApplication().getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.getDateStart()),
                        sdf.format(budgetTypeHelper.getBudgetDateEnd())
                ));
            }
        } else if (budget.getType() == BudgetType.Yearly) {
            if (budget.getStartDate() == null && budget.getEndDate() == null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy", Locale.getDefault());
                periodData.postValue(sdf.format(budgetTypeHelper.getDateStart()));
            } else {
                SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
                periodData.postValue(String.format(
                        Locale.getDefault(),
                        getApplication().getString(R.string.budget_details_period),
                        sdf.format(budgetTypeHelper.getDateStart()),
                        sdf.format(budgetTypeHelper.getBudgetDateEnd())
                ));
            }
        }
    }

    private String getBudgetTransactionsQuery(int budgetId) {
        StringBuilder builder = new StringBuilder();

        String categoryIds = "";
        for (Category category : database.getBudgetDao().getCategories(budgetId)) {
            categoryIds += category.getId() + ",";
        }
        if (categoryIds.length() > 0) {
            categoryIds = categoryIds.substring(0, categoryIds.length() - 1);
        }

        StringBuilder receiversBuilder = new StringBuilder();
        String receiverIds = "";
        for (Receiver receiver : database.getBudgetDao().getReceivers(budgetId)) {
            if (receiver != null) {
                receiverIds += receiver.getId() + ",";
            }
        }
        if (database.getBudgetDao().hasNullReceiver(budgetId)) {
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
        for (Project project : database.getBudgetDao().getProjects(budgetId)) {
            if (project != null) {
                projectIds += project.getId() + ",";
            }
        }
        if (database.getBudgetDao().hasNullProject(budgetId)) {
            projectsBuilder.append("(ProjectProjectID IS NULL)");
        }
        if (!StringUtils.isEmpty(projectIds) || (projectsBuilder.length() > 0)) {
            if (!StringUtils.isEmpty(projectIds)) {
                projectIds = projectIds.substring(0, projectIds.length() - 1);
            }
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
        for (Account account : database.getBudgetDao().getAccounts(budgetId)) {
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
                .append("SELECT `Transaction`.* FROM `Transaction`")
                .append(" JOIN Account ON (Account.AccountID=AccountAccountID)")
                .append(" WHERE (Date>=?) AND (Date<?) AND (CategoryCategoryID IN (").append(categoryIds).append("))")
                .append(" AND (Account.ConsiderBalance=1)");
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
                .append(" SELECT `Transaction`.* FROM `Transaction`")
                .append(" JOIN Split ON Split.ParentTransactionTransactionID=`Transaction`.TransactionID")
                .append(" JOIN Account ON (Account.AccountID=AccountAccountID)")
                .append(" WHERE (Date>=?) AND (Date<?) AND (Split.CategoryCategoryID IN (")
                .append(categoryIds)
                .append(")) AND (Account.ConsiderBalance=1)");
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
                .append(" GROUP BY `Transaction`.TransactionID")
                .append(" ORDER BY `Transaction`.Date DESC");

        return builder.toString();
    }

    private void refreshPeriods() {
        List<PeriodInfo> periods = new ArrayList<>();
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < 3; ++i) {
            switch (budget.getType()) {
                case Weekly:
                    calendar.add(Calendar.DATE, -1);
                    break;
                case Monthly:
                    calendar.add(Calendar.MONTH, -1);
                    break;
                case Yearly:
                    calendar.add(Calendar.YEAR, -1);
                    break;
            }
            BudgetTypeHelper helper = new BudgetTypeHelper(budget.getType(), budget.getStartDate(), budget.getEndDate(), calendar.getTime());
            PeriodInfo pi = new PeriodInfo();
            switch (budget.getType()) {
                case Weekly:
                    DateFormat sdf = new SimpleDateFormat("dd MMMM", Locale.getDefault());
                    pi.Period = String.format("%s - %s", sdf.format(helper.getDateStart()), sdf.format(helper.getBudgetDateEnd()));
                    break;
                case Monthly:
                    pi.Period = new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(helper.getDateStart());
                    break;
                case Yearly:
                    pi.Period = new SimpleDateFormat("yyyy", Locale.getDefault()).format(helper.getDateStart());
                    break;
            }
            BigDecimal amount = BudgetBalanceHelper.getBudgetBalance(budget.getId(), database, helper.getDateStart(), helper.getDateEnd());
            if (amount.compareTo(BigDecimal.ZERO) == 0)
                continue;
            pi.Amount = currency.amountToText(amount);
            BigDecimal diffValue = amount.subtract(budget.getLimit());
            if (diffValue.compareTo(BigDecimal.ZERO) > 0) {
                pi.AmountDiff = "+" + currency.amountToText(diffValue);
            } else {
                pi.AmountDiff = currency.amountToText(diffValue);
            }
            total = total.add(diffValue);
            periods.add(pi);
        }
        if (total.compareTo(BigDecimal.ZERO) != 0) {
            PeriodInfo pi = new PeriodInfo();
            pi.Period = getApplication().getString(R.string.total);
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                pi.AmountDiff = "+" + currency.amountToText(total);
            } else {
                pi.AmountDiff = currency.amountToText(total);
            }
            periods.add(pi);

            if (budget.getLimit().compareTo(BigDecimal.ZERO) != 0) {
                BigDecimal amount = (budget.getLimit().compareTo(BigDecimal.ZERO) < 0)
                        ? budget.getLimit().subtract(budget.getBalance())
                        : budget.getLimit().add(budget.getBalance());
                amount = amount.subtract(total);
                String amountText = "";
                if (budget.getLimit().compareTo(BigDecimal.ZERO) < 0) {
                    leftWithPeriodsHeaderData.postValue(getApplication().getString(
                            amount.compareTo(BigDecimal.ZERO) > 0
                                    ? R.string.budget_details_spend_overdraft
                                    : R.string.budget_details_left
                    ));
                    amountText = "+" + currency.amountToText(amount.abs());
                } else {
                    leftWithPeriodsHeaderData.postValue(getApplication().getString(
                            amount.compareTo(BigDecimal.ZERO) < 0
                                    ? R.string.budget_details_over_earned
                                    : R.string.budget_details_not_earned
                    ));
                    amountText = "-" + currency.amountToText(amount.abs());
                }
                leftWithPeriodsValueData.postValue(amountText);
            } else {
                leftWithPeriodsHeaderData.postValue(null);
                leftWithPeriodsValueData.postValue(null);
            }
        }
        statisticsData.postValue(periods);
    }

    public static class PeriodInfo {
        public String Period;
        public String Amount;
        public String AmountDiff;
    }
}
