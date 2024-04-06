package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.util.UUID

class ChangeReceiverUseCase(
    private var database: MoneyWalletDatabase
) {
    operator fun invoke(receiverId: UUID?, transactionIds: List<UUID>) {
        for (transactionId in transactionIds) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeReceiverTransaction(transaction, receiverId)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeReceiverTransaction(otherTransaction, receiverId)
                    }
                }
            }
        }
    }

    private fun changeReceiverTransaction(transaction: Transaction, receiverId: UUID?) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        transaction.receiverId = receiverId
        database.transactionDao.update(transaction)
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
