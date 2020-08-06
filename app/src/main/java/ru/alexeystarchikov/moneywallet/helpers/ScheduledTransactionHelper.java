package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;

import java.util.Date;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.HistoryScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.eventbus.EventBus;
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.models.ScheduleType;
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.HistoryScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.Services.TransactionFactory;

public class ScheduledTransactionHelper {
    public static int executeScheduledTransaction(Context context, MoneyWalletDatabase database, ScheduledTransaction transaction) {
        return executeScheduledTransaction(context, database, transaction, false, null);
    }

    public static int executeScheduledTransaction(Context context, MoneyWalletDatabase database, ScheduledTransaction transaction, boolean sync, EventBus eventBus) {
        //Executing item
        List<ScheduledSplit> scheduledSplits = database.getScheduledTransactionDao().getSplits(transaction.getId());
        ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null
                ? database.getScheduledTransactionDao().get(transaction.getOtherTransactionId())
                : null;
        int id = doExecuteScheduledTransaction(context, database, transaction, otherTransaction, sync, eventBus);
        //Updating history
        updateScheduledHistory(database, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Execute);
        if (ScheduledTransactionFactory.isNothingToExecute(transaction)) {
            updateScheduledHistory(database, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
        }
        return id;
    }

    public static void updateScheduledHistory(MoneyWalletDatabase database,
                                              ScheduledTransaction model,
                                              ScheduledTransaction otherModel,
                                              List<ScheduledSplit> scheduledSplits,
                                              ScheduleEditHistory editMode) {
        HistoryScheduledTransactionDao dao = database.getHistoryScheduledTransactionDao();
        HistoryScheduledTransaction historyScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(model, editMode);
        if (historyScheduledTransaction != null) {
            historyScheduledTransaction.setId((int) dao.add(historyScheduledTransaction));
            if (otherModel != null) {
                HistoryScheduledTransaction otherHistoryScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(otherModel, editMode);
                if (otherHistoryScheduledTransaction != null) {
                    otherHistoryScheduledTransaction.setType(ScheduleType.None);
                    otherHistoryScheduledTransaction.setOtherId(historyScheduledTransaction.getId());
                    otherHistoryScheduledTransaction.setId((int) dao.add(otherHistoryScheduledTransaction));
                    historyScheduledTransaction.setOtherId(otherHistoryScheduledTransaction.getId());
                    dao.update(historyScheduledTransaction);
                }
            } else {
                for (ScheduledSplit scheduledSplit : scheduledSplits) {
                    HistoryScheduledSplit historyScheduledSplit = HistoryScheduledTransactionFactory.fromScheduledSplit(scheduledSplit);
                    historyScheduledSplit.setParentId(historyScheduledTransaction.getId());
                    dao.add(historyScheduledSplit);
                }
            }
        }
    }

    public static void skipScheduledTransaction(MoneyWalletDatabase database, ScheduledTransaction model, ScheduledTransaction otherModel) {
        model.setPayedCount(model.getPayedCount() + 1);
        if (otherModel != null) {
            otherModel.setPayedCount(model.getPayedCount());
        }
        if (ScheduledTransactionFactory.isNothingToExecute(model)) {
            //Nothing to execute more - delete schedule
            deleteScheduledTransaction(database, model, otherModel);
        } else {
            //Setting new execution date
            HistoryScheduledTransaction historyItem = database.getHistoryScheduledTransactionDao()
                    .getLastHistory(model.getId());
            Date nextPayDate;
            if (historyItem != null) {
                nextPayDate = ScheduledTransactionFactory.getNextPayDate(model, historyItem.getNextPayDate());
            } else {
                nextPayDate = ScheduledTransactionFactory.getNextPayDate(model);
            }
            model.setNextPayDate(nextPayDate);
            database.getScheduledTransactionDao().update(model);
            if (otherModel != null) {
                otherModel.setNextPayDate(model.getNextPayDate());
                database.getScheduledTransactionDao().update(otherModel);
            }
        }
    }

    public static void deleteScheduledTransaction(MoneyWalletDatabase database, ScheduledTransaction model, ScheduledTransaction otherModel) {
        ScheduledTransactionDao dao = database.getScheduledTransactionDao();
        dao.removeSplits(model.getId());
        if (otherModel != null) {
            dao.remove(otherModel);
        }
        dao.remove(model);
    }

    private static int doExecuteScheduledTransaction(Context context, MoneyWalletDatabase database,
                                                     ScheduledTransaction model,
                                                     ScheduledTransaction otherModel,
                                                     boolean sync,
                                                     EventBus eventBus) {
        //Adding new transaction
        Account account = database.getAccountDao().get(model.getAccountId());
        if (account.getBalance() == null) {
            account.setBalance(database.getAccountDao().getBalance(account.getId()));
            database.getAccountDao().update(account);
        }
        Account otherAccount = otherModel != null
                ? database.getAccountDao().get(otherModel.getAccountId())
                : null;
        if (otherAccount != null && otherAccount.getBalance() == null) {
            otherAccount.setBalance(database.getAccountDao().getBalance(otherAccount.getId()));
            database.getAccountDao().update(otherAccount);
        }
        account.setBalance(account.getBalance().add(model.getAmount()));
        database.getAccountDao().update(account);
        if (otherAccount != null) {
            otherAccount.setBalance(otherAccount.getBalance().add(model.getAmount().negate()));
            database.getAccountDao().update(otherAccount);
        }

        Transaction transaction = TransactionFactory.fromScheduledTransaction(model, database, context);
        transaction.setId((int) database.getTransactionDao().add(transaction));

        if (otherModel != null) {
            Transaction otherTransaction = TransactionFactory.fromScheduledTransaction(otherModel, database, context);
            otherTransaction.setOtherTransactionId(transaction.getId());
            otherTransaction.setId((int) database.getTransactionDao().add(otherTransaction));
            transaction.setOtherTransactionId(otherTransaction.getId());
            database.getTransactionDao().update(transaction);
        }

        if (sync) {
            TransactionNotification transactionNotification = ModelFactory.toNotification(database, transaction);
            eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(null, transactionNotification));
        }

        //Skipping schedule
        skipScheduledTransaction(database, model, otherModel);

        return transaction.getId();
    }
}
