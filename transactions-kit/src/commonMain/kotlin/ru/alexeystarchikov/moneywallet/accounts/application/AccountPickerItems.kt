package ru.alexeystarchikov.moneywallet.accounts.application

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerItem
import ru.alexeystarchikov.moneywallet.toImmutableList

/** All accounts, closed ones included, with balances formatted in their own currency. */
fun IMoneyWalletDatabase.observeAccountPickerItems(
    platform: Platform,
    preserveDecimals: Flow<Boolean>
): Flow<ImmutableList<AccountPickerItem>> =
    combine(
        accountRepo.allWithBalance,
        currencyRepo.observeAll,
        preserveDecimals
    ) { accounts, currencies, preserve ->
        val currencyById = currencies.associateBy { it.id }
        accounts.map {
            val value = it.balance ?: BigDecimal.ZERO
            val currency = currencyById[it.currencyId] ?: Currency.UNKNOWN
            val balance = AccountBalance(value, value.formatWith(platform, currency, preserve))
            AccountPickerItem(it.id, it.name, balance.text, balance.isNegative, isClosed = !it.isOpen)
        }.toImmutableList()
    }
