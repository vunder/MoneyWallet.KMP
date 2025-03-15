package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.helpers.BigDecimalSerializer
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor
import java.math.BigDecimal
import kotlin.test.BeforeTest
import kotlin.test.Test

class DashboardTotalsAccessorImplUnitTest {
    private  lateinit var preferencesMock: MutablePreferences
    private lateinit var sut: DashboardTotalsAccessorImpl

    @BeforeTest
    fun setup() {
        preferencesMock = mockk {
            every { get(any<Preferences.Key<String>>()) } returns ""
            justRun { set(any<Preferences.Key<String>>(), any<String>()) }
        }

        sut = DashboardTotalsAccessorImpl(preferencesMock)
    }

    @Test
    fun `updateDailyIncome should call preferences`() {
        sut.updateDailyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.DAILY_INCOME_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateDailyIncome should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.DAILY_INCOME_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateDailyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.DAILY_INCOME_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateDailyExpense should call preferences`() {
        sut.updateDailyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.DAILY_EXPENSE_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateDailyExpense should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.DAILY_EXPENSE_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateDailyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.DAILY_EXPENSE_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateWeeklyIncome should call preferences`() {
        sut.updateWeeklyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.WEEKLY_INCOME_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateWeeklyIncome should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.WEEKLY_INCOME_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateWeeklyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.WEEKLY_INCOME_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateWeeklyExpense should call preferences`() {
        sut.updateWeeklyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateWeeklyExpense should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateWeeklyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateMonthlyIncome should call preferences`() {
        sut.updateMonthlyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.MONTHLY_INCOME_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateMonthlyIncome should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.MONTHLY_INCOME_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateMonthlyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.MONTHLY_INCOME_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateMonthlyExpense should call preferences`() {
        sut.updateMonthlyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateMonthlyExpense should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateMonthlyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateYearlyIncome should call preferences`() {
        sut.updateYearlyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.YEARLY_INCOME_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateYearlyIncome should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.YEARLY_INCOME_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateYearlyIncome(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.YEARLY_INCOME_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateYearlyExpense should call preferences`() {
        sut.updateYearlyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.YEARLY_EXPENSE_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateYearlyExpense should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.YEARLY_EXPENSE_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateYearlyExpense(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.YEARLY_EXPENSE_KEY] = "\"8|0\""
        }
    }

    @Test
    fun `updateTotal should call preferences`() {
        sut.updateTotal(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.TOTAL_KEY] = any<String>()
            preferencesMock[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = any<Long>()
        }
    }

    @Test
    fun `updateTotal should mutate result`() {
        every { preferencesMock[DashboardTotalsAccessor.TOTAL_KEY] } returns Json.encodeToString(
            BigDecimalSerializer, BigDecimal(7))
        sut.updateTotal(transform)

        verify {
            preferencesMock[DashboardTotalsAccessor.TOTAL_KEY] = "\"8|0\""
        }
    }

    private val transform = { value: BigDecimal -> value.inc() }
}