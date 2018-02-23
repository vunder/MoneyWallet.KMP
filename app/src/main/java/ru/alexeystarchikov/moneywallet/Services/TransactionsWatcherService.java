package ru.alexeystarchikov.moneywallet.Services;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.support.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import javax.inject.Inject;

import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.Notifications.NotificationService;

public class TransactionsWatcherService extends Service {

    @Inject
    NotificationService mNotificationService;
    private Disposable mNotificationsSubscriber;

    @Override
    public void onCreate() {
        super.onCreate();

        ((App) getApplication()).getAppComponent().inject(this);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        mNotificationsSubscriber = mNotificationService.queue()
                .subscribeOn(Schedulers.io())
                .subscribe(pair -> {
                    if (pair.first != null) {
                        processTransactionForReview(pair.first.Transaction, true);
                    }
                    if (pair.second != null) {
                        processTransactionForReview(pair.second.Transaction, false);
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

    private void processTransactionForReview(Transaction transaction, boolean negative) {
        if (transaction.getAmount().compareTo(BigDecimal.ZERO) == 0) {
            return;
        }

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
        BigDecimal dayIncome = BigDecimal.valueOf(preferences.getLong("review_day_income_val", 0), preferences.getInt("review_day_income_scale", 0));
        BigDecimal dayExpense = BigDecimal.valueOf(preferences.getLong("review_day_expense_val", 0), preferences.getInt("review_day_expense_scale", 0));
        BigDecimal weekIncome = BigDecimal.valueOf(preferences.getLong("review_week_income_val", 0), preferences.getInt("review_week_income_scale", 0));
        BigDecimal weekExpense = BigDecimal.valueOf(preferences.getLong("review_week_expense_val", 0), preferences.getInt("review_week_expense_scale", 0));
        BigDecimal monthIncome = BigDecimal.valueOf(preferences.getLong("review_month_income_val", 0), preferences.getInt("review_month_income_scale", 0));
        BigDecimal monthExpense = BigDecimal.valueOf(preferences.getLong("review_month_expense_val", 0), preferences.getInt("review_month_expense_scale", 0));
        BigDecimal totalBalance = BigDecimal.valueOf(preferences.getLong("review_total_balance_val", 0), preferences.getInt("review_total_balance_scale", 0));

        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        Date dayStart = calendar.getTime();
        calendar.add(Calendar.DATE, 1);
        Date dayEnd = calendar.getTime();

        calendar = Calendar.getInstance(Locale.getDefault());
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        int dow = calendar.get(Calendar.DAY_OF_WEEK);
        int fdow = calendar.getFirstDayOfWeek();
        calendar.add(Calendar.DATE, -dow + fdow);
        Date weekStart = calendar.getTime();
        calendar.add(Calendar.DATE, 7);
        Date weekEnd = calendar.getTime();

        calendar = Calendar.getInstance(Locale.getDefault());
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        Date monthStart = calendar.getTime();
        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
        calendar.add(Calendar.DATE, 1);
        Date monthEnd = calendar.getTime();

        SharedPreferences.Editor editor = preferences.edit();
        //Day
        if (transaction.getDate().after(dayStart) && transaction.getDate().before(dayEnd)) {
            if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                dayIncome = negative ? dayIncome.subtract(transaction.getAmount()) : dayIncome.add(transaction.getAmount());
                editor
                        .putLong("review_day_income_val", dayIncome.unscaledValue().longValue())
                        .putInt("review_day_income_scale", dayIncome.scale());
            } else {
                dayExpense = negative ? dayExpense.subtract(transaction.getAmount()) : dayExpense.add(transaction.getAmount());
                editor
                        .putLong("review_day_expense_val", dayExpense.unscaledValue().longValue())
                        .putInt("review_day_expense_scale", dayExpense.scale());
            }
        }
        //Week
        if (transaction.getDate().after(weekStart) && transaction.getDate().before(weekEnd)) {
            if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                weekIncome = negative ? weekIncome.subtract(transaction.getAmount()) : weekIncome.add(transaction.getAmount());
                editor
                        .putLong("review_week_income_val", weekIncome.unscaledValue().longValue())
                        .putInt("review_week_income_scale", weekIncome.scale());
            } else {
                weekExpense = negative ? weekExpense.subtract(transaction.getAmount()) : weekExpense.add(transaction.getAmount());
                editor
                        .putLong("review_week_expense_val", weekExpense.unscaledValue().longValue())
                        .putInt("review_week_expense_scale", weekExpense.scale());
            }
        }
        //Month
        if (transaction.getDate().after(monthStart) && transaction.getDate().before(monthEnd)) {
            if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                monthIncome = negative ? monthIncome.subtract(transaction.getAmount()) : monthIncome.add(transaction.getAmount());
                editor
                        .putLong("review_month_income_val", monthIncome.unscaledValue().longValue())
                        .putInt("review_month_income_scale", monthIncome.scale());
            } else {
                monthExpense = negative ? monthExpense.subtract(transaction.getAmount()) : monthExpense.add(transaction.getAmount());
                editor
                        .putLong("review_month_expense_val", monthExpense.unscaledValue().longValue())
                        .putInt("review_month_expense_scale", monthExpense.scale());
            }
        }
        //Total balance
        totalBalance = negative ? totalBalance.subtract(transaction.getAmount()) : totalBalance.add(transaction.getAmount());
        editor
                .putLong("review_total_balance_val", totalBalance.unscaledValue().longValue())
                .putInt("review_total_balance_scale", totalBalance.scale());
        editor.apply();
    }

}
