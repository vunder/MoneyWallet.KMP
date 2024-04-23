package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency

interface AccountUiModelFactory {
    suspend fun create(item: AccountWithCurrency): AccountUiModel
}
