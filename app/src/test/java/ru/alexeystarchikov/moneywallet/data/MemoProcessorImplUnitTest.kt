package ru.alexeystarchikov.moneywallet.data

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.LocalDateTime
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.R

class MemoProcessorImplUnitTest {
    private lateinit var mockContext: Context
    private lateinit var date: LocalDateTime
    private lateinit var sut: MemoProcessorImpl

    @BeforeEach
    fun setup() {
        mockContext = mockk<Context>(relaxed = true)
        date = LocalDateTime(2017, 9, 13, 20, 19, 17)
        sut = MemoProcessorImpl(mockContext)
    }

    @Test
    fun replaceTemplate_day() {
        every { mockContext.getString(R.string.template_day) } returns "day"

        Assertions.assertEquals("some 13 value", sut.processTemplates("some {DAY} value", date))
    }

//    @Test
//    fun replaceTemplate_month() {
//        when(mMockContext.getString(R.string.template_month))
//                .thenReturn("month");
//        when(sdf.format(any(Date.class), any(StringBuffer.class), any(FieldPosition.class)))
//                .thenReturn(new StringBuffer("sept!"));
//        assertEquals("some 8 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH - 1} value", mDate));
//        assertEquals("some sept! value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH} value", mDate));
//        assertEquals("some 11 value", MemoTemplatesHelper.processTemplates(mMockContext, "some {MONTH + 2} value", mDate));
//    }

    @Test
    fun replaceTemplate_year() {
        every { mockContext.getString(R.string.template_year) } returns "Y"

        Assertions.assertEquals("some 2017 value", sut.processTemplates("some {YEAR} value", date))
        Assertions.assertEquals("some 2017 value", sut.processTemplates("some {y} value", date))
    }

    @Test
    fun replaceTemplate_date() {
        every { mockContext.getString(R.string.template_date) } returns "DT"

        Assertions.assertEquals("some 2017-09-13 value", sut.processTemplates("some {DATE} value", date))
        Assertions.assertEquals("some 2017-09-13 value", sut.processTemplates("some {dt} value", date))
    }

    @Test
    fun replaceTemplate_time() {
        every { mockContext.getString(R.string.template_time) } returns "TM"

        Assertions.assertEquals("some 20:19:17 value", sut.processTemplates("some {TIME} value", date))
        Assertions.assertEquals("some 20:19:17 value", sut.processTemplates("some {tm} value", date))
    }
}
