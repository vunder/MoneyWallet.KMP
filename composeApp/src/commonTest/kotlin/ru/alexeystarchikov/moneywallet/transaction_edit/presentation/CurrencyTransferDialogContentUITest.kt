package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CurrencyTransferUiState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.RefreshRateState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CurrencyTransferDialogContentUITest {

    private fun state(exchangeRateError: Boolean = false) = CurrencyTransferUiState(
        sourceCurrencyTitle = "Euro [EUR]",
        destCurrencyTitle = "Dollar [USD]",
        currencyCode = "EUR",
        exchangeCurrencyCode = "USD",
        sourceAmountText = "1200",
        exchangeRateText = "",
        exchangeRateError = exchangeRateError,
        amountText = "",
        amountError = false,
        refreshRateState = RefreshRateState.None
    )

    private fun androidx.compose.ui.test.ComposeUiTest.setDialog(state: CurrencyTransferUiState) =
        setContent {
            CurrencyTransferDialogContent(
                state = mutableStateOf(state),
                rate = mutableStateOf("1.41"),
                onRateChange = {},
                onRateRefresh = {},
                destAmount = mutableStateOf("1692.24"),
                onDestAmountChange = {},
                onConfirm = {},
                onDismiss = {}
            )
        }

    @Test
    fun currencyCodesAreShownOnCorrectSidesOfEachRow() = runComposeUiTest {
        setDialog(state())

        val eur = onAllNodesWithText("EUR").fetchSemanticsNodes().map { it.boundsInRoot }
            .sortedBy { it.top }
        val usd = onAllNodesWithText("USD").fetchSemanticsNodes().map { it.boundsInRoot }
            .sortedBy { it.top }
        assertEquals(2, eur.size)
        assertEquals(2, usd.size)

        // Rate row: 1 EUR = rate USD
        assertTrue(eur[0].left < usd[0].left, "Rate row: 1 EUR = rate USD")
        // Amount row: source amount USD = dest amount EUR
        assertTrue(usd[1].left > eur[1].left, "Amount row: source amount USD = dest amount EUR")
    }

    @Test
    fun okIsDisabledOnRateError() = runComposeUiTest {
        setDialog(state(exchangeRateError = true))

        onNodeWithText("OK", ignoreCase = true).assertIsNotEnabled()
    }
}
