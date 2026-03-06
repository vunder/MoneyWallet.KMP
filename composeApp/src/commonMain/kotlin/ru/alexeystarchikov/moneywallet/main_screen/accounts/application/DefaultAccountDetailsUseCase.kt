package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.take
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency

open class DefaultAccountDetailsUseCase(
    protected val database: IMoneyWalletDatabase
): AccountDetailsUseCase {
    final override suspend fun invoke(account: Account, currency: Currency): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        mapAdditionalDetails(result, account, currency)
        if (!account.description.isNullOrBlank())
            result.add("description" to account.description!!)

        return result
    }

    protected open suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        if (!currency.isMain)
            database.currencyRepo.mainCurrency.take(1).collect { mainCurrency ->
                if (mainCurrency.id != currency.id) {
                    val rate = database.currencyRateDao.getRateForCurrency(currency.id)
                    result.add("exchange_rate" to "1 ${currency.isoCode} = $rate ${mainCurrency.isoCode}")
                    result.add(
                        "exchange_rate_balance" to mainCurrency.amountToText(
                            (account.balance
                                ?: BigDecimal.zero()).multiply(BigDecimal.fromDouble(rate))
                        )
                    )
                }
            }
    }
}
