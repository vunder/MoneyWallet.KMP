package ru.alexeystarchikov.moneywallet.transactions.domain

import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import ru.alexeystarchikov.moneywallet.models.ReviewType
import kotlin.test.Test
import kotlin.test.assertEquals

class TransactionsRoutesTest {
    @Test
    fun `list route keeps review type name`() {
        val route = TransactionsRoutes.List(ReviewType.Total)

        assertEquals(ReviewType.Total.name, route.reviewType)
        assertEquals(ReviewType.Total, route.type)
    }

    @Test
    fun `list deep link uri matches deep link pattern`() {
        assertEquals("mwapp://transactions-list/{reviewType}", TransactionsRoutes.List.DEEP_LINK)
        assertEquals(
            "mwapp://transactions-list/Total",
            TransactionsRoutes.List.deepLinkUri(ReviewType.Total)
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
