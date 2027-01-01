package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.MainCurrencyConverter
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency

internal suspend fun AccountUiModelFactory.createRow(
    account: Account,
    currency: Currency,
    converter: MainCurrencyConverter
) = AccountRowUiModel(
    account = create(account, currency),
    isInTotal = account.isConsiderBalance,
    approximateBalance = converter.approximateBalance(account)
)
