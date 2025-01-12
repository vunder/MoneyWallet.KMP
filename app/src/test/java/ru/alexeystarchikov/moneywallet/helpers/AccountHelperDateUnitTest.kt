package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.*

class AccountHelperDateUnitTest {
    private val current = currentLocalDateTime()
    private val value = LocalDateTime(2025, 1, 28, 19, 0, 0)

    @Test
    fun `should get date value for existing key`() {
        val result = AccountHelper.getValue("key1=foo&key2=2025-01-28 19:00:00&key3=goo", "key2", current)
        Assertions.assertEquals(value, result)
    }

    @Test
    fun `should get date value for Z-formatted string`() {
        val result = AccountHelper.getValue("key1=foo&key2=2025-01-28T19:00:00Z&key3=goo", "key2", current)
        Assertions.assertEquals(value, result)
    }

    @Test
    fun `should get default date value when key not exists`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key4", current)
        Assertions.assertEquals(current, result)
    }

    @Test
    fun `should get default date value when input is null`() {
        val result = AccountHelper.getValue(null, "key4", current)
        Assertions.assertEquals(current, result)
    }

    @Test
    fun `should get default date value when input is empty`() {
        val result = AccountHelper.getValue("", "key4", current)
        Assertions.assertEquals(current, result)
    }

    @Test
    fun `should get default date value when key is null`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", null, current)
        Assertions.assertEquals(current, result)
    }

    @Test
    fun `should get default date value when key is empty`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "", current)
        Assertions.assertEquals(current, result)
    }

    @Test
    fun `should add new date value when input is null`() {
        val result = AccountHelper.setValue(null, "key", value)
        Assertions.assertEquals("key=2025-01-28 19:00:00", result)
    }

    @Test
    fun `should add new string value when input is empty`() {
        val result = AccountHelper.setValue("", "key", value)
        Assertions.assertEquals("key=2025-01-28 19:00:00", result)
    }

    @Test
    fun `should add new string value when key not exists`() {
        val result = AccountHelper.setValue("key1=foo", "key2", value)
        Assertions.assertEquals("key1=foo&key2=2025-01-28 19:00:00", result)
    }

    @Test
    fun `should update string value`() {
        val result = AccountHelper.setValue("key1=foo&key2=boo", "key2", value)
        Assertions.assertEquals("key1=foo&key2=2025-01-28 19:00:00", result)
    }
}
