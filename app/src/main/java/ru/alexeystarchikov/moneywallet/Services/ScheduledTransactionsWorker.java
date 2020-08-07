package ru.alexeystarchikov.moneywallet.Services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.MainActivity;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.ScheduledTransactionHelper;

public class ScheduledTransactionsWorker extends Worker {
    public static final String JOB_UNIQUE_NAME = "ScheduledTransactions";
    private static final String CHANNEL_ID = "schedule_execution_channel";
    private static final String LAST_EXECUTED_TIME = "last_executed_time";
    private static final String IS_PROGRESS = "is_progress";
    private static final String IS_SUCCESS = "is_success";

    public ScheduledTransactionsWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        AppLanguageHelper.changeLanguage(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        notifyStatus(true);
        try {
            setProgressAsync(getResultData()).get();
        } catch (ExecutionException | InterruptedException e) {
            CrashesHelper.logError(e, "ScheduledTransactionsWorker.doWork.setProgressAsync.get");
        }
        createNotificationChannel();
        MoneyWalletDatabase database = MoneyWalletDatabase.Companion.createInstance(getApplicationContext());
        processAutoExecution(database);
        processScheduleNotifications(database);
        database.close();
        notifyStatus(false);
        return Result.success(getResultData());
    }

    private void processAutoExecution(MoneyWalletDatabase database) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        DateTimeHelper.resetTime(calendar);
        calendar.add(Calendar.DATE, 1); // Shifting to one day ahead to get rid of time o day comparison
        Date tomorrow = calendar.getTime();
        boolean executed = false;
        List<ScheduledTransaction> schedules = database.getScheduledTransactionDao().getSchedule();
        for (ScheduledTransaction scheduledTransaction : schedules) {
            if (tomorrow.before(scheduledTransaction.getNextPayDate()) || !scheduledTransaction.isExecuteAutomatically())
                continue;

            executed = true;
            int id = ScheduledTransactionHelper.executeScheduledTransaction(getApplicationContext(), database, scheduledTransaction);
            if (OneDriveClientWrapper.isSyncEnabled(getApplicationContext())) {
                TransactionModel newTransaction = TransactionModel.Companion.toTransactionModel(ModelFactory.toNotification(database, database.getTransactionDao().get(id)));
                TransactionsSynchronizationService.Companion.saveToCache(getApplicationContext(), null, newTransaction);
            }
            notifyAutoExecutedTransaction(id, database);
        }
        if (executed) {
            PreferencesHelper.resetReview(getApplicationContext());
        }
    }

    private void notifyAutoExecutedTransaction(int id, MoneyWalletDatabase database) {
        Transaction transaction = database.getTransactionDao().get(id);
        Currency currency = database.getCurrencyDao().getForAccount(transaction.getAccountId());

        Intent activityIntent = TransactionActivity.newIntent(getApplicationContext(), id);
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        PendingIntent contentIntent =
                PendingIntent.getActivity(getApplicationContext(), id, activityIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder builder = (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? new Notification.Builder(getApplicationContext(), CHANNEL_ID)
                        : new Notification.Builder(getApplicationContext())
        )
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_schedule_execution_title))
                .setAutoCancel(true)
                .setContentText(getApplicationContext().getString(R.string.notifications_schedule_execution_message, currency.amountToText(transaction.getAmount())))
                .setContentIntent(contentIntent);
        NotificationManagerCompat.from(getApplicationContext()).notify(id, builder.build());
    }

    private void processScheduleNotifications(MoneyWalletDatabase database) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        DateTimeHelper.resetTime(calendar);
        Date today = calendar.getTime();
        calendar.add(Calendar.DATE, 1); // Shifting to one day ahead to get rid of time o day comparison
        Date tomorrow = calendar.getTime();

        calendar.add(Calendar.DATE, -2); // Shifting two days to get "yesterday"
        Date yesterday = calendar.getTime();

        List<ScheduledTransaction> schedules = database.getScheduledTransactionDao().getSchedule();
        int expiredCount = 0;
        int executeCount = 0;
        List<String> messages = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", Locale.getDefault());
        for (ScheduledTransaction scheduledTransaction : schedules) {
            if (tomorrow.before(scheduledTransaction.getNextPayDate()))
                continue;

            if (today.before(scheduledTransaction.getNextPayDate())) {
                // Today's transaction
                ++executeCount;
            } else {
                // Expired transaction
                ++expiredCount;
            }
            Currency currency = database.getCurrencyDao().getForAccount(scheduledTransaction.getAccountId());
            messages.add(
                    String.format(
                            "%s %s",
                            yesterday.before(scheduledTransaction.getNextPayDate()) && today.after(scheduledTransaction.getNextPayDate())
                                    ? getString(R.string.notifications_schedule_reminder_yesterday)
                                    : sdf.format(scheduledTransaction.getNextPayDate()),
                            currency.amountToText(scheduledTransaction.getAmount())
                    )
            );
        }
        if (!messages.isEmpty()) {
            List<String> info = new ArrayList<>();
            if (expiredCount > 0) {
                info.add(getApplicationContext().getString(R.string.notifications_schedule_reminder_expired_count, expiredCount));
            }
            if (executeCount > 0) {
                info.add(getApplicationContext().getString(R.string.notifications_schedule_reminder_today_count, executeCount));
            }
            // Create an Intent for the activity you want to start
            Intent resultIntent = new Intent(getApplicationContext(), MainActivity.class);
            resultIntent.putExtra(MainActivity.SELECTED_TAB_ID, 2);
            // Create the TaskStackBuilder and add the intent, which inflates the back stack
            TaskStackBuilder stackBuilder = TaskStackBuilder.create(getApplicationContext());
            stackBuilder.addNextIntentWithParentStack(resultIntent);
            // Get the PendingIntent containing the entire back stack
            PendingIntent resultPendingIntent =
                    stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT);

            Notification.Builder builder = (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                            ? new Notification.Builder(getApplicationContext(), CHANNEL_ID)
                            : new Notification.Builder(getApplicationContext())
            )
                    .setSmallIcon(R.drawable.ic_stat_tile)
                    .setContentTitle(getString(R.string.notifications_schedule_reminder_title))
                    .setAutoCancel(true)
                    .setContentText(TextUtils.join(", ", messages))
                    .setSubText(TextUtils.join(", ", info))
                    .setContentIntent(resultPendingIntent);
            NotificationManagerCompat.from(getApplicationContext()).notify(0, builder.build());
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String name = getString(R.string.notifications_schedule_execution_channel_name);
            String descriptionText = getString(R.string.notifications_schedule_execution_channel_description);
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setShowBadge(false);
            channel.setDescription(descriptionText);
            // Register the channel with the system
            NotificationManager notificationManager =
                    (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null)
                notificationManager.createNotificationChannel(channel);
        }
    }

    private String getString(int stringId) {
        return getApplicationContext().getString(stringId);
    }

    private Data getResultData() {
        return new Data.Builder()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).getTimeInMillis())
                .build();
    }

    private void notifyStatus(boolean progress) {
        SharedPreferences preferences = getApplicationContext().getSharedPreferences(this.getClass().getSimpleName(), Context.MODE_PRIVATE);
        preferences.edit()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).getTimeInMillis())
                .putBoolean(IS_PROGRESS, progress)
                .putBoolean(IS_SUCCESS, true)
                .apply();
    }
}
