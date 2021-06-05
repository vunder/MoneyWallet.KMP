package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Test

class AccountHelperStringUnitTest {
    @Test
    fun `should get string value for existing key`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key2", "none")
        Assert.assertEquals("boo", result)
    }

    @Test
    fun `should get default string value when key not exists`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key4", "qoo")
        Assert.assertEquals("qoo", result)
    }

    @Test
    fun `should get default string value when input is null`() {
        val result = AccountHelper.getValue(null, "key4", "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun `should get default string value when input is empty`() {
        val result = AccountHelper.getValue("", "key4", "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun `should get default string value when key is null`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", null, "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun `should get default string value when key is empty`() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "", "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun `should add new string value when input is null`() {
        val result = AccountHelper.setValue(null, "key", "foo")
        Assert.assertEquals("key=foo", result)
    }

    @Test
    fun `should add new string value when input is empty`() {
        val result = AccountHelper.setValue("", "key", "foo")
        Assert.assertEquals("key=foo", result)
    }

    @Test
    fun `should add new string value when key not exists`() {
        val result = AccountHelper.setValue("key1=foo", "key2", "boo")
        Assert.assertEquals("key1=foo&key2=boo", result)
    }

    @Test
    fun `should update string value`() {
        val result = AccountHelper.setValue("key1=foo&key2=boo", "key2", "none")
        Assert.assertEquals("key1=foo&key2=none", result)
    }
}
