package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.MockitoJUnitRunner;

import java.text.FieldPosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import ru.alexeystarchikov.moneywallet.R;

import static junit.framework.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Created by alexe on 29.10.2017.
 */

@RunWith(MockitoJUnitRunner.class)
public class MemoTemplatesHelperUnitTest {

    @Mock
    Context mMockContext;
    Calendar mCalendar;
    Date mDate;
    @Mock
    SimpleDateFormat sdf;

    @Before
    public void SetUp() {
        MockitoAnnotations.initMocks(this);
        Calendar mCalendar = Calendar.getInstance();
        mCalendar.set(2017, 9, 13, 20, 39, 17);
        mDate = mCalendar.getTime();
    }

    @Test
    public void replaceTemplate_day() {
        when(mMockContext.getString(R.string.template_day))
                .thenReturn("day");
        assertEquals("some 13 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {DAY} value", mDate));
    }

    @Test
    public void replaceTemplate_month() {
        when(mMockContext.getString(R.string.template_month))
                .thenReturn("month");
        when(sdf.format(any(Date.class), any(StringBuffer.class), any(FieldPosition.class)))
                .thenReturn(new StringBuffer("sept!"));
//        assertEquals("some 8 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH - 1} value", mDate));
//        assertEquals("some sept! value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH} value", mDate));
//        assertEquals("some 11 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH + 2} value", mDate));
    }

    @Test
    public void replaceTemplate_year() {
        when(mMockContext.getString(R.string.template_year))
                .thenReturn("Y");
        assertEquals("some 2017 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {YEAR} value", mDate));
        assertEquals("some 2017 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {y} value", mDate));
    }

    @Test
    public void replaceTemplate_date() {

    }

    @Test
    public void replaceTemplate_time() {
        when(mMockContext.getString(R.string.template_time))
                .thenReturn("TM");
        assertEquals("some 20:39 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {TIME} value", mDate));
        assertEquals("some 20:39 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {tm} value", mDate));
    }

    @Test
    public void replaceTemplate_month_year() {

    }

}
