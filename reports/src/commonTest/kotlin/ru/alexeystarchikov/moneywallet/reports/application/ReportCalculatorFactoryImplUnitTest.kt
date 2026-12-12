package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.mock
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import kotlin.test.Test
import ru.alexeystarchikov.moneywallet.reports.domain.ReportViewPresenter
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReportCalculatorFactoryImplUnitTest {
    private val sut = ReportCalculatorFactoryImpl(mock(), mock(), mock(), mock(), mock())

    @Test
    fun dynamicsInCategoriesOffersLineViewButOpensOnBars() {
        val views = sut.getAvailableViews(ReportClassType.DynamicsInCategories)
        assertTrue(ReportViewPresenter.LineChartView in views.views, "line view available")
        assertTrue(ReportViewPresenter.BarChartView in views.views, "bar view available")
        assertEquals(ReportViewPresenter.BarChartView, views.initialView, "bars open by default")
    }
}
