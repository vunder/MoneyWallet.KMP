package ru.alexeystarchikov.moneywallet.models

import com.benasher44.uuid.Uuid
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class TransactionUnitTest {
    @Test
    fun equals_true() {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()

        val one = Transaction().apply {
            id = Uuid.fromString(id1.toString())
            categoryId = Uuid.fromString(id2.toString())
            amount = BigDecimal.valueOf(33.21)
        }
        val other = Transaction().apply {
            date = one.date
            id = Uuid.fromString(id1.toString())
            categoryId = Uuid.fromString(id2.toString())
            amount = BigDecimal.valueOf(33.21)
        }
        Assertions.assertEquals(one, other)
        Assertions.assertEquals(other, one)

        one.memo = ""
        other.memo = ""
        Assertions.assertEquals(one, other)
        Assertions.assertEquals(other, one)

        one.memo = "111"
        other.memo = "111"
        Assertions.assertEquals(one, other)
        Assertions.assertEquals(other, one)
    }

    @Test
    fun equals_false() {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()

        val one = Transaction()
        one.amount = BigDecimal.valueOf(33.21)
        val other = Transaction()
        other.amount = BigDecimal.valueOf(33.21)
        one.categoryId = Uuid.fromString(id2.toString())
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.categoryId = null
        one.receiverId = Uuid.fromString(id1.toString())
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.receiverId = null
        one.projectId = Uuid.fromString(id1.toString())
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.projectId = null
        one.number = "1"
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.number = null
        one.memo = "1"
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.memo = "1"
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.memo = ""
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.memo = null
        one.contact = "1"
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.contact = null
        one.otherTransactionId = Uuid.fromString(id1.toString())
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
    }
}
