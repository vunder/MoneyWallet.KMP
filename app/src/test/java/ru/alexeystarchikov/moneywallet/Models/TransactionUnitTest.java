package ru.alexeystarchikov.moneywallet.Models;

import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;

/**
 * Created by alexe on 09.11.2017.
 */

public class TransactionUnitTest {

    @Test
    public void equals_true() throws Exception {
        Transaction one = new Transaction();
        one.setId(1);
        one.setCategoryId(111);
        one.setAmount(BigDecimal.valueOf(33.21));
        Transaction other = new Transaction();
        other.setId(1);
        other.setCategoryId(111);
        other.setAmount(BigDecimal.valueOf(33.21));

        Assert.assertTrue(one.equals(other));
    }
}
