package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*

class AccountHelperDoubleUnitTest {
    @Test
    fun `should get double value for existing key`() {
        val result = AccountHelper.getValue("key1=foo&key2=2.5&key3=goo", "key2", 0.1)
        Assertions.assertEquals(2.5, result, 1e-6)
    }

    @Test
    fun `should get default double value when key not exists`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key4", 1.1)
        Assertions.assertEquals(1.1, result, 1e-6)
    }

    @Test
    fun `should get default double value when input is null`() {
        val result = AccountHelper.getValue(null, "key4", 1.2)
        Assertions.assertEquals(1.2, result, 1e-6)
    }

    @Test
    fun `should get default double value when input is empty`() {
        val result = AccountHelper.getValue("", "key4", 1.2)
        Assertions.assertEquals(1.2, result, 1e-6)
    }

    @Test
    fun `should get default double value when key is null`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", null, 1.2)
        Assertions.assertEquals(1.2, result, 1e-6)
    }

    @Test
    fun `should get default double value when key is empty`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "", 1.2)
        Assertions.assertEquals(1.2, result, 1e-6)
    }

    @Test
    fun `should add new double value when input is null`() {
        val result = AccountHelper.setValue(null, "key", 56.33)
        Assertions.assertEquals("key=56.33", result)
    }

    @Test
    fun `should add new double value when input is empty`() {
        val result = AccountHelper.setValue("", "key", 2.112)
        Assertions.assertEquals("key=2.112", result)
    }

    @Test
    fun `should add new double value when key not exists`() {
        val result = AccountHelper.setValue("key1=foo", "key2", 7.91)
        Assertions.assertEquals("key1=foo&key2=7.91", result)
    }

    @Test
    fun `should update double value`() {
        val result = AccountHelper.setValue("key1=foo&key2=3.24", "key2", 17.334)
        Assertions.assertEquals("key1=foo&key2=17.334", result)
    }
}
