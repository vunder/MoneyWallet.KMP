package ru.alexeystarchikov.moneywallet.models

import ru.alexeystarchikov.moneywallet.helpers.new
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.uuid.Uuid

class TransactionUnitTest {
    @Test
    fun equals_true() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val one = Transaction().apply {
            id = id1
            categoryId = id2
            amount = BigDecimal.fromDouble(33.21)
        }
        val other = Transaction().apply {
            date = one.date
            id = id1
            categoryId = id2
            amount = BigDecimal.fromDouble(33.21)
        }
        assertEquals(one, other)
        assertEquals(other, one)

        one.memo = ""
        other.memo = ""
        assertEquals(one, other)
        assertEquals(other, one)

        one.memo = "111"
        other.memo = "111"
        assertEquals(one, other)
        assertEquals(other, one)
    }

    @Test
    fun equals_false() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val one = Transaction()
        one.amount = BigDecimal.fromDouble(33.21)
        val other = Transaction()
        other.amount = BigDecimal.fromDouble(33.21)
        one.categoryId = id2
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.categoryId = null
        one.receiverId = id1
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.receiverId = null
        one.projectId = id1
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.projectId = null
        one.number = "1"
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.number = null
        one.memo = "1"
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.memo = "1"
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.memo = ""
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.memo = null
        one.contact = "1"
        assertNotEquals(one, other)
        assertNotEquals(other, one)
        one.contact = null
        one.otherTransactionId = id1
        assertNotEquals(one, other)
        assertNotEquals(other, one)
    }
}
