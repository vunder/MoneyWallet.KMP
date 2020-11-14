package ru.alexeystarchikov.moneywallet

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.StringUtils.textChanged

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

    @Test
    fun textChanged_null_null() {
        Assert.assertFalse(textChanged(null, null))
    }

    @Test
    fun textChanged_null_empty() {
        Assert.assertFalse(textChanged(null, ""))
    }

    @Test
    fun textChanged_empty_null() {
        Assert.assertFalse(textChanged("", null))
    }

    @Test
    fun textChanged_empty_empty() {
        Assert.assertFalse(textChanged("", ""))
    }

    @Test
    fun textChanged_null_text() {
        Assert.assertTrue(textChanged(null, "1"))
    }

    @Test
    fun textChanged_empty_text() {
        Assert.assertTrue(textChanged("", "1"))
    }

    @Test
    fun textChanged_text_null() {
        Assert.assertTrue(textChanged("1", null))
    }

    @Test
    fun textChanged_text_empty() {
        Assert.assertTrue(textChanged("1", ""))
    }

    @Test
    fun textChanged_text_text() {
        Assert.assertFalse(textChanged("1", "1"))
    }

    @Test
    fun textChanged_text_anotherText() {
        Assert.assertTrue(textChanged("1", "2"))
    }
}