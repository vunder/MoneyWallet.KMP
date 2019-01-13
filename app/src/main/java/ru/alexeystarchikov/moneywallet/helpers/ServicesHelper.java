package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;
import android.content.Intent;
import android.os.Build;

import ru.alexeystarchikov.moneywallet.Services.TransactionsSynchronizationService;
import ru.alexeystarchikov.moneywallet.Services.TransactionsWatcherService;

public class ServicesHelper {
    public static void startServices(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            context.startService(new Intent(context, TransactionsWatcherService.class));
            context.startService(new Intent(context, TransactionsSynchronizationService.class));
        } else {
            context.startForegroundService(new Intent(context, TransactionsWatcherService.class));
            context.startForegroundService(new Intent(context, TransactionsSynchronizationService.class));
        }
    }

    public static void stopServices(Context context) {
        context.stopService(new Intent(context, TransactionsWatcherService.class));
        context.stopService(new Intent(context, TransactionsSynchronizationService.class));
    }
}
