package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class DeleteTransactionsUseCase(
    private var database: MoneyWalletDatabase
) {
    operator fun invoke(transactionIds: List<Uuid>) {
        for (transactionId in transactionIds) {
            database.transactionDao[transactionId]?.let { transaction ->
                deleteTransaction(transaction)
            }
        }
    }

    private fun deleteTransaction(transaction: Transaction) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(TransactionNotificationPair(oldTransactionNotification, null))
        var account = database.accountDao[transaction.accountId]
        if (account!!.balance == null) {
            account.balance = database.accountDao.getBalance(account.id)
        }
        account.balance = account.balance!!.subtract(transaction.amount)
        database.accountDao.update(account)
        if (transaction.otherTransactionId != null) {
            val otherTransaction = database.transactionDao[transaction.otherTransactionId!!]
            if (otherTransaction != null) {
                account = database.accountDao[otherTransaction.accountId]
                if (account!!.balance == null) account.balance =
                    database.accountDao.getBalance(account.id)
                account.balance = account.balance!!.subtract(otherTransaction.amount)
                database.accountDao.update(account)
            }
        }
        database.transactionDao.removeTransaction(transaction)
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }
}
