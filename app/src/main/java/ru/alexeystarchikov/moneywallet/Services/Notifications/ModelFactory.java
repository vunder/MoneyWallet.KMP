package ru.alexeystarchikov.moneywallet.Services.Notifications;

import android.content.Context;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;

public class ModelFactory {

    public static TransactionNotification toNotification(Context context, Transaction transaction) {
        TransactionNotification notification = new TransactionNotification();
        if (context != null) {
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(context.getApplicationContext());
            notification.Transaction = db.getTransactionDao().get(transaction.getId());
            notification.Location = db.getTransactionDao().getLocation(transaction.getId());
            notification.Images = db.getTransactionDao().getImages(transaction.getId());
            if (transaction.getOtherTransactionId() != null) {
                notification.OtherTransaction = db.getTransactionDao().get(transaction.getOtherTransactionId());
                notification.OtherLocation = db.getTransactionDao().getLocation(transaction.getOtherTransactionId());
            } else {
                notification.Splits = db.getTransactionDao().getSplits(transaction.getId());
            }
        }
        return notification;
    }

}
