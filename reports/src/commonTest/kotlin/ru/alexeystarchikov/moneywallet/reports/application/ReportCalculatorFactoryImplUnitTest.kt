package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.MockMode
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter.BarChartView
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter.LineChartView
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter.ListItemsView
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter.PieChartView
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReportCalculatorFactoryImplUnitTest {
    private val crashLogger = mock<CrashLogger>(MockMode.autoUnit)
    private val sut = ReportCalculatorFactoryImpl(mock(), mock(), mock(), mock(), crashLogger)

    @Test
    fun dynamicsInCategoriesOffersLineViewButOpensOnBars() {
        val views = sut.getAvailableViews(ReportClassType.DynamicsInCategories)
        assertTrue(LineChartView in views.views, "line view available")
        assertTrue(BarChartView in views.views, "bar view available")
        assertEquals(BarChartView, views.initialView, "bars open by default")
    }

    @Test
    fun createsMatchingCalculatorForEveryKnownType() {
        val expected: Map<ReportClassType, KClass<*>> = mapOf(
            ReportClassType.NetWorth to NetWorthReportCalculator::class,
            ReportClassType.AccountBalance to AccountBalanceReportCalculator::class,
            ReportClassType.ProfitAndLoss to ProfitAndLossReportCalculator::class,
            ReportClassType.Projects to ProjectsReportCalculator::class,
            ReportClassType.IncomeCategory to IncomeCategoriesReportCalculator::class,
            ReportClassType.ExpenseCategory to ExpenseCategoriesReportCalculator::class,
            ReportClassType.DynamicsInCategories to DynamicsInCategoriesReportCalculator::class,
            ReportClassType.DailyExpenses to DailyExpensesReportCalculator::class,
            ReportClassType.Receivers to ReceiversReportCalculator::class,
            ReportClassType.Tags to TagsReportCalculator::class,
        )
        assertEquals(ReportClassType.entries.toSet() - ReportClassType.None, expected.keys, "every type mapped")
        expected.forEach { [type, cls] ->
            val calculator = sut.createCalculator(type, mock(MockMode.autofill))
            assertEquals(cls, calculator::class, "calculator for $type")
        }
    }

    @Test
    fun createCalculatorForNoneIsNotImplemented() {
        assertFailsWith<NotImplementedError> {
            sut.createCalculator(ReportClassType.None, mock(MockMode.autofill))
        }
    }

    @Test
    fun availableViewsPerType() {
        val expected = mapOf(
            ReportClassType.NetWorth to (setOf(LineChartView, ListItemsView) to true),
            ReportClassType.AccountBalance to (setOf(LineChartView) to false),
            ReportClassType.ProfitAndLoss to (setOf(BarChartView, ListItemsView) to true),
            ReportClassType.Projects to (setOf(PieChartView, ListItemsView) to true),
            ReportClassType.IncomeCategory to (setOf(PieChartView, ListItemsView) to true),
            ReportClassType.ExpenseCategory to (setOf(PieChartView, ListItemsView) to true),
            ReportClassType.DynamicsInCategories to (setOf(LineChartView, BarChartView, ListItemsView) to true),
            ReportClassType.DailyExpenses to (setOf(LineChartView, ListItemsView) to true),
            ReportClassType.Receivers to (setOf(PieChartView, ListItemsView) to true),
            ReportClassType.Tags to (setOf(PieChartView, ListItemsView) to true),
        )
        expected.forEach { [type, pair] ->
            val views = sut.getAvailableViews(type)
            assertEquals(pair.first, views.views, "views for $type")
            assertEquals(pair.second, views.transactionsView, "transactionsView for $type")
        }
    }

    @Test
    fun unknownTypeLogsErrorAndOffersNoViews() {
        val views = sut.getAvailableViews(ReportClassType.None)
        assertTrue(views.views.isEmpty())
        assertFalse(views.transactionsView)
        verify { crashLogger.logError(any<Throwable>(), "Unknown report type", any()) }
    }
}
