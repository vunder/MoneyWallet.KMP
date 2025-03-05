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
class ChangeTagsUseCase(
    private var database: MoneyWalletDatabase
) {
    operator fun invoke(tags: List<String>, transactionIds: List<Uuid>) {
        for (transactionId in transactionIds) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeTagsTransaction(transaction, tags)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeTagsTransaction(otherTransaction, tags)
                    }
                }
            }
        }
    }

    private fun changeTagsTransaction(transaction: Transaction, tags: List<String>) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        database.tagDao.clear(transaction.id)
        tags.forEach { database.tagDao.addTag(transaction.id, it) }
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
