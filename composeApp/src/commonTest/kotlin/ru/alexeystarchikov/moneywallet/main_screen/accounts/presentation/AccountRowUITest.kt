package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_available
import moneywallet.composeapp.generated.resources.account_closed
import moneywallet.composeapp.generated.resources.account_credit_used
import moneywallet.composeapp.generated.resources.account_loan_owes_you
import moneywallet.composeapp.generated.resources.account_loan_you_owe
import moneywallet.composeapp.generated.resources.account_not_in_total
import moneywallet.composeapp.generated.resources.account_type_cash
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class AccountRowUITest {
    private val balance = AccountBalance(BigDecimal.fromInt(-5), "-$5")

    private fun cash(isOpen: Boolean = true) = AccountUiModel.GenericAccountUiModel(
        id = Uuid.random(), name = "Cash", type = AccountType.Cash, balance = balance, isOpen = isOpen
    )

    private fun creditCard(usage: Float) = AccountUiModel.CreditCardAccountUiModel(
        id = Uuid.random(),
        name = "Card",
        balance = balance,
        available = AccountBalance(BigDecimal.fromInt(95), "$95"),
        creditUsage = usage
    )

    /** Shows the row and checks that it has all the [texts] */
    private fun ComposeUiTest.check(row: AccountRowUiModel, texts: @Composable () -> List<String>) {
        var expected = emptyList<String>()
        setContent {
            expected = texts()
            AccountRow(row)
        }
        waitForIdle()
        expected.forEach { onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun putsTheAmountUnderTheNameInACompactRow() = runComposeUiTest {
        val name = "Savings for a new house"
        var isCompact by mutableStateOf(false)
        setContent {
            // The narrowest list pane without the navigation rail and paddings
            Box(Modifier.requiredWidth(232.dp)) {
                AccountRow(
                    AccountRowUiModel(
                        AccountUiModel.GenericAccountUiModel(
                            id = Uuid.random(),
                            name = name,
                            type = AccountType.Cash,
                            balance = AccountBalance(BigDecimal.fromInt(12345678), "12 345 678,90 Kč")
                        )
                    ),
                    isCompact = isCompact
                )
            }
        }
        fun bounds(text: String) = onNodeWithText(text).getUnclippedBoundsInRoot()
        assertTrue(bounds("12 345 678,90 Kč").left >= bounds(name).right)

        isCompact = true
        waitForIdle()
        assertTrue(bounds("12 345 678,90 Kč").top >= bounds(name).bottom)
        assertTrue(bounds(name).right - bounds(name).left > 100.dp)
    }

    @Test
    fun marksAccountsOutOfTotal() = runComposeUiTest {
        check(AccountRowUiModel(cash(), isInTotal = false)) {
            listOf("-$5", stringResource(Res.string.account_type_cash) + " · " + stringResource(Res.string.account_not_in_total))
        }
    }

    @Test
    fun marksClosedAccounts() = runComposeUiTest {
        check(AccountRowUiModel(cash(isOpen = false))) {
            listOf(stringResource(Res.string.account_type_cash) + " · " + stringResource(Res.string.account_closed))
        }
    }

    @Test
    fun showsApproximateBalance() = runComposeUiTest {
        check(AccountRowUiModel(cash(), approximateBalance = "-€4")) { listOf("-$5", "≈ -€4") }
    }

    @Test
    fun showsUsedShareOfTheCreditLimit() = runComposeUiTest {
        check(AccountRowUiModel(creditCard(.09f))) {
            listOf(stringResource(Res.string.account_credit_used, 9), stringResource(Res.string.account_available, "$95"))
        }
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(.09f, 0f..1f))).assertExists()
    }

    @Test
    fun creditBarStaysFullOverTheLimit() = runComposeUiTest {
        check(AccountRowUiModel(creditCard(1.2f))) { listOf(stringResource(Res.string.account_credit_used, 120)) }
        onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo(1f, 0f..1f))).assertExists()
    }

    @Test
    fun showsThatYouOweTheLoan() = runComposeUiTest {
        check(AccountRowUiModel(AccountUiModel.LoanAccountUiModel(Uuid.random(), "Loan", balance = balance, owe = false))) {
            listOf(stringResource(Res.string.account_loan_you_owe))
        }
    }

    @Test
    fun showsThatTheLoanIsOwedToYou() = runComposeUiTest {
        check(AccountRowUiModel(AccountUiModel.LoanAccountUiModel(Uuid.random(), "Loan", balance = balance, owe = true))) {
            listOf(stringResource(Res.string.account_loan_owes_you))
        }
    }
}
