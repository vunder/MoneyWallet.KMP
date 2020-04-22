package ru.alexeystarchikov.moneywallet.Services;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.ScheduledTransactionListFragment;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class ScheduleExecutionWorker extends Worker {
    public ScheduleExecutionWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        AppLanguageHelper.changeLanguage(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        MoneyWalletDatabase database = MoneyWalletDatabase.createInstance(getApplicationContext());
        processAutoExecution(database);
//        processScheduleNotifications(database);
        return Result.success();
    }

    private void processAutoExecution(MoneyWalletDatabase database) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        DateTimeHelper.resetTime(calendar);
        calendar.add(Calendar.DATE, 1); // Shifting to one day ahead to get rid of time o day comparison
        boolean executed = false;
        List<ScheduledTransaction> schedules = database.getScheduledTransactionDao().getSchedule();
        for (ScheduledTransaction scheduledTransaction : schedules) {
            if (!scheduledTransaction.isExecuteAutomatically() || calendar.getTime().before(scheduledTransaction.getNextPayDate()))
                continue;
            executed = true;
            int id = ScheduledTransactionListFragment.executeScheduledTransaction(getApplicationContext(), database, scheduledTransaction, false);
            if (OneDriveClientWrapper.isSyncEnabled(getApplicationContext())) {
                TransactionModel newTransaction = TransactionModel.toTransactionModel(ModelFactory.toNotification(database, database.getTransactionDao().get(id)));
                TransactionsSynchronizationService.saveToCache(getApplicationContext(), null, newTransaction);
            }
        }
        if (executed) {
            PreferencesHelper.resetReview(getApplicationContext());
        }
    }
}
