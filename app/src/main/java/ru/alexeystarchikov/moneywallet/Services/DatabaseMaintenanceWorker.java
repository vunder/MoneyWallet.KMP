package ru.alexeystarchikov.moneywallet.Services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;

public class DatabaseMaintenanceWorker extends Worker {
    public static final String JOB_UNIQUE_NAME = "DatabaseMaintenance";
    public static final String IS_MANUAL_LAUNCH = "IS_MANUAL_LAUNCH";
    private static final String CHANNEL_ID = "splits_sum_check_channel";
    private static final String LAST_EXECUTED_TIME = "last_executed_time";
    private static final String IS_PROGRESS = "is_progress";
    private static final String IS_SUCCESS = "is_success";

    public DatabaseMaintenanceWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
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
            CrashesHelper.logError(e, "DatabaseMaintenanceWorker.doWork.setProgressAsync.get");
        }
        //Creating notification
        createNotificationChannel();
        MoneyWalletDatabase database = MoneyWalletDatabase.Companion.createInstance(getApplicationContext());
        SupportSQLiteDatabase helper =database.getOpenHelper().getWritableDatabase();
        checkCategoriesFullName(helper);
        checkProjectsFullName(helper);
        boolean hasError = checkSplitsSum(helper) > 0;
        hasError = checkTransfers(database) > 0 || hasError;
        checkBudgetCategoriesDuplicates(helper);
        helper.execSQL("VACUUM;");
        database.close();

        notifyStatus(false);
        if (!hasError && getInputData().getBoolean(IS_MANUAL_LAUNCH, false)) {
            notifySuccessCheck();
        }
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

    private void checkCategoriesFullName(SupportSQLiteDatabase database) {
        String sql = "WITH RECURSIVE\n" +
                "category_tree(Id, Name, FullName_calculated, FullName, Level) AS (\n" +
                "SELECT Category.CategoryID, Category.Name, Category.Name, Category.Name, 0 from Category WHERE ParentCategoryCategoryID is null\n" +
                "    UNION ALL\n" +
                "    SELECT Category.CategoryID, Category.Name, category_tree.FullName_calculated || \":\" || Category.Name, Category.FullName, category_tree.level+1\n" +
                "      FROM Category JOIN category_tree ON Category.ParentCategoryCategoryID=category_tree.id WHERE LEVEL<99\n" +
                ")\n" +
                "select Id, FullName_calculated from category_tree where FullName_calculated!=FullName";
        Cursor cursor = database.query(sql);
        while (cursor.moveToNext()) {
            database.execSQL("UPDATE Category SET FullName=? WHERE ProjectID=?", new Object[]{cursor.getString(1), cursor.getInt(0)});
        }
        cursor.close();
    }

    private void checkProjectsFullName(SupportSQLiteDatabase database) {
        String sql = "WITH RECURSIVE\n" +
                "project_tree(Id, Name, FullName_calculated, FullName, Level) AS (\n" +
                "SELECT Project.ProjectID, Project.Name, Project.Name, Project.Name, 0 from Project WHERE ParentProjectProjectID is null\n" +
                "    UNION ALL\n" +
                "    SELECT Project.ProjectID, Project.Name, project_tree.FullName_calculated || \":\" || Project.Name, Project.FullName, project_tree.level+1\n" +
                "      FROM Project JOIN project_tree ON Project.ParentProjectProjectID=project_tree.id WHERE LEVEL<99\n" +
                ")\n" +
                "select Id, FullName_calculated from project_tree where FullName_calculated!=FullName";
        Cursor cursor = database.query(sql);
        while (cursor.moveToNext()) {
            database.execSQL("UPDATE Project SET FullName=? WHERE ProjectID=?", new Object[]{cursor.getString(1), cursor.getInt(0)});
        }
        cursor.close();
    }

    private int checkSplitsSum(SupportSQLiteDatabase database) {
        int errorCount = 0;
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());

        Cursor cursor = database.query("SELECT (SELECT total(Amount) FROM Split WHERE Split.ParentTransactionTransactionID=`Transaction`.TransactionID) as SplitSum, * FROM `Transaction` WHERE SplitSum != 0 AND abs(SplitSum - `Transaction`.Amount) > 1e-6");
        while (cursor.moveToNext()) {
            int id = cursor.getInt(cursor.getColumnIndex("TransactionID"));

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
                    .setContentTitle(getString(R.string.notifications_database_check_splits_title))
                    .setAutoCancel(true)
                    .setStyle(new Notification.BigTextStyle()
                            .setSummaryText(getString(R.string.notifications_database_check_splits_message))
                            .bigText(getApplicationContext().getString(
                                    R.string.notifications_database_check_splits_message_details,
                                    cursor.getFloat(cursor.getColumnIndex("SplitSum")),
                                    cursor.getFloat(cursor.getColumnIndex("Amount")))
                            )
                    )
                    .setContentIntent(contentIntent);
            notificationManager.notify(id, builder.build());
            ++errorCount;
        }
        return errorCount;
    }

    private int checkTransfers(MoneyWalletDatabase database) {
        int errorCount = 0;
        SupportSQLiteDatabase db = database.getOpenHelper().getReadableDatabase();
        try (Cursor cursor = db.query("SELECT * FROM `Transaction` WHERE OtherTransactionTransactionID IS NOT NULL")) {
            int idColumn;
            int otherIdColumn;
            if (cursor.moveToNext()) {
                idColumn = cursor.getColumnIndex("TransactionID");
                otherIdColumn = cursor.getColumnIndex("OtherTransactionTransactionID");
                do {
                    int otherId = cursor.getInt(otherIdColumn);
                    if (!transactionExists(otherId, db)) {
                        Transaction transaction = database.getTransactionDao().get(cursor.getInt(idColumn));
                        notifyWrongTransfer(transaction, database.getCurrencyDao().getForAccount(transaction.getAccountId()));
                        ++errorCount;
                    }
                } while (cursor.moveToNext());
            }
        }
        return errorCount;
    }

    private boolean transactionExists(int id, SupportSQLiteDatabase database) {
        try (Cursor cursor = database.query("SELECT * FROM `Transaction` WHERE TransactionID=?", new Object[]{id})) {
            return cursor.moveToNext();
        }
    }

    private void notifyWrongTransfer(Transaction transaction, Currency currency) {
        Intent activityIntent = TransactionActivity.newIntent(getApplicationContext(), transaction.getId());
        // Using different requestCode to avoid the same intent for all notifications
        // Other way - set different action for activityIntent
        // https://medium.com/@krossovochkin/android-notifications-overview-and-pitfalls-517d1118ec83
        PendingIntent contentIntent =
                PendingIntent.getActivity(getApplicationContext(), transaction.getId(), activityIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder builder = (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? new Notification.Builder(getApplicationContext(), CHANNEL_ID)
                        : new Notification.Builder(getApplicationContext())
        )
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_database_check_transfer_title))
                .setAutoCancel(true)
                .setStyle(new Notification.BigTextStyle()
                        .setSummaryText(getString(R.string.notifications_database_check_transfer_message))
                        .bigText(getApplicationContext().getString(
                                R.string.notifications_database_check_transfer_message_details,
                                new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(transaction.getDate()),
                                currency.amountToText(transaction.getAmount())
                                )
                        )
                )
                .setContentIntent(contentIntent);
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
        notificationManager.notify(transaction.getId(), builder.build());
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

    private void checkBudgetCategoriesDuplicates(SupportSQLiteDatabase database) {
        try (Cursor cursor = database.query("SELECT min(BudgetCategoryID) as ID, CategoryCategoryID, ParentBudgetBudgetID, COUNT(*) as cnt FROM BudgetCategory GROUP BY ParentBudgetBudgetID, CategoryCategoryID HAVING cnt > 1")) {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(cursor.getColumnIndex("ID"));
                int categoryId = cursor.getInt(cursor.getColumnIndex("CategoryCategoryID"));
                int budgetId = cursor.getInt(cursor.getColumnIndex("ParentBudgetBudgetID"));
                database.execSQL("DELETE FROM BudgetCategory WHERE BudgetCategoryID<>? AND CategoryCategoryID=? AND ParentBudgetBudgetID=?", new Object[]{id, categoryId, budgetId});
            }
        }
    }

    private void notifySuccessCheck() {
        Notification.Builder builder = (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? new Notification.Builder(getApplicationContext(), CHANNEL_ID)
                        : new Notification.Builder(getApplicationContext())
        )
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_database_check_channel_name))
                .setContentText(getString(R.string.notifications_database_check_no_error))
                .setAutoCancel(true);
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
        notificationManager.notify(0, builder.build());
    }
}
