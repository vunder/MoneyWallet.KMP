package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.allStringResources
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountDetailsBottomSheetUITest {

    @Test
    fun doesNotRenderWhenItemIsNull() = runComposeUiTest {
        setContent {
            AccountDetailsBottomSheet(
                item = mutableStateOf(null),
                onDismiss = {}
            )
        }

        onAllNodesWithText("Main account [USD]").assertCountEquals(0)
    }

    @Test
    fun showsAccountHeaderAndDetails() = runComposeUiTest {
        val account = AccountUiModel.GenericAccountUiModel(
            id = Uuid.random(),
            name = "Main account",
            type = AccountType.Cash,
            balance = AccountBalance.ZERO,
            currencyCode = "USD",
            details = listOf(
                "custom_field" to "Custom value",
                "another_field" to "42"
            )
        )

        setContent {
            AccountDetailsBottomSheet(
                item = mutableStateOf(account),
                onDismiss = {}
            )
        }

        onNodeWithText("Main account [USD]").assertIsDisplayed()
        onNodeWithText("custom_field").assertIsDisplayed()
        onNodeWithText("Custom value").assertIsDisplayed()
        onNodeWithText("another_field").assertIsDisplayed()
        onNodeWithText("42").assertIsDisplayed()
    }

    @Test
    fun showsLookForAccountDetailsStringResources() = runComposeUiTest {
        val detailTitles = listOf(
            "exchange_rate",
            "exchange_rate_balance",
            "confirmed_balance",
            "bank_account_interest",
            "bank_account_interest_tax",
            "interest_pay_day",
            "credit_limit",
            "grace_period",
            "statement_date",
            "statement_date_balance",
            "days_to_payback",
            "grace_period_expiration_date",
            "statement_debt",
            "debit_card_overdraft",
            "debit_card_available_balance",
            "interest_rate",
            "deposit_end_date",
            "possible_interest",
            "interest_after"
        )
        detailTitles.forEach { detailKey ->
            requireNotNull(Res.allStringResources["account_details_$detailKey"]) {
                "Missing string resource for account detail key: $detailKey"
            }
        }
        detailTitles.forEachIndexed { index, detailKey ->
            val detailValue = "value_$index"
            val account = AccountUiModel.GenericAccountUiModel(
                id = Uuid.random(),
                name = "Main account",
                type = AccountType.Cash,
                balance = AccountBalance.ZERO,
                currencyCode = "USD",
                details = listOf(detailKey to detailValue)
            )

            setContent {
                AccountDetailsBottomSheet(
                    item = mutableStateOf(account),
                    onDismiss = {}
                )
            }

            onNodeWithTag(detailKey).assertIsDisplayed()
            onNodeWithText(detailValue).assertIsDisplayed()
            onAllNodesWithText(detailKey).assertCountEquals(0)
        }
    }
}
