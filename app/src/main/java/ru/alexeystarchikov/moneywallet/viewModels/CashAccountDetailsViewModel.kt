package ru.alexeystarchikov.moneywallet.viewModels

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import javax.inject.Inject

class CashAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase
) : AccountDetailsViewModel(database) {
}
