package ru.alexeystarchikov.moneywallet.Models;

import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;

public class TransactionUnitTest {

    @Test
    public void equals_true() {
        Transaction one = new Transaction();
        one.setId(1);
        one.setCategoryId(111);
        one.setAmount(BigDecimal.valueOf(33.21));
        Transaction other = new Transaction();
        other.setId(1);
        other.setCategoryId(111);
        other.setAmount(BigDecimal.valueOf(33.21));

        Assert.assertEquals(one, other);
        Assert.assertEquals(other, one);

        one.setMemo("");
        other.setMemo("");
        Assert.assertEquals(one, other);
        Assert.assertEquals(other, one);
    }

    @Test
    public void equals_false() {
        Transaction one = new Transaction();
        one.setAmount(BigDecimal.valueOf(33.21));
        Transaction other = new Transaction();
        other.setAmount(BigDecimal.valueOf(33.21));

        one.setCategoryId(111);
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setCategoryId(null);
        one.setReceiverId(1);
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setReceiverId(null);
        one.setProjectId(1);
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setProjectId(null);
        one.setNumber("1");
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setNumber(null);
        one.setMemo("1");
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setMemo("1");
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setMemo("");
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setMemo(null);
        one.setContact("1");
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);

        one.setContact(null);
        one.setOtherTransactionId(1);
        Assert.assertNotEquals(one, other);
        Assert.assertNotEquals(other, one);
    }

}
