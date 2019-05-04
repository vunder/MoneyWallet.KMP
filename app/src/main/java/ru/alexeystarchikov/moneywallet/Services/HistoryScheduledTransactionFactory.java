package ru.alexeystarchikov.moneywallet.Services;

import java.util.Calendar;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

public class HistoryScheduledTransactionFactory {

    public static HistoryScheduledTransaction fromScheduledTransaction(ScheduledTransaction scheduledTransaction,
                                                                       ScheduleEditHistory editMode) {
        if (scheduledTransaction == null) {
            return null;
        }

        HistoryScheduledTransaction item = new HistoryScheduledTransaction();

        item.setEditMode(editMode);
        item.setProcessingDate(Calendar.getInstance(Locale.getDefault()).getTime());
        item.setParentId(scheduledTransaction.getId());

        item.setReceiverId(scheduledTransaction.getReceiverId());
        item.setDate(scheduledTransaction.getDate());
        item.setAccountId(scheduledTransaction.getAccountId());
        item.setAmount(scheduledTransaction.getAmount());
        item.setCategoryId(scheduledTransaction.getCategoryId());
        item.setProjectId(scheduledTransaction.getProjectId());
        item.setConfirmed(scheduledTransaction.isConfirmed());
        item.setNumber(scheduledTransaction.getNumber());
        item.setMemo(scheduledTransaction.getMemo());
        item.setContact(scheduledTransaction.getContact());
        //item.setOtherId(scheduledTransaction.getOtherTransactionId());

        item.setType(scheduledTransaction.getType());
        item.setRepeatPeriod(scheduledTransaction.getRepeatPeriod());
        item.setRepeatCount(scheduledTransaction.getRepeatCount());
        item.setNextPayDate(scheduledTransaction.getNextPayDate());
        item.setPayedCount(scheduledTransaction.getPayedCount());
        item.setWorkingDaysOnly(scheduledTransaction.isBusinessDaysOnly());
        item.setExecuteAutomatically(scheduledTransaction.isExecuteAutomatically());
        item.setGenerateNumber(scheduledTransaction.isGenerateNumber());

        return item;
    }

    public static HistoryScheduledSplit fromScheduledSplit(ScheduledSplit scheduledSplit) {
        HistoryScheduledSplit item = new HistoryScheduledSplit();

        item.setAmount(scheduledSplit.getAmount());
        item.setCategoryId(scheduledSplit.getCategoryId());
        item.setProjectId(scheduledSplit.getProjectId());
        item.setMemo(scheduledSplit.getMemo());

        return item;
    }

}
