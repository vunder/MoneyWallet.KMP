package ru.alexeystarchikov.moneywallet.Models;

import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;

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
        Assert.assertTrue(other.equals(one));

        one.setMemo("");
        other.setMemo("");
        Assert.assertTrue(one.equals(other));
        Assert.assertTrue(other.equals(one));
    }

    @Test
    public void equals_false() throws Exception {
        Transaction one = new Transaction();
        one.setAmount(BigDecimal.valueOf(33.21));
        Transaction other = new Transaction();
        other.setAmount(BigDecimal.valueOf(33.21));

        one.setCategoryId(111);
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setCategoryId(null);
        one.setReceiverId(1);
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setReceiverId(null);
        one.setProjectId(1);
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setProjectId(null);
        one.setNumber("1");
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setNumber(null);
        one.setMemo("1");
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setMemo("1");
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setMemo("");
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setMemo(null);
        one.setContact("1");
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));

        one.setContact(null);
        one.setOtherTransactionId(1);
        Assert.assertFalse(one.equals(other));
        Assert.assertFalse(other.equals(one));
    }

}
