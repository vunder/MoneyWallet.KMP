package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import ru.alexeystarchikov.moneywallet.main_screen.accounts.application.AccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.models.AccountType

interface AccountDetailsUseCaseFactory {
    fun get(accountType: AccountType): AccountDetailsUseCase
}
