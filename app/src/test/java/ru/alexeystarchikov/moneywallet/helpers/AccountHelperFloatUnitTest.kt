package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*

class AccountHelperFloatUnitTest {
    @Test
    fun `should get float value for existing key`() {
        val result = AccountHelper.getValue("key1=foo&key2=2.5&key3=goo", "key2", 0.1f)
        Assertions.assertEquals(2.5f, result)
    }

    @Test
    fun `should get default float value when key not exists`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key4", 1.1f)
        Assertions.assertEquals(1.1f, result)
    }

    @Test
    fun `should get default float value when input is null`() {
        val result = AccountHelper.getValue(null, "key4", 1.2f)
        Assertions.assertEquals(1.2f, result)
    }

    @Test
    fun `should get default float value when input is empty`() {
        val result = AccountHelper.getValue("", "key4", 1.2f)
        Assertions.assertEquals(1.2f, result)
    }

    @Test
    fun `should get default float value when key is null`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", null, 1.2f)
        Assertions.assertEquals(1.2f, result)
    }

    @Test
    fun `should get default float value when key is empty`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "", 1.2f)
        Assertions.assertEquals(1.2f, result)
    }

    @Test
    fun `should add new float value when input is null`() {
        val result = AccountHelper.setValue(null, "key", 56.33f)
        Assertions.assertEquals("key=56.33", result)
    }

    @Test
    fun `should add new float value when input is empty`() {
        val result = AccountHelper.setValue("", "key", 2.112f)
        Assertions.assertEquals("key=2.112", result)
    }

    @Test
    fun `should add new float value when key not exists`() {
        val result = AccountHelper.setValue("key1=foo", "key2", 7.91f)
        Assertions.assertEquals("key1=foo&key2=7.91", result)
    }

    @Test
    fun `should update float value`() {
        val result = AccountHelper.setValue("key1=foo&key2=1.3", "key2", 17.334f)
        Assertions.assertEquals("key1=foo&key2=17.334", result)
    }
}
