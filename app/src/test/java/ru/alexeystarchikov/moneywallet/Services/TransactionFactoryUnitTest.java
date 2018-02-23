package ru.alexeystarchikov.moneywallet.Services;

import junit.framework.Assert;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Calendar;

import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Transaction;

public class TransactionFactoryUnitTest {

    @Test
    public void fromScheduledTransaction() {
        ScheduledTransaction scheduledTransaction = new ScheduledTransaction();
        scheduledTransaction.setAccountId(17);
        scheduledTransaction.setAmount(BigDecimal.valueOf(345.765));
        scheduledTransaction.setReceiverId(5);
        scheduledTransaction.setProjectId(null);
        scheduledTransaction.setMemo("some notes");
        scheduledTransaction.setContact("John Smith");
        Transaction transaction = TransactionFactory.fromScheduledTransaction(scheduledTransaction, null, null);
        Assert.assertEquals(17, transaction.getAccountId());
        Assert.assertEquals(BigDecimal.valueOf(345.765), transaction.getAmount());
        Assert.assertNotNull(transaction.getReceiverId());
        Assert.assertEquals(5, transaction.getReceiverId().intValue());
        Assert.assertNull(transaction.getProjectId());
        Assert.assertEquals(null, transaction.getProjectId());
        Assert.assertEquals("some notes", transaction.getMemo());
        Assert.assertEquals(Calendar.getInstance().getTime().toString(), transaction.getDate().toString());
        Assert.assertEquals("John Smith", transaction.getContact());
    }

}
