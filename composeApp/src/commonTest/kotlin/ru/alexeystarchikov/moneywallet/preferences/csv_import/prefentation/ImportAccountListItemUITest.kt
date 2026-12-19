package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class ImportAccountListItemUITest {

    private val cash = Account(id = Uuid.random(), name = "Cash")
    private val savings = AccountPickerItem(Uuid.random(), "Savings", "$250.00", false)

    @Test
    fun existingAccountIsChosenInPickerWithBalances() = runComposeUiTest {
        val chosen = mutableListOf<Uuid>()
        setContent {
            ImportAccountListItem(
                sourceName = "Wallet",
                allowSelectAccount = true,
                useExistingAccount = true,
                account = cash,
                accountName = "",
                accountType = AccountType.Cash,
                currency = Currency.UNKNOWN,
                description = "",
                balanceText = mutableStateOf(""),
                currencies = persistentListOf(),
                accounts = persistentListOf(AccountPickerItem(cash.id, "Cash", "$10.00", false), savings),
                onBalanceClick = {},
                onAccountChange = { chosen += it },
                onDescriptionChange = {},
                onCurrencyChange = {},
                onAccountTypeChange = {},
                onUseExistingAccountChange = {},
                onAccountNameChange = {}
            )
        }

        onNodeWithText("Cash").performClick()
        onNodeWithText("$250.00").assertExists()
        onNodeWithText("Savings").performClick()

        assertEquals(listOf(savings.id), chosen)
        onNodeWithText("Savings").assertDoesNotExist()
    }
}
