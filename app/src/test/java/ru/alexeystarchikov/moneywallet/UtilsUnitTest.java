package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;

import static org.junit.Assert.assertEquals;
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
    public void textChanged_null_null() {
        assertFalse(Utils.textChanged(null, null));
    }

    @Test
    public void textChanged_null_empty() {
        assertFalse(Utils.textChanged(null, ""));
    }

    @Test
    public void textChanged_empty_null() {
        assertFalse(Utils.textChanged("", null));
    }

    @Test
    public void textChanged_empty_empty() {
        assertFalse(Utils.textChanged("", ""));
    }

    @Test
    public void textChanged_null_text() {
        assertTrue(Utils.textChanged(null, "1"));
    }

    @Test
    public void textChanged_empty_text() {
        assertTrue(Utils.textChanged("", "1"));
    }

    @Test
    public void textChanged_text_null() {
        assertTrue(Utils.textChanged("1", null));
    }

    @Test
    public void textChanged_text_empty() {
        assertTrue(Utils.textChanged("1", ""));
    }

    @Test
    public void textChanged_text_text() {
        assertFalse(Utils.textChanged("1", "1"));
    }

    @Test
    public void textChanged_text_anotherText() {
        assertTrue(Utils.textChanged("1", "2"));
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

    @Test
    public void resetTime_AM() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 9, 10, 10, 11, 54);
        Utils.resetTime(calendar);
        assertEquals("2018-10-10T00:00:00.000", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.getTime()));
    }

    @Test
    public void resetTime_PM() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2018, 9, 10, 17, 11, 54);
        Utils.resetTime(calendar);
        assertEquals("2018-10-10T00:00:00.000", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS").format(calendar.getTime()));
    }

}
