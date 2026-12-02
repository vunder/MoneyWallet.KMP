package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class TransactionListItemUITest {

    private fun item(balance: AccountBalance?) = TransactionUiModel.DataUiModel(
        amount = Amount.ExpenseAmount("$10", BigDecimal.fromInt(-10)),
        accountName = "Cash",
        balance = balance
    )

    @Test
    fun showsPositiveBalance() = runComposeUiTest {
        setContent { TransactionListItem(item(AccountBalance(BigDecimal.fromInt(5), "$5"))) }
        onNodeWithText("$5").assertIsDisplayed()
    }

    @Test
    fun showsNegativeBalance() = runComposeUiTest {
        setContent { TransactionListItem(item(AccountBalance(BigDecimal.fromInt(-5), "$-5"))) }
        onNodeWithText("$-5").assertIsDisplayed()
    }

    @Test
    fun hidesBalanceWhenAbsent() = runComposeUiTest {
        setContent { TransactionListItem(item(null)) }
        onNodeWithText("Cash").assertIsDisplayed()
        onNodeWithText("$5").assertDoesNotExist()
    }
}
