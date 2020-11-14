package ru.alexeystarchikov.moneywallet

import org.junit.Assert
import org.junit.Test

class StringUtilsUnitTest {
    @Test
    fun isEmpty_null() {
        Assert.assertTrue(StringUtils.isEmpty(null))
    }

    @Test
    fun isEmpty_empty() {
        Assert.assertTrue(StringUtils.isEmpty(""))
    }

    @Test
    fun isEmpty_test() {
        Assert.assertFalse(StringUtils.isEmpty("123"))
    }
}
