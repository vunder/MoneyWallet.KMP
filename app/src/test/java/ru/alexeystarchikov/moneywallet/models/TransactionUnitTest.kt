package ru.alexeystarchikov.moneywallet.models

import org.junit.Assert
import org.junit.Test
import java.math.BigDecimal
import java.util.*

class TransactionUnitTest {
    @Test
    fun equals_true() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()

        val one = Transaction().apply {
            id = UUID.fromString(id1.toString())
            categoryId = UUID.fromString(id2.toString())
            amount = BigDecimal.valueOf(33.21)
        }
        val other = Transaction().apply {
            date.time = one.date.time
            id = UUID.fromString(id1.toString())
            categoryId = UUID.fromString(id2.toString())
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
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()

        val one = Transaction()
        one.amount = BigDecimal.valueOf(33.21)
        val other = Transaction()
        other.amount = BigDecimal.valueOf(33.21)
        one.categoryId = UUID.fromString(id2.toString())
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.categoryId = null
        one.receiverId = UUID.fromString(id1.toString())
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
        one.receiverId = null
        one.projectId = UUID.fromString(id1.toString())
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
        one.otherTransactionId = UUID.fromString(id1.toString())
        Assert.assertNotEquals(one, other)
        Assert.assertNotEquals(other, one)
    }
}
