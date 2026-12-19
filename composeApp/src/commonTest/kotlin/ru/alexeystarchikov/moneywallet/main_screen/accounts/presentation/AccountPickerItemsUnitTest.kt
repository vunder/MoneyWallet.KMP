package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class AccountPickerItemsUnitTest {
    @Test
    fun `should map accounts to picker items in the same order`() {
        val cardId = Uuid.random()
        val cashId = Uuid.random()
        val accounts = listOf(
            account(cardId, "Credit Card", AccountBalance(BigDecimal.fromInt(-20), "-$20"), isOpen = false),
            account(cashId, "Cash", AccountBalance(BigDecimal.ZERO, "$0"))
        )

        assertEquals(
            listOf(
                AccountPickerItem(cardId, "Credit Card", "-$20", isNegativeBalance = true, isClosed = true),
                AccountPickerItem(cashId, "Cash", "$0", isNegativeBalance = false)
            ),
            accounts.toAccountPickerItems().data
        )
    }

    private fun account(id: Uuid, name: String, balance: AccountBalance, isOpen: Boolean = true) =
        AccountUiModel.GenericAccountUiModel(
            id = id,
            name = name,
            type = AccountType.Cash,
            balance = balance,
            isOpen = isOpen
        )
}
