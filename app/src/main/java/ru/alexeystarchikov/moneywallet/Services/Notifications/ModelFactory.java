package ru.alexeystarchikov.moneywallet.Services.Notifications;

import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.SplitNotificationModel;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationModel;

public class ModelFactory {

    public static TransactionNotification toNotification(MoneyWalletDatabase db, Transaction transaction) {
        if (transaction == null)
            return null;

        TransactionNotification notification = new TransactionNotification();
        if (db != null) {
            notification.Transaction = toNotificationModel(transaction, db);
            if (transaction.getOtherTransactionId() != null) {
                notification.OtherTransaction = toNotificationModel(
                        db.getTransactionDao().get(transaction.getOtherTransactionId()),
                        db
                );
            }
        }
        return notification;
    }

    private static TransactionNotificationModel toNotificationModel(Transaction transaction, MoneyWalletDatabase db) {
        if (transaction == null) {
            return null;
        }

        TransactionNotificationModel model = new TransactionNotificationModel();
        model.Id = transaction.getId();
        if (transaction.getReceiverId() != null) {
            model.Receiver = db.getReceiverDao().get(transaction.getReceiverId());
        }
        model.Date = transaction.getDate();
        model.Account = db.getAccountDao().get(transaction.getAccountId());
        model.Amount = transaction.getAmount();
        if (transaction.getCategoryId() != null) {
            model.Category = db.getCategoryDao().get(transaction.getCategoryId());
        }
        if (transaction.getProjectId() != null) {
            model.Project = db.getProjectDao().get(transaction.getProjectId());
        }
        model.Confirmed = transaction.isConfirmed();
        model.Number = transaction.getNumber();
        model.Memo = transaction.getMemo();
        model.Contact = transaction.getContact();
        model.Location = db.getTransactionDao().getLocation(transaction.getId());
        List<Split> splits = db.getTransactionDao().getSplits(transaction.getId());
        if (splits != null && !splits.isEmpty()) {
            model.Splits = new ArrayList<>();
            for (Split split : splits) {
                model.Splits.add(toNotificationModel(split, db));
            }
        }
//        model.Images = db.getTransactionDao().getImages(transaction.getId());
        model.Tags = db.getTagDao().getTags(transaction.getId());
        if (model.Tags.isEmpty())
            model.Tags = null;

        return model;
    }

    private static SplitNotificationModel toNotificationModel(Split split, MoneyWalletDatabase db) {
        SplitNotificationModel model = new SplitNotificationModel();
        model.Id = split.getId();
        model.Amount = split.getAmount();
        if (split.getCategoryId() != null) {
            model.Category = db.getCategoryDao().get(split.getCategoryId());
        }
        if (split.getProjectId() != null) {
            model.Project = db.getProjectDao().get(split.getProjectId());
        }
        model.Memo = split.getMemo();

        return model;
    }

}
