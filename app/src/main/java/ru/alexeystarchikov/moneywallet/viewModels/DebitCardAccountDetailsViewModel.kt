package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import javax.inject.Inject

@HiltViewModel
class DebitCardAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    savedStateHandle: SavedStateHandle
) : AccountDetailsViewModel(database, savedStateHandle) {
    override suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        super.mapAdditionalDetails(result, account, currency)

        val confirmedBalance = database.accountDao.getConfirmedBalance(account.id).first()
        result.add("confirmed_balance" to currency.amountToText(confirmedBalance))

        val overdraft =
            AccountHelper.getValue(account.additionalInfo, Account.OVERDRAFT_INFO, BigDecimal.ZERO)
        if (overdraft > BigDecimal.ZERO) {
            result.add("debit_card_overdraft" to currency.amountToText(overdraft))
            result.add(
                "debit_card_available_balance" to currency.amountToText(
                    database.accountDao.getBalance(account.id) + overdraft
                )
            )
        }
    }
}
