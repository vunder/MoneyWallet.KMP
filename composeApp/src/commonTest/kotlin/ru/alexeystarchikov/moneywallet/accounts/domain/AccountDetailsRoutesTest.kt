package ru.alexeystarchikov.moneywallet.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class AccountDetailsRoutesTest {
    private val accountId = Uuid.new()

    @Test
    fun `details route keeps account id as string`() {
        assertEquals(accountId.asString(), AccountDetailsRoutes.Details(accountId).accountId)
    }

    @Test
    fun `remove account route keeps id and name`() {
        val route = AccountDetailsRoutes.RemoveAccount(accountId, "Cash / wallet")

        assertEquals(accountId.asString(), route.accountId)
        assertEquals("Cash / wallet", route.name)
    }

    @Test
    fun `match balance apply route round-trips amount`() {
        val amount = BigDecimal.parseString("-1234.56")

        assertEquals(amount, AccountDetailsRoutes.MatchBalanceApply(amount).value)
    }

    @Test
    fun `interest setup uses defaults when any time part is missing`() {
        listOf(
            AccountDetailsRoutes.InterestSetup.setupFor(accountId, null, null, null),
            AccountDetailsRoutes.InterestSetup.setupFor(accountId, 5, null, 10),
        ).forEach { route ->
            assertEquals(accountId.asString(), route.accountId)
            assertEquals(0, route.day)
            assertEquals(23, route.hour)
            assertEquals(59, route.minute)
        }
    }

    @Test
    fun `interest setup keeps provided day and time`() {
        val route = AccountDetailsRoutes.InterestSetup.setupFor(accountId, 15, 9, 30)

        assertEquals(15, route.day)
        assertEquals(9, route.hour)
        assertEquals(30, route.minute)
    }

    // Nav2 builds route patterns (and therefore analytics screen names) from serial names,
    // so they must stay equal to the former string routes.
    @Test
    fun `serial names match former string routes`() {
        val expected = mapOf<KSerializer<*>, String>(
            serializer<AccountDetailsRoutes.Details>() to "account-details",
            serializer<AccountDetailsRoutes.Confirm>() to "account-details-confirm",
            serializer<AccountDetailsRoutes.Delete>() to "account-details-delete",
            serializer<AccountDetailsRoutes.ClearReceiver>() to "account-details-clear-receiver",
            serializer<AccountDetailsRoutes.ChangeReceiver>() to "account-details-change-receiver",
            serializer<AccountDetailsRoutes.ChangeCategory>() to "account-details-change-category",
            serializer<AccountDetailsRoutes.ClearProject>() to "account-details-clear-project",
            serializer<AccountDetailsRoutes.ChangeProject>() to "account-details-change-project",
            serializer<AccountDetailsRoutes.ClearTags>() to "account-details-clear-tags",
            serializer<AccountDetailsRoutes.ChangeTags>() to "account-details-change-tags",
            serializer<AccountDetailsRoutes.RemoveLocationData>() to "account-details-remove-location-data",
            serializer<AccountDetailsRoutes.RemoveAccount>() to "account-details-remove-account",
            serializer<AccountDetailsRoutes.MatchBalanceConfirmation>() to "account-details-match-ask",
            serializer<AccountDetailsRoutes.MatchBalanceAmount>() to "account-details-match-amount-dialog",
            serializer<AccountDetailsRoutes.MatchBalanceApply>() to "account-details-match-apply-dialog",
            serializer<AccountDetailsRoutes.InterestSetup>() to "account-interest-setup",
        )

        expected.forEach { (serializer, name) ->
            assertEquals(name, serializer.descriptor.serialName)
        }
    }
}
