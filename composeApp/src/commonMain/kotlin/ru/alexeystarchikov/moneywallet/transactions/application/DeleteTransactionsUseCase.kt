package ru.alexeystarchikov.moneywallet.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.Uuid

class DeleteTransactionsUseCase(
    private var database: IMoneyWalletDatabase
) {
    suspend operator fun invoke(transactionIds: List<Uuid>) {
        database.runInTransaction {
            for (transactionId in transactionIds) {
                database.transactionDao.get(transactionId)?.let { transaction ->
                    deleteTransaction(transaction)
                }
            }
            if (transactionIds.isNotEmpty())
                database.accountDao.updateAccountsBalance()
        }
    }

    private suspend fun deleteTransaction(transaction: Transaction) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(TransactionNotificationPair(oldTransactionNotification, null))
        database.runInTransaction {
            if (transaction.otherTransactionId != null) {
                val otherTransaction = database.transactionDao.get(transaction.otherTransactionId!!)
                otherTransaction?.let { database.transactionDao.remove(it) }
            }
            database.transactionDao.remove(transaction)
        }
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }
}
