package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.Uuid

interface WidgetHelper {
    suspend fun updateAllWidgets(updateAccounts: Boolean = false)
    suspend fun updateAllAccountWidgets()
    suspend fun updateAccountWidgets(accounts: List<Account>, currencies: Map<Uuid, Currency>)
    suspend fun updateAccountWidget(account: Account, currency: Currency)
    suspend fun updateAccountsListWidget()
    suspend fun updateTransactionsWidget()
}