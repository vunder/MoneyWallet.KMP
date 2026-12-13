package ru.alexeystarchikov.moneywallet.transactions.domain

import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import ru.alexeystarchikov.moneywallet.models.KpiDrillDown
import ru.alexeystarchikov.moneywallet.models.FlowDirection
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import kotlin.test.Test
import kotlin.test.assertEquals

class TransactionsRoutesTest {
    @Test
    fun `list route keeps review type name`() {
        val route = TransactionsRoutes.List(KpiDrillDown.Total)

        assertEquals(KpiDrillDown.Total.wireName, route.reviewType)
        assertEquals(KpiDrillDown.Total, route.type)
    }

    @Test
    fun `list route wire format keeps former review type names`() {
        val monthIncome = KpiDrillDown.PeriodFlow(DashboardPeriod.MONTH, FlowDirection.INCOME)

        assertEquals("MonthIncome", TransactionsRoutes.List(monthIncome).reviewType)
        assertEquals(monthIncome, TransactionsRoutes.List("MonthIncome").type)
        assertEquals(
            KpiDrillDown.PeriodFlow(DashboardPeriod.DAY, FlowDirection.EXPENSE),
            TransactionsRoutes.List("DayExpense").type
        )
        assertEquals("mwapp://transactions-list/YearExpense",
            TransactionsRoutes.List.deepLinkUri(KpiDrillDown.PeriodFlow(DashboardPeriod.YEAR, FlowDirection.EXPENSE)))
    }

    @Test
    fun `list deep link uri matches deep link pattern`() {
        assertEquals("mwapp://transactions-list/{reviewType}", TransactionsRoutes.List.DEEP_LINK)
        assertEquals(
            "mwapp://transactions-list/Total",
            TransactionsRoutes.List.deepLinkUri(KpiDrillDown.Total)
        )
    }

    // Nav2 builds route patterns (and therefore analytics screen names) from serial names,
    // so they must stay equal to the former string routes.
    @Test
    fun `serial names match former string routes`() {
        val expected = mapOf<KSerializer<*>, String>(
            serializer<TransactionsRoutes.List>() to "transactions-list",
            serializer<TransactionsRoutes.Confirm>() to "transactions-confirm",
            serializer<TransactionsRoutes.Delete>() to "transactions-delete",
            serializer<TransactionsRoutes.ClearReceiver>() to "transactions-clear-receiver",
            serializer<TransactionsRoutes.ChangeReceiver>() to "transactions-change-receiver",
            serializer<TransactionsRoutes.ChangeCategory>() to "transactions-change-category",
            serializer<TransactionsRoutes.ClearProject>() to "transactions-clear-project",
            serializer<TransactionsRoutes.ChangeProject>() to "transactions-change-project",
            serializer<TransactionsRoutes.ClearTags>() to "transactions-clear-tags",
            serializer<TransactionsRoutes.ChangeTags>() to "transactions-change-tags",
            serializer<TransactionsRoutes.RemoveLocationData>() to "transactions-remove-location-data",
        )

        expected.forEach { (serializer, name) ->
            assertEquals(name, serializer.descriptor.serialName)
        }
    }
}
