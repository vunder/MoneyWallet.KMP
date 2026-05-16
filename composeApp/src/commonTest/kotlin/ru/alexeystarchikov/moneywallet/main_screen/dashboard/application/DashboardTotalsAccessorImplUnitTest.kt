package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.edit
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessorImplUnitTest
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DashboardTotalsAccessorImplUnitTest : PreferenceAccessorImplUnitTest() {
    private lateinit var sut: DashboardTotalsAccessorImpl

    private val transform = { value: BigDecimal -> value.inc() }

    @BeforeTest
    fun setup() {
        setupBase()
        dataStoreMock = createDataStore("dashboard_totals")
    }

    @Test
    fun `updateDailyIncome should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateDailyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.DAILY_INCOME_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateDailyIncome should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.DAILY_INCOME_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateDailyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.DAILY_INCOME_KEY]
        )
    }

    @Test
    fun `updateDailyExpense should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateDailyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.DAILY_EXPENSE_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateDailyExpense should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.DAILY_EXPENSE_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateDailyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.DAILY_EXPENSE_KEY]
        )
    }

    @Test
    fun `updateWeeklyIncome should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateWeeklyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.WEEKLY_INCOME_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateWeeklyIncome should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.WEEKLY_INCOME_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))

            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateWeeklyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.WEEKLY_INCOME_KEY]
        )
    }

    @Test
    fun `updateWeeklyExpense should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateWeeklyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateWeeklyExpense should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))

            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateWeeklyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY]
        )
    }

    @Test
    fun `updateMonthlyIncome should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateMonthlyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.MONTHLY_INCOME_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateMonthlyIncome should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.MONTHLY_INCOME_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))

            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateMonthlyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.MONTHLY_INCOME_KEY]
        )
    }

    @Test
    fun `updateMonthlyExpense should call preferences value and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateMonthlyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateMonthlyExpense should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))

            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateMonthlyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY]
        )
    }

    @Test
    fun `updateYearlyIncome should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateYearlyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.YEARLY_INCOME_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateYearlyIncome should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.YEARLY_INCOME_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))

            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateYearlyIncome(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.YEARLY_INCOME_KEY]
        )
    }

    @Test
    fun `updateYearlyExpense should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateYearlyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.YEARLY_EXPENSE_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateYearlyExpense should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.YEARLY_EXPENSE_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateYearlyExpense(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.YEARLY_EXPENSE_KEY]
        )
    }

    @Test
    fun `updateTotal should call preferences and not date_key`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateTotal(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.TOTAL_KEY))
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `updateTotal should mutate result`() = runTest {
        dataStoreMock.edit { preferences ->
            preferences[DashboardTotalsAccessor.TOTAL_KEY] =
                Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(7))

            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateTotal(transform)
        }

        val preferences = dataStoreMock.data.first()
        assertEquals(
            Json.encodeToString(BigDecimalArraySerializer, BigDecimal.fromInt(8)),
            preferences[DashboardTotalsAccessor.TOTAL_KEY]
        )
    }

    @Test
    fun `finalizeUpdates should not update preferences when no changes made`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.finalizeUpdates()
        }

        val preferences = dataStoreMock.data.first()
        assertFalse(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }

    @Test
    fun `finalizeUpdates should update preferences when there were changes`() = runTest {
        dataStoreMock.edit { preferences ->
            sut = DashboardTotalsAccessorImpl(preferences)
            sut.updateTotal(transform)
            sut.finalizeUpdates()
        }

        val preferences = dataStoreMock.data.first()
        assertTrue(preferences.contains(DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY))
    }
}
