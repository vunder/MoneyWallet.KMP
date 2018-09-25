package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UtilsUnitTest {

    @Test
    public void isEmpty_null() {
        assertTrue(Utils.isEmpty(null));
    }

    @Test
    public void isEmpty_empty() {
        assertTrue(Utils.isEmpty(""));
    }

    @Test
    public void isEmpty_test() {
        assertFalse(Utils.isEmpty("123"));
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
