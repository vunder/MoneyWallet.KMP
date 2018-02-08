package ru.alexeystarchikov.moneywallet.Services;

import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;

import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

public class HistoryScheduledTransactionFactoryUnitTest {

    @Test
    public void fromScheduledTransaction() {
        ScheduledTransaction scheduledTransaction = new ScheduledTransaction();
        scheduledTransaction.setType(ScheduleType.EveryFirstBankingDayOfMonth);
        scheduledTransaction.setPayedCount(15);
        scheduledTransaction.setGenerateNumber(true);
        scheduledTransaction.setExecuteAutomatically(false);
        Date date = Date.from(Instant.now());
        scheduledTransaction.setNextPayDate(date);
        scheduledTransaction.setBusinessDaysOnly(true);
        scheduledTransaction.setRepeatCount(44);
        scheduledTransaction.setRepeatPeriod(742);
        scheduledTransaction.setAccountId(23);
        scheduledTransaction.setAmount(BigDecimal.valueOf(123.456));
        scheduledTransaction.setCategoryId(null);
        scheduledTransaction.setProjectId(7);
        scheduledTransaction.setContact("John Nash");
        scheduledTransaction.setMemo("For something {year}");
        scheduledTransaction.setConfirmed(true);
        HistoryScheduledTransaction historyScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(scheduledTransaction, ScheduleEditHistory.Edit);

        Assert.assertEquals(ScheduleType.EveryFirstBankingDayOfMonth, historyScheduledTransaction.getType());
        Assert.assertEquals(15, historyScheduledTransaction.getPayedCount());
        Assert.assertEquals(true, historyScheduledTransaction.isGenerateNumber());
        Assert.assertEquals(false, historyScheduledTransaction.isExecuteAutomatically());
        Assert.assertEquals(date, historyScheduledTransaction.getNextPayDate());
        Assert.assertEquals(true, historyScheduledTransaction.isWorkingDaysOnly());
        Assert.assertEquals(44, historyScheduledTransaction.getRepeatCount().intValue());
        Assert.assertEquals(742, historyScheduledTransaction.getRepeatPeriod().intValue());
        Assert.assertEquals(23, historyScheduledTransaction.getAccountId());
        Assert.assertEquals(BigDecimal.valueOf(123.456), historyScheduledTransaction.getAmount());
        Assert.assertEquals(null, historyScheduledTransaction.getCategoryId());
        Assert.assertEquals(7, historyScheduledTransaction.getProjectId().intValue());
        Assert.assertEquals("John Nash", historyScheduledTransaction.getContact());
        Assert.assertEquals("For something {year}", historyScheduledTransaction.getMemo());
        Assert.assertEquals(true, historyScheduledTransaction.isConfirmed());
    }

    @Test
    public void fromScheduledSplit() {
        ScheduledSplit scheduledSplit = new ScheduledSplit();
        scheduledSplit.setAmount(BigDecimal.valueOf(654.233));
        scheduledSplit.setCategoryId(17);
        scheduledSplit.setProjectId(4);
        scheduledSplit.setMemo("rrree");

        HistoryScheduledSplit historyScheduledSplit = HistoryScheduledTransactionFactory.fromScheduledSplit(scheduledSplit);

        Assert.assertEquals(BigDecimal.valueOf(654.233), historyScheduledSplit.getAmount());
        Assert.assertEquals(17, historyScheduledSplit.getCategoryId().intValue());
        Assert.assertEquals(4, historyScheduledSplit.getProjectId().intValue());
        Assert.assertEquals("rrree", historyScheduledSplit.getMemo());
    }

}
