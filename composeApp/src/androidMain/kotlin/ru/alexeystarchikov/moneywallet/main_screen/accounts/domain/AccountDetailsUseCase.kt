package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency

interface AccountDetailsUseCase {
    suspend operator fun invoke(account: Account, currency: Currency): List<Pair<String, String>>
}
