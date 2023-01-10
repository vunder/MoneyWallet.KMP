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
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        super.mapAdditionalDetails(result, account, currency)

        val confirmedBalance = mDatabase.accountDao.getConfirmedBalance(account.id).first()
        result.add("confirmed_balance" to currency.amountToText(confirmedBalance))
    }
}
