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
        assertEquals("Wrong fn", "8710000101907145", info.fn);
        assertEquals("Wrong fd", "9126", info.fd);
        assertEquals("Wrong fpd", "2018193860", info.fpd);
        assertEquals("Wrong type", 1, info.type);

        Calendar calendar = Calendar.getInstance(new Locale("ru", "ru"));
        calendar.set(2019, 0, 11);
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR_OF_DAY, 18);
        calendar.set(Calendar.MINUTE, 51);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        assertEquals("Wrong date", calendar.getTime(), info.date);
        assertEquals("Wrong amount", 851.12d, info.amount, 1e-4);
    }
}
