package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class IntegerUtilsUnitTest {
    @Test
    public void valueChanged_null_null() {
        assertFalse(IntegerUtils.valueChanged(null, null));
    }

    @Test
    public void valueChanged_null_empty() {
        assertTrue(IntegerUtils.valueChanged(null, 0));
    }

    @Test
    public void valueChanged_empty_null() {
        assertTrue(IntegerUtils.valueChanged(0, null));
    }

    @Test
    public void valueChanged_0_0() {
        assertFalse(IntegerUtils.valueChanged(0, 0));
    }

    @Test
    public void valueChanged_null_0() {
        assertTrue(IntegerUtils.valueChanged(null, 3));
    }

    @Test
    public void valueChanged_0_3() {
        assertTrue(IntegerUtils.valueChanged(0, 3));
    }

    @Test
    public void valueChanged_3_null() {
        assertTrue(IntegerUtils.valueChanged(3, null));
    }

    @Test
    public void valueChanged_3_0() {
        assertTrue(IntegerUtils.valueChanged(3, 0));
    }

    @Test
    public void valueChanged_4_4() {
        assertFalse(IntegerUtils.valueChanged(3, 3));
    }

    @Test
    public void valueChanged_1_434() {
        assertTrue(IntegerUtils.valueChanged(1, 434));
    }
}
