package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BigDecimalUtilsUnitTest {
    @Test
    public void valueChanged_null_null() {
        assertFalse(BigDecimalUtils.valueChanged((BigDecimal)null, (BigDecimal)null));
    }

    @Test
    public void valueChanged_null_empty() {
        assertTrue(BigDecimalUtils.valueChanged(null, BigDecimal.ZERO));
    }

    @Test
    public void valueChanged_empty_null() {
        assertTrue(BigDecimalUtils.valueChanged(BigDecimal.ZERO, null));
    }

    @Test
    public void valueChanged_0_0() {
        assertFalse(BigDecimalUtils.valueChanged(BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    public void valueChanged_null_0() {
        assertTrue(BigDecimalUtils.valueChanged(null, BigDecimal.valueOf(3)));
    }

    @Test
    public void valueChanged_0_3() {
        assertTrue(BigDecimalUtils.valueChanged(BigDecimal.ZERO, BigDecimal.valueOf(3)));
    }

    @Test
    public void valueChanged_3_null() {
        assertTrue(BigDecimalUtils.valueChanged(BigDecimal.valueOf(3), null));
    }

    @Test
    public void valueChanged_3_0() {
        assertTrue(BigDecimalUtils.valueChanged(BigDecimal.valueOf(3), BigDecimal.ZERO));
    }

    @Test
    public void valueChanged_4_4() {
        assertFalse(BigDecimalUtils.valueChanged(BigDecimal.valueOf(3), BigDecimal.valueOf(3)));
    }

    @Test
    public void valueChanged_1_434() {
        assertTrue(BigDecimalUtils.valueChanged(BigDecimal.ONE, BigDecimal.valueOf(434)));
    }
}
