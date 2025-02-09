package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class AccountUnitTest {
    @Test
    fun hasImage_no_image() {
        val account = Account()
        Assertions.assertFalse(account.hasImage())
    }

    @Test
    fun hasImage_empty_image() {
        val account = Account()
        account.image = ByteArray(0)
        Assertions.assertFalse(account.hasImage())
    }

    @Test
    fun hasImage_some_image() {
        val account = Account()
        account.image = ByteArray(1)
        Assertions.assertTrue(account.hasImage())
    }

    @Test
    fun not_equals_by_id() {
        val account1 = Account()
        account1.id = Uuid.new()
        account1.name = "1"
        val account2 = Account()
        account2.id = Uuid.new()
        account2.name = "1"
        Assertions.assertNotEquals(account1, account2)
    }

    @Test
    fun not_equals_by_name() {
        val id = Uuid.new()

        val account1 = Account()
        account1.id = Uuid.parse(id.toString())
        account1.name = "1"
        val account2 = Account()
        account2.id = Uuid.parse(id.toString())
        account2.name = "2"
        Assertions.assertNotEquals(account1, account2)
    }

    @Test
    fun not_equals_by_description() {
        val id = Uuid.new()

        val account1 = Account()
        account1.id = Uuid.parse(id.toString())
        account1.name = "1"
        val account2 = Account()
        account2.id = Uuid.parse(id.toString())
        account2.name = "1"
        account2.description = "1"
        Assertions.assertNotEquals(account1, account2)
    }

    @Test
    fun equals_with_id() {
        val id = Uuid.new()

        val account1 = Account()
        account1.id = Uuid.parse(id.toString())
        val account2 = Account()
        account2.id = Uuid.parse(id.toString())
        Assertions.assertEquals(account1, account2)
    }

    @Test
    fun equals_with_name() {
        val id = Uuid.new()

        val account1 = Account()
        account1.id = Uuid.parse(id.toString())
        account1.name = "qqq"
        val account2 = Account()
        account2.id = Uuid.parse(id.toString())
        account2.name = "qqq"
        Assertions.assertEquals(account1, account2)
    }

    @Test
    fun equals_with_description() {
        val id = Uuid.new()

        val account1 = Account()
        account1.id = Uuid.parse(id.toString())
        account1.description = "qqq"
        val account2 = Account()
        account2.id = Uuid.parse(id.toString())
        account2.description = "qqq"
        Assertions.assertEquals(account1, account2)
    }

    @Test
    fun equals_with_all() {
        val id = Uuid.new()

        val account1 = Account()
        account1.id = Uuid.parse(id.toString())
        account1.name = "aaa"
        account1.description = "qqq"
        val account2 = Account()
        account2.id = Uuid.parse(id.toString())
        account2.name = "aaa"
        account2.description = "qqq"
        Assertions.assertEquals(account1, account2)
    }
}
