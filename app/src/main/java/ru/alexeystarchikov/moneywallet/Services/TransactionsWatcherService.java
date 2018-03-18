package ru.alexeystarchikov.moneywallet.Services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.support.annotation.Nullable;
import android.support.v4.app.NotificationCompat;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.SplitNotificationModel;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationModel;
import ru.alexeystarchikov.moneywallet.Services.Notifications.NotificationService;
import ru.alexeystarchikov.moneywallet.helpers.BudgetBalanceHelper;
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper;
import ru.alexeystarchikov.moneywallet.helpers.ReviewHelper;
import ru.alexeystarchikov.moneywallet.helpers.SQLQueryHelper;

public class TransactionsWatcherService extends Service {

    @Inject
    NotificationService mNotificationService;
    @Inject
    MoneyWalletDatabase mDatabase;
    private Disposable mNotificationsSubscriber;

    @Override
    public void onCreate() {
        super.onCreate();

        ((App) getApplication()).getAppComponent().inject(this);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String CHANNEL_ID = "my_channel_01";
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    "Channel human readable title",
                    NotificationManager.IMPORTANCE_DEFAULT);

            NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);

                Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setContentTitle("")
                        .setContentText("").build();

                startForeground(1, notification);
            } else {
                stopSelf();
            }
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        mNotificationsSubscriber = mNotificationService.queue()
                .observeOn(Schedulers.io())
                .subscribe(pair -> {
                    if (pair.first != null) {
                        processTransactionForReview(pair.first, true);
                        processTransactionForBudgets(pair.first, true);
                    }
                    if (pair.second != null) {
                        processTransactionForReview(pair.second, false);
                        processTransactionForBudgets(pair.second, false);
                    }
                });

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (mNotificationsSubscriber != null && !mNotificationsSubscriber.isDisposed()) {
            mNotificationsSubscriber.dispose();
        }
        super.onDestroy();
    }

    private void processTransactionForReview(TransactionNotification transactionNotification, boolean negative) {
        doProcessTransactionForReview(
                transactionNotification.Transaction,
                transactionNotification.OtherTransaction != null,
                negative
        );
        if (transactionNotification.OtherTransaction != null) {
            doProcessTransactionForReview(
                    transactionNotification.OtherTransaction,
                    true,
                    negative
            );
        }
    }

    private void doProcessTransactionForReview(TransactionNotificationModel transaction, boolean isTransfer, boolean negative) {
        if (transaction.Amount.compareTo(BigDecimal.ZERO) == 0 ||
                !mDatabase.getAccountDao().isConsidered(transaction.Account.getId())) {
            return;
        }

        BigDecimal amount = transaction.Amount;
        Currency currency = mDatabase.getCurrencyDao().getForAccount(transaction.Account.getId());
        if (!currency.isMain()) {
            Cursor cursor = mDatabase.query(SQLQueryHelper.getCurrencyRateStatementForCurrency("?", "?"), new Object[] { DateTypeConverter.toString(transaction.Date), currency.getId() });
            if (cursor.moveToNext()) {
                double rate = cursor.getDouble(0);
                if (rate != 0) {
                    amount = amount.multiply(BigDecimal.valueOf(rate));
                }
            }
        }
        boolean positiveAmount = amount.compareTo(BigDecimal.ZERO) > 0;

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

        ReviewHelper reviewHelper = new ReviewHelper();

        SharedPreferences.Editor editor = preferences.edit();
        if (!isTransfer) {
            BigDecimal dayIncome = BigDecimal.valueOf(preferences.getLong("review_day_income_val", 0), preferences.getInt("review_day_income_scale", 0));
            BigDecimal dayExpense = BigDecimal.valueOf(preferences.getLong("review_day_expense_val", 0), preferences.getInt("review_day_expense_scale", 0));
            BigDecimal weekIncome = BigDecimal.valueOf(preferences.getLong("review_week_income_val", 0), preferences.getInt("review_week_income_scale", 0));
            BigDecimal weekExpense = BigDecimal.valueOf(preferences.getLong("review_week_expense_val", 0), preferences.getInt("review_week_expense_scale", 0));
            BigDecimal monthIncome = BigDecimal.valueOf(preferences.getLong("review_month_income_val", 0), preferences.getInt("review_month_income_scale", 0));
            BigDecimal monthExpense = BigDecimal.valueOf(preferences.getLong("review_month_expense_val", 0), preferences.getInt("review_month_expense_scale", 0));
            //Day
            if (transaction.Date.after(reviewHelper.getDayStart()) && transaction.Date.before(reviewHelper.getDayEnd())) {
                if (positiveAmount) {
                    dayIncome = negative ? dayIncome.subtract(amount) : dayIncome.add(amount);
                    editor
                            .putLong("review_day_income_val", dayIncome.unscaledValue().longValue())
                            .putInt("review_day_income_scale", dayIncome.scale());
                } else {
                    dayExpense = negative ? dayExpense.subtract(amount) : dayExpense.add(amount);
                    editor
                            .putLong("review_day_expense_val", dayExpense.unscaledValue().longValue())
                            .putInt("review_day_expense_scale", dayExpense.scale());
                }
            }
            //Week
            if (transaction.Date.after(reviewHelper.getWeekStart()) && transaction.Date.before(reviewHelper.getWeekEnd())) {
                if (positiveAmount) {
                    weekIncome = negative ? weekIncome.subtract(amount) : weekIncome.add(amount);
                    editor
                            .putLong("review_week_income_val", weekIncome.unscaledValue().longValue())
                            .putInt("review_week_income_scale", weekIncome.scale());
                } else {
                    weekExpense = negative ? weekExpense.subtract(amount) : weekExpense.add(amount);
                    editor
                            .putLong("review_week_expense_val", weekExpense.unscaledValue().longValue())
                            .putInt("review_week_expense_scale", weekExpense.scale());
                }
            }
            //Month
            if (transaction.Date.after(reviewHelper.getMonthStart()) && transaction.Date.before(reviewHelper.getMonthEnd())) {
                if (positiveAmount) {
                    monthIncome = negative ? monthIncome.subtract(amount) : monthIncome.add(amount);
                    editor
                            .putLong("review_month_income_val", monthIncome.unscaledValue().longValue())
                            .putInt("review_month_income_scale", monthIncome.scale());
                } else {
                    monthExpense = negative ? monthExpense.subtract(amount) : monthExpense.add(amount);
                    editor
                            .putLong("review_month_expense_val", monthExpense.unscaledValue().longValue())
                            .putInt("review_month_expense_scale", monthExpense.scale());
                }
            }
        }
        //Total balance
        BigDecimal totalBalance = BigDecimal.valueOf(preferences.getLong("review_total_balance_val", 0), preferences.getInt("review_total_balance_scale", 0));
        totalBalance = negative ? totalBalance.subtract(amount) : totalBalance.add(amount);
        editor
                .putLong("review_total_balance_val", totalBalance.unscaledValue().longValue())
                .putInt("review_total_balance_scale", totalBalance.scale());
        editor.apply();
    }

    private void processTransactionForBudgets(TransactionNotification notification, boolean negative) {
        if (notification.Transaction.Amount.compareTo(BigDecimal.ZERO) == 0 ||
                !notification.Transaction.Account.isConsiderBalance() ||
                (notification.Transaction.Category == null && (notification.Transaction.Splits == null || notification.Transaction.Splits.isEmpty()))) {
            return;
        }

        List<Budget> budgets = mDatabase.getBudgetDao().getAll();
        for (Budget budget : budgets) {
            BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(budget.getType());
            if (notification.Transaction.Date.compareTo(budgetTypeHelper.getDateStart()) >= 0 &&
                    notification.Transaction.Date.compareTo(budgetTypeHelper.getDateEnd()) < 0) {
                List<Category> categories = mDatabase.getBudgetDao().getCategories(budget.getId());
                List<Account> accounts = mDatabase.getBudgetDao().getAccounts(budget.getId());
                List<Project> projects = mDatabase.getBudgetDao().getProjects(budget.getId());
                List<Receiver> receivers = mDatabase.getBudgetDao().getReceivers(budget.getId());

                doProcessTransactionForBudgets(budget, notification.Transaction, categories, accounts,
                        projects, receivers, negative);
                if (notification.OtherTransaction != null) {
                    doProcessTransactionForBudgets(budget, notification.OtherTransaction, categories, accounts,
                            projects, receivers, negative);
                }
            }
        }
    }

    private void doProcessTransactionForBudgets(Budget budget,
                                                TransactionNotificationModel transaction,
                                                List<Category> categories, List<Account> accounts,
                                                List<Project> projects, List<Receiver> receivers,
                                                boolean negative) {
        if (!accounts.isEmpty() && !accounts.contains(transaction.Account)) {
            return;
        }

        if (transaction.Category == null || !categories.contains(transaction.Category)) {
            return;
        }

        if (!projects.isEmpty() && !projects.contains(transaction.Project) ) {
            return;
        }

        if (!receivers.isEmpty() && !receivers.contains(transaction.Receiver)){
            return;
        }

        BigDecimal balance = budget.getBalance();
        BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(budget.getType(), budget.getStartDate(), budget.getEndDate());
        if (balance == null ||
                budget.getLastUpdate() == null ||
                budgetTypeHelper.getDateStart().compareTo(budget.getLastUpdate()) > 0 ||
                budgetTypeHelper.getDateEnd().compareTo(budget.getLastUpdate()) <= 0)
        {
            balance = BudgetBalanceHelper.getBudgetBalance(budget.getId(), mDatabase);
            balance = negative ?
                    balance.add(transaction.Amount) :
                    balance.subtract(transaction.Amount);
        }
        Currency currency = mDatabase.getCurrencyDao().get(transaction.Account.getCurrencyId());
        Cursor cursor = mDatabase.query(SQLQueryHelper.getCurrencyRateStatementForCurrency("?", "'now'"), new Object[] { currency.getId() });
        BigDecimal rate = BigDecimal.ONE;
        if (cursor != null && cursor.moveToNext()) {
            rate = BigDecimal.valueOf(cursor.getDouble(0));
        }
        if (transaction.Splits == null || transaction.Splits.isEmpty()) {
            balance = negative ? balance.subtract(transaction.Amount.multiply(rate)) : balance.add(transaction.Amount.multiply(rate));
        } else {
            for (SplitNotificationModel split : transaction.Splits) {
                if (split.Category == null || !categories.contains(split.Category)) {
                    continue;
                }
                if (!projects.isEmpty() && !projects.contains(split.Project)){
                    continue;
                }
                balance = negative ? balance.subtract(split.Amount.multiply(rate)) : balance.add(split.Amount.multiply(rate));
            }
        }
        if (budget.getBalance() == null || budget.getBalance().compareTo(balance) != 0) {
            budget.setBalance(balance);
            budget.setLastUpdate(Calendar.getInstance(Locale.getDefault()).getTime());
            mDatabase.getBudgetDao().update(budget);
        }
    }

}
