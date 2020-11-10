package ru.alexeystarchikov.moneywallet.helpers

import org.junit.Assert
import org.junit.Test

class AccountHelperUnitTest {
    @Test
    fun shouldGetExistingStringValue() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key2", "none")
        Assert.assertEquals("boo", result)
    }

    @Test
    fun shouldGetDefaultStringValue() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "key4", "qoo")
        Assert.assertEquals("qoo", result)
    }

    @Test
    fun shouldGetDefaultStringValueForNullInput() {
        val result = AccountHelper.getValue(null, "key4", "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun shouldGetDefaultStringValueForEmptyInput() {
        val result = AccountHelper.getValue("", "key4", "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun shouldGetDefaultStringValueForNullName() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", null, "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun shouldGetDefaultStringValueForEmptyName() {
        val result = AccountHelper.getValue("key1=foo&key2=boo&key3=goo", "", "none")
        Assert.assertEquals("none", result)
    }

    @Test
    fun shouldCreateStringFromNull() {
        val result = AccountHelper.setValue(null, "key", "foo")
        Assert.assertEquals("key=foo", result)
    }

    @Test
    fun shouldCreateStringFromEmpty() {
        val result = AccountHelper.setValue("", "key", "foo")
        Assert.assertEquals("key=foo", result)
    }

    @Test
    fun shouldAddNewString() {
        val result = AccountHelper.setValue("key1=foo", "key2", "boo")
        Assert.assertEquals("key1=foo&key2=boo", result)
    }

    @Test
    fun shouldModifyString() {
        val result = AccountHelper.setValue("key1=foo&key2=boo", "key2", "none")
        Assert.assertEquals("key1=foo&key2=none", result)
    }
}
