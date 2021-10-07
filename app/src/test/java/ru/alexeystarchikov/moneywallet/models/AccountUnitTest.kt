package ru.alexeystarchikov.moneywallet.models

import org.junit.Assert
import org.junit.Test
import java.util.*

class AccountUnitTest {
    @Test
    fun hasImage_no_image() {
        val account = Account()
        Assert.assertFalse(account.hasImage())
    }

    @Test
    fun hasImage_empty_image() {
        val account = Account()
        account.image = ByteArray(0)
        Assert.assertFalse(account.hasImage())
    }

    @Test
    fun hasImage_some_image() {
        val account = Account()
        account.image = ByteArray(1)
        Assert.assertTrue(account.hasImage())
    }

    @Test
    fun not_equals_by_id() {
        val account1 = Account()
        account1.id = UUID.randomUUID()
        account1.name = "1"
        val account2 = Account()
        account2.id = UUID.randomUUID()
        account2.name = "1"
        Assert.assertNotEquals(account1, account2)
    }

    @Test
    fun not_equals_by_name() {
        val id = UUID.randomUUID()

        val account1 = Account()
        account1.id = UUID.fromString(id.toString())
        account1.name = "1"
        val account2 = Account()
        account2.id = UUID.fromString(id.toString())
        account2.name = "2"
        Assert.assertNotEquals(account1, account2)
    }

    @Test
    fun not_equals_by_description() {
        val id = UUID.randomUUID()

        val account1 = Account()
        account1.id = UUID.fromString(id.toString())
        account1.name = "1"
        val account2 = Account()
        account2.id = UUID.fromString(id.toString())
        account2.name = "1"
        account2.description = "1"
        Assert.assertNotEquals(account1, account2)
    }

    @Test
    fun equals_with_id() {
        val id = UUID.randomUUID()

        val account1 = Account()
        account1.id = UUID.fromString(id.toString())
        val account2 = Account()
        account2.id = UUID.fromString(id.toString())
        Assert.assertEquals(account1, account2)
    }

    @Test
    fun equals_with_name() {
        val id = UUID.randomUUID()

        val account1 = Account()
        account1.id = UUID.fromString(id.toString())
        account1.name = "qqq"
        val account2 = Account()
        account2.id = UUID.fromString(id.toString())
        account2.name = "qqq"
        Assert.assertEquals(account1, account2)
    }

    @Test
    fun equals_with_description() {
        val id = UUID.randomUUID()

        val account1 = Account()
        account1.id = UUID.fromString(id.toString())
        account1.description = "qqq"
        val account2 = Account()
        account2.id = UUID.fromString(id.toString())
        account2.description = "qqq"
        Assert.assertEquals(account1, account2)
    }

    @Test
    fun equals_with_all() {
        val id = UUID.randomUUID()

        val account1 = Account()
        account1.id = UUID.fromString(id.toString())
        account1.name = "aaa"
        account1.description = "qqq"
        val account2 = Account()
        account2.id = UUID.fromString(id.toString())
        account2.name = "aaa"
        account2.description = "qqq"
        Assert.assertEquals(account1, account2)
    }
}
