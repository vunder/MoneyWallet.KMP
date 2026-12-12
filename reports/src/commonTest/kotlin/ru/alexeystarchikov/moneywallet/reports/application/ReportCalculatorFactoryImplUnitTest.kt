package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.mock
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import kotlin.test.Test
import kotlin.test.assertTrue

class ReportCalculatorFactoryImplUnitTest {
    private val sut = ReportCalculatorFactoryImpl(mock(), mock(), mock(), mock(), mock())

    @Test
    fun dynamicsInCategoriesOffersLineViewButOpensOnBars() {
        val views = sut.getAvailableViews(ReportClassType.DynamicsInCategories)
        assertTrue(views.lineView, "line view available")
        assertTrue(views.barView, "bar view available")
        assertTrue(views.barFirst, "bars open by default")
    }
}
