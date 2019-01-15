package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UtilsUnitTest {

    @Test
    public void isEmpty_null() {
        assertTrue(StringUtils.isEmpty(null));
    }

    @Test
    public void isEmpty_empty() {
        assertTrue(StringUtils.isEmpty(""));
    }

    @Test
    public void isEmpty_test() {
        assertFalse(StringUtils.isEmpty("123"));
    }

    @Test
    public void valueChanged_null_null() {
        assertFalse(Utils.valueChanged((BigDecimal)null, (BigDecimal)null));
    }

    @Test
    public void valueChanged_null_empty() {
        assertTrue(Utils.valueChanged(null, BigDecimal.ZERO));
    }

    @Test
    public void valueChanged_empty_null() {
        assertTrue(Utils.valueChanged(BigDecimal.ZERO, null));
    }

    @Test
    public void valueChanged_0_0() {
        assertFalse(Utils.valueChanged(BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    public void valueChanged_null_0() {
        assertTrue(Utils.valueChanged(null, BigDecimal.valueOf(3)));
    }

    @Test
    public void valueChanged_0_3() {
        assertTrue(Utils.valueChanged(BigDecimal.ZERO, BigDecimal.valueOf(3)));
    }

    @Test
    public void valueChanged_3_null() {
        assertTrue(Utils.valueChanged(BigDecimal.valueOf(3), null));
    }

    @Test
    public void valueChanged_3_0() {
        assertTrue(Utils.valueChanged(BigDecimal.valueOf(3), BigDecimal.ZERO));
    }

    @Test
    public void valueChanged_4_4() {
        assertFalse(Utils.valueChanged(BigDecimal.valueOf(3), BigDecimal.valueOf(3)));
    }

    @Test
    public void valueChanged_1_434() {
        assertTrue(Utils.valueChanged(BigDecimal.ONE, BigDecimal.valueOf(434)));
    }
}
