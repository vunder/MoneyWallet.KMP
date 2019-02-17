package ru.alexeystarchikov.moneywallet.helpers;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import ru.alexeystarchikov.moneywallet.Services.TransactionsSynchronizationService;
import ru.alexeystarchikov.moneywallet.Services.TransactionsWatcherService;

public class ServicesHelper {
    public static void startServices(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            activity.startService(new Intent(activity, TransactionsSynchronizationService.class));
        } else {
            activity.startForegroundService(new Intent(activity, TransactionsSynchronizationService.class));
        }
    }

    public static void stopServices(Context context) {
        context.stopService(new Intent(context, TransactionsSynchronizationService.class));
    }
}
