package ru.alexeystarchikov.moneywallet

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.IntegerUtils.valueChanged

class IntegerUtilsUnitTest {
    @Test
    fun valueChanged_null_null() {
        Assert.assertFalse(valueChanged(null, null))
    }

    @Test
    fun valueChanged_null_empty() {
        Assert.assertTrue(valueChanged(null, 0))
    }

    @Test
    fun valueChanged_empty_null() {
        Assert.assertTrue(valueChanged(0, null))
    }

    @Test
    fun valueChanged_0_0() {
        Assert.assertFalse(valueChanged(0, 0))
    }

    @Test
    fun valueChanged_null_0() {
        Assert.assertTrue(valueChanged(null, 3))
    }

    @Test
    fun valueChanged_0_3() {
        Assert.assertTrue(valueChanged(0, 3))
    }

    @Test
    fun valueChanged_3_null() {
        Assert.assertTrue(valueChanged(3, null))
    }

    @Test
    fun valueChanged_3_0() {
        Assert.assertTrue(valueChanged(3, 0))
    }

    @Test
    fun valueChanged_4_4() {
        Assert.assertFalse(valueChanged(3, 3))
    }

    @Test
    fun valueChanged_1_434() {
        Assert.assertTrue(valueChanged(1, 434))
    }
}