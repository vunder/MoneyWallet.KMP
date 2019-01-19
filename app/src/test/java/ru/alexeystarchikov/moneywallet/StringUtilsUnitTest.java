package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StringUtilsUnitTest {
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
        assertFalse(StringUtils.textChanged(null, null));
    }

    @Test
    public void textChanged_null_empty() {
        assertFalse(StringUtils.textChanged(null, ""));
    }

    @Test
    public void textChanged_empty_null() {
        assertFalse(StringUtils.textChanged("", null));
    }

    @Test
    public void textChanged_empty_empty() {
        assertFalse(StringUtils.textChanged("", ""));
    }

    @Test
    public void textChanged_null_text() {
        assertTrue(StringUtils.textChanged(null, "1"));
    }

    @Test
    public void textChanged_empty_text() {
        assertTrue(StringUtils.textChanged("", "1"));
    }

    @Test
    public void textChanged_text_null() {
        assertTrue(StringUtils.textChanged("1", null));
    }

    @Test
    public void textChanged_text_empty() {
        assertTrue(StringUtils.textChanged("1", ""));
    }

    @Test
    public void textChanged_text_text() {
        assertFalse(StringUtils.textChanged("1", "1"));
    }

    @Test
    public void textChanged_text_anotherText() {
        assertTrue(StringUtils.textChanged("1", "2"));
    }
}
