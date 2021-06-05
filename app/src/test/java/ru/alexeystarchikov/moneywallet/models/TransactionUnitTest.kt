package ru.alexeystarchikov.moneywallet.models

import org.junit.Assert
import org.junit.Test
import java.math.BigDecimal

class TransactionUnitTest {
    @Test
    fun equals_true() {
        val one = Transaction().apply {
            id = 1
            categoryId = 111
            amount = BigDecimal.valueOf(33.21)
        }
        val other = Transaction().apply {
            date.time = one.date.time
            id = 1
            categoryId = 111
            amount = BigDecimal.valueOf(33.21)
        }
        Assert.assertEquals(one, other)
        Assert.assertEquals(other, one)

        one.memo = ""
        other.memo = ""
        Assert.assertEquals(one, other)
        Assert.assertEquals(other, one)

        one.memo = "111"
        other.memo = "111"
        Assert.assertEquals(one, other)
        Assert.assertEquals(other, one)
    }

    @Test
    fun equals_false() {
        val one = Transaction()
        one.amount = BigDecimal.valueOf(33.21)
        val other = Transaction()
        other.amount = BigDecimal.valueOf(33.21)
        one.categoryId = 111
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.categoryId = null
        one.receiverId = 1
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.receiverId = null
        one.projectId = 1
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.projectId = null
        one.number = "1"
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.number = null
        one.memo = "1"
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.memo = "1"
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.memo = ""
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.memo = null
        one.contact = "1"
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.contact = null
        one.otherTransactionId = 1
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
    }
}
