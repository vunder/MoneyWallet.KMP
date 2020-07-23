package ru.alexeystarchikov.moneywallet.helpers;

import org.junit.Test;

import java.util.Calendar;
import java.util.Locale;

import static org.junit.Assert.assertEquals;

public class ScannerHelperUnitTest {

    @Test
    public void parseReceipt() {
        String text = "t=20190111T1851&s=851.12&fn=8710000101907145&i=9126&fp=2018193860&n=1";
        ReceiptInfo info = ScannerHelper.parseReceipt(text);
        assertEquals("Wrong fn", "8710000101907145", info.getFn());
        assertEquals("Wrong fd", "9126", info.getFd());
        assertEquals("Wrong fpd", "2018193860", info.getFpd());
        assertEquals("Wrong type", 1, info.getType());

        Calendar calendar = Calendar.getInstance(new Locale("ru", "ru"));
        calendar.set(2019, 0, 11);
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR_OF_DAY, 18);
        calendar.set(Calendar.MINUTE, 51);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        assertEquals("Wrong date", calendar.getTime(), info.getDate());
        assertEquals("Wrong amount", 851.12d, info.getAmount(), 1e-4);
    }

    @Test
    public void parseReceipt_with00() {
        String text = "t=20190119T145900&s=450.00&fn=9284000100027396&i=65647&fp=3012867971&n=1";
        ReceiptInfo info = ScannerHelper.parseReceipt(text);
        assertEquals("Wrong fn", "9284000100027396", info.getFn());
        assertEquals("Wrong fd", "65647", info.getFd());
        assertEquals("Wrong fpd", "3012867971", info.getFpd());
        assertEquals("Wrong type", 1, info.getType());

        Calendar calendar = Calendar.getInstance(new Locale("ru", "ru"));
        calendar.set(2019, 0, 19);
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR_OF_DAY, 14);
        calendar.set(Calendar.MINUTE, 59);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        assertEquals("Wrong date", calendar.getTime(), info.getDate());
        assertEquals("Wrong amount", 450d, info.getAmount(), 1e-4);
    }
}
