package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency

interface AccountUiModelFactory {
    suspend fun create(account: Account, currency: Currency): AccountUiModel
}
