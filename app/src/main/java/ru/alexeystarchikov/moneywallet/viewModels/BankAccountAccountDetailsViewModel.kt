package ru.alexeystarchikov.moneywallet.viewModels

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import javax.inject.Inject

class BankAccountAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase
) : AccountDetailsViewModel(database) {
    override suspend fun mapAdditionalDetails(
        account: Account,
        currency: Currency
    ): Map<String, String> {
        val result = mutableMapOf<String, String>()

        val confirmedBalance = mDatabase.accountDao.getConfirmedBalance(account.id).first()
        result["confirmed_balance"] = currency.amountToText(confirmedBalance)

        return result
    }
}
