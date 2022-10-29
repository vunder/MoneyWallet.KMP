package ru.alexeystarchikov.moneywallet.viewModels

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

class CreditCardAccountDetailsViewModel @Inject constructor(database: MoneyWalletDatabase) :
    AccountDetailsViewModel(database) {
}
