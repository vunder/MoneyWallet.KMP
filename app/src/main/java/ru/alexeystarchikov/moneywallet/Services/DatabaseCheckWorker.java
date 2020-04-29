package ru.alexeystarchikov.moneywallet.Services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.Calendar;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;

public class DatabaseCheckWorker extends Worker {
    private static final String CHANNEL_ID = "splits_sum_check_channel";
    private static final String LAST_EXECUTED_TIME = "last_executed_time";

    public DatabaseCheckWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        AppLanguageHelper.changeLanguage(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        //Creating notification
        createNotificationChannel();
        MoneyWalletDatabase database = MoneyWalletDatabase.createInstance(getApplicationContext());
        checkSplitsSum(database);

        return Result.success(getResultData());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String name = getString(R.string.notifications_database_check_channel_name);
            String descriptionText = getString(R.string.notifications_database_check_channel_description);
            int importance = NotificationManager.IMPORTANCE_HIGH;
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

    private void checkSplitsSum(MoneyWalletDatabase database) {
        Notification.Builder builder = (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? new Notification.Builder(getApplicationContext(), CHANNEL_ID)
                        : new Notification.Builder(getApplicationContext())
        )
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_database_check_splits_title))
                .setAutoCancel(true);
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());

        Cursor cursor = database.query(new SimpleSQLiteQuery("SELECT (SELECT total(Amount) FROM Split WHERE Split.ParentTransactionTransactionID=`Transaction`.TransactionID) as SplitSum, * FROM `Transaction`\n" +
                "WHERE SplitSum != 0 AND abs(SplitSum - `Transaction`.Amount) > 1e-6\n"));
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndex("TransactionID"));

            Intent resultIntent = TransactionActivity.newIntent(getApplicationContext(), id);
            TaskStackBuilder stackBuilder = TaskStackBuilder.create(getApplicationContext());
            stackBuilder.addNextIntentWithParentStack(resultIntent);
            PendingIntent resultPendingIntent =
                    stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT);

            builder
                    .setContentText(getString(R.string.notifications_database_check_splits_message))
                    .setSubText(getApplicationContext().getString(
                            R.string.notifications_database_check_splits_message_details,
                            cursor.getFloat(cursor.getColumnIndex("SplitSum")),
                            cursor.getFloat(cursor.getColumnIndex("Amount")))
                    )
            .setContentIntent(resultPendingIntent);
            notificationManager.notify(id, builder.build());
        }
    }

    private Data getResultData() {
        return new Data.Builder()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).getTimeInMillis())
                .build();
    }
}
