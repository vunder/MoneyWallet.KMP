package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.helpers.new
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class TransactionUnitTest {
    @Test
    fun equals_true() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val one = Transaction().apply {
            id = id1
            categoryId = id2
            amount = BigDecimal.valueOf(33.21)
        }
        val other = Transaction().apply {
            date = one.date
            id = id1
            categoryId = id2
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
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val one = Transaction()
        one.amount = BigDecimal.valueOf(33.21)
        val other = Transaction()
        other.amount = BigDecimal.valueOf(33.21)
        one.categoryId = id2
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.categoryId = null
        one.receiverId = id1
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
        one.receiverId = null
        one.projectId = id1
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
        one.otherTransactionId = id1
        Assertions.assertNotEquals(one, other)
        Assertions.assertNotEquals(other, one)
    }
}
