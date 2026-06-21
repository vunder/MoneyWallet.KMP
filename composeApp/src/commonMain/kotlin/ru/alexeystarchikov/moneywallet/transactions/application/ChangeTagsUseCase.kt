package ru.alexeystarchikov.moneywallet.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.Uuid

class ChangeTagsUseCase(
    private var database: IMoneyWalletDatabase
) {
    suspend operator fun invoke(tags: List<String>, transactionIds: List<Uuid>) {
        database.runInTransaction {
            for (transactionId in transactionIds) {
                database.transactionDao.get(transactionId)?.let { transaction ->
                    changeTagsTransaction(transaction, tags)
                    transaction.otherTransactionId?.let {
                        database.transactionDao.get(it)?.let { otherTransaction ->
                            changeTagsTransaction(otherTransaction, tags)
                        }
                    }
                }
            }
        }
    }

    private suspend fun changeTagsTransaction(transaction: Transaction, tags: List<String>) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        database.tagDao.clear(transaction.id)
        tags.forEach { database.tagDao.addTransactionTag(Uuid.new(), transaction.id, it) }
        val newTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }
}
