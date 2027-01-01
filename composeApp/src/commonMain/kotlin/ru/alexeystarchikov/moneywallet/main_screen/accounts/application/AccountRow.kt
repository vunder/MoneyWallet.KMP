package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRates
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRowUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency

/** [formatMain] formats an amount in the [mainCurrency] */
internal suspend fun AccountUiModelFactory.createRow(
    account: Account,
    currency: Currency,
    mainCurrency: Currency,
    rates: AccountRates,
    formatMain: (BigDecimal) -> String
) = AccountRowUiModel(
    account = create(account, currency),
    isInTotal = account.isConsiderBalance,
    approximateBalance =
        if (account.currencyId != mainCurrency.id && rates.isKnown(account.currencyId))
            formatMain(rates.convert(account))
        else
            null
)
