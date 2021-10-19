package ru.alexeystarchikov.moneywallet.helpers

import org.junit.jupiter.api.*

class AccountHelperBitDecimalUnitTest {
    @Test
    fun `should get BigDecimal value for existing key`() {
        val result = AccountHelper.getValue("key1=foo&key2=2.5&key3=goo", "key2", 0.1.toBigDecimal())
        Assertions.assertTrue(2.5.toBigDecimal().compareTo(result) == 0)
    }

    @Test
    fun `should get default BigDecimal value when key not exists`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key4", 1.1.toBigDecimal())
        Assertions.assertTrue(1.1.toBigDecimal().compareTo(result) == 0)
    }

    @Test
    fun `should get default BigDecimal value when input is null`() {
        val result = AccountHelper.getValue(null, "key4", 1.2.toBigDecimal())
        Assertions.assertTrue(1.2.toBigDecimal().compareTo(result) == 0)
    }

    @Test
    fun `should get default BigDecimal value when input is empty`() {
        val result = AccountHelper.getValue("", "key4", 1.2.toBigDecimal())
        Assertions.assertTrue(1.2.toBigDecimal().compareTo(result) == 0)
    }

    @Test
    fun `should get default BigDecimal value when key is null`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", null, 1.2.toBigDecimal())
        Assertions.assertTrue(1.2.toBigDecimal().compareTo(result) == 0)
    }

    @Test
    fun `should get default BigDecimal value when key is empty`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "", 1.2.toBigDecimal())
        Assertions.assertTrue(1.2.toBigDecimal().compareTo(result) == 0)
    }

    @Test
    fun `should add new BigDecimal value when input is null`() {
        val result = AccountHelper.setValue(null, "key", 56.33.toBigDecimal())
        Assertions.assertEquals("key=56.33", result)
    }

    @Test
    fun `should add new BigDecimal value when input is empty`() {
        val result = AccountHelper.setValue("", "key", 2.112.toBigDecimal())
        Assertions.assertEquals("key=2.112", result)
    }

    @Test
    fun `should add new BigDecimal value when key not exists`() {
        val result = AccountHelper.setValue("key1=foo", "key2", 7.91.toBigDecimal())
        Assertions.assertEquals("key1=foo&key2=7.91", result)
    }

    @Test
    fun `should update BigDecimal value`() {
        val result = AccountHelper.setValue("key1=foo&key2=19.44823", "key2", 17.334.toBigDecimal())
        Assertions.assertEquals("key1=foo&key2=17.334", result)
    }
}
