package ru.alexeystarchikov.moneywallet

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.BigDecimalUtils.valueChanged
import java.math.BigDecimal

class BigDecimalUtilsUnitTest {
    @Test
    fun valueChanged_null_null() {
        Assert.assertFalse(valueChanged(null, null))
    }

    @Test
    fun valueChanged_null_empty() {
        Assert.assertTrue(valueChanged(null, BigDecimal.ZERO))
    }

    @Test
    fun valueChanged_empty_null() {
        Assert.assertTrue(valueChanged(BigDecimal.ZERO, null))
    }

    @Test
    fun valueChanged_0_0() {
        Assert.assertFalse(valueChanged(BigDecimal.ZERO, BigDecimal.ZERO))
    }

    @Test
    fun valueChanged_null_0() {
        Assert.assertTrue(valueChanged(null, BigDecimal.valueOf(3)))
    }

    @Test
    fun valueChanged_0_3() {
        Assert.assertTrue(valueChanged(BigDecimal.ZERO, BigDecimal.valueOf(3)))
    }

    @Test
    fun valueChanged_3_null() {
        Assert.assertTrue(valueChanged(BigDecimal.valueOf(3), null))
    }

    @Test
    fun valueChanged_3_0() {
        Assert.assertTrue(valueChanged(BigDecimal.valueOf(3), BigDecimal.ZERO))
    }

    @Test
    fun valueChanged_4_4() {
        Assert.assertFalse(valueChanged(BigDecimal.valueOf(3), BigDecimal.valueOf(3)))
    }

    @Test
    fun valueChanged_1_434() {
        Assert.assertTrue(valueChanged(BigDecimal.ONE, BigDecimal.valueOf(434)))
    }
}