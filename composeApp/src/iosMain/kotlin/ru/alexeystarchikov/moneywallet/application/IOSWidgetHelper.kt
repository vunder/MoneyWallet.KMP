package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.Uuid

class IOSWidgetHelper : WidgetHelper {
    override suspend fun updateAllWidgets(updateAccounts: Boolean) {
//        TODO("Not yet implemented")
    }

    override suspend fun updateAllAccountWidgets() {
//        TODO("Not yet implemented")
    }

    override suspend fun updateAccountWidgets(
        accounts: List<Account>,
        currencies: Map<Uuid, Currency>
    ) {
//        TODO("Not yet implemented")
    }

    override suspend fun updateAccountWidget(account: Account, currency: Currency) {
//        TODO("Not yet implemented")
    }

    override suspend fun updateAccountsListWidget() {
//        TODO("Not yet implemented")
    }

    override suspend fun updateTransactionsWidget() {
//        TODO("Not yet implemented")
    }
}