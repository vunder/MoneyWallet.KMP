package ru.alexeystarchikov.moneywallet.data

import android.content.Context
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations
import ru.alexeystarchikov.moneywallet.R
import java.util.Calendar
import java.util.Date

class MemoProcessorImplUnitTest {
    @Mock
    lateinit var mMockContext: Context
    private lateinit var mDate: Date
    private lateinit var sut: MemoProcessorImpl

    @BeforeEach
    fun setup() {
        MockitoAnnotations.initMocks(this)
        val mCalendar = Calendar.getInstance()
        mCalendar[2017, 9, 13, 20, 39] = 17
        mDate = mCalendar.time
        sut = MemoProcessorImpl(mMockContext)
    }

    @Test
    fun replaceTemplate_day() {
        Mockito.`when`(mMockContext.getString(R.string.template_day))
            .thenReturn("day")
        Assertions.assertEquals("some 13 value", sut.processTemplates("some {DAY} value", mDate))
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
        Mockito.`when`(mMockContext.getString(R.string.template_year))
            .thenReturn("Y")
        Assertions.assertEquals("some 2017 value", sut.processTemplates("some {YEAR} value", mDate))
        Assertions.assertEquals("some 2017 value", sut.processTemplates("some {y} value", mDate))
    }

    @Test
    fun replaceTemplate_date() {
    }

    @Test
    fun replaceTemplate_time() {
//        when(mMockContext.getString(R.string.template_time))
//                .thenReturn("TM");
//        assertEquals("some 20:39 value", sut.processTemplates("some {TIME} value", mDate));
//        assertEquals("some 20:39 value", sut.processTemplates("some {tm} value", mDate));
    }

    @Test
    fun replaceTemplate_month_year() {
    }
}
