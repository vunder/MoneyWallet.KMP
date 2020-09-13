package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations
import org.mockito.junit.MockitoJUnitRunner
import ru.alexeystarchikov.moneywallet.R
import java.text.SimpleDateFormat
import java.util.*

@RunWith(MockitoJUnitRunner::class)
class MemoTemplatesHelperUnitTest {
    @Mock
    var mMockContext: Context? = null
    var mCalendar: Calendar? = null
    var mDate: Date? = null

    @Mock
    var sdf: SimpleDateFormat? = null

    @Before
    fun setup() {
        MockitoAnnotations.initMocks(this)
        val mCalendar = Calendar.getInstance()
        mCalendar[2017, 9, 13, 20, 39] = 17
        mDate = mCalendar.time
    }

    @Test
    fun replaceTemplate_day() {
        Mockito.`when`(mMockContext!!.getString(R.string.template_day))
                .thenReturn("day")
        Assert.assertEquals("some 13 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {DAY} value", mDate))
    }

    @Test
    fun replaceTemplate_month() {
//        when(mMockContext.getString(R.string.template_month))
//                .thenReturn("month");
//        when(sdf.format(any(Date.class), any(StringBuffer.class), any(FieldPosition.class)))
//                .thenReturn(new StringBuffer("sept!"));
//        assertEquals("some 8 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH - 1} value", mDate));
//        assertEquals("some sept! value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH} value", mDate));
//        assertEquals("some 11 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH + 2} value", mDate));
    }

    @Test
    fun replaceTemplate_year() {
        Mockito.`when`(mMockContext!!.getString(R.string.template_year))
                .thenReturn("Y")
        Assert.assertEquals("some 2017 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {YEAR} value", mDate))
        Assert.assertEquals("some 2017 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {y} value", mDate))
    }

    @Test
    fun replaceTemplate_date() {
    }

    @Test
    fun replaceTemplate_time() {
//        when(mMockContext.getString(R.string.template_time))
//                .thenReturn("TM");
//        assertEquals("some 20:39 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {TIME} value", mDate));
//        assertEquals("some 20:39 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {tm} value", mDate));
    }

    @Test
    fun replaceTemplate_month_year() {
    }
}